package com.daruks.grindstoneenchanter

import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.EnchantmentTags
import net.minecraft.util.Prediction
import net.minecraft.world.CompoundContainer
import net.minecraft.world.SimpleContainer
import net.minecraft.world.SimpleMenuProvider
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.inventory.GrindstoneMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.Vec3
import kotlin.math.ceil

/**
 * A chest screen, so vanilla clients can show it, for grinding many enchanted items at once.
 * The upper five rows hold the items and the last row holds the buttons.
 */
class BulkGrindMenu private constructor(
    id: Int,
    inventory: Inventory,
    private val inputs: SimpleContainer,
    private val buttons: SimpleContainer,
    private val level: ServerLevel,
    private val pos: BlockPos,
    private val text: Text,
) : ChestMenu(MenuType.GENERIC_9x6, id, inventory, CompoundContainer(inputs, buttons), ROWS) {
    private val access = ContainerLevelAccess.create(level, pos)

    init {
        for (index in 0 until INPUTS) {
            slots[index] = GrindInputSlot(slots[index])
        }
        for (index in INPUTS until INPUTS + COLUMNS) {
            slots[index] = ButtonSlot(slots[index])
        }
        refresh()
    }

    override fun clicked(slot: Int, button: Int, input: ContainerInput, player: Player) {
        if (slot !in INPUTS until INPUTS + COLUMNS) {
            super.clicked(slot, button, input, player)
        } else if (input == ContainerInput.PICKUP && player is ServerPlayer) {
            when (slot - INPUTS) {
                ADD_BOOKS -> addAll(player, Items.ENCHANTED_BOOK)
                ADD_BOWS -> addAll(player, Items.BOW)
                ADD_FISHING_RODS -> addAll(player, Items.FISHING_ROD)
                GRIND -> grind(player)
                CLOSE -> GrindstoneBookExtraction.afterCurrentPacket(player) {
                    if (player.containerMenu === this) {
                        player.closeContainer()
                    }
                }
            }
        }
        refresh()
    }

    override fun quickMoveStack(player: Player, slot: Int): ItemStack {
        val from = slots.getOrNull(slot) ?: return ItemStack.EMPTY
        if (!from.hasItem() || slot in INPUTS until INPUTS + COLUMNS) {
            return ItemStack.EMPTY
        }

        val stack = from.item
        val original = stack.copy()
        val moved = if (slot < INPUTS) {
            moveItemStackTo(stack, INPUTS + COLUMNS, slots.size, true)
        } else {
            isGrindable(stack) && moveItemStackTo(stack, 0, INPUTS, false)
        }
        if (!moved) {
            return ItemStack.EMPTY
        }

        if (stack.isEmpty) from.setByPlayer(ItemStack.EMPTY) else from.setChanged()
        return original
    }

    override fun stillValid(player: Player): Boolean = stillValid(access, player, Blocks.GRINDSTONE)

    override fun removed(player: Player) {
        super.removed(player)
        clearContainer(player, inputs)
    }

    /** Unenchanted ones stay behind, because [quickMoveStack] refuses them. */
    private fun addAll(player: Player, item: Item) {
        for (index in INPUTS + COLUMNS until slots.size) {
            if (slots[index].item.`is`(item)) {
                quickMoveStack(player, index)
            }
        }
    }

    private fun grind(player: ServerPlayer) {
        // A detached vanilla grindstone works out each result, so they match grinding one by one.
        val grindstone = GrindstoneMenu(0, player.inventory, ContainerLevelAccess.NULL)
        val source = grindstone.getSlot(GrindstoneBookExtraction.UPPER_SLOT)
        val result = grindstone.getSlot(GrindstoneBookExtraction.RESULT_SLOT)

        var experience = 0
        val results = mutableListOf<ItemStack>()
        for (index in 0 until INPUTS) {
            val stack = inputs.getItem(index)
            if (!isGrindable(stack)) {
                continue
            }
            source.set(stack.copy())
            val ground = result.item.copy()
            source.set(ItemStack.EMPTY)
            if (ground.isEmpty) {
                continue
            }

            val base = baseExperience(stack)
            experience += base + level.random.nextInt(base)
            inputs.setItem(index, ItemStack.EMPTY)
            results += ground
        }
        if (results.isEmpty()) {
            return
        }

        results.forEach { player.inventory.placeItemBackInInventory(it, Prediction.SERVER_ONLY) }
        ExperienceOrb.award(level, Vec3.atCenterOf(pos), experience)
        level.levelEvent(GRINDSTONE_USED_EVENT, pos, 0)
    }

    private fun refresh() {
        val stacks = (0 until INPUTS).map(inputs::getItem).filter(::isGrindable)
        val bases = stacks.map(::baseExperience)
        val status = if (stacks.isEmpty()) {
            Component.literal(text.empty).withStyle(ChatFormatting.GRAY)
        } else {
            // Vanilla gives base + random(0 until base) for each item.
            Component.literal(text.summary(stacks.size, bases.sum(), bases.sumOf { it * 2 - 1 }))
                .withStyle(ChatFormatting.GREEN)
        }
        buttons.setItem(ADD_BOOKS, icon(Items.ENCHANTED_BOOK, Component.literal(text.addBooks)))
        buttons.setItem(ADD_BOWS, icon(Items.BOW, Component.literal(text.addBows)).withGlint())
        buttons.setItem(ADD_FISHING_RODS, icon(Items.FISHING_ROD, Component.literal(text.addFishingRods)).withGlint())
        buttons.setItem(GRIND, icon(Items.GRINDSTONE, Component.literal(text.grind), status))
        buttons.setItem(CLOSE, icon(Items.BARRIER, Component.literal(text.close)))
    }

    private class GrindInputSlot(delegate: Slot) : WrappedSlot(delegate) {
        override fun mayPlace(stack: ItemStack): Boolean = isGrindable(stack)

        // The vanilla grindstone refuses stacks.
        override fun getMaxStackSize(): Int = 1
    }

    private class ButtonSlot(delegate: Slot) : WrappedSlot(delegate) {
        override fun mayPlace(stack: ItemStack): Boolean = false

        override fun mayPickup(player: Player): Boolean = false
    }

    private enum class Text(
        val title: String,
        val addBooks: String,
        val addBows: String,
        val addFishingRods: String,
        val grind: String,
        val empty: String,
        val close: String,
        private val summaryFormat: String,
    ) {
        JAPANESE(
            "まとめてすりつぶす",
            "手持ちのエンチャント本をすべて入れる",
            "手持ちのエンチャント付きの弓をすべて入れる",
            "手持ちのエンチャント付きの釣り竿をすべて入れる",
            "まとめてすりつぶす",
            "エンチャント付きのものを上に入れてください",
            "閉じる",
            "%d 個 → %d～%d XP",
        ),
        ENGLISH(
            "Bulk Grindstone",
            "Add All Enchanted Books",
            "Add All Enchanted Bows",
            "Add All Enchanted Fishing Rods",
            "Grind Everything",
            "Put enchanted items above",
            "Close",
            "%d items -> %d-%d XP",
        ),
        ;

        fun summary(count: Int, min: Int, max: Int): String = summaryFormat.format(count, min, max)
    }

    companion object {
        const val COLUMNS = 9
        const val ROWS = 6
        const val INPUTS = (ROWS - 1) * COLUMNS
        const val ADD_BOOKS = 0
        const val ADD_BOWS = 1
        const val ADD_FISHING_RODS = 2
        const val GRIND = 4
        const val CLOSE = 8

        private const val GRINDSTONE_USED_EVENT = 1042

        @JvmStatic
        fun open(player: ServerPlayer, pos: BlockPos) {
            val text = if (usesJapanese(player)) Text.JAPANESE else Text.ENGLISH
            player.openMenu(
                SimpleMenuProvider(
                    { id, inventory, _ ->
                        BulkGrindMenu(
                            id,
                            inventory,
                            SimpleContainer(INPUTS),
                            SimpleContainer(COLUMNS),
                            player.level(),
                            pos.immutable(),
                            text,
                        )
                    },
                    Component.literal(text.title),
                ),
            )
        }

        /** Items that only carry curses give no experience, so they are not accepted. */
        fun isGrindable(stack: ItemStack): Boolean = baseExperience(stack) > 0

        /** Half of the summed enchantment costs, rounded up, exactly as the vanilla grindstone does. */
        private fun baseExperience(stack: ItemStack): Int {
            val cost = EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()
                .filterNot { it.key.`is`(EnchantmentTags.CURSE) }
                .sumOf { it.key.value().getMinCost(it.intValue) }
            return if (cost > 0) ceil(cost / 2.0).toInt() else 0
        }
    }
}
