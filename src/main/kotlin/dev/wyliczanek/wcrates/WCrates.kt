package dev.wyliczanek.wcrates

import dev.wyliczanek.wcrates.command.CrateCommand
import dev.wyliczanek.wcrates.command.CrateTabCompleter
import dev.wyliczanek.wcrates.config.ConfigManager
import dev.wyliczanek.wcrates.crate.CrateManager
import dev.wyliczanek.wcrates.database.DatabaseManager
import dev.wyliczanek.wcrates.database.PlayerDataRepository
import dev.wyliczanek.wcrates.listener.CrateInteractListener
import dev.wyliczanek.wcrates.listener.GuiClickListener
import dev.wyliczanek.wcrates.listener.PlayerJoinListener
import dev.wyliczanek.wcrates.nms.NMSAdapter
import dev.wyliczanek.wcrates.nms.VersionManager
import org.bukkit.plugin.java.JavaPlugin

class WCrates : JavaPlugin() {

    lateinit var configManager: ConfigManager
        private set
    lateinit var crateManager: CrateManager
        private set
    lateinit var databaseManager: DatabaseManager
        private set
    lateinit var playerDataRepository: PlayerDataRepository
        private set
    lateinit var nmsAdapter: NMSAdapter
        private set

    override fun onEnable() {
        instance = this

        // nms check first — no point loading anything if the server version isn't supported
        val adapter = VersionManager.loadAdapter()
        if (adapter == null) {
            logger.severe("Unsupported server version! Supported: 1.21.1 - 1.21.11")
            logger.severe("Detected: ${VersionManager.getServerVersion()}")
            server.pluginManager.disablePlugin(this)
            return
        }
        nmsAdapter = adapter
        logger.info("Loaded NMS adapter for ${adapter.versionName}")

        // config + crate definitions from yml files
        configManager = ConfigManager(this)
        configManager.loadAll()

        // database — bail out if connection fails, no point running without it
        databaseManager = DatabaseManager(configManager.databaseConfig)
        if (!databaseManager.connect()) {
            logger.severe("Failed to connect to MySQL! Check your config.yml database settings.")
            server.pluginManager.disablePlugin(this)
            return
        }

        playerDataRepository = PlayerDataRepository(databaseManager)
        playerDataRepository.createTables()

        // crate manager handles locations + reward caching
        crateManager = CrateManager(this)
        crateManager.loadLocations()

        // register all event listeners
        server.pluginManager.apply {
            registerEvents(CrateInteractListener(this@WCrates), this@WCrates)
            registerEvents(GuiClickListener(this@WCrates), this@WCrates)
            registerEvents(PlayerJoinListener(this@WCrates), this@WCrates)
        }

        // register the /crate command
        getCommand("crate")?.apply {
            setExecutor(CrateCommand(this@WCrates))
            tabCompleter = CrateTabCompleter(this@WCrates)
        }

        logger.info("wCrates v${pluginMeta.version} enabled!")
    }

    override fun onDisable() {
        // save crate locations before shutdown
        if (::crateManager.isInitialized) {
            crateManager.saveLocations()
        }

        // close the hikari pool — don't leave connections dangling
        if (::databaseManager.isInitialized) {
            databaseManager.close()
        }

        logger.info("wCrates disabled.")
    }

    companion object {
        lateinit var instance: WCrates
            private set
    }
}

