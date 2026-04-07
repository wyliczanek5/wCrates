package dev.wyliczanek.wcrates.util

import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta

class ItemBuilder(private val material: Material, private val amount: Int = 1) {

    private var name: Component? = null
    private var lore: MutableList<Component> = mutableListOf()
    private val enchantments: MutableMap<Enchantment, Int> = mutableMapOf()
    private var glow = false
    private var customModelData: Int? = null
    private var unbreakable = false
    private val flags: MutableList<ItemFlag> = mutableListOf()
    private var metaModifier: ((ItemMeta) -> Unit)? = null

    fun name(name: Component) = apply { this.name = name }

    fun name(name: String) = apply { this.name = ColorUtil.parse(name) }

    fun lore(lore: List<Component>) = apply { this.lore = lore.toMutableList() }

    fun loreString(lore: List<String>) = apply {
        this.lore = lore.map { ColorUtil.parse(it) }.toMutableList()
    }

    fun enchant(enchantment: Enchantment, level: Int) = apply {
        enchantments[enchantment] = level
    }

    fun glow(glow: Boolean = true) = apply { this.glow = glow }

    fun customModelData(data: Int) = apply { this.customModelData = data }

    fun unbreakable(unbreakable: Boolean = true) = apply { this.unbreakable = unbreakable }

    fun flags(vararg flags: ItemFlag) = apply { this.flags.addAll(flags) }

    fun meta(modifier: (ItemMeta) -> Unit) = apply { this.metaModifier = modifier }

    fun build(): ItemStack = ItemStack(material, amount).apply {
        editMeta { meta ->
            this@ItemBuilder.name?.let { meta.displayName(it) }

            if (this@ItemBuilder.lore.isNotEmpty()) {
                meta.lore(this@ItemBuilder.lore)
            }

            this@ItemBuilder.enchantments.forEach { (ench, level) ->
                meta.addEnchant(ench, level, true)
            }

            // glow = enchant trick with hidden enchant flag
            if (this@ItemBuilder.glow && this@ItemBuilder.enchantments.isEmpty()) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true)
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS)
            }

            this@ItemBuilder.customModelData?.let { meta.setCustomModelData(it) }
            meta.isUnbreakable = this@ItemBuilder.unbreakable

            if (this@ItemBuilder.flags.isNotEmpty()) {
                meta.addItemFlags(*this@ItemBuilder.flags.toTypedArray())
            }

            this@ItemBuilder.metaModifier?.invoke(meta)
        }
    }
}

// handy extension to add glow to any existing ItemStack
fun ItemStack.setGlow(glow: Boolean = true): ItemStack = apply {
    editMeta { meta ->
        if (glow) {
            if (meta.enchants.isEmpty()) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true)
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS)
            }
        } else {
            meta.removeEnchant(Enchantment.UNBREAKING)
            meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS)
        }
    }
}

