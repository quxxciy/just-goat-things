package com.justgoatthings.taming;

import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public final class GoatTamingData {
	public static final int STATE_NONE = 0;
	public static final int STATE_INTERESTED = 1;
	public static final int STATE_LICKING = 2;
	public static final int STATE_OFFENDED = 3;

	private boolean tamed;
	private @Nullable UUID owner;

	private int tamingState = STATE_NONE;
	private @Nullable UUID tamingPlayer;
	private @Nullable BlockPos tamingBlockPos;
	private @Nullable UUID tamingBlockSession;
	private long tamingDeadline;
	private int lickCount;
	private long nextLickTick;
	private long offendedUntil;

	// Transient follow/teleport bookkeeping. Rebuilt from scratch after a reload.
	private long nextFollowPathCheckTick;
	private long followUnreachableSince;
	private long nextTeleportAttemptTick;

	public boolean isTamed() {
		return this.tamed;
	}

	public void setTamed(boolean tamed) {
		this.tamed = tamed;
	}

	public @Nullable UUID getOwner() {
		return this.owner;
	}

	public void setOwner(@Nullable UUID owner) {
		this.owner = owner;
	}

	public int getTamingState() {
		return this.tamingState;
	}

	public void setTamingState(int tamingState) {
		this.tamingState = tamingState;
	}

	public @Nullable UUID getTamingPlayer() {
		return this.tamingPlayer;
	}

	public void setTamingPlayer(@Nullable UUID tamingPlayer) {
		this.tamingPlayer = tamingPlayer;
	}

	public @Nullable BlockPos getTamingBlockPos() {
		return this.tamingBlockPos;
	}

	public void setTamingBlockPos(@Nullable BlockPos tamingBlockPos) {
		this.tamingBlockPos = tamingBlockPos;
	}

	public @Nullable UUID getTamingBlockSession() {
		return this.tamingBlockSession;
	}

	public void setTamingBlockSession(@Nullable UUID tamingBlockSession) {
		this.tamingBlockSession = tamingBlockSession;
	}

	public long getTamingDeadline() {
		return this.tamingDeadline;
	}

	public void setTamingDeadline(long tamingDeadline) {
		this.tamingDeadline = tamingDeadline;
	}

	public int getLickCount() {
		return this.lickCount;
	}

	public void setLickCount(int lickCount) {
		this.lickCount = lickCount;
	}

	public long getNextLickTick() {
		return this.nextLickTick;
	}

	public void setNextLickTick(long nextLickTick) {
		this.nextLickTick = nextLickTick;
	}

	public long getOffendedUntil() {
		return this.offendedUntil;
	}

	public void setOffendedUntil(long offendedUntil) {
		this.offendedUntil = offendedUntil;
	}

	public void startTaming(UUID player, long deadline) {
		this.tamingState = STATE_INTERESTED;
		this.tamingPlayer = player;
		this.tamingDeadline = deadline;
		this.tamingBlockPos = null;
		this.tamingBlockSession = null;
		this.lickCount = 0;
		this.nextLickTick = 0L;
		this.offendedUntil = 0L;
	}

	public void startLicking(BlockPos blockPos, UUID session, long nextLickTick) {
		this.tamingState = STATE_LICKING;
		this.tamingBlockPos = blockPos;
		this.tamingBlockSession = session;
		this.tamingDeadline = 0L;
		this.lickCount = 0;
		this.nextLickTick = nextLickTick;
		this.offendedUntil = 0L;
	}

	public void startOffended(long until) {
		this.tamingState = STATE_OFFENDED;
		this.tamingDeadline = 0L;
		this.tamingBlockPos = null;
		this.tamingBlockSession = null;
		this.lickCount = 0;
		this.nextLickTick = 0L;
		this.offendedUntil = until;
	}

	public void clearActiveTaming() {
		this.tamingState = STATE_NONE;
		this.tamingPlayer = null;
		this.tamingDeadline = 0L;
		this.tamingBlockPos = null;
		this.tamingBlockSession = null;
		this.lickCount = 0;
		this.nextLickTick = 0L;
		this.offendedUntil = 0L;
	}

	public void markTamed(UUID owner) {
		this.tamed = true;
		this.owner = owner;
		this.clearActiveTaming();
		this.resetFollowTracking();
	}

	public long getNextFollowPathCheckTick() {
		return this.nextFollowPathCheckTick;
	}

	public void setNextFollowPathCheckTick(long nextFollowPathCheckTick) {
		this.nextFollowPathCheckTick = nextFollowPathCheckTick;
	}

	public long getFollowUnreachableSince() {
		return this.followUnreachableSince;
	}

	public void setFollowUnreachableSince(long followUnreachableSince) {
		this.followUnreachableSince = followUnreachableSince;
	}

	public long getNextTeleportAttemptTick() {
		return this.nextTeleportAttemptTick;
	}

	public void setNextTeleportAttemptTick(long nextTeleportAttemptTick) {
		this.nextTeleportAttemptTick = nextTeleportAttemptTick;
	}

	public void resetFollowTracking() {
		this.nextFollowPathCheckTick = 0L;
		this.followUnreachableSince = 0L;
		this.nextTeleportAttemptTick = 0L;
	}
}
