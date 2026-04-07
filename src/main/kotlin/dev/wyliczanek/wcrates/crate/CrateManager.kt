package dev.wyliczanek.wcrates.crate

import dev.wyliczanek.wcrates.WCrates
import dev.wyliczanek.wcrates.config.CrateConfig
import dev.wyliczanek.wcrates.util.ColorUtil
import org.bukkit.Location
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File
import java.util.UUID

class CrateManager(private val plugin: WCrates) {

    // crate id -> list of parsed rewards
    private val crateRewards = mutableMapOf<String, List<CrateReward>>()

    // serialized location string -> crate id
    private val crateLocations = mutableMapOf<String, String>()

    // tracked hologram armor stands per location
    private val holograms = mutableMapOf<String, List<UUID>>()

    // players currently watching an animation — block spam clicks
    val playersInAnimation = mutableSetOf<UUID>()

    init {
        buildRewardCache()
    }

    fun reload() {
        despawnAllHolograms()
        crateRewards.clear()
        buildRewardCache()
        loadLocations()
    }

    private fun buildRewardCache() {
        plugin.configManager.crateConfigs.forEach { (id, config) ->
            crateRewards[id] = config.rewards.map { CrateReward.fromConfig(it) }
        }
    }

    fun getRewards(crateId: String): List<CrateReward> = crateRewards[crateId] ?: emptyList()

    fun getCrateConfig(crateId: String): CrateConfig? = plugin.configManager.crateConfigs[crateId]

    fun getCrateAtLocation(location: Location): CrateConfig? {
        val key = locationToKey(location)
        val crateId = crateLocations[key] ?: return null
        return getCrateConfig(crateId)
    }

    fun setCrateLocation(crateId: String, location: Location) {
        val key = locationToKey(location)
        crateLocations[key] = crateId
        saveLocations()

        // spawn hologram if the crate config has it enabled
        val config = getCrateConfig(crateId) ?: return
        if (config.hologram.enabled) {
            spawnHologram(location, config)
        }
    }

    fun removeCrateLocation(location: Location): Boolean {
        val key = locationToKey(location)
        val removed = crateLocations.remove(key) != null
        if (removed) {
            saveLocations()
            holograms.remove(key)?.let { entityIds ->
                plugin.nmsAdapter.removeHologram(entityIds)
            }
        }
        return removed
    }

    fun isCrateLocation(location: Location): Boolean =
        crateLocations.containsKey(locationToKey(location))

    fun rollReward(crateId: String): CrateReward? {
        val rewards = crateRewards[crateId] ?: return null
        if (rewards.isEmpty()) return null

        val totalWeight = rewards.sumOf { it.weight }
        var roll = (0 until totalWeight).random()

        for (reward in rewards) {
            roll -= reward.weight
            if (roll < 0) return reward
        }
        return rewards.last()
    }

    fun createKey(crateId: String): org.bukkit.inventory.ItemStack? {
        val config = getCrateConfig(crateId) ?: return null
        return CrateKey.fromConfig(config).keyItem
    }

    fun getAllCrateIds(): Set<String> = plugin.configManager.crateConfigs.keys

    // --- location persistence (locations.yml) ---

    private val locationsFile: File
        get() = File(plugin.dataFolder, "locations.yml")

    fun loadLocations() {
        val file = locationsFile
        if (!file.exists()) return

        val yaml = YamlConfiguration.loadConfiguration(file)
        crateLocations.clear()

        yaml.getKeys(false).forEach { key ->
            val crateId = yaml.getString(key) ?: return@forEach
            crateLocations[key] = crateId

            val config = getCrateConfig(crateId) ?: return@forEach
            if (config.hologram.enabled) {
                val location = keyToLocation(key) ?: return@forEach
                spawnHologram(location, config)
            }
        }
    }

    fun saveLocations() {
        val yaml = YamlConfiguration()
        crateLocations.forEach { (key, crateId) ->
            yaml.set(key, crateId)
        }
        yaml.save(locationsFile)
    }

    private fun spawnHologram(location: Location, config: CrateConfig) {
        val key = locationToKey(location)
        // clean up old one first
        holograms.remove(key)?.let { plugin.nmsAdapter.removeHologram(it) }

        val holoLoc = location.clone().add(0.5, 1.5, 0.5)
        val lines = config.hologram.lines.map { ColorUtil.parse(it) }
        val entityIds = plugin.nmsAdapter.spawnHologram(holoLoc, lines)
        holograms[key] = entityIds
    }

    private fun despawnAllHolograms() {
        holograms.values.forEach { entityIds ->
            plugin.nmsAdapter.removeHologram(entityIds)
        }
        holograms.clear()
    }

    // format: "world;x;y;z" — simple and readable in the yml
    private fun locationToKey(location: Location): String =
        "${location.world.name};${location.blockX};${location.blockY};${location.blockZ}"

    private fun keyToLocation(key: String): Location? {
        val parts = key.split(";")
        if (parts.size != 4) return null
        val world = plugin.server.getWorld(parts[0]) ?: return null
        return Location(world, parts[1].toDouble(), parts[2].toDouble(), parts[3].toDouble())
    }
}

