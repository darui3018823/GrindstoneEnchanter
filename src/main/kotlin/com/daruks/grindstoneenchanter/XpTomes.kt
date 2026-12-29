package com.daruks.grindstoneenchanter

import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import org.slf4j.LoggerFactory

/** Access to the tomes of the optional XP Tome mod, without depending on it. */
internal object XpTomes {
    private const val MOD_ID = "xptome"
    private val logger = LoggerFactory.getLogger(GrindstoneEnchanter.MOD_ID)
    private val capacities = mutableMapOf<Item, Int>()

    @Suppress("UNCHECKED_CAST")
    private val storedXp: DataComponentType<Int>? by lazy {
        BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(Identifier.fromNamespaceAndPath(MOD_ID, "stored_xp"))
            as DataComponentType<Int>?
    }

    /** How much more experience fits into [stack]. 0 for anything that is not a tome. */
    fun space(stack: ItemStack): Int {
        val type = storedXp ?: return 0
        if (stack.count != 1 || !stack.has(type)) {
            return 0
        }
        return (capacity(stack.item) - stack.getOrDefault(type, 0)).coerceAtLeast(0)
    }

    /** Adds [amount], which must not exceed [space]. */
    fun add(stack: ItemStack, amount: Int) {
        val type = storedXp ?: return
        stack.set(type, stack.getOrDefault(type, 0) + amount)
    }

    private fun capacity(item: Item): Int = capacities.getOrPut(item) {
        try {
            item.javaClass.getMethod("getCapacity").invoke(item) as Int
        } catch (e: ReflectiveOperationException) {
            logger.warn("Cannot read the capacity of {}, so grindstones will not fill it", item, e)
            0
        }
    }
}
