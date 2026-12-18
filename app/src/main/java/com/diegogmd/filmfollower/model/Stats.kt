package com.diegogmd.filmfollower.model

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.diegogmd.filmfollower.data.local.FilmFillowerDatabase

data class GenreStat(val name: String, val count: Int, val percent: Float)

data class StatsData(
    val showsWatchlist: Int,
    val filmsWatchlist: Int,
    val showsSeen: Int,
    val filmsSeen: Int,
    val filmGenres: List<GenreStat>,
    val showGenres: List<GenreStat>,
    val allGenres: List<GenreStat> // films + shows combined, for the radar
)

private fun SQLiteDatabase.count(sql: String, vararg args: String): Int =
    rawQuery(sql, args).use { if (it.moveToFirst()) it.getInt(0) else 0 }

private fun SQLiteDatabase.genreCounts(sql: String): List<Pair<String, Int>> =
    rawQuery(sql, null).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0) to c.getInt(1)) }
    }

private fun List<Pair<String, Int>>.toGenreStats(): List<GenreStat> {
    val total = sumOf { it.second }
    if (total == 0) return emptyList()
    return map { GenreStat(it.first, it.second, it.second / total.toFloat()) }
        .sortedByDescending { it.count }
}

fun getStats(context: Context): StatsData {
    val db = FilmFillowerDatabase(context).readableDatabase
    try {
        val films = db.genreCounts("""
            SELECT g.name, COUNT(*) FROM FilmGenre fg
            JOIN Genre g ON g.genre_id = fg.genre_id
            JOIN Film f ON f.film_id = fg.film_id
            WHERE f.watch_status != 'archived'
            GROUP BY g.genre_id
        """.trimIndent())

        val shows = db.genreCounts("""
            SELECT g.name, COUNT(*) FROM TvShowGenre sg
            JOIN Genre g ON g.genre_id = sg.genre_id
            JOIN TvShow s ON s.show_id = sg.show_id
            WHERE s.watch_status != 'archived'
            GROUP BY g.genre_id
        """.trimIndent())

        val all = (films + shows).groupBy({ it.first }, { it.second })
            .map { (name, counts) -> name to counts.sum() }

        return StatsData(
            showsWatchlist = db.count("SELECT COUNT(*) FROM TvShow WHERE watch_status = ?", "watchlist"),
            filmsWatchlist = db.count("SELECT COUNT(*) FROM Film WHERE watch_status = ?", "watchlist"),
            showsSeen = db.count("SELECT COUNT(*) FROM TvShow WHERE watch_status = ?", "completed"),
            filmsSeen = db.count("SELECT COUNT(*) FROM Film WHERE watch_status = ?", "seen"),
            filmGenres = films.toGenreStats(),
            showGenres = shows.toGenreStats(),
            allGenres = all.toGenreStats()
        )
    } finally {
        db.close()
    }
}