package app.pokeplan.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.sql.DriverManager
import java.sql.SQLException
import java.util.Properties
import javax.crypto.KeyGenerator

object JvmDatabase {
    fun open(path: String? = null): DataStore {
        val props = Properties().apply { setProperty("foreign_keys", "true") }
        val driver = if (path == null) JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props) else JdbcSqliteDriver("jdbc:sqlite:$path", props)
        return try { DataStore.open(driver).also { it.newKey = { name -> AesGcmCipher(KeyGenerator.getInstance("AES").apply { init(256) }.generateKey(), "pokelife-$name") } } } catch (t: Throwable) { runCatching { driver.close() }; throw t }
    }
}

object JvmDatabaseFiles : DatabaseFiles {
    override fun ask(file: File, questions: List<String>): List<String> = try {
        DriverManager.getConnection("jdbc:sqlite:${file.path}").use { c ->
            questions.flatMap { sql -> c.createStatement().use { s -> s.executeQuery(sql).use { rows -> buildList { while (rows.next()) add(rows.getString(1).orEmpty()) } } } }
        }
    } catch (e: SQLException) {
        if ("malformed" in e.message.orEmpty() || "not a database" in e.message.orEmpty()) throw DamagedDatabaseException(e)
        throw e
    }
}
