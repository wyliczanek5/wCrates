package dev.wyliczanek.wcrates.database

import java.util.UUID
import java.util.concurrent.CompletableFuture

class PlayerDataRepository(private val db: DatabaseManager) {

    fun createTables() {
        db.getConnection().use { conn ->
            conn.createStatement().use { stmt ->
                // tracking crate opens per player per crate type
                stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS wcrates_players (
                        uuid VARCHAR(36) NOT NULL,
                        player_name VARCHAR(16) NOT NULL,
                        crate_id VARCHAR(64) NOT NULL,
                        opens INT DEFAULT 0,
                        PRIMARY KEY (uuid, crate_id)
                    )
                """.trimIndent())

                // virtual key storage — survives inventory wipes
                stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS wcrates_keys (
                        uuid VARCHAR(36) NOT NULL,
                        crate_id VARCHAR(64) NOT NULL,
                        amount INT DEFAULT 0,
                        PRIMARY KEY (uuid, crate_id)
                    )
                """.trimIndent())
            }
        }
    }

    fun incrementOpens(uuid: UUID, playerName: String, crateId: String): CompletableFuture<Void> =
        CompletableFuture.runAsync {
            db.getConnection().use { conn ->
                conn.prepareStatement("""
                    INSERT INTO wcrates_players (uuid, player_name, crate_id, opens)
                    VALUES (?, ?, ?, 1)
                    ON DUPLICATE KEY UPDATE opens = opens + 1, player_name = ?
                """.trimIndent()).use { ps ->
                    ps.setString(1, uuid.toString())
                    ps.setString(2, playerName)
                    ps.setString(3, crateId)
                    ps.setString(4, playerName)
                    ps.executeUpdate()
                }
            }
        }

    fun getOpens(uuid: UUID, crateId: String): CompletableFuture<Int> =
        CompletableFuture.supplyAsync {
            db.getConnection().use { conn ->
                conn.prepareStatement(
                    "SELECT opens FROM wcrates_players WHERE uuid = ? AND crate_id = ?"
                ).use { ps ->
                    ps.setString(1, uuid.toString())
                    ps.setString(2, crateId)
                    val rs = ps.executeQuery()
                    if (rs.next()) rs.getInt("opens") else 0
                }
            }
        }

    fun addKeys(uuid: UUID, crateId: String, amount: Int): CompletableFuture<Void> =
        CompletableFuture.runAsync {
            db.getConnection().use { conn ->
                conn.prepareStatement("""
                    INSERT INTO wcrates_keys (uuid, crate_id, amount)
                    VALUES (?, ?, ?)
                    ON DUPLICATE KEY UPDATE amount = amount + ?
                """.trimIndent()).use { ps ->
                    ps.setString(1, uuid.toString())
                    ps.setString(2, crateId)
                    ps.setInt(3, amount)
                    ps.setInt(4, amount)
                    ps.executeUpdate()
                }
            }
        }

    fun getKeys(uuid: UUID, crateId: String): CompletableFuture<Int> =
        CompletableFuture.supplyAsync {
            db.getConnection().use { conn ->
                conn.prepareStatement(
                    "SELECT amount FROM wcrates_keys WHERE uuid = ? AND crate_id = ?"
                ).use { ps ->
                    ps.setString(1, uuid.toString())
                    ps.setString(2, crateId)
                    val rs = ps.executeQuery()
                    if (rs.next()) rs.getInt("amount") else 0
                }
            }
        }

    fun getAllKeys(uuid: UUID): CompletableFuture<Map<String, Int>> =
        CompletableFuture.supplyAsync {
            db.getConnection().use { conn ->
                conn.prepareStatement(
                    "SELECT crate_id, amount FROM wcrates_keys WHERE uuid = ?"
                ).use { ps ->
                    ps.setString(1, uuid.toString())
                    val rs = ps.executeQuery()
                    val result = mutableMapOf<String, Int>()
                    while (rs.next()) {
                        result[rs.getString("crate_id")] = rs.getInt("amount")
                    }
                    result
                }
            }
        }

    // keep player names up to date — called on join
    fun registerPlayer(uuid: UUID, playerName: String): CompletableFuture<Void> =
        CompletableFuture.runAsync {
            db.getConnection().use { conn ->
                conn.prepareStatement("""
                    INSERT INTO wcrates_players (uuid, player_name, crate_id, opens)
                    VALUES (?, ?, '__registered__', 0)
                    ON DUPLICATE KEY UPDATE player_name = ?
                """.trimIndent()).use { ps ->
                    ps.setString(1, uuid.toString())
                    ps.setString(2, playerName)
                    ps.setString(3, playerName)
                    ps.executeUpdate()
                }
            }
        }
}

