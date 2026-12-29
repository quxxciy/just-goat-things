package com.justgoatthings.herd;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Per-goat herd membership. Group id, mother flag and reform cooldown are persisted; check timers are transient.
 */
public final class GoatHerdData {
	private @Nullable UUID groupId;
	private boolean mother;
	private long reformCooldownUntil;
	private long nextHerdCheckTick;
	private long nextFightCheckTick;

	public @Nullable UUID getGroupId() {
		return this.groupId;
	}

	public void setGroupId(@Nullable UUID groupId) {
		this.groupId = groupId;
	}

	public void clearGroup() {
		this.groupId = null;
	}

	public boolean isMother() {
		return this.mother;
	}

	public void setMother(boolean mother) {
		this.mother = mother;
	}

	public long getReformCooldownUntil() {
		return this.reformCooldownUntil;
	}

	public void setReformCooldownUntil(long reformCooldownUntil) {
		this.reformCooldownUntil = reformCooldownUntil;
	}

	public long getNextHerdCheckTick() {
		return this.nextHerdCheckTick;
	}

	public void setNextHerdCheckTick(long nextHerdCheckTick) {
		this.nextHerdCheckTick = nextHerdCheckTick;
	}

	public long getNextFightCheckTick() {
		return this.nextFightCheckTick;
	}

	public void setNextFightCheckTick(long nextFightCheckTick) {
		this.nextFightCheckTick = nextFightCheckTick;
	}

	public void resetTransient() {
		this.nextHerdCheckTick = 0L;
		this.nextFightCheckTick = 0L;
	}
}
