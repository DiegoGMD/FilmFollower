package com.diegogmd.filmfollower.model

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.diegogmd.filmfollower.data.local.FilmFillowerDatabase
import com.diegogmd.filmfollower.data.repository.SearchRepository
import com.diegogmd.filmfollower.model.responses.toLocalDateOrNull
import com.diegogmd.filmfollower.model.responses.toLocalDateOrPlaceholder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.threeten.bp.LocalDate
import kotlin.coroutines.cancellation.CancellationException

class Film(
    val filmId: Int,
    val title: String,
    val originalTitle: String,
    val overview: String,
    val releaseDate: LocalDate,
    val runtime: Int,
    val posterPath: String,
    val tmdbStatus: String,
    val tmdbLastSynced: LocalDate,
    val rating: Double?, // between 0.0 AND 10.0, default 0.0
    val watchStatus: String, // watchlist/seen/archived
    val watchedDate: LocalDate?,
    val timesWatched: Int = 0,
    val addedAt: LocalDate,
    val genres: List<Genre> = emptyList(),
    val releaseNotified: Int = 0
) {
    @SuppressLint("DefaultLocale")
    fun insertNewFilm(context: Context): Boolean {
        val db = FilmFillowerDatabase(context).writableDatabase
        var ok = false

        try {
            val contentValues = ContentValues().apply {
                put("film_id", filmId)
                put("title", title)
                put("original_title", originalTitle)
                put("overview", overview)
                put("release_date", releaseDate.toString())
                put("runtime", runtime)
                put("poster_path", posterPath)
                put("tmdb_status", tmdbStatus)
                put("tmdb_last_synced", tmdbLastSynced.toString())
                if (rating != null) {
                    put("rating", Math.round(rating * 10) / 10.0)
                } else {
                    putNull("rating")
                }
                put("watch_status", watchStatus)
                if (watchedDate != null) {
                    put("watched_date", watchedDate.toString())
                } else {
                    putNull("watched_date")
                }
                put("times_watched", timesWatched)
                put("added_at", addedAt.toString())
                if (releaseDate.isAfter(LocalDate.now())) {
                    put("release_notified", 0)
                } else {
                    put("release_notified", 1)
                }
            }
            db.beginTransaction()
            try {
                val rowId = db.insert("Film", null, contentValues)
                if (rowId == -1L) throw IllegalStateException("Film insert returned -1")
                genres.forEach { genre ->
                    val filmGenre = ContentValues().apply {
                        put("film_id", filmId)
                        put("genre_id", genre.genreId)
                    }
                    db.insertWithOnConflict("FilmGenre", null, filmGenre, SQLiteDatabase.CONFLICT_IGNORE)
                }
                db.setTransactionSuccessful()
                ok = true
            } finally {
                db.endTransaction()
            }
        } catch (e: Exception) {
            Log.e("Database", "Error inserting new film", e)
        } finally {
            db.close()
        }
        return ok
    }

    fun updateFromTmdb(context: Context) {
        val db = FilmFillowerDatabase(context).writableDatabase
        try {
            val values = ContentValues().apply {
                put("film_id", filmId)
                put("title", title)
                put("original_title", originalTitle)
                put("overview", overview)
                put("release_date", releaseDate.toString())
                put("runtime", runtime)
                put("poster_path", posterPath)
                put("tmdb_status", tmdbStatus)
                put("tmdb_last_synced", LocalDate.now().toString())
                if (rating != null) {
                    put("rating", Math.round(rating * 10) / 10.0)
                } else {
                    putNull("rating")
                }
                // NOT touched: watch_status, watched_date, times_watched, added_at
            }
            db.beginTransaction()
            try {
                db.update("Film", values, "film_id = ?", arrayOf(filmId.toString()))

                // genres can change on TMDB: replace the links
                db.delete("FilmGenre", "film_id = ?", arrayOf(filmId.toString()))
                genres.forEach { g ->
                    val fg = ContentValues().apply {
                        put("film_id", filmId)
                        put("genre_id", g.genreId)
                    }
                    db.insertWithOnConflict("FilmGenre", null, fg, SQLiteDatabase.CONFLICT_IGNORE)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } catch (e: Exception) {
            Log.e("Database", "Error syncing film", e)
        } finally {
            db.close()
        }
    }

    fun isStatus(status: String) = watchStatus == status
    val needsSync get() = tmdbLastSynced.isBefore(LocalDate.now().minusDays(7))
}

private fun Cursor.getIntOrNull(column: String): Int? {
    val i = getColumnIndexOrThrow(column)
    return if (isNull(i)) null else getInt(i)
}

private fun Cursor.toFilm() = Film(
    filmId = getInt(getColumnIndexOrThrow("film_id")),
    title = getString(getColumnIndexOrThrow("title")),
    originalTitle = getString(getColumnIndexOrThrow("original_title")),
    overview = getString(getColumnIndexOrThrow("overview")),
    releaseDate = getString(getColumnIndexOrThrow("release_date")).toLocalDateOrPlaceholder(),
    runtime = getInt(getColumnIndexOrThrow("runtime")),
    posterPath = getString(getColumnIndexOrThrow("poster_path")),
    tmdbStatus = getString(getColumnIndexOrThrow("tmdb_status")),
    tmdbLastSynced = getString(getColumnIndexOrThrow("tmdb_last_synced")).toLocalDateOrPlaceholder(),
    rating = getDouble(getColumnIndexOrThrow("rating")),
    watchStatus = getString(getColumnIndexOrThrow("watch_status")),
    watchedDate = getString(getColumnIndexOrThrow("watched_date")).toLocalDateOrNull(),
    timesWatched = getInt(getColumnIndexOrThrow("times_watched")),
    addedAt = getString(getColumnIndexOrThrow("added_at")).toLocalDateOrPlaceholder(),
    releaseNotified = getInt(getColumnIndexOrThrow("release_notified")),
)

fun getFilm(context: Context, filmId: Int): Film? {
    val db = FilmFillowerDatabase(context).readableDatabase
    var theFilm: Film? = null

    if (filmId == 0) {
        Log.e("Database", "Error getting film info: filmId is null or 0")
        return null
    }

    val query = """
            SELECT * FROM Film
            WHERE film_id = ?
        """
    val selectionArgs = arrayOf(filmId.toString())

    try {
        val cursor = db.rawQuery(query, selectionArgs)
        if (cursor.moveToFirst()) {
            val dateStr1 = cursor.getString(cursor.getColumnIndexOrThrow("release_date"))
            val dateStr2 = cursor.getString(cursor.getColumnIndexOrThrow("tmdb_last_synced"))
            val dateStr3 = cursor.getString(cursor.getColumnIndexOrThrow("watched_date"))
            val dateStr4 = cursor.getString(cursor.getColumnIndexOrThrow("added_at"))

            theFilm = Film(
                filmId = cursor.getInt(cursor.getColumnIndexOrThrow("film_id")),
                title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                originalTitle = cursor.getString(cursor.getColumnIndexOrThrow("original_title")),
                overview = cursor.getString(cursor.getColumnIndexOrThrow("overview")),
                releaseDate = LocalDate.parse(dateStr1),
                runtime = cursor.getInt(cursor.getColumnIndexOrThrow("runtime")),
                posterPath = cursor.getString(cursor.getColumnIndexOrThrow("poster_path")),
                tmdbStatus = cursor.getString(cursor.getColumnIndexOrThrow("tmdb_status")),
                tmdbLastSynced = LocalDate.parse(dateStr2),
                rating = cursor.getDouble(cursor.getColumnIndexOrThrow("rating")),
                watchStatus = cursor.getString(cursor.getColumnIndexOrThrow("watch_status")),
                watchedDate = dateStr3?.let { LocalDate.parse(it) },
                timesWatched = cursor.getInt(cursor.getColumnIndexOrThrow("times_watched")),
                addedAt = LocalDate.parse(dateStr4),
                releaseNotified = cursor.getInt(cursor.getColumnIndexOrThrow("release_notified"))
            )
        }
        cursor.close()
        Log.d("Database", "Successful Mission: Getting film info")
    } catch (e: Exception) {
        Log.e("Database", "Error getting film", e)
    } finally {
        db.close()
    }

    return theFilm
}

fun eraseFilm(context: Context, filmId: Int): Int? {
    val watchlistedFilm: Film? = getFilm(context, filmId)
    if (watchlistedFilm == null) {
        Log.e("Database", "Error getting film")
        return null
    } else {
        val db = FilmFillowerDatabase(context).writableDatabase

        try {
            db.execSQL(
                "DELETE FROM Film WHERE film_id = ?", arrayOf(filmId.toString())
            )
            Log.d("Database", "Film with ID $filmId deleted successfully")
        } catch (e: Exception) {
            Log.e("Database", "Error deleting film", e)
            return 0
        } finally {
            db.close()
        }

        return 1
    }
}

fun getFilmStatus(context: Context, id: Int): String? {
    return getFilm(context, id)?.tmdbStatus
}

fun getAllFilmStatus(context: Context, status: String, released: Int? = null): List<Film>? {
    val db = FilmFillowerDatabase(context).readableDatabase
    val theFilms = mutableListOf<Film>()

    var query: String? = null
    var selectionArgs: Array<String>? = null

    when (released) {
        0 -> {
            query = """ SELECT * FROM Film WHERE watch_status = ? AND release_date > ?"""
            selectionArgs = arrayOf(status, LocalDate.now().toString())
        }

        1 -> {
            query = """ SELECT * FROM Film WHERE watch_status = ? AND release_date <= ?"""
            selectionArgs = arrayOf(status, LocalDate.now().toString())
        }

        else -> {
            query = """ SELECT * FROM Film WHERE watch_status = ?"""
            selectionArgs = arrayOf(status)
        }
    }

    db.rawQuery(query, selectionArgs).use { cursor ->
        while (cursor.moveToNext()) {
            val dateStr1 = cursor.getString(cursor.getColumnIndexOrThrow("release_date"))
            val dateStr2 = cursor.getString(cursor.getColumnIndexOrThrow("tmdb_last_synced"))
            val dateStr3 = cursor.getString(cursor.getColumnIndexOrThrow("watched_date"))
            val dateStr4 = cursor.getString(cursor.getColumnIndexOrThrow("added_at"))

            val film = Film(
                filmId = cursor.getInt(cursor.getColumnIndexOrThrow("film_id")),
                title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                originalTitle = cursor.getString(cursor.getColumnIndexOrThrow("original_title")),
                overview = cursor.getString(cursor.getColumnIndexOrThrow("overview")),
                releaseDate = LocalDate.parse(dateStr1),
                runtime = cursor.getInt(cursor.getColumnIndexOrThrow("runtime")),
                posterPath = cursor.getString(cursor.getColumnIndexOrThrow("poster_path")),
                tmdbStatus = cursor.getString(cursor.getColumnIndexOrThrow("tmdb_status")),
                tmdbLastSynced = LocalDate.parse(dateStr2),
                rating = cursor.getDouble(cursor.getColumnIndexOrThrow("rating")),
                watchStatus = cursor.getString(cursor.getColumnIndexOrThrow("watch_status")),
                watchedDate = dateStr3?.let { LocalDate.parse(it) },
                timesWatched = cursor.getInt(cursor.getColumnIndexOrThrow("times_watched")),
                addedAt = LocalDate.parse(dateStr4),
                releaseNotified = cursor.getInt(cursor.getColumnIndexOrThrow("release_notified"))
            )

            theFilms.add(film)
        }
    }

    return if (theFilms.isEmpty()) null else theFilms
}

fun isFilmStatus(context: Context, id: Int, status: String): Boolean =
    getFilm(context, id)?.watchStatus == status

@SuppressLint("ViewModelConstructorInComposable")
fun setFilmStatus(context: Context, id: Int, status: String) {
    val db = FilmFillowerDatabase(context).writableDatabase

    try {
        db.execSQL(
            "UPDATE Film SET watch_status = ? WHERE film_id = ?", arrayOf(status, id.toString())
        )
        Log.d("Database", "Content with ID $id status is set as $status")
    } catch (e: Exception) {
        Log.e("Database", "Error changing state", e)
    } finally {
        db.close()
    }
}

suspend fun syncFilm(
    context: Context, id: Int, repository: SearchRepository, force: Boolean = false
): Boolean {
    val local = withContext(Dispatchers.IO) { getFilm(context, id) } ?: return false
    if (!local.needsSync && !force) return false

    val fresh = try {
        repository.getFilm(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Sync", "fetch failed for id=$id", e)
        return false // offline/API error: keep old data and old tmdb_last_synced so it retries next time
    }

    withContext(Dispatchers.IO) { fresh.updateFromTmdb(context) }
    return true
}

fun isFavouriteFilm(context: Context, filmId: Int): Boolean {
    val db = FilmFillowerDatabase(context).readableDatabase
    var isFavourite = false

    val query = """
        SELECT 1 FROM ListItem
        WHERE list_id = ? AND film_id = ?
        LIMIT 1
    """.trimIndent()
    val selectionArgs = arrayOf("0", filmId.toString())

    try {
        db.rawQuery(query, selectionArgs).use { cursor ->
            isFavourite = cursor.moveToFirst()
        }
    } catch (e: Exception) {
        Log.e("Database", "Error if is a favourite film", e)
    } finally {
        db.close()
    }

    return isFavourite
}

fun setFavouriteFilm(context: Context, filmId: Int):Boolean {
    val contentListItem = ContentListItem(listId = 0, filmId = filmId, showId = 0)
    return contentListItem.insertNewContentListItem(context)
}

fun unsetFavouriteFilm(context: Context, filmId: Int): Boolean {
    return eraseContentListItem(context, listId = 0, filmId = filmId, showId = 0) == 1
}

fun getAllFavouriteFilms(context: Context): List<Film>? {
    val db = FilmFillowerDatabase(context).readableDatabase
    val theFilms = mutableListOf<Film>()

    val query = """
        SELECT Film.* FROM Film
        INNER JOIN ListItem ON Film.film_id = ListItem.film_id
        WHERE ListItem.list_id = ?
        ORDER BY ListItem.position
    """.trimIndent()

    try {
        db.rawQuery(query, arrayOf("0")).use { cursor ->
            while (cursor.moveToNext()) {
                val dateStr1 = cursor.getString(cursor.getColumnIndexOrThrow("release_date"))
                val dateStr2 = cursor.getString(cursor.getColumnIndexOrThrow("tmdb_last_synced"))
                val dateStr3 = cursor.getString(cursor.getColumnIndexOrThrow("watched_date"))
                val dateStr4 = cursor.getString(cursor.getColumnIndexOrThrow("added_at"))

                val film = Film(
                    filmId = cursor.getInt(cursor.getColumnIndexOrThrow("film_id")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    originalTitle = cursor.getString(cursor.getColumnIndexOrThrow("original_title")),
                    overview = cursor.getString(cursor.getColumnIndexOrThrow("overview")),
                    releaseDate = LocalDate.parse(dateStr1),
                    runtime = cursor.getInt(cursor.getColumnIndexOrThrow("runtime")),
                    posterPath = cursor.getString(cursor.getColumnIndexOrThrow("poster_path")),
                    tmdbStatus = cursor.getString(cursor.getColumnIndexOrThrow("tmdb_status")),
                    tmdbLastSynced = LocalDate.parse(dateStr2),
                    rating = cursor.getDouble(cursor.getColumnIndexOrThrow("rating")),
                    watchStatus = cursor.getString(cursor.getColumnIndexOrThrow("watch_status")),
                    watchedDate = dateStr3?.let { LocalDate.parse(it) },
                    timesWatched = cursor.getInt(cursor.getColumnIndexOrThrow("times_watched")),
                    addedAt = LocalDate.parse(dateStr4),
                    releaseNotified = cursor.getInt(cursor.getColumnIndexOrThrow("release_notified"))
                )

                theFilms.add(film)
            }
        }
    } catch (e: Exception) {
        Log.e("Database", "Error getting favourite films", e)
    } finally {
        db.close()
    }

    return if (theFilms.isEmpty()) null else theFilms
}