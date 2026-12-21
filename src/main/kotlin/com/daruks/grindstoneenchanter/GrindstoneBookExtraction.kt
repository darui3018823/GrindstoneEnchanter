package com.daruks.grindstoneenchanter

import net.minecraft.core.component.DataComponents
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.GrindstoneMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.ItemEnchantments

/**
 * Upper slot: an enchanted item. Lower slot: plain books.
 * The result is an enchanted book that stores every enchantment of the item.
 * Taking it removes all enchantments from the item and uses up one book.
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
        resultSlot.generated = book != null
        if (book != null) {
            resultSlot.container.setItem(resultSlot.containerSlot, book)
            menu.broadcastChanges()
        }
    }

    fun createBook(upper: ItemStack, lower: ItemStack): ItemStack? {
        if (upper.isEmpty() || !lower.`is`(Items.BOOK)) {
            return null
        }

        val enchantments = upper.get(DataComponents.ENCHANTMENTS) ?: return null
        if (enchantments.isEmpty()) {
            return null
        }

        val book = ItemStack(Items.ENCHANTED_BOOK)
        book.set(DataComponents.STORED_ENCHANTMENTS, enchantments)
        return book
    }
}

/** Lower input slot that also accepts plain books (vanilla only takes damageable or enchanted items). */
class BookInputSlot(private val delegate: Slot) :
    Slot(delegate.container, delegate.containerSlot, delegate.x, delegate.y) {
    init {
        index = delegate.index
    }

    override fun mayPlace(stack: ItemStack): Boolean = stack.`is`(Items.BOOK) || delegate.mayPlace(stack)
}

/** Result slot that hands out our enchanted book, and otherwise behaves like vanilla. */
class BookResultSlot(private val delegate: Slot, val inputs: Container) :
    Slot(delegate.container, delegate.containerSlot, delegate.x, delegate.y) {
    /** True while the result was made by this mod rather than by vanilla. */
    var generated = false

    init {
        index = delegate.index
    }

    override fun mayPlace(stack: ItemStack): Boolean = false

    override fun mayPickup(player: Player): Boolean = delegate.mayPickup(player)

    override fun onTake(player: Player, stack: ItemStack) {
        if (!generated) {
            delegate.onTake(player, stack)
            return
        }
        generated = false

        val stripped = inputs.getItem(GrindstoneBookExtraction.UPPER_SLOT).copy()
        stripped.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)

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
