package com.daruks.grindstoneenchanter

import net.minecraft.core.component.DataComponents
import net.minecraft.tags.EnchantmentTags
import net.minecraft.util.RandomSource
import net.minecraft.world.inventory.AnvilMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.EnchantmentHelper
import kotlin.math.ceil

/** The vanilla grindstone's rules, for places where there is no player to open a GrindstoneMenu with. */
internal object GrindRules {
    private const val REPAIR_BONUS_PERCENT = 5

    /** Half of the summed enchantment costs, rounded up, exactly as the vanilla grindstone does. */
    fun baseExperience(stack: ItemStack): Int {
        val cost = EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()
            .filterNot { it.key.`is`(EnchantmentTags.CURSE) }
            .sumOf { it.key.value().getMinCost(it.intValue) }
        return if (cost > 0) ceil(cost / 2.0).toInt() else 0
    }

    fun rollExperience(base: Int, random: RandomSource): Int = base + random.nextInt(base)

    fun maxExperience(base: Int): Int = if (base > 0) base * 2 - 1 else 0

    /** A copy of [stack] without its enchantments, except curses. */
    fun disenchant(stack: ItemStack): ItemStack {
        var result = stack.copy()
        val left = EnchantmentHelper.updateEnchantments(result) { enchantments ->
            enchantments.removeIf { !it.`is`(EnchantmentTags.CURSE) }
        }
        if (result.`is`(Items.ENCHANTED_BOOK) && left.isEmpty) {
            result = result.transmuteCopy(Items.BOOK)
        }
        var repairCost = 0
        repeat(left.size()) { repairCost = AnvilMenu.calculateIncreasedRepairCost(repairCost) }
        result.set(DataComponents.REPAIR_COST, repairCost)
        return result
    }

    fun isCombinable(stack: ItemStack): Boolean =
        stack.isDamaged && !stack.isEnchanted && !stack.has(DataComponents.CUSTOM_NAME)

    /** Everything but wear must match, so for example differently dyed armor is not combined. */
    fun isSameKind(first: ItemStack, second: ItemStack): Boolean =
        ItemStack.isSameItemSameComponents(withoutWear(first), withoutWear(second))

    fun remaining(stack: ItemStack): Int = stack.maxDamage - stack.damageValue

    /** The most durability another item can add to [stack] before some of it is wasted. */
    fun room(stack: ItemStack): Int = stack.damageValue - repairBonus(stack)

    /** Both must be [isCombinable] and of the same kind. */
    fun combine(first: ItemStack, second: ItemStack): ItemStack = first.copy().also {
        it.damageValue = maxOf(first.maxDamage - remaining(first) - remaining(second) - repairBonus(first), 0)
        it.set(DataComponents.REPAIR_COST, 0)
    }

    private fun repairBonus(stack: ItemStack): Int = stack.maxDamage * REPAIR_BONUS_PERCENT / 100

    private fun withoutWear(stack: ItemStack): ItemStack = stack.copy().also {
        it.remove(DataComponents.DAMAGE)
        it.remove(DataComponents.REPAIR_COST)
    }
}
