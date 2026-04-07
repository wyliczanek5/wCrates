package dev.wyliczanek.wcrates.gui

import dev.wyliczanek.wcrates.WCrates
import dev.wyliczanek.wcrates.crate.CrateKey
import dev.wyliczanek.wcrates.util.ColorUtil
import dev.wyliczanek.wcrates.util.ItemBuilder
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

// stores crate id so click handler knows which crate this GUI belongs to
class CrateMainHolder(val crateId: String) : InventoryHolder {
    override fun getInventory(): Inventory =
        throw UnsupportedOperationException("internal holder")
}

class CrateMainGui(private val plugin: WCrates) {

    fun open(player: Player, crateId: String) {
        val config = plugin.crateManager.getCrateConfig(crateId) ?: return
        val rewards = plugin.crateManager.getRewards(crateId)

        val title = ColorUtil.parse(config.displayName)
        val inventory = Bukkit.createInventory(CrateMainHolder(crateId), 54, title)

        val blackGlass = ItemBuilder(Material.BLACK_STAINED_GLASS_PANE)
            .name(Component.empty()).build()

        // fill everything with black glass first — cleaner than filling individual empty slots later
        for (i in 0 until 54) {
            inventory.setItem(i, blackGlass)
        }

        // rows 1-4 (slots 0-35) — reward preview with chance %
        val totalWeight = rewards.sumOf { it.weight }.toDouble()
        rewards.forEachIndexed { index, reward ->
            if (index > 35) return@forEachIndexed

            val chance = reward.weight / totalWeight * 100
            val chanceStr = String.format("%.1f", chance)

            val displayItem = reward.icon.clone().apply {
                editMeta { meta ->
                    val currentLore = meta.lore()?.toMutableList() ?: mutableListOf()
                    currentLore.add(Component.empty())
                    currentLore.add(ColorUtil.parse("<gray>Chance: <yellow>${chanceStr}%"))
                    meta.lore(currentLore)
                }
            }

            inventory.setItem(index, displayItem)
        }

        // row 5 (slots 36-44) — separator
        val separator = ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)
            .name(Component.empty()).build()
        for (i in 36..44) {
            inventory.setItem(i, separator)
        }

        // row 6 (slots 45-53) — action buttons
        val hasKey = hasKeyInInventory(player, crateId)

        // slot 46 — crate info
        inventory.setItem(46, ItemBuilder(Material.BOOK)
            .name("<yellow>Crate Info")
            .loreString(listOf(
                "",
                "<gray>Crate: ${config.displayName}",
                "<gray>Rewards: <white>${rewards.size}",
                "<gray>Block: <white>${config.blockType.name.lowercase().replace('_', ' ')}"
            ))
            .build()
        )

        // slot 48 — open with animation (green if has key, grey if not)
        inventory.setItem(48, if (hasKey) {
            ItemBuilder(Material.LIME_STAINED_GLASS_PANE)
                .name("<green><bold>Open with Animation")
                .loreString(listOf(
                    "<gray>Click to open with",
                    "<gray>a spinning animation!"
                ))
                .build()
        } else {
            ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)
                .name("<red>Open with Animation")
                .loreString(listOf(
                    "<red>You need a key to open this crate!"
                ))
                .build()
        })

        // slot 50 — quick open (red if has key, grey if not)
        inventory.setItem(50, if (hasKey) {
            ItemBuilder(Material.RED_STAINED_GLASS_PANE)
                .name("<red><bold>Quick Open")
                .loreString(listOf(
                    "<gray>Click to open instantly",
                    "<gray>without animation."
                ))
                .build()
        } else {
            ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)
                .name("<red>Quick Open")
                .loreString(listOf(
                    "<red>You need a key to open this crate!"
                ))
                .build()
        })

        // slot 52 — close
        inventory.setItem(52, ItemBuilder(Material.BARRIER)
            .name("<red>Close")
            .build()
        )

        player.openInventory(inventory)
    }

    companion object {
        // scan entire inventory for keys, not just main hand — feels better for the player
        fun hasKeyInInventory(player: Player, crateId: String): Boolean =
            player.inventory.contents
                .filterNotNull()
                .any { CrateKey.getCrateId(it) == crateId }

        // find a matching key anywhere in the inventory and consume one
        fun findAndConsumeKey(player: Player, crateId: String): Boolean {
            for (i in 0 until player.inventory.size) {
                val item = player.inventory.getItem(i) ?: continue
                if (CrateKey.getCrateId(item) == crateId) {
                    if (item.amount > 1) item.amount -= 1
                    else player.inventory.setItem(i, null)
                    return true
                }
            }
            return false
        }
    }
}

