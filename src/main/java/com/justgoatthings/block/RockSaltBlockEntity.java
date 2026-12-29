package com.justgoatthings.block;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public class RockSaltBlockEntity extends BlockEntity {
	private static final String RAIN_EXPOSURE_TAG = "RainExposureTicks";
	private static final String STONE_SINCE_TAG = "StoneSince";
	private static final String TAMING_SESSION_TAG = "TamingSession";

	private long rainExposureTicks;
	private long stoneSinceGameTime = -1L;
	private @Nullable UUID tamingSession;

	public RockSaltBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.ROCK_SALT, pos, state);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, RockSaltBlockEntity rockSalt) {
		if (level.isClientSide()) {
			return;
		}

		long now = level.getGameTime();
		int stage = state.getValue(RockSaltBlock.STAGE);

		if (stage == 0) {
			if (rockSalt.stoneSinceGameTime < 0L) {
				rockSalt.startStoneTimer(now);
			}

			if (now - rockSalt.stoneSinceGameTime >= JustGoatThingsConfig.stoneRestoreDelayTicks()) {
				level.setBlock(pos, state.setValue(RockSaltBlock.STAGE, 4), 3);
				rockSalt.stoneSinceGameTime = -1L;
				rockSalt.rainExposureTicks = 0L;
				rockSalt.setChanged();
			}

			return;
		}

		if (rockSalt.stoneSinceGameTime != -1L) {
			rockSalt.stoneSinceGameTime = -1L;
			rockSalt.setChanged();
		}

		if (stage >= 4) {
			if (rockSalt.rainExposureTicks != 0L) {
				rockSalt.rainExposureTicks = 0L;
				rockSalt.setChanged();
			}

			return;
		}

		if (level.precipitationAt(pos.above()) == Biome.Precipitation.NONE) {
			return;
		}

		rockSalt.rainExposureTicks++;

		if (rockSalt.rainExposureTicks >= JustGoatThingsConfig.rainRestoreIntervalTicks()) {
			level.setBlock(pos, state.setValue(RockSaltBlock.STAGE, stage + 1), 3);
			rockSalt.rainExposureTicks = 0L;
			rockSalt.setChanged();
		} else if (rockSalt.rainExposureTicks % 20L == 0L) {
			rockSalt.setChanged();
		}
	}

	public long getRainExposureTicks() {
		return this.rainExposureTicks;
	}

	public long getStoneSinceGameTime() {
		return this.stoneSinceGameTime;
	}

	public @Nullable UUID getTamingSessionId() {
		return this.tamingSession;
	}

	public void setTamingSessionId(@Nullable UUID tamingSession) {
		this.tamingSession = tamingSession;
		this.setChanged();
	}

	public void startStoneTimer(long gameTime) {
		this.stoneSinceGameTime = gameTime;
		this.rainExposureTicks = 0L;
		this.setChanged();
	}

	public void clearStoneTimer() {
		if (this.stoneSinceGameTime != -1L) {
			this.stoneSinceGameTime = -1L;
			this.setChanged();
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putLong(RAIN_EXPOSURE_TAG, this.rainExposureTicks);
		output.putLong(STONE_SINCE_TAG, this.stoneSinceGameTime);

		if (this.tamingSession != null) {
			output.putString(TAMING_SESSION_TAG, this.tamingSession.toString());
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.rainExposureTicks = input.getLongOr(RAIN_EXPOSURE_TAG, 0L);
		this.stoneSinceGameTime = input.getLongOr(STONE_SINCE_TAG, -1L);
		this.tamingSession = input.getString(TAMING_SESSION_TAG)
			.map(value -> {
				try {
					return UUID.fromString(value);
				} catch (IllegalArgumentException e) {
					return null;
				}
			})
			.orElse(null);
	}
}
