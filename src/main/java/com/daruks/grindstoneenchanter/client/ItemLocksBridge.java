package com.daruks.grindstoneenchanter.client;

import com.daruks.grindstoneenchanter.BulkGrindMenu;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

/**
 * Tells the server which slots are locked by the client-only ItemLocks mod, so that the bulk buttons skip them.
 * It uses the vanilla menu button packet, which servers without this mod ignore.
 */
public final class ItemLocksBridge {
	private static final Logger LOGGER = LoggerFactory.getLogger("grindstoneenchanter");
	private static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("ktnilcks");
	private static final Method IS_LOCKED_SLOT = INSTALLED ? findMethod() : null;
	private static boolean warned;

	private ItemLocksBridge() {
	}

	public static void send(MultiPlayerGameMode gameMode, AbstractContainerMenu menu) {
		if (!INSTALLED || !BulkGrindMenu.isBulkGrindScreen(menu)) {
			return;
		}
		long locked = 0;
		for (int index = 0; index < BulkGrindMenu.PLAYER_SLOTS; index++) {
			if (isLocked(menu.getSlot(BulkGrindMenu.FIRST_PLAYER_SLOT + index))) {
				locked |= 1L << index;
			}
		}
		for (int id : BulkGrindMenu.encodeLocks(locked)) {
			gameMode.handleInventoryButtonClick(menu.containerId, id);
		}
	}

	/** If ItemLocks cannot be asked, every slot counts as locked: moving too little is safer than too much. */
	private static boolean isLocked(Slot slot) {
		if (IS_LOCKED_SLOT != null) {
			try {
				return (boolean) IS_LOCKED_SLOT.invoke(null, slot);
			} catch (ReflectiveOperationException e) {
				warn(e);
			}
		}
		return true;
	}

	private static Method findMethod() {
		try {
			return Class.forName("com.kirdow.itemlocks.api.ItemLocksApi").getMethod("isLockedSlot", Slot.class);
		} catch (ReflectiveOperationException | LinkageError e) {
			warn(e);
			return null;
		}
	}

	private static void warn(Throwable e) {
		if (!warned) {
			warned = true;
			LOGGER.warn("Cannot read ItemLocks, so the bulk grindstone buttons treat every slot as locked", e);
		}
	}
}
