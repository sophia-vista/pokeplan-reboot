package app.pokeplan.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.util.Properties

object JvmDatabase {
    fun open(path: String? = null): DataStore {
        val props = Properties().apply { setProperty("foreign_keys", "true") }
        val driver = if (path == null) JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props) else JdbcSqliteDriver("jdbc:sqlite:$path", props)
        return DataStore.open(driver)
    }
}
