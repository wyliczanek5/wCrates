package dev.wyliczanek.wcrates.crate

import dev.wyliczanek.wcrates.config.CrateConfig
import dev.wyliczanek.wcrates.util.ItemBuilder
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

data class CrateKey(
    val crateId: String,
    val keyItem: ItemStack
) {
    companion object {
        // pdc key for identifying which crate this key belongs to
        val CRATE_KEY_TAG = NamespacedKey("wcrates", "crate_key")

        fun fromConfig(config: CrateConfig): CrateKey {
            val item = ItemBuilder(config.key.material)
                .name(config.key.name)
                .loreString(config.key.lore)
                .glow(config.key.glow)
                .meta { meta ->
                    // stamp the crate id into the key so we know what it opens
                    meta.persistentDataContainer.set(
                        CRATE_KEY_TAG,
                        PersistentDataType.STRING,
                        config.id
                    )
                }
                .build()

            return CrateKey(config.id, item)
        }

        fun getCrateId(item: ItemStack): String? {
            val meta = item.itemMeta ?: return null
            return meta.persistentDataContainer.get(CRATE_KEY_TAG, PersistentDataType.STRING)
        }

        fun isKey(item: ItemStack): Boolean = getCrateId(item) != null
    }
}

