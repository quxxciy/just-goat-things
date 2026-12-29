package com.justgoatthings.patience;

import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-goat patience state. The current progress and pair cooldowns are persisted; timers are transient.
 */
public final class GoatPatienceData {
	private int patienceTicks;
	private int deadlineTicks;
	private @Nullable UUID trackedPlayer;
	private final Map<UUID, Long> cooldownUntil = new HashMap<>();
	private long nextCheckTick;
	private long nextAlertSoundTick;

	public int getPatienceTicks() {
		return this.patienceTicks;
	}

	public void setPatienceTicks(int patienceTicks) {
		this.patienceTicks = patienceTicks;
	}

	public int getDeadlineTicks() {
		return this.deadlineTicks;
	}

	public void setDeadlineTicks(int deadlineTicks) {
		this.deadlineTicks = deadlineTicks;
	}

	public @Nullable UUID getTrackedPlayer() {
		return this.trackedPlayer;
	}

	public void setTrackedPlayer(@Nullable UUID trackedPlayer) {
		this.trackedPlayer = trackedPlayer;
	}

	public long getNextCheckTick() {
		return this.nextCheckTick;
	}

	public void setNextCheckTick(long nextCheckTick) {
		this.nextCheckTick = nextCheckTick;
	}

	public long getNextAlertSoundTick() {
		return this.nextAlertSoundTick;
	}

	public void setNextAlertSoundTick(long nextAlertSoundTick) {
		this.nextAlertSoundTick = nextAlertSoundTick;
	}

	public Map<UUID, Long> getCooldowns() {
		return this.cooldownUntil;
	}

	public boolean isOnCooldown(UUID player, long now) {
		Long until = this.cooldownUntil.get(player);

		if (until == null) {
			return false;
		}

		if (now >= until) {
			this.cooldownUntil.remove(player);
			return false;
		}

		return true;
	}

	public void setCooldown(UUID player, long until) {
		this.cooldownUntil.put(player, until);
	}

	public void pruneCooldowns(long now) {
		this.cooldownUntil.entrySet().removeIf(entry -> now >= entry.getValue());
	}

	public void reset() {
		this.patienceTicks = 0;
		this.deadlineTicks = 0;
		this.trackedPlayer = null;
		this.nextCheckTick = 0L;
		this.nextAlertSoundTick = 0L;
	}

	public void resetTransient() {
		this.nextCheckTick = 0L;
		this.nextAlertSoundTick = 0L;
	}
}
