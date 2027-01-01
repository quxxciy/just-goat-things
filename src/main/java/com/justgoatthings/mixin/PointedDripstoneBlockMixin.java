package com.justgoatthings.mixin;

import com.justgoatthings.block.RockSaltBlockEntity;
import com.justgoatthings.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Adds a second, purely additive destination for dripping water: if the vanilla cauldron search finds nothing, a
 * {@code justgoatthings:rock_salt} block below the stalactite receives one drip instead. The original cauldron branch
 * is still called first and left untouched, so vanilla cauldron farms behave exactly as before.
 */
@Mixin(PointedDripstoneBlock.class)
public abstract class PointedDripstoneBlockMixin {
	@Shadow
	private static @Nullable BlockPos findFillableCauldronBelowStalactiteTip(
		Level level,
		BlockPos stalactiteTipPos,
		Fluid fluid
	) {
		throw new AssertionError();
	}

	@Shadow
	private static boolean canDripThrough(BlockGetter level, BlockPos pos, BlockState state) {
		throw new AssertionError();
	}

	@Redirect(
		method = "maybeTransferFluid",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/PointedDripstoneBlock;findFillableCauldronBelowStalactiteTip(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/Fluid;)Lnet/minecraft/core/BlockPos;"
		)
	)
	private static @Nullable BlockPos jgt$dripSaltOrCauldron(Level level, BlockPos stalactiteTipPos, Fluid fluid) {
		BlockPos cauldronPos = findFillableCauldronBelowStalactiteTip(level, stalactiteTipPos, fluid);

		if (cauldronPos != null) {
			return cauldronPos;
		}

		if (fluid != Fluids.WATER || !(level instanceof ServerLevel serverLevel)) {
			return null;
		}

		BlockPos saltPos = jgt$findRockSaltBelow(level, stalactiteTipPos);

		if (saltPos != null && level.getBlockEntity(saltPos) instanceof RockSaltBlockEntity rockSalt) {
			rockSalt.startDripRestore(serverLevel.getGameTime(), serverLevel.getRandom());
			serverLevel.levelEvent(1504, stalactiteTipPos, 0);
		}

		return null;
	}

	@Unique
	private static @Nullable BlockPos jgt$findRockSaltBelow(Level level, BlockPos stalactiteTipPos) {
		BlockPos.MutableBlockPos cursor = stalactiteTipPos.mutable();

		for (int i = 1; i < 11; i++) {
			cursor.move(Direction.DOWN);
			BlockState state = level.getBlockState(cursor);

			if (state.is(ModBlocks.ROCK_SALT.get())) {
				return cursor.immutable();
			}

			if (level.isOutsideBuildHeight(cursor.getY()) || !canDripThrough(level, cursor, state)) {
				return null;
			}
		}

		return null;
	}
}
