package com.daruks.grindstoneenchanter

import net.minecraft.network.chat.Component
import net.minecraft.world.inventory.Slot

/** Minecraft 26.4+: every Slot belongs to a Slot.Section, so copy it from the vanilla slot. */
abstract class WrappedSlot(protected val delegate: Slot) :
    Slot(delegate.container, delegate.containerSlot, delegate.x, delegate.y, delegate.section) {
    init {
        index = delegate.index
    }

    override fun getNarrationName(): Component? = delegate.narrationName
}
