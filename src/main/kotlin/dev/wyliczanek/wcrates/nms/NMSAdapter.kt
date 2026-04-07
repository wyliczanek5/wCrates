package dev.wyliczanek.wcrates.nms

import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.entity.Player
import java.util.UUID

interface NMSAdapter {

    val versionName: String

    fun spawnParticles(
        location: Location,
        particle: Particle,
        count: Int,
        offsetX: Double = 0.5,
        offsetY: Double = 0.5,
        offsetZ: Double = 0.5
    )

    fun sendTitle(
        player: Player,
        title: Component,
        subtitle: Component,
        fadeIn: Int = 10,
        stay: Int = 40,
        fadeOut: Int = 10
    )

    fun sendActionBar(player: Player, message: Component)

    // returns entity UUIDs so we can clean up later
    fun spawnHologram(location: Location, lines: List<Component>): List<UUID>

    fun removeHologram(entityIds: List<UUID>)
}

