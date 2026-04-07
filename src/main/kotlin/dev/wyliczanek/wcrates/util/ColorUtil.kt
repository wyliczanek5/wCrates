package dev.wyliczanek.wcrates.util

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.MiniMessage

// single MiniMessage instance — no reason to create a new one every time
private val miniMessage = MiniMessage.miniMessage()

object ColorUtil {

    fun parse(text: String): Component = miniMessage.deserialize(text)

    fun parse(text: String, vararg replacements: Pair<String, String>): Component {
        var result = text
        replacements.forEach { (key, value) ->
            result = result.replace("{$key}", value)
        }
        return miniMessage.deserialize(result)
    }

    fun stripTags(text: String): String = miniMessage.stripTags(text)
}

