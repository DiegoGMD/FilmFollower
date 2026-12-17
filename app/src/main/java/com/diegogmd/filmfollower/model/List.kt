package com.diegogmd.filmfollower.model

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Log
import com.diegogmd.filmfollower.SecureStorage
import com.diegogmd.filmfollower.data.local.FilmFillowerDatabase
import com.diegogmd.filmfollower.ui.components.ContentCardUi
import com.diegogmd.filmfollower.viewmodels.FilmViewModel
import com.diegogmd.filmfollower.viewmodels.TvShowViewModel
import java.io.File

// ---------- ContentList ----------
class ContentList(
    val listId: Int, val name: String, val author: String?
) {
    fun insertNewContentList(context: Context): Boolean {
        val db = FilmFillowerDatabase(context).writableDatabase
        var ok = false
        val cleanName = name.trim()

        if (cleanName.isEmpty()) {
            Log.e("Database", "List name cannot be empty")
            db.close()
            return false
        }

        try {
            val contentValues = ContentValues().apply {
                if (listId != 0) put("list_id", listId)
                put("name", cleanName)
                if (author.isNullOrBlank()) {
                    put("author", SecureStorage.getUsername(context).toString())
                } else {
                    put("author", author)
                }
            }
            db.beginTransaction()
            try {
                val exists = db.rawQuery( // Reject duplicates
                    "SELECT 1 FROM List WHERE name = ? COLLATE NOCASE LIMIT 1",
                    arrayOf(cleanName)
                ).use { it.moveToFirst() }

                if (exists) {
                    Log.w("Database", "A list named '$cleanName' already exists")
                } else {
                    val rowId = db.insert("List", null, contentValues)
                    if (rowId == -1L) throw IllegalStateException("List insert returned -1")
                    db.setTransactionSuccessful()
                    ok = true
                }
            } finally {
                db.endTransaction()
            }
        } catch (e: Exception) {
            Log.e("Database", "Error inserting new list", e)
        } finally {
            db.close()
        }
        return ok
    }
}

fun getContentList(context: Context, listId: Int): ContentList? {
    val db = FilmFillowerDatabase(context).readableDatabase
    var theList: ContentList? = null

    val query = """
        SELECT * FROM List
        WHERE list_id = ?
    """.trimIndent()
    val selectionArgs = arrayOf(listId.toString())

    try {
        val cursor = db.rawQuery(query, selectionArgs)
        if (cursor.moveToFirst()) {
            theList = ContentList(
                listId = cursor.getInt(cursor.getColumnIndexOrThrow("list_id")),
                name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                author = cursor.getString(cursor.getColumnIndexOrThrow("author"))
            )
        }
        cursor.close()
        Log.d("Database", "Successful Mission: Getting list info")
    } catch (e: Exception) {
        Log.e("Database", "Error getting list", e)
    } finally {
        db.close()
    }

    return theList
}

fun getAllContentList(context: Context, favouriteIncluded: Boolean = false): List<ContentList>? {
    val db = FilmFillowerDatabase(context).readableDatabase
    val theList = mutableListOf<ContentList>()

    var query: String? = null
    if (favouriteIncluded) {
        query = """SELECT * FROM List ORDER BY name"""
    } else {
        query = """SELECT * FROM List WHERE list_id > 1 ORDER BY name"""
    }

    try {
        db.rawQuery(query, null).use { cursor ->
            while (cursor.moveToNext()) {
                val theContentList = ContentList(
                    listId = cursor.getInt(cursor.getColumnIndexOrThrow("list_id")),
                    name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                    author = cursor.getString(cursor.getColumnIndexOrThrow("author"))
                )
                theList.add(theContentList)
            }
        }
        Log.d("Database", "Successful Mission: Getting all lists")
    } catch (e: Exception) {
        Log.e("Database", "Error getting all lists", e)
        return null
    } finally {
        db.close()
    }

    return if (theList.isEmpty()) null else theList
}

