package com.deonj.booklet.data.backup

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.net.Uri
import com.deonj.booklet.data.db.BookletDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: BookletDatabase,
) {

    suspend fun backup(target: Uri) = withContext(Dispatchers.IO) {
        checkpoint()
        val file = context.getDatabasePath(DATABASE_NAME)
        val output = context.contentResolver.openOutputStream(target, "wt")
            ?: throw IOException("Couldn't open the backup file")
        output.use { out -> file.inputStream().use { it.copyTo(out) } }
    }

    suspend fun restore(source: Uri) = withContext(Dispatchers.IO) {
        val temp = File(context.cacheDir, "restore.db")
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw IOException("Couldn't open that file")
            input.use { inp -> temp.outputStream().use { inp.copyTo(it) } }
            validate(temp)
            database.close()
            val target = context.getDatabasePath(DATABASE_NAME)
            File(target.path + "-wal").delete()
            File(target.path + "-shm").delete()
            temp.copyTo(target, overwrite = true)
        } finally {
            temp.delete()
        }
    }

    fun restartApp() {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val component = launch.component ?: return
        context.startActivity(Intent.makeRestartActivityTask(component))
        Runtime.getRuntime().exit(0)
    }

    private fun checkpoint() {
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
    }

    private fun currentIdentityHash(): String? =
        database.openHelper.readableDatabase.query(IDENTITY_QUERY).use { if (it.moveToFirst()) it.getString(0) else null }

    private fun validate(file: File) {
        val expected = currentIdentityHash()
        val backup = try {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (e: SQLiteException) {
            throw IOException("That file isn't a database.")
        }
        backup.use { db ->
            val hash = try {
                db.rawQuery(IDENTITY_QUERY, null).use { if (it.moveToFirst()) it.getString(0) else null }
            } catch (e: SQLiteException) {
                null
            } ?: throw IOException("That isn't a Booklet backup. PYBooklet files go through Import instead.")
            if (expected != null && hash != expected) {
                throw IOException("That backup is from a different version of Booklet.")
            }
            try {
                db.rawQuery("SELECT COUNT(*) FROM books", null).use { it.moveToFirst() }
            } catch (e: SQLiteException) {
                throw IOException("That backup is damaged.")
            }
        }
    }

    private companion object {
        const val DATABASE_NAME = "booklet.db"
        const val IDENTITY_QUERY = "SELECT identity_hash FROM room_master_table WHERE id = 42"
    }
}