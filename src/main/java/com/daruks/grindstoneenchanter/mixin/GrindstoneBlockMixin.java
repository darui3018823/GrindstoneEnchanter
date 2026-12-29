package com.daruks.grindstoneenchanter.mixin;

import com.daruks.grindstoneenchanter.AutoGrindContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

// This is how vanilla lets hoppers feed a block without a block entity, such as the composter.
@Mixin(GrindstoneBlock.class)
public abstract class GrindstoneBlockMixin implements WorldlyContainerHolder {
	@Override
	public WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
		return AutoGrindContainer.create(level, pos);
	}
}
