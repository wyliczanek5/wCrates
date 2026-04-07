package dev.wyliczanek.wcrates.config

import dev.wyliczanek.wcrates.WCrates
import org.bukkit.Material
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File

class ConfigManager(private val plugin: WCrates) {

    lateinit var databaseConfig: DatabaseConfig
        private set
    lateinit var messagesConfig: MessagesConfig
        private set

    // crate id -> config, keyed by filename without extension
    val crateConfigs = mutableMapOf<String, CrateConfig>()

    fun loadAll() {
        loadConfig()
        loadCrates()
    }

    fun reload() {
        plugin.reloadConfig()
        crateConfigs.clear()
        loadAll()
    }

    private fun loadConfig() {
        plugin.saveDefaultConfig()
        val config = plugin.config

        val db = config.getConfigurationSection("database")!!
        databaseConfig = DatabaseConfig(
            host = db.getString("host", "localhost")!!,
            port = db.getInt("port", 3306),
            name = db.getString("name", "wcrates")!!,
            username = db.getString("username", "root")!!,
            password = db.getString("password", "password")!!,
            poolSize = db.getInt("pool-size", 10)
        )

        val msg = config.getConfigurationSection("messages")!!
        messagesConfig = MessagesConfig(
            prefix = msg.getString("prefix", "<gradient:#ff6600:#ffcc00><bold>wCrates</bold></gradient> <dark_gray>» <gray>")!!,
            noPermission = msg.getString("no-permission", "<red>You don't have permission to do that.")!!,
            noKeys = msg.getString("no-keys", "<red>You need a key to open this crate!")!!,
            crateOpened = msg.getString("crate-opened", "<green>You opened <gold>{crate}</gold> and won <gold>{reward}</gold>!")!!,
            keyReceived = msg.getString("key-received", "<green>You received <gold>{amount}x</gold> key for <gold>{crate}</gold>!")!!,
            inventoryFull = msg.getString("inventory-full", "<red>Your inventory is full! The reward was dropped on the ground.")!!,
            crateSet = msg.getString("crate-set", "<green>Crate <gold>{crate}</gold> has been placed at your target block.")!!,
            crateRemoved = msg.getString("crate-removed", "<green>Crate location removed.")!!,
            reload = msg.getString("reload", "<green>Configuration reloaded successfully.")!!,
            playerNotFound = msg.getString("player-not-found", "<red>Player not found.")!!,
            crateNotFound = msg.getString("crate-not-found", "<red>Crate <gold>{crate}</gold> doesn't exist.")!!
        )
    }

    private fun loadCrates() {
        val cratesFolder = File(plugin.dataFolder, "crates")
        if (!cratesFolder.exists()) {
            cratesFolder.mkdirs()
            plugin.saveResource("crates/example.yml", false)
        }

        cratesFolder.listFiles()?.filter { it.extension == "yml" }?.forEach { file ->
            try {
                val crateConfig = parseCrateFile(file)
                crateConfigs[crateConfig.id] = crateConfig
                plugin.logger.info("Loaded crate: ${crateConfig.id}")
            } catch (e: Exception) {
                plugin.logger.warning("Failed to load crate from ${file.name}: ${e.message}")
            }
        }
    }

    private fun parseCrateFile(file: File): CrateConfig {
        val yaml = YamlConfiguration.loadConfiguration(file)
        val id = file.nameWithoutExtension

        val keySection = yaml.getConfigurationSection("key")!!
        val hologramSection = yaml.getConfigurationSection("hologram")
        val animationSection = yaml.getConfigurationSection("animation")!!
        val rewardsSection = yaml.getConfigurationSection("rewards")!!

        val rewards = rewardsSection.getKeys(false).map { rewardId ->
            val section = rewardsSection.getConfigurationSection(rewardId)!!
            val typeStr = section.getString("type", "ITEM")!!.uppercase()
            val type = RewardType.valueOf(typeStr)

            RewardConfig(
                id = rewardId,
                weight = section.getInt("weight", 1),
                displayName = section.getString("display-name", rewardId)!!,
                type = type,
                material = section.getString("material")?.let { Material.matchMaterial(it) },
                amount = section.getInt("amount", 1),
                name = section.getString("name"),
                lore = section.getStringList("lore"),
                enchantments = section.getConfigurationSection("enchantments")?.let { enchSection ->
                    enchSection.getKeys(false).associate { it to enchSection.getInt(it) }
                } ?: emptyMap(),
                command = section.getString("command"),
                icon = section.getString("icon")?.let { Material.matchMaterial(it) }
            )
        }

        return CrateConfig(
            id = id,
            displayName = yaml.getString("display-name", id)!!,
            blockType = Material.matchMaterial(yaml.getString("block-type", "ENDER_CHEST")!!) ?: Material.ENDER_CHEST,
            key = KeyConfig(
                material = Material.matchMaterial(keySection.getString("material", "TRIPWIRE_HOOK")!!) ?: Material.TRIPWIRE_HOOK,
                name = keySection.getString("name", "<gold>Key")!!,
                lore = keySection.getStringList("lore"),
                glow = keySection.getBoolean("glow", true)
            ),
            hologram = HologramConfig(
                enabled = hologramSection?.getBoolean("enabled", false) ?: false,
                lines = hologramSection?.getStringList("lines") ?: emptyList()
            ),
            animation = AnimationConfig(
                duration = animationSection.getInt("duration", 4),
                sound = animationSection.getString("sound", "ENTITY_PLAYER_LEVELUP")!!,
                particle = animationSection.getString("particle", "FIREWORK")!!
            ),
            rewards = rewards
        )
    }
}

