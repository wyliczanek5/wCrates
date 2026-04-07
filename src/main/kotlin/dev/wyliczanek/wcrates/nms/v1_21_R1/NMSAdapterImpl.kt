package dev.wyliczanek.wcrates.nms.v1_21_R1

import dev.wyliczanek.wcrates.nms.NMSAdapter
import net.kyori.adventure.text.Component
import net.kyori.adventure.title.Title
import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import java.time.Duration
import java.util.UUID

class NMSAdapterImpl : NMSAdapter {

    override val versionName = "1.21.1"

    // tracked armor stands so we can remove them on reload/disable
    private val hologramEntities = mutableMapOf<UUID, org.bukkit.entity.Entity>()

    override fun spawnParticles(location: Location, particle: Particle, count: Int, offsetX: Double, offsetY: Double, offsetZ: Double) {
        location.world?.spawnParticle(particle, location, count, offsetX, offsetY, offsetZ)
    }

    override fun sendTitle(player: Player, title: Component, subtitle: Component, fadeIn: Int, stay: Int, fadeOut: Int) {
        val times = Title.Times.times(
            Duration.ofMillis(fadeIn * 50L),
            Duration.ofMillis(stay * 50L),
            Duration.ofMillis(fadeOut * 50L)
        )
        player.showTitle(Title.title(title, subtitle, times))
    }

    override fun sendActionBar(player: Player, message: Component) {
        player.sendActionBar(message)
    }

    override fun spawnHologram(location: Location, lines: List<Component>): List<UUID> {
        val world = location.world ?: return emptyList()
        val ids = mutableListOf<UUID>()

        // spawn lines top to bottom, each 0.3 blocks apart
        lines.forEachIndexed { index, line ->
            val y = location.y + (lines.size - index) * 0.3
            val loc = Location(world, location.x, y, location.z)

            val armorStand = world.spawnEntity(loc, EntityType.ARMOR_STAND) as ArmorStand
            armorStand.apply {
                isVisible = false
                isCustomNameVisible = true
                customName(line)
                setGravity(false)
                isMarker = true
                isSmall = true
                isInvulnerable = true
                // no ticking = no lag from idle armor stands
                setCanTick(false)
            }

            hologramEntities[armorStand.uniqueId] = armorStand
            ids.add(armorStand.uniqueId)
        }

        return ids
    }

    override fun removeHologram(entityIds: List<UUID>) {
        entityIds.forEach { id ->
            hologramEntities.remove(id)?.remove()
        }
    }
}

