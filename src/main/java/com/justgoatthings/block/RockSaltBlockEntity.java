package com.justgoatthings.block;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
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
	private static final String DRIP_NEXT_STAGE_TAG = "DripNextStage";
	private static final String DRIP_STEP_TICKS_TAG = "DripStepTicks";
	private static final String DRIP_STEP_START_TAG = "DripStepStart";
	private static final String TAMING_SESSION_TAG = "TamingSession";

	private long rainExposureTicks;
	private long stoneSinceGameTime = -1L;
	private long dripNextStageGameTime = -1L;
	private long dripStepTicks;
	private long dripStepStartGameTime;
	private @Nullable UUID tamingSession;

	public RockSaltBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.ROCK_SALT.get(), pos, state);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, RockSaltBlockEntity rockSalt) {
		if (level.isClientSide()) {
			return;
		}

		long now = level.getGameTime();
		int stage = state.getValue(RockSaltBlock.STAGE);

		// Dripstone water path: the vanilla dripstone mixin starts this timer when a water drip would otherwise fall
		// into a cauldron. A cheap once-per-second probe starts it as soon as dripping water conditions exist,
		// advances it only while those conditions remain, and pauses it (keeping the remaining time) when the
		// stalactite/water is removed or the drip path is blocked.
		if (stage < 4 && Math.floorMod(now + pos.asLong(), 20L) == 0L) {
			if (RockSaltDrip.hasWaterDripAbove(level, pos)) {
				if (rockSalt.dripNextStageGameTime < 0L) {
					rockSalt.startDripRestore(now, level.getRandom());
				} else if (now >= rockSalt.dripNextStageGameTime) {
					int nextStage = stage + 1;
					level.setBlock(pos, state.setValue(RockSaltBlock.STAGE, nextStage), 3);
					rockSalt.stoneSinceGameTime = -1L;
					rockSalt.rainExposureTicks = 0L;

					if (nextStage < 4) {
						rockSalt.dripStepTicks = rollDripStepTicks(level.getRandom());
						rockSalt.dripStepStartGameTime = now;
						rockSalt.dripNextStageGameTime = now + rockSalt.dripStepTicks;
					} else {
						rockSalt.dripStepTicks = 0L;
						rockSalt.dripStepStartGameTime = 0L;
						rockSalt.dripNextStageGameTime = -1L;
					}

					rockSalt.setChanged();
					return;
				}
			} else if (rockSalt.dripNextStageGameTime >= 0L) {
				// Keep the remaining time by moving the deadline and step start forward by one probe interval.
				rockSalt.dripNextStageGameTime += 20L;
				rockSalt.dripStepStartGameTime += 20L;
				rockSalt.setChanged();
			}
		}

		if (stage >= 4) {
			boolean changed = false;

			if (rockSalt.rainExposureTicks != 0L) {
				rockSalt.rainExposureTicks = 0L;
				changed = true;
			}

			if (rockSalt.dripNextStageGameTime >= 0L) {
				rockSalt.dripNextStageGameTime = -1L;
				rockSalt.dripStepTicks = 0L;
				rockSalt.dripStepStartGameTime = 0L;
				changed = true;
			}

			if (changed) {
				rockSalt.setChanged();
			}

			return;
		}

		if (stage == 0) {
			if (rockSalt.stoneSinceGameTime < 0L) {
				rockSalt.startStoneTimer(now);
			}

			if (now - rockSalt.stoneSinceGameTime >= JustGoatThingsConfig.stoneRestoreDelayTicks()) {
				level.setBlock(pos, state.setValue(RockSaltBlock.STAGE, 4), 3);
				rockSalt.stoneSinceGameTime = -1L;
				rockSalt.rainExposureTicks = 0L;
				rockSalt.dripNextStageGameTime = -1L;
				rockSalt.dripStepTicks = 0L;
				rockSalt.dripStepStartGameTime = 0L;
				rockSalt.setChanged();
			}

			return;
		}

		if (rockSalt.stoneSinceGameTime != -1L) {
			rockSalt.stoneSinceGameTime = -1L;
			rockSalt.setChanged();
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

	/**
	 * Starts (or keeps) the dripstone restoration cycle. The first water drip starts a cycle of four stage steps; each
	 * step waits a random interval between {@code dripRestoreMinTicks / 4} and {@code dripRestoreMaxTicks / 4} ticks.
	 */
	public void startDripRestore(long now, RandomSource random) {
		if (this.dripNextStageGameTime >= 0L) {
			return;
		}

		if (this.getBlockState().getValue(RockSaltBlock.STAGE) >= 4) {
			return;
		}

		this.dripStepTicks = rollDripStepTicks(random);
		this.dripStepStartGameTime = now;
		this.dripNextStageGameTime = now + this.dripStepTicks;
		this.setChanged();
	}

	private static int rollDripStepTicks(RandomSource random) {
		int stepMin = Math.max(1, JustGoatThingsConfig.dripRestoreMinTicks() / 4);
		int stepMax = Math.max(stepMin, JustGoatThingsConfig.dripRestoreMaxTicks() / 4);
		return random.nextIntBetweenInclusive(stepMin, stepMax);
	}

	public long getRainExposureTicks() {
		return this.rainExposureTicks;
	}

	public long getStoneSinceGameTime() {
		return this.stoneSinceGameTime;
	}

	public long getDripNextStageGameTime() {
		return this.dripNextStageGameTime;
	}

	public long getDripStepTicks() {
		return this.dripStepTicks;
	}

	public long getDripStepStartGameTime() {
		return this.dripStepStartGameTime;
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
		output.putLong(DRIP_NEXT_STAGE_TAG, this.dripNextStageGameTime);
		output.putLong(DRIP_STEP_TICKS_TAG, this.dripStepTicks);
		output.putLong(DRIP_STEP_START_TAG, this.dripStepStartGameTime);

		if (this.tamingSession != null) {
			output.putString(TAMING_SESSION_TAG, this.tamingSession.toString());
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.rainExposureTicks = input.getLongOr(RAIN_EXPOSURE_TAG, 0L);
		this.stoneSinceGameTime = input.getLongOr(STONE_SINCE_TAG, -1L);
		this.dripNextStageGameTime = input.getLongOr(DRIP_NEXT_STAGE_TAG, -1L);
		this.dripStepTicks = input.getLongOr(DRIP_STEP_TICKS_TAG, 0L);
		this.dripStepStartGameTime = input.getLongOr(DRIP_STEP_START_TAG, 0L);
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
