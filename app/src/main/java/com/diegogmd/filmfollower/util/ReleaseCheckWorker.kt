package com.diegogmd.filmfollower.util

import android.content.Context
import android.util.Log
import androidx.work.*
import com.diegogmd.filmfollower.data.local.FilmFillowerDatabase
import com.diegogmd.filmfollower.data.local.remote.tmdbApi
import com.diegogmd.filmfollower.model.responses.toLocalDateOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.threeten.bp.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

class ReleaseCheckWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        Log.d(
            "ReleaseCheck",
            "doWork started, enabled=${NotificationPrefs.isEnabled(applicationContext)}"
        )
        val ctx = applicationContext
        if (!NotificationPrefs.isEnabled(ctx)) return Result.success()
        val db = FilmFillowerDatabase.getInstance(ctx)
        val today = LocalDate.now()
        val filmsOk = checkFilms(ctx, db, today)
        val showsOk = checkShows(ctx, db, today)
        return if (filmsOk && showsOk) Result.success() else Result.retry()
    }

    private suspend fun checkFilms(
        ctx: Context, db: FilmFillowerDatabase, today: LocalDate
    ): Boolean {
        val films = withContext(Dispatchers.IO) {
            db.readableDatabase.rawQuery(
                "SELECT film_id, title, date(added_at) FROM Film " +
                        "WHERE watch_status = 'watchlist' AND release_notified = 0",
                null
            ).use { c ->
                buildList {
                    while (c.moveToNext()) add(
                        Triple(
                            c.getInt(0), c.getString(1), c.getString(2)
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
                        ctx, "Out now: $title", "This film has been released.", "film/$id"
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
        ctx: Context, db: FilmFillowerDatabase, today: LocalDate
    ): Boolean {
        val shows = withContext(Dispatchers.IO) {
            db.readableDatabase.rawQuery(
                "SELECT show_id, title, last_notified_episode, date(added_at) FROM TvShow " +
                        "WHERE watch_status IN ('watchlist','watching')",
                null
            ).use { c ->
                buildList {
                    while (c.moveToNext()) add(
                        arrayOf(
                            c.getInt(0),
                            c.getString(1),
                            c.getString(2),
                            c.getString(3)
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
                if (key == lastNotified) continue
                val airDate = ep.air_date.toLocalDateOrNull() ?: continue
                if (airDate.isAfter(today)) continue
                if (!airDate.isBefore(added)) {
                    val shown = NotificationHelper.show(ctx,
                        "New episode: $title",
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

        fun schedule(ctx: Context) {
            val req =
                PeriodicWorkRequestBuilder<ReleaseCheckWorker>(12, TimeUnit.HOURS).setConstraints(
                        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                    ).build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun checkNow(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniqueWork(
                "release_check_now", ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<ReleaseCheckWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            )
        }

        fun start(ctx: Context) {
            schedule(ctx)
            checkNow(ctx)
        }

        fun cancel(ctx: Context) {
            WorkManager.getInstance(ctx).cancelUniqueWork(NAME)
            WorkManager.getInstance(ctx).cancelUniqueWork(NAME_NOW)
        }
    }
}

fun debugTestFilmNotifications(ctx: Context, filmId: Int) {
    val db = FilmFillowerDatabase.getInstance(ctx).writableDatabase
    db.execSQL(
        "UPDATE Film SET added_at = '1900-01-01', release_notified = 0 WHERE film_id = ?",
        arrayOf<Any>(filmId)
    )
}

fun debugTestEpisodeNotifications(ctx: Context, showId: Int) {
    val db = FilmFillowerDatabase.getInstance(ctx).writableDatabase
    db.execSQL(
        "UPDATE TvShow SET added_at = '1900-01-01', last_notified_episode = NULL WHERE show_id = ?",
        arrayOf<Any>(showId)
    )
    WorkManager.getInstance(ctx).enqueue(OneTimeWorkRequestBuilder<ReleaseCheckWorker>().build())
}