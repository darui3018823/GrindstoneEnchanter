package com.daruks.grindstoneenchanter

import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemLore

/** An item that stands in for a button in a chest screen. */
internal fun icon(item: Item, name: Component, vararg lore: Component): ItemStack {
    val stack = ItemStack(item)
    stack.set(DataComponents.CUSTOM_NAME, name.copy().withStyle { it.withItalic(false) })
    stack.set(DataComponents.LORE, ItemLore(lore.map { line -> line.copy().withStyle { it.withItalic(false) } }))
    return stack
}

/** Makes a button shimmer like an enchanted item. */
internal fun ItemStack.withGlint(): ItemStack = apply { set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true) }

/** Text is chosen on the server, because vanilla clients do not have this mod's language files. */
internal fun usesJapanese(player: ServerPlayer): Boolean = player.clientInformation().language().startsWith("ja")
