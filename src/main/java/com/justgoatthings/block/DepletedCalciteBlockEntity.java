package com.justgoatthings.block;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.registry.ModBlockEntities;
import com.justgoatthings.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class DepletedCalciteBlockEntity extends BlockEntity {
	private static final String RAIN_EXPOSURE_TAG = "RainExposureTicks";
	private static final String RESTORE_DELAY_TAG = "RestoreDelayTicks";

	private long rainExposureTicks;
	private long restoreDelayTicks;

	public DepletedCalciteBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.DEPLETED_CALCITE.get(), pos, state);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, DepletedCalciteBlockEntity depleted) {
		if (level.isClientSide()) {
			return;
		}

		if (depleted.restoreDelayTicks <= 0L) {
			depleted.restoreDelayTicks = level.getRandom().nextIntBetweenInclusive(
				JustGoatThingsConfig.calciteRestoreMinTicks(),
				JustGoatThingsConfig.calciteRestoreMaxTicks()
			);
			depleted.setChanged();
		}

		if (level.precipitationAt(pos.above()) == Biome.Precipitation.NONE) {
			return;
		}

		depleted.rainExposureTicks++;

		if (depleted.rainExposureTicks >= depleted.restoreDelayTicks) {
			level.setBlock(pos, ModBlocks.MOUNTAIN_CALCITE.get().defaultBlockState(), 3);
			return;
		}

		if (depleted.rainExposureTicks % 20L == 0L) {
			depleted.setChanged();
		}
	}

	public long getRainExposureTicks() {
		return this.rainExposureTicks;
	}

	public long getRestoreDelayTicks() {
		return this.restoreDelayTicks;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putLong(RAIN_EXPOSURE_TAG, this.rainExposureTicks);
		output.putLong(RESTORE_DELAY_TAG, this.restoreDelayTicks);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.rainExposureTicks = input.getLongOr(RAIN_EXPOSURE_TAG, 0L);
		this.restoreDelayTicks = input.getLongOr(RESTORE_DELAY_TAG, 0L);
	}
}
