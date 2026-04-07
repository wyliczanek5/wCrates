package dev.wyliczanek.wcrates.command

import dev.wyliczanek.wcrates.WCrates
import dev.wyliczanek.wcrates.crate.CrateKey
import dev.wyliczanek.wcrates.util.ColorUtil
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class CrateCommand(private val plugin: WCrates) : CommandExecutor {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.isEmpty()) {
            sendHelp(sender)
            return true
        }

        when (args[0].lowercase()) {
            "help" -> sendHelp(sender)
            "give" -> handleGive(sender, args)
            "set" -> handleSet(sender, args)
            "remove" -> handleRemove(sender)
            "reload" -> handleReload(sender)
            "keys" -> handleKeys(sender)
            else -> sendHelp(sender)
        }

        return true
    }

    private fun sendHelp(sender: CommandSender) {
        val prefix = plugin.configManager.messagesConfig.prefix
        sender.sendMessage(ColorUtil.parse("$prefix<gold><bold>wCrates Commands"))
        sender.sendMessage(ColorUtil.parse("<gray>/crate help <dark_gray>— <white>Show this help"))
        sender.sendMessage(ColorUtil.parse("<gray>/crate give <player> <crate> <amount> <dark_gray>— <white>Give keys"))
        sender.sendMessage(ColorUtil.parse("<gray>/crate set <crate> <dark_gray>— <white>Set crate at target block"))
        sender.sendMessage(ColorUtil.parse("<gray>/crate remove <dark_gray>— <white>Remove crate from target block"))
        sender.sendMessage(ColorUtil.parse("<gray>/crate reload <dark_gray>— <white>Reload configuration"))
        sender.sendMessage(ColorUtil.parse("<gray>/crate keys <dark_gray>— <white>Check your keys"))
    }

    private fun handleGive(sender: CommandSender, args: Array<out String>) {
        if (!sender.hasPermission("wcrates.admin")) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.noPermission
            ))
            return
        }

        if (args.size < 4) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                "<red>Usage: /crate give <player> <crate> <amount>"
            ))
            return
        }

        val target = Bukkit.getPlayer(args[1])
        if (target == null) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.playerNotFound
            ))
            return
        }

        val crateId = args[2]
        val config = plugin.crateManager.getCrateConfig(crateId)
        if (config == null) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.crateNotFound,
                "crate" to crateId
            ))
            return
        }

        val amount = args[3].toIntOrNull()?.coerceAtLeast(1) ?: 1
        val keyItem = plugin.crateManager.createKey(crateId) ?: return
        keyItem.amount = amount

        val leftover = target.inventory.addItem(keyItem)
        if (leftover.isNotEmpty()) {
            leftover.values.forEach { target.world.dropItemNaturally(target.location, it) }
        }

        // track given keys in db for stats
        plugin.playerDataRepository.addKeys(target.uniqueId, crateId, amount)

        target.sendMessage(ColorUtil.parse(
            plugin.configManager.messagesConfig.prefix +
            plugin.configManager.messagesConfig.keyReceived,
            "amount" to amount.toString(),
            "crate" to config.displayName
        ))

        if (sender != target) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                "<green>Gave <gold>${amount}x</gold> key(s) for <gold>${config.displayName}</gold> to <gold>${target.name}</gold>."
            ))
        }
    }

    private fun handleSet(sender: CommandSender, args: Array<out String>) {
        if (!sender.hasPermission("wcrates.admin")) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.noPermission
            ))
            return
        }

        if (sender !is Player) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                "<red>This command can only be used by players."
            ))
            return
        }

        if (args.size < 2) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                "<red>Usage: /crate set <crate>"
            ))
            return
        }

        val crateId = args[1]
        val config = plugin.crateManager.getCrateConfig(crateId)
        if (config == null) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.crateNotFound,
                "crate" to crateId
            ))
            return
        }

        val targetBlock = sender.getTargetBlockExact(5)
        if (targetBlock == null) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                "<red>Look at a block to set a crate."
            ))
            return
        }

        // change block to the crate's configured block type
        targetBlock.type = config.blockType

        plugin.crateManager.setCrateLocation(crateId, targetBlock.location)

        sender.sendMessage(ColorUtil.parse(
            plugin.configManager.messagesConfig.prefix +
            plugin.configManager.messagesConfig.crateSet,
            "crate" to config.displayName
        ))
    }

    private fun handleRemove(sender: CommandSender) {
        if (!sender.hasPermission("wcrates.admin")) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.noPermission
            ))
            return
        }

        if (sender !is Player) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                "<red>This command can only be used by players."
            ))
            return
        }

        val targetBlock = sender.getTargetBlockExact(5)
        if (targetBlock == null || !plugin.crateManager.isCrateLocation(targetBlock.location)) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                "<red>You're not looking at a crate."
            ))
            return
        }

        plugin.crateManager.removeCrateLocation(targetBlock.location)

        sender.sendMessage(ColorUtil.parse(
            plugin.configManager.messagesConfig.prefix +
            plugin.configManager.messagesConfig.crateRemoved
        ))
    }

    private fun handleReload(sender: CommandSender) {
        if (!sender.hasPermission("wcrates.admin")) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.noPermission
            ))
            return
        }

        plugin.configManager.reload()
        plugin.crateManager.reload()

        sender.sendMessage(ColorUtil.parse(
            plugin.configManager.messagesConfig.prefix +
            plugin.configManager.messagesConfig.reload
        ))
    }

    private fun handleKeys(sender: CommandSender) {
        if (!sender.hasPermission("wcrates.use")) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                plugin.configManager.messagesConfig.noPermission
            ))
            return
        }

        if (sender !is Player) {
            sender.sendMessage(ColorUtil.parse(
                plugin.configManager.messagesConfig.prefix +
                "<red>This command can only be used by players."
            ))
            return
        }

        val prefix = plugin.configManager.messagesConfig.prefix
        sender.sendMessage(ColorUtil.parse("${prefix}<gold><bold>Your Keys:"))

        // count physical keys in the player's inventory
        var hasAnyKeys = false
        plugin.crateManager.getAllCrateIds().forEach { crateId ->
            val config = plugin.crateManager.getCrateConfig(crateId) ?: return@forEach
            val count = sender.inventory.contents
                .filterNotNull()
                .filter { CrateKey.getCrateId(it) == crateId }
                .sumOf { it.amount }

            if (count > 0) {
                hasAnyKeys = true
                sender.sendMessage(ColorUtil.parse(
                    "<gray>- ${config.displayName}<gray>: <yellow>${count}x"
                ))
            }
        }

        if (!hasAnyKeys) {
            sender.sendMessage(ColorUtil.parse("<gray>You don't have any keys."))
        }
    }
}