fun getAllContentListData(context: Context): Map<String, List<ContentListItem>>? {
    val db = FilmFillowerDatabase(context).readableDatabase
    val result = LinkedHashMap<String, MutableList<ContentListItem>>()

    val query = """
        SELECT l.list_id, l.name, i.film_id, i.show_id, i.position
        FROM List l
        LEFT JOIN ListItem i ON i.list_id = l.list_id
        ORDER BY l.list_id, i.position
    """.trimIndent()

    try {
        db.rawQuery(query, null).use { cursor ->
            val listIdCol = cursor.getColumnIndexOrThrow("list_id")
            val nameCol = cursor.getColumnIndexOrThrow("name")
            val filmIdCol = cursor.getColumnIndexOrThrow("film_id")
            val showIdCol = cursor.getColumnIndexOrThrow("show_id")
            val positionCol = cursor.getColumnIndexOrThrow("position")

            while (cursor.moveToNext()) {
                val name = cursor.getString(nameCol)
                val items = result.getOrPut(name) { mutableListOf() }

                if (!cursor.isNull(positionCol)) {
                    items.add(
                        ContentListItem(
                            listId = cursor.getInt(listIdCol),
                            filmId = cursor.getInt(filmIdCol),
                            showId = cursor.getInt(showIdCol),
                            position = cursor.getInt(positionCol)
                        )
                    )
                }
            }
        }
        Log.d("Database", "Successful Mission: Getting all lists")
    } catch (e: Exception) {
        Log.e("Database", "Error getting all lists", e)
        return null
    } finally {
        db.close()
    }

    return if (result.isEmpty()) null else result
}

fun updateListsAuthor(context: Context, oldUsername: String, newUsername: String) {
    val db = FilmFillowerDatabase.getInstance(context).writableDatabase
    val values = ContentValues().apply { put("author", newUsername) }
    db.update(
        "List",
        values,
        "author = ? OR list_id IN (0, 1)",
        arrayOf(oldUsername)
    )
}

fun eraseContentList(context: Context, listId: Int): Int? {
    val selectedList: ContentList? = getContentList(context, listId)
    if (selectedList == null) {
        Log.e("Database", "Error getting list")
        return null
    } else {
        val db = FilmFillowerDatabase(context).writableDatabase

        try {
            db.beginTransaction()
            db.execSQL("DELETE FROM ListItem WHERE list_id = ?", arrayOf(listId.toString()))
            db.execSQL("DELETE FROM List WHERE list_id = ?", arrayOf(listId.toString()))
            db.setTransactionSuccessful()
            Log.d("Database", "List with ID $listId deleted successfully")
        } catch (e: Exception) {
            Log.e("Database", "Error deleting list", e)
            return 0
        } finally {
            db.endTransaction()
            db.close()
        }
        return 1
    }
}

// ---------- ListItem ----------
class ContentListItem(
    val listId: Int, val filmId: Int = 0, val showId: Int = 0, var position: Int? = null
) {
    fun insertNewContentListItem(context: Context): Boolean {
        val db = FilmFillowerDatabase(context).writableDatabase
        var ok = false

        if (position == null) {
            position = (getContentListItemCount(context, listId) ?: 0)
        }

        if (filmId == 0 && showId == 0) {
            Log.e("Database", "Error filmId and showId are both 0")
            return ok
        }

        try {
            val contentValues = ContentValues().apply {
                put("list_id", listId)
                if (filmId != 0) put("film_id", filmId) else putNull("film_id")
                if (showId != 0) put("show_id", showId) else putNull("show_id")
                put("position", position)
            }
            db.beginTransaction()
            try {
                val rowId = db.insert("ListItem", null, contentValues)
                if (rowId == -1L) throw IllegalStateException("ListItem insert returned -1")
                db.setTransactionSuccessful()
                ok = true
            } finally {
                db.endTransaction()
            }
        } catch (e: Exception) {
            Log.e("Database", "Error inserting new list item", e)
        } finally {
            db.close()
        }
        return ok
    }
}

