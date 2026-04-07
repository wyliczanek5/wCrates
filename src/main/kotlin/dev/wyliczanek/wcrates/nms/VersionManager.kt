package dev.wyliczanek.wcrates.nms

import org.bukkit.Bukkit

object VersionManager {

    // map minecraft version -> fully qualified adapter class name
    private val adapterMap = mapOf(
        "1.21.1" to "dev.wyliczanek.wcrates.nms.v1_21_R1.NMSAdapterImpl",
        "1.21.2" to "dev.wyliczanek.wcrates.nms.v1_21_R2.NMSAdapterImpl",
        "1.21.3" to "dev.wyliczanek.wcrates.nms.v1_21_R3.NMSAdapterImpl",
        "1.21.4" to "dev.wyliczanek.wcrates.nms.v1_21_R4.NMSAdapterImpl",
        "1.21.5" to "dev.wyliczanek.wcrates.nms.v1_21_R5.NMSAdapterImpl",
        "1.21.6" to "dev.wyliczanek.wcrates.nms.v1_21_R6.NMSAdapterImpl",
        "1.21.7" to "dev.wyliczanek.wcrates.nms.v1_21_R7.NMSAdapterImpl",
        "1.21.8" to "dev.wyliczanek.wcrates.nms.v1_21_R8.NMSAdapterImpl",
        "1.21.9" to "dev.wyliczanek.wcrates.nms.v1_21_R9.NMSAdapterImpl",
        "1.21.10" to "dev.wyliczanek.wcrates.nms.v1_21_R10.NMSAdapterImpl",
        "1.21.11" to "dev.wyliczanek.wcrates.nms.v1_21_R11.NMSAdapterImpl"
    )

    fun getServerVersion(): String = Bukkit.getMinecraftVersion()

    fun loadAdapter(): NMSAdapter? {
        val version = getServerVersion()
        val className = adapterMap[version] ?: return null

        return try {
            val clazz = Class.forName(className)
            clazz.getDeclaredConstructor().newInstance() as NMSAdapter
        } catch (e: Exception) {
            // class not found or instantiation failed — version mismatch probably
            e.printStackTrace()
            null
        }
    }
}

