package dev.wyliczanek.wcrates.crate

import dev.wyliczanek.wcrates.config.CrateConfig
import org.bukkit.Location

data class Crate(
    val config: CrateConfig,
    val location: Location,
    val rewards: List<CrateReward>
) {
    val id: String get() = config.id

    // weighted random pick — higher weight = more common
    fun rollReward(): CrateReward {
        val totalWeight = rewards.sumOf { it.weight }
        var roll = (0 until totalWeight).random()

        for (reward in rewards) {
            roll -= reward.weight
            if (roll < 0) return reward
        }

        // shouldn't reach here unless rewards is empty somehow
        return rewards.last()
    }
}

