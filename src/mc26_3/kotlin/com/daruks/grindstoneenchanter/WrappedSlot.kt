package com.daruks.grindstoneenchanter

import net.minecraft.world.inventory.Slot

/** Minecraft 26.3: Slot has no section yet. */
abstract class WrappedSlot(protected val delegate: Slot) :
    Slot(delegate.container, delegate.containerSlot, delegate.x, delegate.y) {
    init {
        index = delegate.index
    }
}
