package app.pokeplan.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.pokeplan.data.db.DataDb
import java.io.File

object AndroidDatabase {
    const val FILE_NAME = "pokelife.db"

    fun open(context: Context, name: String = FILE_NAME): DataStore {
        val callback = object : AndroidSqliteDriver.Callback(DataDb.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.setForeignKeyConstraintsEnabled(true)
            }

            override fun onCorruption(db: SupportSQLiteDatabase) {
                throw SQLiteDatabaseCorruptException("the database is damaged; it is left for the app to move aside")
            }
        }
        val driver = AndroidSqliteDriver(DataDb.Schema, context.applicationContext, name, callback = callback)
        return try { DataStore.open(driver) } catch (t: Throwable) { runCatching { driver.close() }; throw t }
    }
}

object AndroidDatabaseFiles : DatabaseFiles {
    override fun ask(file: File, questions: List<String>): List<String> = try {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS) { throw SQLiteDatabaseCorruptException("the database is damaged") }.use { db ->
            questions.flatMap { sql -> db.rawQuery(sql, null).use { rows -> buildList { while (rows.moveToNext()) add(rows.getString(0).orEmpty()) } } }
        }
    } catch (e: SQLiteDatabaseCorruptException) {
        throw DamagedDatabaseException(e)
    }
}
