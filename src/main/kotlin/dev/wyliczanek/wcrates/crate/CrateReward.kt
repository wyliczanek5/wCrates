package dev.wyliczanek.wcrates.crate

import dev.wyliczanek.wcrates.config.RewardConfig
import dev.wyliczanek.wcrates.config.RewardType
import dev.wyliczanek.wcrates.util.ItemBuilder
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.inventory.ItemStack

data class CrateReward(
    val id: String,
    val displayName: String,
    val weight: Int,
    val type: RewardType,
    val itemStack: ItemStack?,   // only for ITEM type
    val command: String?,        // only for COMMAND type
    val icon: ItemStack          // always present — used in preview/animation GUI
) {
    companion object {
        fun fromConfig(config: RewardConfig): CrateReward {
            val (itemStack, icon) = when (config.type) {
                RewardType.ITEM -> {
                    val builder = ItemBuilder(config.material ?: Material.STONE, config.amount)
                    config.name?.let { builder.name(it) }
                    if (config.lore.isNotEmpty()) builder.loreString(config.lore)

                    config.enchantments.forEach { (name, level) ->
                        resolveEnchantment(name)?.let { builder.enchant(it, level) }
                    }

                    val item = builder.build()
                    item to item.clone()
                }

                RewardType.COMMAND -> {
                    val iconItem = ItemBuilder(config.icon ?: Material.PAPER)
                        .name(config.displayName)
                        .build()
                    null to iconItem
                }
            }

            return CrateReward(
                id = config.id,
                displayName = config.displayName,
                weight = config.weight,
                type = config.type,
                itemStack = itemStack,
                command = config.command,
                icon = icon
            )
        }

        // resolve enchantment by minecraft key name — "sharpness", "unbreaking", etc.
        @Suppress("DEPRECATION")
        private fun resolveEnchantment(name: String): org.bukkit.enchantments.Enchantment? {
            return try {
                val key = NamespacedKey.minecraft(name.lowercase())
                Registry.ENCHANTMENT.get(key)
            } catch (e: Exception) {
                // enchantment name might be wrong in config, just skip it
                null
            }
        }
    }
}