fun getContentListItem(
    context: Context, listId: Int = 0, filmId: Int, showId: Int = 0
): ContentListItem? {
    val db = FilmFillowerDatabase(context).readableDatabase
    var theItem: ContentListItem? = null

    val query = """
        SELECT * FROM ListItem
        WHERE list_id = ?
            AND COALESCE(film_id, 0) = CAST(? AS INTEGER)
            AND COALESCE(show_id, 0) = CAST(? AS INTEGER)
    """.trimIndent()
    val selectionArgs = arrayOf(listId.toString(), filmId.toString(), showId.toString())

    try {
        val cursor = db.rawQuery(query, selectionArgs)
        if (cursor.moveToFirst()) {
            theItem = ContentListItem(
                listId = cursor.getInt(cursor.getColumnIndexOrThrow("list_id")),
                filmId = cursor.getInt(cursor.getColumnIndexOrThrow("film_id")),
                showId = cursor.getInt(cursor.getColumnIndexOrThrow("show_id")),
                position = cursor.getInt(cursor.getColumnIndexOrThrow("position")),
            )
        }
        cursor.close()
        Log.d("Database", "Successful Mission: Getting list item info")
    } catch (e: Exception) {
        Log.e("Database", "Error getting list item", e)
    } finally {
        db.close()
    }

    return theItem
}

fun getContentListItem(context: Context, listId: Int, position: Int): ContentListItem? {
    val db = FilmFillowerDatabase(context).readableDatabase
    var theItem: ContentListItem? = null

    val query = """
        SELECT * FROM ListItem
        WHERE list_id = ? AND position = ?
    """.trimIndent()
    val selectionArgs = arrayOf(listId.toString(), position.toString())

    try {
        val cursor = db.rawQuery(query, selectionArgs)
        if (cursor.moveToFirst()) {
            theItem = ContentListItem(
                listId = cursor.getInt(cursor.getColumnIndexOrThrow("list_id")),
                filmId = cursor.getInt(cursor.getColumnIndexOrThrow("film_id")),
                showId = cursor.getInt(cursor.getColumnIndexOrThrow("show_id")),
                position = cursor.getInt(cursor.getColumnIndexOrThrow("position")),
            )
        }
        cursor.close()
        Log.d("Database", "Successful Mission: Getting list item info")
    } catch (e: Exception) {
        Log.e("Database", "Error getting list item", e)
    } finally {
        db.close()
    }

    return theItem
}

