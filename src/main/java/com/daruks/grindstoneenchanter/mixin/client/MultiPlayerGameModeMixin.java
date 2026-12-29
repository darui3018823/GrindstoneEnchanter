package com.daruks.grindstoneenchanter.mixin.client;

import com.daruks.grindstoneenchanter.client.ItemLocksBridge;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	// Locks can change while the screen is open, so send them again right before every click.
	@Inject(method = "handleContainerInput", at = @At("HEAD"))
	private void grindstoneEnchanter$sendLocks(
		int containerId, int slot, int button, ContainerInput input, Player player, CallbackInfo ci
	) {
		if (player.containerMenu.containerId == containerId) {
			ItemLocksBridge.send((MultiPlayerGameMode) (Object) this, player.containerMenu);
		}
	}
}
