package com.daruks.grindstoneenchanter.mixin;

import com.daruks.grindstoneenchanter.BulkGrindMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
	// Vanilla skips the block while sneaking with an item in either hand, so this has to run before that check.
	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void grindstoneEnchanter$openBulkGrind(
		ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit,
		CallbackInfoReturnable<InteractionResult> cir
	) {
		if (player.isSpectator() || !player.isSecondaryUseActive()
			|| !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof GrindstoneBlock)) {
			return;
		}
		// The client also sends the off hand, and repeats while the button is held.
		if (!(player.containerMenu instanceof BulkGrindMenu)) {
			BulkGrindMenu.open(player, hit.getBlockPos());
		}
		cir.setReturnValue(InteractionResult.SUCCESS);
	}

	// A vanilla client does not know the click opened a screen and goes on to use the held item
	// (throwing a pearl, putting on armor). Ignore that and undo what the client predicted.
	@Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
	private void grindstoneEnchanter$keepHeldItem(
		ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
		CallbackInfoReturnable<InteractionResult> cir
	) {
		if (player.containerMenu instanceof BulkGrindMenu) {
			player.inventoryMenu.sendAllDataToRemote();
			player.containerMenu.sendAllDataToRemote();
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
