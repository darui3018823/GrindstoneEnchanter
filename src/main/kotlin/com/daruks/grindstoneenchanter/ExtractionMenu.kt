package com.daruks.grindstoneenchanter

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Prediction
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.SimpleMenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.GrindstoneMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.ItemLore
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentInstance

/**
 * A chest screen, so vanilla clients can show it, for choosing which enchantments to move.
 * The chest only displays buttons. The real source item and books are in [held], which goes back
 * to the player however the screen closes.
 */
class ExtractionMenu private constructor(
    id: Int,
    inventory: Inventory,
    private val buttons: SimpleContainer,
    private val held: SimpleContainer,
    private val grindstone: GrindstoneMenu,
    private val text: Text,
) : ChestMenu(MENU_TYPES[buttons.containerSize / COLUMNS - 1], id, inventory, buttons, buttons.containerSize / COLUMNS) {
    private val choices: List<EnchantmentInstance> =
        GrindstoneBookExtraction.extractable(held.getItem(SOURCE)).take(MAX_CHOICES)
    private val selected = sortedSetOf<Int>()
    private val controls = buttons.containerSize - COLUMNS
    private var finished = false

    init {
        refresh()
    }

    /** No click may move an item: every slot is either a button or left alone. */
    override fun clicked(slot: Int, button: Int, input: ContainerInput, player: Player) {
        if (finished || input != ContainerInput.PICKUP || player !is ServerPlayer) {
            return
        }
        when (slot) {
            in choices.indices -> {
                if (!selected.remove(slot)) {
                    selected.add(slot)
                }
                refresh()
            }
            controls + SEPARATE -> extract(player, selected.map { listOf(choices[it]) })
            controls + COMBINE -> extract(player, listOf(selected.map { choices[it] }))
            controls + CANCEL -> finish(player)
        }
    }

    override fun quickMoveStack(player: Player, slot: Int): ItemStack = ItemStack.EMPTY

    override fun stillValid(player: Player): Boolean = grindstone.stillValid(player)

    override fun removed(player: Player) {
        super.removed(player)
        finished = true
        clearContainer(player, held)
    }

    /** Makes one enchanted book per group, paying one plain book for each. */
    private fun extract(player: ServerPlayer, groups: List<List<EnchantmentInstance>>) {
        val books = held.getItem(BOOKS)
        if (selected.isEmpty() || books.count < groups.size) {
            return
        }

        val taken = groups.flatten().map { it.enchantment }.toSet()
        held.setItem(SOURCE, GrindstoneBookExtraction.strip(held.getItem(SOURCE), taken))
        books.shrink(groups.size)
        groups.forEach {
            player.inventory.placeItemBackInInventory(GrindstoneBookExtraction.bookOf(it), Prediction.SERVER_ONLY)
        }

        player.level().playSound(
            null,
            player.blockPosition(),
            SoundEvents.GRINDSTONE_USE,
            SoundSource.BLOCKS,
            1.0f,
            1.0f,
        )
        finish(player)
    }

    private fun finish(player: ServerPlayer) {
        finished = true
        GrindstoneBookExtraction.afterCurrentPacket(player) {
            if (player.containerMenu === this) {
                player.closeContainer()
            }
        }
    }

    private fun refresh() {
        choices.forEachIndexed { index, choice ->
            buttons.setItem(index, if (index in selected) selectedIcon(choice) else GrindstoneBookExtraction.bookOf(listOf(choice)))
        }
        val books = held.getItem(BOOKS).count
        buttons.setItem(controls + SEPARATE, extractButton(Items.GRINDSTONE, text.separate, selected.size, books))
        buttons.setItem(controls + COMBINE, extractButton(Items.BOOK, text.combine, 1, books))
        buttons.setItem(controls + CANCEL, icon(Items.BARRIER, Component.literal(text.cancel)))
    }

    private fun selectedIcon(choice: EnchantmentInstance): ItemStack = icon(
        Items.KNOWLEDGE_BOOK,
        Enchantment.getFullname(choice.enchantment, choice.level),
        Component.literal(text.selected).withStyle(ChatFormatting.GREEN),
    )

    private fun extractButton(item: Item, name: String, cost: Int, books: Int): ItemStack {
        val status = when {
            selected.isEmpty() -> Component.literal(text.nothingSelected).withStyle(ChatFormatting.GRAY)
            cost > books -> Component.literal(text.cost(cost, books)).withStyle(ChatFormatting.RED)
            else -> Component.literal(text.cost(cost, books)).withStyle(ChatFormatting.GREEN)
        }
        return icon(item, Component.literal(name), status)
    }

    private fun icon(item: Item, name: Component, vararg lore: Component): ItemStack {
        val stack = ItemStack(item)
        stack.set(DataComponents.CUSTOM_NAME, name.copy().withStyle { it.withItalic(false) })
        stack.set(DataComponents.LORE, ItemLore(lore.map { line -> line.copy().withStyle { it.withItalic(false) } }))
        return stack
    }

    /** Server-side text, because vanilla clients do not have this mod's language files. */
    private enum class Text(
        val title: String,
        val selected: String,
        val nothingSelected: String,
        val separate: String,
        val combine: String,
        val cancel: String,
        private val costFormat: String,
    ) {
        JAPANESE(
            "取り出すエンチャントを選択",
            "選択中",
            "エンチャントを選んでください",
            "1種類ずつ別の本にする",
            "1冊の本にまとめる",
            "やめる",
            "必要な本: %d / 手持ち: %d",
        ),
        ENGLISH(
            "Choose Enchantments",
            "Selected",
            "Select enchantments first",
            "One Book Each",
            "Combine Into One Book",
            "Cancel",
            "Books needed: %d / available: %d",
        ),
        ;

        fun cost(needed: Int, available: Int): String = costFormat.format(needed, available)
    }

    companion object {
        const val COLUMNS = 9
        const val SEPARATE = 3
        const val COMBINE = 5
        const val CANCEL = 8

        private const val SOURCE = 0
        private const val BOOKS = 1
        private const val MAX_CHOICES = 5 * COLUMNS

        private val MENU_TYPES = listOf(
            MenuType.GENERIC_9x1,
            MenuType.GENERIC_9x2,
            MenuType.GENERIC_9x3,
            MenuType.GENERIC_9x4,
            MenuType.GENERIC_9x5,
            MenuType.GENERIC_9x6,
        )

        /** Moves the grindstone's inputs into a new selection screen for [player]. */
        fun open(player: ServerPlayer, grindstone: GrindstoneMenu, inputs: Container) {
            val choices = GrindstoneBookExtraction.extractable(inputs.getItem(GrindstoneBookExtraction.UPPER_SLOT)).size
            val hasBooks = inputs.getItem(GrindstoneBookExtraction.LOWER_SLOT).`is`(Items.BOOK)
            if (choices < 2 || !hasBooks || !grindstone.carried.isEmpty) {
                return
            }

            // Opening a menu closes the grindstone, which would hand its inputs back, so take them first.
            val held = SimpleContainer(
                inputs.removeItemNoUpdate(GrindstoneBookExtraction.UPPER_SLOT),
                inputs.removeItemNoUpdate(GrindstoneBookExtraction.LOWER_SLOT),
            )
            val choiceRows = (choices.coerceAtMost(MAX_CHOICES) + COLUMNS - 1) / COLUMNS
            val buttons = SimpleContainer((choiceRows + 1) * COLUMNS)
            val text = if (player.clientInformation().language().startsWith("ja")) Text.JAPANESE else Text.ENGLISH

            val opened = player.openMenu(
                SimpleMenuProvider(
                    { id, inventory, _ -> ExtractionMenu(id, inventory, buttons, held, grindstone, text) },
                    Component.literal(text.title),
                ),
            )
            if (opened.isEmpty) {
                held.removeAllItems().forEach {
                    player.inventory.placeItemBackInInventory(it, Prediction.SERVER_ONLY)
                }
            }
        }
    }
}
