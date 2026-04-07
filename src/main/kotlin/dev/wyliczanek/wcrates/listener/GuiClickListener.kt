package dev.wyliczanek.wcrates.listener

import dev.wyliczanek.wcrates.WCrates
import dev.wyliczanek.wcrates.config.RewardType
import dev.wyliczanek.wcrates.gui.CrateAnimationGui
import dev.wyliczanek.wcrates.gui.CrateAnimationHolder
import dev.wyliczanek.wcrates.gui.CrateMainGui
import dev.wyliczanek.wcrates.gui.CrateMainHolder
import dev.wyliczanek.wcrates.util.ColorUtil
import org.bukkit.Bukkit
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent

class GuiClickListener(private val plugin: WCrates) : Listener {

    private val animationGui = CrateAnimationGui(plugin)

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        when (val holder = event.inventory.holder) {
            is CrateMainHolder -> {
                event.isCancelled = true
                handleMainGuiClick(event, holder)
            }
            // animation gui — just block everything, no interaction allowed
            is CrateAnimationHolder -> {
                event.isCancelled = true
            }
        }
    }

    @EventHandler
    fun onDrag(event: InventoryDragEvent) {
        val holder = event.inventory.holder
        if (holder is CrateMainHolder || holder is CrateAnimationHolder) {
            event.isCancelled = true
        }
    }

    private fun handleMainGuiClick(event: InventoryClickEvent, holder: CrateMainHolder) {
        val player = event.whoClicked as? Player ?: return

        when (event.rawSlot) {
            48 -> handleOpenWithAnimation(player, holder.crateId)
            50 -> handleQuickOpen(player, holder.crateId)
            52 -> player.closeInventory()
            // everything else is decoration — just eat the click
        }
    }

    private fun handleOpenWithAnimation(player: Player, crateId: String) {
        // grey out the button if no key found, play villager "no" sound on click attempt
        if (!CrateMainGui.findAndConsumeKey(player, crateId)) {
            player.playSound(player.location, Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f)
            return
        }

        val crateConfig = plugin.crateManager.getCrateConfig(crateId) ?: return
        val reward = plugin.crateManager.rollReward(crateId) ?: return

        // close the main gui before opening the animation one
        player.closeInventory()
        animationGui.startAnimation(player, crateConfig, reward)
    }

    private fun handleQuickOpen(player: Player, crateId: String) {
        if (!CrateMainGui.findAndConsumeKey(player, crateId)) {
            player.playSound(player.location, Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f)
            return
        }

        val crateConfig = plugin.crateManager.getCrateConfig(crateId) ?: return
        val reward = plugin.crateManager.rollReward(crateId) ?: return
        val messages = plugin.configManager.messagesConfig

        // give reward right away — no animation, just hand it over
        when (reward.type) {
            RewardType.ITEM -> {
                reward.itemStack?.let { item ->
                    val leftover = player.inventory.addItem(item.clone())
                    if (leftover.isNotEmpty()) {
                        leftover.values.forEach { player.world.dropItemNaturally(player.location, it) }
                        player.sendMessage(ColorUtil.parse(messages.prefix + messages.inventoryFull))
                    }
                }
            }
            RewardType.COMMAND -> {
                reward.command?.let { cmd ->
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("{player}", player.name))
                }
            }
        }

        // quick open feedback — short sound + small particle burst
        player.playSound(player.location, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f)
        player.location.world?.spawnParticle(
            Particle.HAPPY_VILLAGER,
            player.location.clone().add(0.0, 1.0, 0.0),
            15, 0.4, 0.4, 0.4
        )

        player.sendMessage(ColorUtil.parse(
            messages.prefix + messages.crateOpened,
            "crate" to crateConfig.displayName,
            "reward" to reward.displayName
        ))

        // track in db — async
        plugin.playerDataRepository.incrementOpens(player.uniqueId, player.name, crateConfig.id)

        player.closeInventory()
    }
}
