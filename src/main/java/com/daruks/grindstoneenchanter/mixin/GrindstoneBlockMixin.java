package com.daruks.grindstoneenchanter.mixin;

import com.daruks.grindstoneenchanter.BulkGrindMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneBlock.class)
public abstract class GrindstoneBlockMixin {
	// Vanilla only gets here while sneaking when both hands are empty.
	@Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
	private void grindstoneEnchanter$openBulkGrind(
		BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
		CallbackInfoReturnable<InteractionResult> cir
	) {
		if (!player.isSecondaryUseActive()) {
			return;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			BulkGrindMenu.open(serverPlayer, pos);
		}
		cir.setReturnValue(InteractionResult.SUCCESS);
	}
}
