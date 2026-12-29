package com.justgoatthings.startle;

import org.jspecify.annotations.Nullable;

/**
 * Transient startle state of one goat.
 *
 * <p>A startle is a short reaction (lie on the side, freeze, get up). It is deliberately not persisted: after a
 * reload the goat should just stand normally instead of waking up in the middle of a startle pose.</p>
 */
public final class GoatStartleData {
	private boolean startling;
	private long startleUntil;
	private @Nullable String startleSource;
	private boolean jumpRolledThisAirborne;
	private boolean jumpLandingPending;
	private boolean longJumpActive;
	private boolean wasOnGround;

	public boolean isStartling() {
		return this.startling;
	}

	public long getStartleUntil() {
		return this.startleUntil;
	}

	public @Nullable String getStartleSource() {
		return this.startleSource;
	}

	public void start(long until, String source) {
		this.startling = true;
		this.startleUntil = until;
		this.startleSource = source;
	}

	public void stop() {
		this.startling = false;
		this.startleUntil = 0L;
		this.startleSource = null;
	}

	public boolean isJumpRolledThisAirborne() {
		return this.jumpRolledThisAirborne;
	}

	public void setJumpRolledThisAirborne(boolean jumpRolledThisAirborne) {
		this.jumpRolledThisAirborne = jumpRolledThisAirborne;
	}

	public boolean isJumpLandingPending() {
		return this.jumpLandingPending;
	}

	public void setJumpLandingPending(boolean jumpLandingPending) {
		this.jumpLandingPending = jumpLandingPending;
	}

	public boolean isLongJumpActive() {
		return this.longJumpActive;
	}

	public void setLongJumpActive(boolean longJumpActive) {
		this.longJumpActive = longJumpActive;
	}

	public boolean wasOnGround() {
		return this.wasOnGround;
	}

	public void setWasOnGround(boolean wasOnGround) {
		this.wasOnGround = wasOnGround;
	}

	public void clearJumpState() {
		this.jumpRolledThisAirborne = false;
		this.jumpLandingPending = false;
		this.longJumpActive = false;
	}
}