fun eraseContentListItem(context: Context, listId: Int, filmId: Int = 0, showId: Int = 0): Int? {
    val item = getContentListItem(context, listId, filmId, showId)
    if (item == null) {
        Log.e("Database", "Error getting list item")
        return null
    }
    val removedPosition = item.position ?: 0

    val db = FilmFillowerDatabase(context).writableDatabase
    try {
        db.beginTransaction()
        try {
            val removed = db.delete(
                "ListItem",
                "list_id = ? AND COALESCE(film_id, 0) = CAST(? AS INTEGER) AND COALESCE(show_id, 0) = CAST(? AS INTEGER)",
                arrayOf(listId.toString(), filmId.toString(), showId.toString())
            )
            if (removed == 0) throw IllegalStateException("No ListItem row deleted")

            db.execSQL(
                "UPDATE ListItem SET position = -position WHERE list_id = ? AND position > ?",
                arrayOf<Any>(listId, removedPosition)
            )
            db.execSQL(
                "UPDATE ListItem SET position = -position - 1 WHERE list_id = ? AND position < 0",
                arrayOf<Any>(listId)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        Log.d("Database", "List item deleted from list $listId")
    } catch (e: Exception) {
        Log.e("Database", "Error deleting list item", e)
        return 0
    } finally {
        db.close()
    }
    return 1
}

fun eraseContentListItem(context: Context, listId: Int, position: Int): Int? { // Not finished
    val item = getContentListItem(context, listId, position)
    if (item == null) {
        Log.e("Database", "Error getting list item")
        return null
    }

    val db = FilmFillowerDatabase(context).writableDatabase
    try {
        db.beginTransaction()
        try {
            db.execSQL(
                "DELETE FROM ListItem WHERE list_id = ? AND position = ?",
                arrayOf(listId.toString(), position.toString())
            )
            db.execSQL(
                "UPDATE ListItem SET position = position - 1 WHERE list_id = ? AND position > ?",
                arrayOf(listId.toString(), position.toString())
            )
            db.execSQL(
                "UPDATE ListItem SET position = -position - 1 WHERE list_id = ? AND position < 0",
                arrayOf(listId.toString())
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        Log.d("Database", "List item deleted from list $listId")
    } catch (e: Exception) {
        Log.e("Database", "Error deleting list item", e)
        return 0
    } finally {
        db.close()
    }
    return 1
}

fun changePositionContentListItem(
    context: Context, listId: Int, oldPosition: Int, newPosition: Int
): Int? {
    val selectedContentListItem = getContentListItem(context, listId, oldPosition)
    if (selectedContentListItem == null) {
        Log.e("Database", "Error getting list item")
        return null
    }
    if (oldPosition == newPosition) return 1

    val db = FilmFillowerDatabase(context).writableDatabase

    try {
        db.beginTransaction()
        try {
            // Set moving item on a temporary position so nothing collides
            db.execSQL(
                "UPDATE ListItem SET position = -1 WHERE list_id = ? AND position = ?",
                arrayOf<Any>(listId, oldPosition)
            )

            if (newPosition < oldPosition) {
                // If you move up: items in [new, old-1] go +1
                db.execSQL(
                    "UPDATE ListItem SET position = position + 1 " + "WHERE list_id = ? AND position BETWEEN ? AND ?",
                    arrayOf<Any>(listId, newPosition, oldPosition - 1)
                )
            } else {
                // If you move down: items in [old+1, new] go -1
                db.execSQL(
                    "UPDATE ListItem SET position = position - 1 " + "WHERE list_id = ? AND position BETWEEN ? AND ?",
                    arrayOf<Any>(listId, oldPosition + 1, newPosition)
                )
            }

            // Place the moving item in its new position
            db.execSQL(
                "UPDATE ListItem SET position = ? WHERE list_id = ? AND position = -1",
                arrayOf<Any>(newPosition, listId)
            )

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        Log.d("Database", "Item moved from $oldPosition to $newPosition in list $listId")
    } catch (e: Exception) {
        Log.e("Database", "Error changing item position", e)
        return 0
    } finally {
        db.close()
    }
    return 1
}

fun saveContentListOrder(context: Context, listId: Int, order: List<Pair<Int, Int>>): Boolean {
    val db = FilmFillowerDatabase(context).writableDatabase
    var ok = false
    try {
        db.beginTransaction()
        try {
            // 1. Current rows of the list, in their current order
            val current = mutableListOf<Pair<Int, Int>>()
            db.rawQuery(
                "SELECT COALESCE(film_id, 0), COALESCE(show_id, 0) " +
                    "FROM ListItem WHERE list_id = ? ORDER BY position",
                arrayOf(listId.toString())
            ).use { c ->
                while (c.moveToNext()) current.add(c.getInt(0) to c.getInt(1))
            }

            // 2. Requested order first. Any row the UI didn't send
            // keeps its relative order at the end.
            val requested = order.filter { it in current }.distinct()
            val finalOrder = requested + current.filter { it !in requested }

            // 3. Park every row on a unique negative position, so nothing collides
            finalOrder.forEachIndexed { index, (filmId, showId) ->
                db.execSQL(
                    "UPDATE ListItem SET position = ? WHERE list_id = ? " +
                        "AND COALESCE(film_id, 0) = ? AND COALESCE(show_id, 0) = ?",
                    arrayOf<Any>(-index - 1, listId, filmId, showId)
                )
            }

            // 4. Flip to the final 0..n-1 positions (-1 -> 0, -2 -> 1, ...)
            db.execSQL(
                "UPDATE ListItem SET position = -position - 1 WHERE list_id = ? AND position < 0",
                arrayOf<Any>(listId)
            )

            db.setTransactionSuccessful()
            ok = true
        } finally {
            db.endTransaction()
        }
        Log.d("Database", "Order saved for list $listId")
    } catch (e: Exception) {
        Log.e("Database", "Error saving list order", e)
    } finally {
        db.close()
    }
    return ok
}

fun getContentListItemCount(context: Context, listId: Int): Int? {
    val db = FilmFillowerDatabase(context).readableDatabase
    var count: Int? = null

    val query = "SELECT COUNT(*) FROM ListItem WHERE list_id = ?"
    val selectionArgs = arrayOf(listId.toString())

    try {
        db.rawQuery(query, selectionArgs).use { cursor ->
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0)
            }
        }
        Log.d("Database", "Successful Mission: Getting item count for list $listId")
    } catch (e: Exception) {
        Log.e("Database", "Error getting item count", e)
    } finally {
        db.close()
    }

    return count
}

fun getContentListItems(context: Context, listId: Int): List<ContentListItem>? {
    val db = FilmFillowerDatabase(context).readableDatabase
    val theItems = mutableListOf<ContentListItem>()

    val query = """
        SELECT * FROM ListItem
        WHERE list_id = ?
    """.trimIndent()
    val selectionArgs = arrayOf(listId.toString())

    try {
        val cursor = db.rawQuery(query, selectionArgs)
        cursor.use { cursor ->
            val listIdCol = cursor.getColumnIndexOrThrow("list_id")
            val filmIdCol = cursor.getColumnIndexOrThrow("film_id")
            val showIdCol = cursor.getColumnIndexOrThrow("show_id")
            val positionCol = cursor.getColumnIndexOrThrow("position")

            while (cursor.moveToNext()) {
                theItems.add(
                    ContentListItem(
                        listId = cursor.getInt(listIdCol),
                        filmId = cursor.getInt(filmIdCol),
                        showId = cursor.getInt(showIdCol),
                        position = cursor.getInt(positionCol)
                    )
                )
            }
        }
        Log.d("Database", "Successful Mission: Getting list of items")
        cursor.close()
    } catch (e: Exception) {
        Log.e("Database", "Error getting list list of items", e)
    } finally {
        db.close()
    }

    return theItems
}

fun readListFromFile(context: Context, source: Uri): Pair<ContentList, List<ContentListItem>?>? {
    val temp = File.createTempFile("import-list-", ".sqlite", context.cacheDir)

    return try {
        // 1. Copy the selected file into cache
        val input = context.contentResolver.openInputStream(source) ?: return null

        input.use { stream ->
            temp.outputStream().use { output ->
                stream.copyTo(output)
            }
        }

        // 2. Open the imported database
        SQLiteDatabase.openDatabase(
            temp.absolutePath, null, SQLiteDatabase.OPEN_READONLY
        ).use { db ->

            // 3. Read the (single) list
            val list = db.rawQuery(
                "SELECT list_id, name, author FROM List ORDER BY list_id LIMIT 1", null
            ).use { cursor ->
                if (!cursor.moveToFirst()) return null

                ContentList(
                    listId = cursor.getInt(cursor.getColumnIndexOrThrow("list_id")),
                    name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                    author = cursor.getString(cursor.getColumnIndexOrThrow("author"))
                )
            }

            // 4. Read all items belonging to that list
            val items = mutableListOf<ContentListItem>()
            db.rawQuery(
                """
                    SELECT COALESCE(film_id, 0) AS film_id,
                           COALESCE(show_id, 0) AS show_id,
                           position
                    FROM ListItem
                    WHERE list_id = ?
                    ORDER BY position
                """.trimIndent(), arrayOf(list.listId.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    items.add(
                        ContentListItem(
                            listId = list.listId,
                            filmId = cursor.getInt(cursor.getColumnIndexOrThrow("film_id")),
                            showId = cursor.getInt(cursor.getColumnIndexOrThrow("show_id")),
                            position = cursor.getInt(cursor.getColumnIndexOrThrow("position"))
                        )
                    )
                }
            }

            // 5. Return the imported list and its items
            Pair(list, items)
        }

    } catch (e: Exception) {
        Log.e("Database", "Error reading exported list file", e)
        null
    } finally {
        temp.delete()
    }
}