package com.example.grindstoneenchanter

import org.bukkit.plugin.java.JavaPlugin

class GrindstoneEnchanterPlugin : JavaPlugin() {
    override fun onEnable() {
        server.pluginManager.registerEvents(GrindstoneEnchanterListener(this), this)
        logger.info("GrindstoneEnchanter enabled")
    }
}
