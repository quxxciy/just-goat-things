package com.justgoatthings.compat.jade;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.block.DepletedCalciteBlockEntity;
import com.justgoatthings.block.RockSaltBlock;
import com.justgoatthings.block.RockSaltBlockEntity;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.registry.ModBlocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/**
 * Computes salt-vein data on the server. The client only formats the values; it never reimplements the rain or
 * stone restore timers.
 */
public enum SaltVeinServerDataProvider implements IServerDataProvider<BlockAccessor> {
	INSTANCE;

	private static final int ROCK_SALT_MAX_SALT = RockSaltBlock.STAGE.getPossibleValues().size() - 1;
	private static final int MOUNTAIN_CALCITE_SALT = 1;
	private static final int DEPLETED_CALCITE_SALT = 0;

	@Override
	public void appendServerData(CompoundTag data, BlockAccessor accessor) {
		Block block = accessor.getBlock();

		if (block == ModBlocks.ROCK_SALT) {
			BlockState state = accessor.getBlockState();
			int stage = state.getValue(RockSaltBlock.STAGE);

			data.putInt(SaltVeinJadeData.SALT, stage);
			data.putInt(SaltVeinJadeData.MAX_SALT, ROCK_SALT_MAX_SALT);
			data.putInt(SaltVeinJadeData.REGEN_PERCENT, rockSaltRecoveryPercent(accessor, stage));
			return;
		}

		if (block == ModBlocks.MOUNTAIN_CALCITE) {
			data.putInt(SaltVeinJadeData.SALT, MOUNTAIN_CALCITE_SALT);
			data.putInt(SaltVeinJadeData.MAX_SALT, MOUNTAIN_CALCITE_SALT);
			data.putInt(SaltVeinJadeData.REGEN_PERCENT, 100);
			return;
		}

		if (block == ModBlocks.DEPLETED_CALCITE) {
			int regenPercent = 0;

			if (accessor.getBlockEntity() instanceof DepletedCalciteBlockEntity depleted) {
				regenPercent = percent(depleted.getRainExposureTicks(), depleted.getRestoreDelayTicks());
			}

			data.putInt(SaltVeinJadeData.SALT, DEPLETED_CALCITE_SALT);
			data.putInt(SaltVeinJadeData.MAX_SALT, MOUNTAIN_CALCITE_SALT);
			data.putInt(SaltVeinJadeData.REGEN_PERCENT, regenPercent);
		}
	}

	@Override
	public boolean shouldRequestData(BlockAccessor accessor) {
		Block block = accessor.getBlock();
		return block == ModBlocks.ROCK_SALT
			|| block == ModBlocks.MOUNTAIN_CALCITE
			|| block == ModBlocks.DEPLETED_CALCITE;
	}

	@Override
	public Identifier getUid() {
		return JustGoatThings.id("salt_vein");
	}

	private static int rockSaltRecoveryPercent(BlockAccessor accessor, int stage) {
		if (stage >= ROCK_SALT_MAX_SALT) {
			return 100;
		}

		if (!(accessor.getBlockEntity() instanceof RockSaltBlockEntity rockSalt)) {
			return 0;
		}

		if (rockSalt.getDripNextStageGameTime() >= 0L && rockSalt.getDripStepTicks() > 0L) {
			long start = rockSalt.getDripNextStageGameTime() - rockSalt.getDripStepTicks();
			return percent(Math.max(0L, accessor.getLevel().getGameTime() - start), rockSalt.getDripStepTicks());
		}

		if (stage == 0) {
			long since = rockSalt.getStoneSinceGameTime();

			if (since < 0L) {
				return 0;
			}

			return percent(accessor.getLevel().getGameTime() - since, JustGoatThingsConfig.stoneRestoreDelayTicks());
		}

		return percent(rockSalt.getRainExposureTicks(), JustGoatThingsConfig.rainRestoreIntervalTicks());
	}

	private static int percent(long elapsed, long total) {
		if (total <= 0) {
			return 0;
		}

		return (int)Math.max(0L, Math.min(100L, elapsed * 100L / total));
	}
}
