package com.daruks.grindstoneenchanter.mixin;

import com.daruks.grindstoneenchanter.GrindstoneBookExtraction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
	// GrindstoneMenu inherits clicked, so it has to be hooked here.
	@Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
	private void grindstoneEnchanter$chooseEnchantments(
		int slot, int button, ContainerInput input, Player player, CallbackInfo ci
	) {
		if ((Object) this instanceof GrindstoneMenu grindstone
			&& GrindstoneBookExtraction.onClicked(grindstone, slot, button, input, player)) {
			ci.cancel();
		}
	}
}
