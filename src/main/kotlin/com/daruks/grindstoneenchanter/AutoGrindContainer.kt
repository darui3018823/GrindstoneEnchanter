package com.daruks.grindstoneenchanter

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.HopperBlockEntity
import net.minecraft.world.phys.Vec3

/**
 * What a hopper sees when it points into a grindstone that stands on a chest or another container.
 * Like the composter's, it exists for one transfer only: an inserted item is ground at once and the result
 * goes into the container below. The experience goes into the XP tomes in there.
 *
 * Items are only accepted if the result and all of the experience are sure to fit, so nothing is lost.
 * Whatever cannot be ground is passed on unchanged, so that it does not block the hopper.
 */
class AutoGrindContainer private constructor(
    private val level: ServerLevel,
    private val pos: BlockPos,
    private val target: Container,
) : SimpleContainer(1), WorldlyContainer {
    override fun getMaxStackSize(): Int = 1

    override fun getSlotsForFace(side: Direction): IntArray = if (side == Direction.DOWN) NO_SLOTS else INPUT_SLOTS

    override fun canPlaceItemThroughFace(slot: Int, stack: ItemStack, side: Direction?): Boolean =
        side != Direction.DOWN && accepts(stack.copyWithCount(1))

    override fun canTakeItemThroughFace(slot: Int, stack: ItemStack, side: Direction): Boolean = false

    override fun setChanged() {
        val stack = removeItemNoUpdate(0)
        if (!stack.isEmpty) {
            process(stack)
        }
    }

    private fun accepts(stack: ItemStack): Boolean {
        val base = GrindRules.baseExperience(stack)
        if (base > 0 && targetSlots().sumOf { XpTomes.space(target.getItem(it)) } < GrindRules.maxExperience(base)) {
            return false
        }
        val result = if (base > 0) GrindRules.disenchant(stack) else stack
        return findPartner(result) != null || findSpace(result) != null
    }

    private fun process(stack: ItemStack) {
        val base = GrindRules.baseExperience(stack)
        if (base > 0) {
            storeExperience(GrindRules.rollExperience(base, level.random))
        }
        val result = if (base > 0) GrindRules.disenchant(stack) else stack

        val partner = findPartner(result)
        val space = if (partner == null) findSpace(result) else null
        when {
            partner != null -> target.setItem(partner, GrindRules.combine(target.getItem(partner), result))
            space != null -> {
                val present = target.getItem(space)
                target.setItem(space, if (present.isEmpty) result else present.copyWithCount(present.count + 1))
            }
            // Cannot happen after accepts(), but an item must never vanish.
            else -> Block.popResource(level, pos, result)
        }
        target.setChanged()
    }

    private fun storeExperience(amount: Int) {
        var left = amount
        for (slot in targetSlots()) {
            val tome = target.getItem(slot)
            val stored = minOf(left, XpTomes.space(tome))
            if (stored > 0) {
                val filled = tome.copy()
                XpTomes.add(filled, stored)
                target.setItem(slot, filled)
                left -= stored
            }
        }
        if (left > 0) {
            ExperienceOrb.award(level, Vec3.atCenterOf(pos), left)
        }
    }

    /** A worn item of the same kind to combine [stack] with: the largest that wastes nothing, or else the smallest. */
    private fun findPartner(stack: ItemStack): Int? {
        if (!GrindRules.isCombinable(stack)) {
            return null
        }
        val partners = targetSlots().filter {
            val other = target.getItem(it)
            GrindRules.isCombinable(other) && GrindRules.isSameKind(other, stack)
        }
        val room = GrindRules.room(stack)
        return partners.filter { GrindRules.remaining(target.getItem(it)) <= room }
            .maxByOrNull { GrindRules.remaining(target.getItem(it)) }
            ?: partners.minByOrNull { GrindRules.remaining(target.getItem(it)) }
    }

    /** Prefers topping up a stack over using an empty slot. */
    private fun findSpace(stack: ItemStack): Int? {
        val usable = targetSlots().filter { canPlaceInTarget(it, stack) }
        return usable.firstOrNull {
            val present = target.getItem(it)
            !present.isEmpty && present.count < target.getMaxStackSize(present) &&
                ItemStack.isSameItemSameComponents(present, stack)
        } ?: usable.firstOrNull { target.getItem(it).isEmpty }
    }

    private fun canPlaceInTarget(slot: Int, stack: ItemStack): Boolean =
        target.canPlaceItem(slot, stack) &&
            (target !is WorldlyContainer || target.canPlaceItemThroughFace(slot, stack, Direction.UP))

    private fun targetSlots(): List<Int> =
        if (target is WorldlyContainer) {
            target.getSlotsForFace(Direction.UP).toList()
        } else {
            (0 until target.containerSize).toList()
        }

    companion object {
        private val INPUT_SLOTS = intArrayOf(0)
        private val NO_SLOTS = intArrayOf()

        /** Null, which is how vanilla grindstones behave, unless there is a container to put the results in. */
        @JvmStatic
        fun create(level: LevelAccessor, pos: BlockPos): WorldlyContainer? {
            if (level !is ServerLevel) {
                return null
            }
            val target = HopperBlockEntity.getContainerAt(level, pos.below())
            // A hopper would carry the tomes away, and its own pickup of items above it must keep working.
            if (target == null || target is HopperBlockEntity || target is AutoGrindContainer) {
                return null
            }
            return AutoGrindContainer(level, pos.immutable(), target)
        }
    }
}
