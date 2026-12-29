package com.justgoatthings.forage;

import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-goat foraging/fighting bookkeeping.
 *
 * <p>Target blocks, fight participants and the block cooldown map are transient: they are rebuilt after a reload.
 * Only the fight cooldown deadline is persisted, to avoid an immediate rematch after loading.</p>
 */
public final class GoatForageData {
	private @Nullable BlockPos forageBlock;
	private long nextForageSearchTick;
	private long nextForageLickTick;
	private int forageLicksThisVisit;
	private int forageVisitLickLimit;
	private @Nullable BlockPos veinCenter;
	private int veinBlocksEaten;

	private @Nullable UUID fightRival;
	private long fightUntil;
	private long nextFightRamTick;
	private long fightCooldownUntil;
	private int fightCooldownTicks;
	private long nextConflictCheckTick;
	private long nextRandomFightCheckTick;

	private final Map<BlockPos, Long> blockCooldownUntil = new HashMap<>();
	private final Map<BlockPos, Long> veinCooldownUntil = new HashMap<>();

	public @Nullable BlockPos getForageBlock() {
		return this.forageBlock;
	}

	public void startForage(BlockPos pos, int lickLimit) {
		this.forageBlock = pos.immutable();
		this.nextForageLickTick = 0L;
		this.forageLicksThisVisit = 0;
		this.forageVisitLickLimit = Math.max(1, lickLimit);
	}

	public void clearForage() {
		this.forageBlock = null;
		this.nextForageLickTick = 0L;
		this.forageLicksThisVisit = 0;
		this.forageVisitLickLimit = 0;
	}

	public long getNextForageSearchTick() {
		return this.nextForageSearchTick;
	}

	public void setNextForageSearchTick(long nextForageSearchTick) {
		this.nextForageSearchTick = nextForageSearchTick;
	}

	public long getNextForageLickTick() {
		return this.nextForageLickTick;
	}

	public void setNextForageLickTick(long nextForageLickTick) {
		this.nextForageLickTick = nextForageLickTick;
	}

	public int getForageLicksThisVisit() {
		return this.forageLicksThisVisit;
	}

	public void incrementForageLicksThisVisit() {
		this.forageLicksThisVisit++;
	}

	public int getForageVisitLickLimit() {
		return this.forageVisitLickLimit;
	}

	/**
	 * Counts one eaten block in the current vein area. After {@code blocksPerVein} blocks the whole area is put on a
	 * personal cooldown, so the goat moves on to another vein instead of lingering.
	 *
	 * @return true if the area cooldown was started by this call
	 */
	public boolean recordVeinVisit(
		BlockPos pos,
		long now,
		double radius,
		int blocksPerVein,
		long cooldownTicks
	) {
		double radiusSqr = radius * radius;

		if (this.veinCenter == null || this.veinCenter.distSqr(pos) > radiusSqr) {
			this.veinCenter = pos.immutable();
			this.veinBlocksEaten = 0;
		}

		this.veinBlocksEaten++;

		if (this.veinBlocksEaten < Math.max(1, blocksPerVein)) {
			return false;
		}

		boolean started = false;

		if (cooldownTicks > 0) {
			if (this.veinCooldownUntil.size() >= 32) {
				this.veinCooldownUntil.clear();
			}

			this.veinCooldownUntil.put(this.veinCenter.immutable(), now + cooldownTicks);
			started = true;
		}

		this.veinCenter = null;
		this.veinBlocksEaten = 0;
		return started;
	}

	public boolean isVeinOnCooldown(BlockPos pos, long now, double radius) {
		if (this.veinCooldownUntil.isEmpty()) {
			return false;
		}

		double radiusSqr = radius * radius;

		for (var iterator = this.veinCooldownUntil.entrySet().iterator(); iterator.hasNext(); ) {
			Map.Entry<BlockPos, Long> entry = iterator.next();

			if (now >= entry.getValue()) {
				iterator.remove();
			} else if (entry.getKey().distSqr(pos) <= radiusSqr) {
				return true;
			}
		}

		return false;
	}

	public @Nullable UUID getFightRival() {
		return this.fightRival;
	}

	public boolean isFighting() {
		return this.fightRival != null;
	}

	public void startFight(UUID rival, long until, long nextRamTick, int cooldownTicks) {
		this.fightRival = rival;
		this.fightUntil = until;
		this.nextFightRamTick = nextRamTick;
		this.fightCooldownTicks = cooldownTicks;
	}

	public void clearFight() {
		this.fightRival = null;
		this.fightUntil = 0L;
		this.nextFightRamTick = 0L;
		this.fightCooldownTicks = 0;
	}

	public long getFightUntil() {
		return this.fightUntil;
	}

	public long getNextFightRamTick() {
		return this.nextFightRamTick;
	}

	public void setNextFightRamTick(long nextFightRamTick) {
		this.nextFightRamTick = nextFightRamTick;
	}

	public int getFightCooldownTicks() {
		return this.fightCooldownTicks;
	}

	public long getFightCooldownUntil() {
		return this.fightCooldownUntil;
	}

	public void setFightCooldownUntil(long fightCooldownUntil) {
		this.fightCooldownUntil = fightCooldownUntil;
	}

	public long getNextConflictCheckTick() {
		return this.nextConflictCheckTick;
	}

	public void setNextConflictCheckTick(long nextConflictCheckTick) {
		this.nextConflictCheckTick = nextConflictCheckTick;
	}

	public long getNextRandomFightCheckTick() {
		return this.nextRandomFightCheckTick;
	}

	public void setNextRandomFightCheckTick(long nextRandomFightCheckTick) {
		this.nextRandomFightCheckTick = nextRandomFightCheckTick;
	}

	public boolean isBlockOnCooldown(BlockPos pos, long now) {
		Long until = this.blockCooldownUntil.get(pos);

		if (until == null) {
			return false;
		}

		if (now >= until) {
			this.blockCooldownUntil.remove(pos);
			return false;
		}

		return true;
	}

	public void cooldownBlock(BlockPos pos, long until) {
		if (this.blockCooldownUntil.size() >= 64) {
			this.blockCooldownUntil.clear();
		}

		this.blockCooldownUntil.put(pos.immutable(), until);
	}

	public void resetTransient() {
		this.clearForage();
		this.clearFight();
		this.blockCooldownUntil.clear();
		this.veinCooldownUntil.clear();
		this.veinCenter = null;
		this.veinBlocksEaten = 0;
		this.nextForageSearchTick = 0L;
		this.nextConflictCheckTick = 0L;
		this.nextRandomFightCheckTick = 0L;
	}
}
