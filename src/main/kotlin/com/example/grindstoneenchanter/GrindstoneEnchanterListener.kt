package com.example.grindstoneenchanter

import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.inventory.PrepareGrindstoneEvent
import org.bukkit.inventory.GrindstoneInventory
import org.bukkit.inventory.meta.EnchantmentStorageMeta
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

class GrindstoneEnchanterListener(
    private val plugin: GrindstoneEnchanterPlugin,
) : Listener {
    private companion object {
        const val UPPER_SLOT = 0
        const val LOWER_SLOT = 1
        const val RESULT_SLOT = 2
    }

    private val generatedResultKey = NamespacedKey(plugin, "generated_result")

    @EventHandler
    fun onPrepareGrindstone(event: PrepareGrindstoneEvent) {
        val inventory = event.inventory
        val upper = inventory.getItem(UPPER_SLOT)
        val lower = inventory.getItem(LOWER_SLOT)

        if (upper != null || lower != null) {
            val enchantmentCount = upper?.getItemMeta()?.getEnchants()?.size ?: 0
            plugin.logger.info(
                "Grindstone prepare: upper=${upper?.getType()}, " +
                    "lower=${lower?.getType()}, upperEnchantments=$enchantmentCount",
            )
        }

        if (upper == null || upper.getType() == Material.AIR ||
            lower == null || lower.getType() != Material.BOOK
        ) {
            event.result = null
            inventory.setItem(RESULT_SLOT, null)
            return
        }

        val generatedBook = createGeneratedBook(upper)
        event.result = generatedBook
        // Keep the inventory result in sync as well. Paper exposes this slot
        // through both PrepareResultEvent#setResult and GrindstoneInventory.
        inventory.setItem(RESULT_SLOT, generatedBook)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onInventoryClick(event: InventoryClickEvent) {
        if (event.rawSlot != RESULT_SLOT ||
            event.view.getTopInventory().getType() != InventoryType.GRINDSTONE
        ) {
            return
        }

        val result = event.currentItem ?: return
        if (!isGeneratedResult(result)) {
            return
        }

        // Always cancel the server's default result handling. Unsupported click
        // types then become a harmless no-op instead of a possible duplication.
        event.isCancelled = true

        val player = event.whoClicked as? Player ?: return
        val inventory = event.view.getTopInventory() as? GrindstoneInventory ?: return
        val upper = inventory.getItem(UPPER_SLOT) ?: return
        val lower = inventory.getItem(LOWER_SLOT) ?: return
        val expectedResult = createGeneratedBook(upper) ?: return

        if (lower.getType() != Material.BOOK || !result.isSimilar(expectedResult)) {
            return
        }

        val output = removeMarker(result)
        val taken = when {
            event.action == InventoryAction.MOVE_TO_OTHER_INVENTORY ->
                moveToPlayerInventory(player, output)

            event.action == InventoryAction.DROP_ALL_SLOT ||
                event.action == InventoryAction.DROP_ONE_SLOT -> {
                player.getWorld().dropItemNaturally(player.getLocation(), output)
                true
            }

            event.click == ClickType.LEFT || event.click == ClickType.RIGHT ->
                moveToCursor(player, output)

            else -> false
        }

        if (taken) {
            consumeInputsAndClearResult(inventory, upper, lower)
        }
    }

    private fun createGeneratedBook(source: ItemStack): ItemStack? {
        val sourceMeta = source.getItemMeta() ?: return null
        val enchantments = sourceMeta.getEnchants()
        if (enchantments.isEmpty()) {
            return null
        }

        val result = ItemStack(Material.ENCHANTED_BOOK)
        val resultMeta = result.getItemMeta() as? EnchantmentStorageMeta ?: return null
        enchantments.forEach { (enchantment, level) ->
            resultMeta.addStoredEnchant(enchantment, level, true)
        }
        resultMeta.getPersistentDataContainer().set(
            generatedResultKey,
            PersistentDataType.BYTE,
            1.toByte(),
        )
        result.setItemMeta(resultMeta)
        return result
    }

    private fun isGeneratedResult(item: ItemStack): Boolean {
        val meta = item.getItemMeta() ?: return false
        return meta.getPersistentDataContainer().has(generatedResultKey, PersistentDataType.BYTE)
    }

    private fun removeMarker(item: ItemStack): ItemStack {
        val clean = item.clone()
        val meta = clean.getItemMeta()
        if (meta != null) {
            meta.getPersistentDataContainer().remove(generatedResultKey)
            clean.setItemMeta(meta)
        }
        return clean
    }

    private fun moveToCursor(player: Player, output: ItemStack): Boolean {
        val cursor = player.getItemOnCursor()
        if (cursor.getType() == Material.AIR) {
            player.setItemOnCursor(output)
            return true
        }

        val maxStackSize = cursor.getType().getMaxStackSize()
        if (!cursor.isSimilar(output) || cursor.getAmount() + output.getAmount() > maxStackSize) {
            return false
        }

        cursor.setAmount(cursor.getAmount() + output.getAmount())
        player.setItemOnCursor(cursor)
        return true
    }

    private fun moveToPlayerInventory(player: Player, output: ItemStack): Boolean {
        return player.getInventory().addItem(output).isEmpty()
    }

    private fun consumeInputsAndClearResult(
        inventory: GrindstoneInventory,
        upper: ItemStack,
        lower: ItemStack,
    ) {
        val strippedUpper = upper.clone()
        val upperMeta = strippedUpper.getItemMeta()
        if (upperMeta != null) {
            upperMeta.getEnchants().keys.toList().forEach(upperMeta::removeEnchant)
            strippedUpper.setItemMeta(upperMeta)
        }
        inventory.setItem(UPPER_SLOT, strippedUpper)

        if (lower.getAmount() <= 1) {
            inventory.setItem(LOWER_SLOT, null)
        } else {
            val remainingBooks = lower.clone()
            remainingBooks.setAmount(remainingBooks.getAmount() - 1)
            inventory.setItem(LOWER_SLOT, remainingBooks)
        }

        inventory.setItem(RESULT_SLOT, null)
    }
}
