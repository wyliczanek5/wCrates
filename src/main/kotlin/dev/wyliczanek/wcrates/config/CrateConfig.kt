package dev.wyliczanek.wcrates.config

import org.bukkit.Material

// data models for everything parsed from config files

data class CrateConfig(
    val id: String,
    val displayName: String,
    val blockType: Material,
    val key: KeyConfig,
    val hologram: HologramConfig,
    val animation: AnimationConfig,
    val rewards: List<RewardConfig>
)

data class KeyConfig(
    val material: Material,
    val name: String,
    val lore: List<String>,
    val glow: Boolean
)

data class HologramConfig(
    val enabled: Boolean,
    val lines: List<String>
)

data class AnimationConfig(
    val duration: Int,
    val sound: String,
    val particle: String
)

data class RewardConfig(
    val id: String,
    val weight: Int,
    val displayName: String,
    val type: RewardType,
    // item reward fields
    val material: Material?,
    val amount: Int,
    val name: String?,
    val lore: List<String>,
    val enchantments: Map<String, Int>,
    // command reward fields
    val command: String?,
    val icon: Material?
)

enum class RewardType {
    ITEM,
    COMMAND
}

data class DatabaseConfig(
    val host: String,
    val port: Int,
    val name: String,
    val username: String,
    val password: String,
    val poolSize: Int
)

data class MessagesConfig(
    val prefix: String,
    val noPermission: String,
    val noKeys: String,
    val crateOpened: String,
    val keyReceived: String,
    val inventoryFull: String,
    val crateSet: String,
    val crateRemoved: String,
    val reload: String,
    val playerNotFound: String,
    val crateNotFound: String
)

