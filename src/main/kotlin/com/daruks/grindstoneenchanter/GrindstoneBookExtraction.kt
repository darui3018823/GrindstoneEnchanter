package com.daruks.grindstoneenchanter

import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.server.TickTask
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.GrindstoneMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentInstance
import net.minecraft.world.item.enchantment.ItemEnchantments

/**
 * Upper slot: an enchanted item, or an enchanted book with several enchantments. Lower slot: plain books.
 * The result is an enchanted book that stores every enchantment of the item, or just the first one
 * when the source is itself an enchanted book. Taking it removes those enchantments from the source
 * and uses up one book. Right-clicking it opens [ExtractionMenu] to choose enchantments instead.
 *
 * Everything runs on the server's GrindstoneMenu, so vanilla clients work too.
 */
object GrindstoneBookExtraction {
    const val UPPER_SLOT = 0
    const val LOWER_SLOT = 1
    const val RESULT_SLOT = 2

    /** Replaces the lower and result slots with ours. Safe to call more than once. */
    @JvmStatic
    fun wrapSlots(menu: GrindstoneMenu) {
        val slots = menu.slots
        if (slots.size <= RESULT_SLOT) {
            return
        }

        val lower = slots[LOWER_SLOT]
        if (lower !is BookInputSlot) {
            slots[LOWER_SLOT] = BookInputSlot(lower)
        }

        val result = slots[RESULT_SLOT]
        if (result !is BookResultSlot) {
            slots[RESULT_SLOT] = BookResultSlot(result, slots[UPPER_SLOT].container)
        }
    }

    /** Runs after vanilla has computed its own result for the current inputs. */
    @JvmStatic
    fun afterSlotsChanged(menu: GrindstoneMenu, changed: Container) {
        val resultSlot = menu.slots.getOrNull(RESULT_SLOT) as? BookResultSlot ?: return
        val inputs = resultSlot.inputs
        if (changed !== inputs) {
            return
        }

        val book = createBook(inputs.getItem(UPPER_SLOT), inputs.getItem(LOWER_SLOT))
        resultSlot.generated = book?.get(DataComponents.STORED_ENCHANTMENTS)
        if (book != null) {
            resultSlot.container.setItem(resultSlot.containerSlot, book)
            menu.broadcastChanges()
        }
    }

    fun createBook(upper: ItemStack, lower: ItemStack): ItemStack? {
        if (upper.isEmpty() || !lower.`is`(Items.BOOK)) {
            return null
        }

        val enchantments = extractable(upper)
        return when {
            enchantments.isEmpty() -> null
            upper.`is`(Items.ENCHANTED_BOOK) -> bookOf(enchantments.take(1))
            else -> bookOf(enchantments)
        }
    }

    /**
     * Enchantments that can be moved off [source], in a stable order.
     * A book with a single enchantment has nothing to split, so it yields none.
     */
    fun extractable(source: ItemStack): List<EnchantmentInstance> {
        val enchantments = source.get(enchantmentComponent(source)) ?: return emptyList()
        if (source.`is`(Items.ENCHANTED_BOOK) && enchantments.size() < 2) {
            return emptyList()
        }
        return enchantments.keySet()
            .sortedBy { it.registeredName }
            .map { EnchantmentInstance(it, enchantments.getLevel(it)) }
    }

    fun bookOf(enchantments: List<EnchantmentInstance>): ItemStack {
        val stored = ItemEnchantments.Mutable(ItemEnchantments.EMPTY)
        enchantments.forEach { stored.set(it.enchantment, it.level) }

        val book = ItemStack(Items.ENCHANTED_BOOK)
        book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable())
        return book
    }

    /** A copy of [source] without [taken]. An enchanted book that loses everything becomes a plain book. */
    fun strip(source: ItemStack, taken: Set<Holder<Enchantment>>): ItemStack {
        val stripped = source.copy()
        val component = enchantmentComponent(source)
        val left = ItemEnchantments.Mutable(source.getOrDefault(component, ItemEnchantments.EMPTY))
        left.removeIf { it in taken }
        stripped.set(component, left.toImmutable())

        return if (source.`is`(Items.ENCHANTED_BOOK) && left.keySet().isEmpty()) {
            stripped.transmuteCopy(Items.BOOK)
        } else {
            stripped
        }
    }

    /** Returns true when the click was a request to choose enchantments and vanilla must not handle it. */
    @JvmStatic
    fun onClicked(menu: GrindstoneMenu, slot: Int, button: Int, input: ContainerInput, player: Player): Boolean {
        if (slot != RESULT_SLOT || button != 1 || input != ContainerInput.PICKUP || !menu.carried.isEmpty) {
            return false
        }
        val resultSlot = menu.slots.getOrNull(RESULT_SLOT) as? BookResultSlot ?: return false
        if (resultSlot.generated == null || extractable(resultSlot.inputs.getItem(UPPER_SLOT)).size < 2) {
            return false
        }

        if (player is ServerPlayer) {
            // The packet handler still uses the current menu after this click, so swap menus afterwards.
            afterCurrentPacket(player) {
                if (player.containerMenu === menu) {
                    ExtractionMenu.open(player, menu, resultSlot.inputs)
                }
            }
        }
        return true
    }

    fun afterCurrentPacket(player: ServerPlayer, action: () -> Unit) {
        val server = player.level().server
        server.schedule(TickTask(server.tickCount, action))
    }

    private fun enchantmentComponent(stack: ItemStack): DataComponentType<ItemEnchantments> =
        if (stack.`is`(Items.ENCHANTED_BOOK)) DataComponents.STORED_ENCHANTMENTS else DataComponents.ENCHANTMENTS
}

/** Lower input slot that also accepts plain books (vanilla only takes damageable or enchanted items). */
class BookInputSlot(delegate: Slot) : WrappedSlot(delegate) {
    override fun mayPlace(stack: ItemStack): Boolean = stack.`is`(Items.BOOK) || delegate.mayPlace(stack)
}

/** Result slot that hands out our enchanted book, and otherwise behaves like vanilla. */
class BookResultSlot(delegate: Slot, val inputs: Container) : WrappedSlot(delegate) {
    /** Enchantments in the result while it was made by this mod rather than by vanilla. */
    var generated: ItemEnchantments? = null

    override fun mayPlace(stack: ItemStack): Boolean = false

    override fun mayPickup(player: Player): Boolean = delegate.mayPickup(player)

    override fun onTake(player: Player, stack: ItemStack) {
        val taken = generated
        if (taken == null) {
            delegate.onTake(player, stack)
            return
        }
        generated = null

        val source = inputs.getItem(GrindstoneBookExtraction.UPPER_SLOT)
        val stripped = GrindstoneBookExtraction.strip(source, taken.keySet())

        val books = inputs.getItem(GrindstoneBookExtraction.LOWER_SLOT).copy()
        books.shrink(1)

        inputs.setItem(GrindstoneBookExtraction.UPPER_SLOT, stripped)
        inputs.setItem(GrindstoneBookExtraction.LOWER_SLOT, if (books.isEmpty()) ItemStack.EMPTY else books)

        val level = player.level()
        if (!level.isClientSide) {
            level.playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0f, 1.0f)
        }
        setChanged()
    }
}
