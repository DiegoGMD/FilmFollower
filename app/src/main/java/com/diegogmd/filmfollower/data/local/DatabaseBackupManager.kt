package com.diegogmd.filmfollower.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Log
import org.threeten.bp.LocalDate
import java.io.File

class DatabaseBackupManager(private val context: Context) {
    fun importDatabase(source: Uri): Boolean {
        val tempFile = File(context.cacheDir, "import-temp.sqlite")

        return try {
            val input = context.contentResolver.openInputStream(source) ?: return false

            input.use { inp ->
                tempFile.outputStream().use { out ->
                    inp.copyTo(out)
                }
            }

            if (!isValidBackup(tempFile)) {
                Log.e("DatabaseBackup", "Not a valid FilmFollower backup")
                return false
            }

            FilmFillowerDatabase.getInstance(context).close()
            val dbFile = context.getDatabasePath(FilmFillowerDatabase.DATABASE_NAME)
            File(dbFile.path + "-wal").delete()
            File(dbFile.path + "-shm").delete()

            tempFile.copyTo(dbFile, overwrite = true)
            Log.d("DatabaseBackup", "Import completed")
            true
        } catch (e: Exception) {
            Log.e("DatabaseBackup", "Import failed", e)
            false
        } finally {
            tempFile.delete()
        }
    }

    fun exportDatabase(destination: Uri): Boolean {
        try {
            val dbHelper = FilmFillowerDatabase.getInstance(context)
            val db = dbHelper.writableDatabase

            // block any writing in the db file
            db.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { it.moveToFirst() }

            // Open the destination
            val output = context.contentResolver.openOutputStream(destination)
            if (output == null) {
                Log.d("DatabaseBackup", "Couldn't open an output stream for $destination")
                return false
            }

            // Copy the db file inside destination
            val dbFile = context.getDatabasePath(FilmFillowerDatabase.DATABASE_NAME)
            output.use { out ->
                dbFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            }

            Log.d("DatabaseBackup", "Export completed. Location: $destination")
            return true
        } catch (e: Exception) {
            Log.e("DatabaseBackup", "Export failed", e)
            return false
        }
    }

    fun exportTablesToShareFile(
        tables: List<String>, fileName: String, filters: Map<String, String> = emptyMap()
    ): File? {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // drop previous exports
        val out = File(dir, fileName)
        return try {
            copyTables(out, tables, filters)
            Log.d("DatabaseBackup", "Tables exported to ${out.path}")
            out
        } catch (e: Exception) {
            Log.e("DatabaseBackup", "Table export failed", e)
            out.delete()
            null
        }
    }

    fun exportListToFile(listId: Int, fileName: String): File? =
        exportTablesToShareFile(
            tables = listOf("List", "ListItem"),
            fileName = fileName,
            filters = mapOf("List" to "list_id = $listId", "ListItem" to "list_id = $listId")
        )

    fun copyFileToUri(file: File, destination: Uri): Boolean {
        return try {
            val output = context.contentResolver.openOutputStream(destination) ?: return false
            output.use { out -> file.inputStream().use { it.copyTo(out) } }
            true
        } catch (e: Exception) {
            Log.e("DatabaseBackup", "Copy to $destination failed", e)
            false
        }
    }

    private fun copyTables(dest: File, tables: List<String>, filters: Map<String, String> = emptyMap()) {
        val db = FilmFillowerDatabase.getInstance(context).writableDatabase

        // Read the original schema (tables + their indexes)
        val inList = tables.joinToString(",") { "'${it.replace("'", "''")}'" }
        val createTables = mutableMapOf<String, String>()
        val createIndexes = mutableListOf<String>()
        db.rawQuery(
            "SELECT type, name, sql FROM sqlite_master " +
                    "WHERE tbl_name IN ($inList) AND sql IS NOT NULL",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val type = c.getString(0)
                val name = c.getString(1)
                val sql = c.getString(2)
                if (type == "table") createTables[name] = sql
                else if (type == "index") createIndexes += sql
            }
        }

        // ATTACH can't run inside a transaction
        db.setForeignKeyConstraintsEnabled(false)
        db.execSQL("ATTACH DATABASE '${dest.absolutePath}' AS export_db")
        try {
            db.beginTransaction()
            try {
                tables.forEach { name ->
                    val sql = createTables[name] ?: error("Table $name not found")
                    db.execSQL(sql.replaceFirst("CREATE TABLE ", "CREATE TABLE export_db."))
                }
                tables.forEach { name ->
                    val where = filters[name]?.let { " WHERE $it" }.orEmpty()
                    db.execSQL("INSERT INTO export_db.`$name` SELECT * FROM main.`$name`$where")
                }
                createIndexes.forEach { sql ->
                    db.execSQL(
                        sql.replaceFirst("CREATE UNIQUE INDEX ", "CREATE UNIQUE INDEX export_db.")
                            .replaceFirst("CREATE INDEX ", "CREATE INDEX export_db.")
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } finally {
            db.execSQL("DETACH DATABASE export_db")
            db.setForeignKeyConstraintsEnabled(true)
        }
    }
}

private fun isValidBackup(file: File): Boolean {
    return try {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            val intact = db.rawQuery("PRAGMA integrity_check", null).use {
                it.moveToFirst() && it.getString(0) == "ok"
            }
            val sameVersion = db.version == FilmFillowerDatabase.DATABASE_VERSION
            intact && sameVersion
        }
    } catch (e: Exception) {
        Log.e("DatabaseBackup", "Backup validation failed", e)
        false
    }
}

fun archiveStaleContent(context: Context) {
    val db = FilmFillowerDatabase(context).writableDatabase
    val cutoff = LocalDate.now().minusMonths(3).toString()
    try {
        // Films: added AND released more than 3 months ago, still unseen
        db.execSQL(
            """UPDATE Film SET watch_status = 'archived'
               WHERE watch_status = 'watchlist' AND MAX(added_at, release_date) < ?""",
            arrayOf(cutoff)
        )
        // Shows: nothing watched lately, and an episode waiting for 3+ months
        db.execSQL(
            """UPDATE TvShow SET watch_status = 'archived'
               WHERE watch_status = 'watchlist' AND added_at < ?
               AND NOT EXISTS (SELECT 1 FROM Episode e
                   WHERE e.show_id = TvShow.show_id AND e.watched_date >= ?)
               AND EXISTS (SELECT 1 FROM Episode e
                   WHERE e.show_id = TvShow.show_id AND e.season_number > 0
                   AND e.watched_date IS NULL AND e.air_date < ?)""",
            arrayOf(cutoff, cutoff, cutoff)
        )
    } catch (e: Exception) {
        Log.e("Database", "Error archiving stale content", e)
    } finally {
        db.close()
    }
}