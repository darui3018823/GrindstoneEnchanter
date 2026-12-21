package com.daruks.grindstoneenchanter

import net.fabricmc.api.ModInitializer
import org.slf4j.LoggerFactory

object GrindstoneEnchanter : ModInitializer {
    const val MOD_ID = "grindstoneenchanter"

    private val logger = LoggerFactory.getLogger(MOD_ID)

    override fun onInitialize() {
        // All behaviour lives in the GrindstoneMenu mixin; nothing to register here.
        logger.info("GrindstoneEnchanter enabled")
    }
}
