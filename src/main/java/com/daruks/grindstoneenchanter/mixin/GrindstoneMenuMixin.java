package com.daruks.grindstoneenchanter.mixin;

import com.daruks.grindstoneenchanter.GrindstoneBookExtraction;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {
	// Every constructor; wrapSlots ignores slots that are already wrapped.
	@Inject(method = "<init>*", at = @At("TAIL"))
	private void grindstoneEnchanter$wrapSlots(CallbackInfo ci) {
		GrindstoneBookExtraction.wrapSlots((GrindstoneMenu) (Object) this);
	}

	@Inject(method = "slotsChanged", at = @At("TAIL"))
	private void grindstoneEnchanter$afterSlotsChanged(Container container, CallbackInfo ci) {
		GrindstoneBookExtraction.afterSlotsChanged((GrindstoneMenu) (Object) this, container);
	}
}
