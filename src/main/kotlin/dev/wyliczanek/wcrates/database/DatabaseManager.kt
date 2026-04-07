package dev.wyliczanek.wcrates.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import dev.wyliczanek.wcrates.config.DatabaseConfig
import java.sql.Connection

class DatabaseManager(private val config: DatabaseConfig) {

    private var dataSource: HikariDataSource? = null

    fun connect(): Boolean {
        return try {
            val hikariConfig = HikariConfig().apply {
                jdbcUrl = "jdbc:mysql://${config.host}:${config.port}/${config.name}?useSSL=false&autoReconnect=true&characterEncoding=utf8"
                username = config.username
                password = config.password
                maximumPoolSize = config.poolSize
                minimumIdle = 2
                connectionTimeout = 5000
                idleTimeout = 300_000
                maxLifetime = 600_000
                // helps catch connection leaks during development
                leakDetectionThreshold = 15_000
                poolName = "wCrates-HikariPool"
            }

            dataSource = HikariDataSource(hikariConfig)
            // quick sanity check — don't want to find out the db is dead later
            dataSource!!.connection.use { it.isValid(3) }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun getConnection(): Connection =
        dataSource?.connection ?: throw IllegalStateException("Database not connected!")

    fun close() {
        dataSource?.close()
    }
}

