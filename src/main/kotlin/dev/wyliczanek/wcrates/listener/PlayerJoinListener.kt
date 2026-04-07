package dev.wyliczanek.wcrates.listener

import dev.wyliczanek.wcrates.WCrates
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent

class PlayerJoinListener(private val plugin: WCrates) : Listener {

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        // register/update player name in db — runs async so it won't lag the join
        plugin.playerDataRepository.registerPlayer(player.uniqueId, player.name)
    }
}

