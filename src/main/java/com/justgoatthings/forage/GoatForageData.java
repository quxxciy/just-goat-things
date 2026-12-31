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
	private int snowDugThisVisit;
	private long selfBuriedJumpUntil;

	private @Nullable UUID fightRival;
	private boolean patienceStrike;
	private boolean sprintStrike;
	private boolean leashedStrike;
	private boolean offendedStrike;
	private boolean traderStrike;
	private boolean brawlFight;
	private boolean ignorePlayerProtection;
	private long fightUntil;
	private long nextFightRamTick;
	private long fightCooldownUntil;
	private int fightCooldownTicks;
	private long nextConflictCheckTick;
	private long nextRandomFightCheckTick;
	private long nextSprintCheckTick;
	private long nextTraderAggroCheckTick;

	private final Map<BlockPos, Long> blockCooldownUntil = new HashMap<>();

	public @Nullable BlockPos getForageBlock() {
		return this.forageBlock;
	}

	public void startForage(BlockPos pos, int lickLimit) {
		this.forageBlock = pos.immutable();
		this.nextForageLickTick = 0L;
		this.forageLicksThisVisit = 0;
		this.forageVisitLickLimit = Math.max(1, lickLimit);
		this.snowDugThisVisit = 0;
	}

	public void clearForage() {
		this.forageBlock = null;
		this.nextForageLickTick = 0L;
		this.forageLicksThisVisit = 0;
		this.forageVisitLickLimit = 0;
		this.snowDugThisVisit = 0;
	}

	public int getSnowDugThisVisit() {
		return this.snowDugThisVisit;
	}

	public void incrementSnowDugThisVisit() {
		this.snowDugThisVisit++;
	}

	public boolean isSelfBuriedJumpActive(long now) {
		return now < this.selfBuriedJumpUntil;
	}

	public void setSelfBuriedJumpUntil(long selfBuriedJumpUntil) {
		this.selfBuriedJumpUntil = selfBuriedJumpUntil;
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

	public @Nullable UUID getFightRival() {
		return this.fightRival;
	}

	public boolean isFighting() {
		return this.fightRival != null;
	}

	public void startFight(UUID rival, long until, long nextRamTick, int cooldownTicks) {
		this.fightRival = rival;
		this.patienceStrike = false;
		this.sprintStrike = false;
		this.leashedStrike = false;
		this.offendedStrike = false;
		this.traderStrike = false;
		this.brawlFight = false;
		this.ignorePlayerProtection = false;
		this.fightUntil = until;
		this.nextFightRamTick = nextRamTick;
		this.fightCooldownTicks = cooldownTicks;
	}

	public void clearFight() {
		this.fightRival = null;
		this.patienceStrike = false;
		this.sprintStrike = false;
		this.leashedStrike = false;
		this.offendedStrike = false;
		this.traderStrike = false;
		this.brawlFight = false;
		this.ignorePlayerProtection = false;
		this.fightUntil = 0L;
		this.nextFightRamTick = 0L;
		this.fightCooldownTicks = 0;
	}

	public boolean isPatienceStrike() {
		return this.patienceStrike;
	}

	public void setPatienceStrike(boolean patienceStrike) {
		this.patienceStrike = patienceStrike;
	}

	public boolean isSprintStrike() {
		return this.sprintStrike;
	}

	public void setSprintStrike(boolean sprintStrike) {
		this.sprintStrike = sprintStrike;
	}

	public boolean isLeashedStrike() {
		return this.leashedStrike;
	}

	public void setLeashedStrike(boolean leashedStrike) {
		this.leashedStrike = leashedStrike;
	}

	public boolean isTraderStrike() {
		return this.traderStrike;
	}

	public void setTraderStrike(boolean traderStrike) {
		this.traderStrike = traderStrike;
	}

	public boolean isOffendedStrike() {
		return this.offendedStrike;
	}

	public void setOffendedStrike(boolean offendedStrike) {
		this.offendedStrike = offendedStrike;
	}

	public boolean isBrawlFight() {
		return this.brawlFight;
	}

	public void setBrawlFight(boolean brawlFight) {
		this.brawlFight = brawlFight;
	}

	public boolean isIgnorePlayerProtection() {
		return this.ignorePlayerProtection;
	}

	public void setIgnorePlayerProtection(boolean ignorePlayerProtection) {
		this.ignorePlayerProtection = ignorePlayerProtection;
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

	public long getNextSprintCheckTick() {
		return this.nextSprintCheckTick;
	}

	public void setNextSprintCheckTick(long nextSprintCheckTick) {
		this.nextSprintCheckTick = nextSprintCheckTick;
	}

	public long getNextTraderAggroCheckTick() {
		return this.nextTraderAggroCheckTick;
	}

	public void setNextTraderAggroCheckTick(long nextTraderAggroCheckTick) {
		this.nextTraderAggroCheckTick = nextTraderAggroCheckTick;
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
		this.nextForageSearchTick = 0L;
		this.nextConflictCheckTick = 0L;
		this.nextRandomFightCheckTick = 0L;
		this.nextSprintCheckTick = 0L;
		this.nextTraderAggroCheckTick = 0L;
		this.selfBuriedJumpUntil = 0L;
	}
}
