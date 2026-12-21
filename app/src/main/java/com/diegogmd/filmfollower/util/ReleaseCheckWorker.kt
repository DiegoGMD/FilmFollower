package com.diegogmd.filmfollower.util

import android.content.Context
import android.util.Log
import androidx.compose.ui.res.stringResource
import androidx.work.*
import com.diegogmd.filmfollower.R
import com.diegogmd.filmfollower.data.local.FilmFillowerDatabase
import com.diegogmd.filmfollower.data.local.remote.tmdbApi
import com.diegogmd.filmfollower.model.responses.toLocalDateOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.threeten.bp.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

class ReleaseCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.d(
            "ReleaseCheck",
            "doWork started, enabled=${NotificationPrefs.isEnabled(applicationContext)}"
        )
        val context = applicationContext
        if (!NotificationPrefs.isEnabled(context)) return Result.success()
        val db = FilmFillowerDatabase.getInstance(context)
        val today = LocalDate.now()
        val filmsOk = checkFilms(context, db, today)
        val showsOk = checkShows(context, db, today)
        return if (filmsOk && showsOk) Result.success() else Result.retry()
    }

    private suspend fun checkFilms(
        context: Context, db: FilmFillowerDatabase, today: LocalDate
    ): Boolean {
        val films = withContext(Dispatchers.IO) {
            db.readableDatabase.rawQuery(
                "SELECT film_id, title, date(added_at) FROM Film " +
                        "WHERE watch_status = 'watchlist' AND release_notified = 0",
                null
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(
                        Triple(
                            cursor.getInt(0), cursor.getString(1), cursor.getString(2)
                        )
                    )
                }
            }
        }
        var ok = true
        for ((id, title, added) in films) {
            try {
                val release = tmdbApi.getFilm(id).release_date.toLocalDateOrNull() ?: continue
                withContext(Dispatchers.IO) {
                    db.writableDatabase.execSQL(
                        "UPDATE Film SET release_date = ? WHERE film_id = ?",
                        arrayOf<Any>(release.toString(), id)
                    )
                }
                if (release.isAfter(today)) continue
                if (!release.isBefore(added.toLocalDateOrNull() ?: today)) {
                    val shown = NotificationHelper.show(
                        context,
                        context.getString(R.string.released_film, title),
                        context.getString(R.string.released_film_support_text),
                        "film/$id"
                    )
                    if (!shown) continue
                }
                withContext(Dispatchers.IO) {
                    db.writableDatabase.execSQL(
                        "UPDATE Film SET release_notified = 1 WHERE film_id = ?", arrayOf<Any>(id)
                    )
                }
                Log.d("ReleaseCheck", "succeeded for id=$id")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ReleaseCheck", "check failed for id=$id", e)
                ok = false
            }
        }
        return ok
    }

    private suspend fun checkShows(
        context: Context, db: FilmFillowerDatabase, today: LocalDate
    ): Boolean {
        val shows = withContext(Dispatchers.IO) {
            db.readableDatabase.rawQuery(
                "SELECT show_id, title, last_notified_episode, date(added_at) FROM TvShow " +
                        "WHERE watch_status IN ('watchlist','watching'/*,'completed'*/)",
                null
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(
                        arrayOf(
                            cursor.getInt(0),
                            cursor.getString(1),
                            cursor.getString(2),
                            cursor.getString(3)
                        )
                    )
                }
            }
        }
        var ok = true
        for (row in shows) {
            val id = row[0] as Int
            val title = row[1] as String
            val lastNotified = row[2] as String?
            val added = (row[3] as String?).toLocalDateOrNull() ?: today
            try {
                val ep = tmdbApi.getTvShow(id).last_episode_to_air ?: continue
                val key = "${ep.season_number}x${ep.episode_number}"
                val last = parseKey(lastNotified)
                if (last != null &&
                    (ep.season_number < last.first ||
                            (ep.season_number == last.first && ep.episode_number <= last.second))
                ) continue
                val airDate = ep.air_date.toLocalDateOrNull() ?: continue
                if (airDate.isAfter(today)) continue
                if (!airDate.isBefore(added)) {
                    val shown = NotificationHelper.show(context,
                        context.getString(R.string.released_episode, title),
                        "S${ep.season_number}E${ep.episode_number}" + (ep.name?.let { " · $it" }
                            ?: ""),
                        "show/$id")
                    if (!shown) continue
                }
                withContext(Dispatchers.IO) {
                    db.writableDatabase.execSQL(
                        "UPDATE TvShow SET last_notified_episode = ? WHERE show_id = ?",
                        arrayOf<Any>(key, id)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ReleaseCheck", "check failed for id=$id", e)
                ok = false
            }
        }
        return ok
    }

    companion object {
        private const val NAME = "release_check"
        private const val NAME_NOW = "release_check_now"

        fun schedule(context: Context) {
            val req =
                PeriodicWorkRequestBuilder<ReleaseCheckWorker>(9, TimeUnit.HOURS).setConstraints(
                        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                    ).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun checkNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "release_check_now", ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<ReleaseCheckWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            )
        }

        fun start(context: Context) {
            schedule(context)
            checkNow(context)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NAME)
            WorkManager.getInstance(context).cancelUniqueWork(NAME_NOW)
        }
    }
}

fun debugTestFilmNotifications(context: Context, filmId: Int) {
    val db = FilmFillowerDatabase.getInstance(context).writableDatabase
    db.execSQL(
        "UPDATE Film SET added_at = '1900-01-01', release_notified = 0 WHERE film_id = ?",
        arrayOf<Any>(filmId)
    )
}

fun debugTestEpisodeNotifications(context: Context, showId: Int) {
    val db = FilmFillowerDatabase.getInstance(context).writableDatabase
    db.execSQL(
        "UPDATE TvShow SET added_at = '1900-01-01', last_notified_episode = NULL WHERE show_id = ?",
        arrayOf<Any>(showId)
    )
    WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<ReleaseCheckWorker>().build())
}

private fun parseKey(k: String?): Pair<Int, Int>? {
    val p = k?.split("x") ?: return null
    val s = p.getOrNull(0)?.toIntOrNull() ?: return null
    val e = p.getOrNull(1)?.toIntOrNull() ?: return null
    return s to e
}