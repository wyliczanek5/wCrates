package dev.wyliczanek.wcrates.gui

import dev.wyliczanek.wcrates.WCrates
import dev.wyliczanek.wcrates.config.CrateConfig
import dev.wyliczanek.wcrates.config.RewardType
import dev.wyliczanek.wcrates.crate.CrateReward
import dev.wyliczanek.wcrates.util.ColorUtil
import dev.wyliczanek.wcrates.util.ItemBuilder
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

// marker holder for animation GUIs
class CrateAnimationHolder : InventoryHolder {
    override fun getInventory(): Inventory =
        throw UnsupportedOperationException("internal holder")
}

class CrateAnimationGui(private val plugin: WCrates) {

    fun startAnimation(player: Player, crateConfig: CrateConfig, finalReward: CrateReward) {
        val rewards = plugin.crateManager.getRewards(crateConfig.id)
        if (rewards.isEmpty()) return

        plugin.crateManager.playersInAnimation.add(player.uniqueId)

        val title = ColorUtil.parse("<dark_gray>Opening: ${crateConfig.displayName}")
        val inventory = Bukkit.createInventory(CrateAnimationHolder(), 27, title)

        // top and bottom rows — purple glass
        val glass = ItemBuilder(Material.PURPLE_STAINED_GLASS_PANE)
            .name(Component.empty()).build()
        for (i in 0..8) inventory.setItem(i, glass)
        for (i in 18..26) inventory.setItem(i, glass)

        // winner markers above and below the center slot
        inventory.setItem(4, ItemBuilder(Material.LIME_STAINED_GLASS_PANE)
            .name(ColorUtil.parse("<green><bold>▼")).build())
        inventory.setItem(22, ItemBuilder(Material.LIME_STAINED_GLASS_PANE)
            .name(ColorUtil.parse("<green><bold>▲")).build())

        // prefill middle row with random reward icons
        for (i in 9..17) {
            inventory.setItem(i, rewards.random().icon.clone())
        }

        player.openInventory(inventory)

        // build scroll sequence — the final reward lands on slot 13 (center of middle row)
        val totalSteps = 40 + (0..10).random()

        // start the recursive animation loop
        scheduleStep(player, inventory, rewards, 0, totalSteps, crateConfig, finalReward)
    }

    private fun scheduleStep(
        player: Player,
        inventory: Inventory,
        allRewards: List<CrateReward>,
        step: Int,
        totalSteps: Int,
        crateConfig: CrateConfig,
        finalReward: CrateReward
    ) {
        // figure out the delay for this step — animation slows down over time
        val progress = step.toDouble() / totalSteps
        val delay = when {
            progress < 0.4 -> 1L
            progress < 0.6 -> 2L
            progress < 0.75 -> 3L
            progress < 0.85 -> 5L
            progress < 0.95 -> 8L
            else -> 12L
        }

        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            // player might've closed the gui or logged off during animation
            if (!player.isOnline || player.openInventory.topInventory !== inventory) {
                plugin.crateManager.playersInAnimation.remove(player.uniqueId)
                return@Runnable
            }

            // shift all items in the middle row one slot to the left
            for (i in 9..16) {
                inventory.setItem(i, inventory.getItem(i + 1))
            }

            // place the winning reward 4 steps before the end so it scrolls to slot 13
            val newItem = if (step == totalSteps - 4) {
                finalReward.icon.clone()
            } else {
                allRewards.random().icon.clone()
            }
            inventory.setItem(17, newItem)

            // little tick sound for each scroll step
            player.playSound(player.location, Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.0f)

            if (step >= totalSteps) {
                // animation done — reward should be at slot 13 now
                Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                    finishAnimation(player, crateConfig, finalReward, inventory)
                }, 15L)
                return@Runnable
            }

            // schedule next step with increasing delay
            scheduleStep(player, inventory, allRewards, step + 1, totalSteps, crateConfig, finalReward)
        }, delay)
    }

    private fun finishAnimation(player: Player, crateConfig: CrateConfig, reward: CrateReward, inventory: Inventory) {
        if (!player.isOnline) {
            plugin.crateManager.playersInAnimation.remove(player.uniqueId)
            return
        }

        // play reward sound — resolve by registry key to avoid deprecated valueOf
        try {
            val soundKey = org.bukkit.NamespacedKey.minecraft(crateConfig.animation.sound.lowercase())
            val sound = org.bukkit.Registry.SOUNDS.get(soundKey) ?: Sound.ENTITY_PLAYER_LEVELUP
            player.playSound(player.location, sound, 1.0f, 1.0f)
        } catch (_: Exception) {
            player.playSound(player.location, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f)
        }

        // particle effect at player location
        try {
            val particle = Particle.valueOf(crateConfig.animation.particle)
            player.location.world?.spawnParticle(
                particle,
                player.location.clone().add(0.0, 1.0, 0.0),
                50, 0.5, 0.5, 0.5, 0.1
            )
        } catch (_: Exception) {
            // particles are cosmetic — no big deal if the name is wrong
        }

        // give reward to player
        giveReward(player, crateConfig, reward)

        // close inventory after a short delay so the player sees what they won
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            if (player.isOnline) player.closeInventory()
            plugin.crateManager.playersInAnimation.remove(player.uniqueId)
        }, 40L)
    }

    private fun giveReward(player: Player, crateConfig: CrateConfig, reward: CrateReward) {
        val messages = plugin.configManager.messagesConfig

        when (reward.type) {
            RewardType.ITEM -> {
                reward.itemStack?.let { item ->
                    val leftover = player.inventory.addItem(item.clone())
                    if (leftover.isNotEmpty()) {
                        // eq is full — drop on the ground so nothing is lost
                        leftover.values.forEach { dropped ->
                            player.world.dropItemNaturally(player.location, dropped)
                        }
                        player.sendMessage(ColorUtil.parse(messages.prefix + messages.inventoryFull))
                    }
                }
            }
            RewardType.COMMAND -> {
                reward.command?.let { cmd ->
                    val parsed = cmd.replace("{player}", player.name)
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed)
                }
            }
        }

        player.sendMessage(ColorUtil.parse(
            messages.prefix + messages.crateOpened,
            "crate" to crateConfig.displayName,
            "reward" to reward.displayName
        ))

        // track opens in db — async so it won't block the main thread
        plugin.playerDataRepository.incrementOpens(player.uniqueId, player.name, crateConfig.id)
    }
}

