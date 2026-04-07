package dev.wyliczanek.wcrates.listener

import dev.wyliczanek.wcrates.WCrates
import dev.wyliczanek.wcrates.gui.CrateMainGui
import dev.wyliczanek.wcrates.util.ColorUtil
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot

class CrateInteractListener(private val plugin: WCrates) : Listener {

    private val mainGui = CrateMainGui(plugin)

    @EventHandler
    fun onInteract(event: PlayerInteractEvent) {
        // only main hand — avoids the event firing twice
        if (event.hand != EquipmentSlot.HAND) return

        // both left and right click open the GUI
        if (event.action != Action.RIGHT_CLICK_BLOCK && event.action != Action.LEFT_CLICK_BLOCK) return

        val block = event.clickedBlock ?: return
        val player = event.player

        val crateConfig = plugin.crateManager.getCrateAtLocation(block.location) ?: return

        // cancel so ender chests don't open their own inventory, blocks don't break, etc.
        event.isCancelled = true

        // don't open the gui if they're mid-animation
        if (plugin.crateManager.playersInAnimation.contains(player.uniqueId)) return

        if (!player.hasPermission("wcrates.use")) {
            player.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.noPermission
            ))
            return
        }

        mainGui.open(player, crateConfig.id)
    }
}
