package dev.wyliczanek.wcrates.command

import dev.wyliczanek.wcrates.WCrates
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter

class CrateTabCompleter(private val plugin: WCrates) : TabCompleter {

    override fun onTabComplete(
        sender: CommandSender,
        command: Command,
        label: String,
        args: Array<out String>
    ): MutableList<String>? {
        return when (args.size) {
            1 -> {
                val subcommands = mutableListOf("help", "keys")
                if (sender.hasPermission("wcrates.admin")) {
                    subcommands.addAll(listOf("give", "set", "remove", "reload"))
                }
                subcommands
                    .filter { it.startsWith(args[0], ignoreCase = true) }
                    .toMutableList()
            }

            2 -> when (args[0].lowercase()) {
                // give <player> — return null so bukkit fills in online player names
                "give" -> null
                "set" -> plugin.crateManager.getAllCrateIds()
                    .filter { it.startsWith(args[1], ignoreCase = true) }
                    .toMutableList()
                else -> mutableListOf()
            }

            3 -> when (args[0].lowercase()) {
                "give" -> plugin.crateManager.getAllCrateIds()
                    .filter { it.startsWith(args[2], ignoreCase = true) }
                    .toMutableList()
                else -> mutableListOf()
            }

            4 -> when (args[0].lowercase()) {
                "give" -> mutableListOf("1", "5", "10", "32", "64")
                else -> mutableListOf()
            }

            else -> mutableListOf()
        }
    }
}

