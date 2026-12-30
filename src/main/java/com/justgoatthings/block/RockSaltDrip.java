package com.justgoatthings.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.material.Fluids;

/**
 * Read-only helper for the rock salt dripstone restoration path. It uses the same stalactite/water geometry that the
 * vanilla cauldron uses, without modifying the cauldron branch.
 */
public final class RockSaltDrip {
	private RockSaltDrip() {
	}

	public static boolean hasWaterDripAbove(Level level, BlockPos pos) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return false;
		}

		BlockPos tip = PointedDripstoneBlock.findStalactiteTipAboveCauldron(level, pos);
		return tip != null && PointedDripstoneBlock.getCauldronFillFluidType(serverLevel, tip) == Fluids.WATER;
	}
}
