package com.justgoatthings.taming;

import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public final class GoatTamingData {
	public static final int STATE_NONE = 0;
	public static final int STATE_INTERESTED = 1;
	public static final int STATE_LICKING = 2;
	public static final int STATE_OFFENDED = 3;

	public static final int TAMED_STATE_WANDER = 0;
	public static final int TAMED_STATE_FOLLOW_DISTANCE = 1;
	public static final int TAMED_STATE_FOLLOW_PUSH = 2;
	/** Wander with a self-directed climbing goal; entered by mood or set manually. */
	public static final int TAMED_STATE_CLIMB_WANDER = 3;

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

	private int tamedState = TAMED_STATE_FOLLOW_DISTANCE;
	private long followUntil;

	// Transient follow/teleport/mood bookkeeping. Rebuilt from scratch after a reload.
	private long nextFollowPathCheckTick;
	private long followUnreachableSince;
	private long nextTeleportAttemptTick;
	private long nextPushMoodCheckTick;
	private long nextClimbMoodCheckTick;
	private long nextLeashedRamCheckTick;
	private long nextWanderLimitTick;
	private long nextFollowClimbPlanTick;
	private int wildLeashPhase;
	private long wildLeashPhaseEndTick;
	private long wildLeashPlayerLaunchTick;
	private boolean wildLeashPlayerLaunched;
	private @Nullable UUID wildLeashPlayer;
	private boolean followJumpInProgress;
	private long followJumpCooldownUntil;
	private @Nullable BlockPos followJumpStart;
	private long followJumpStartUntil;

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
		this.tamedState = TAMED_STATE_FOLLOW_DISTANCE;
		this.followUntil = 0L;
	}

	public int getTamedState() {
		return this.tamedState;
	}

	public void setTamedState(int tamedState) {
		this.tamedState = tamedState;
	}

	public long getFollowUntil() {
		return this.followUntil;
	}

	public void setFollowUntil(long followUntil) {
		this.followUntil = followUntil;
	}

	public boolean isFollowPush() {
		return this.tamedState == TAMED_STATE_FOLLOW_PUSH;
	}

	public boolean isFollowingOwner() {
		return this.tamedState == TAMED_STATE_FOLLOW_DISTANCE
			|| this.tamedState == TAMED_STATE_FOLLOW_PUSH;
	}

	public void startFollowDistance(long now, int durationTicks) {
		this.tamedState = TAMED_STATE_FOLLOW_DISTANCE;
		this.followUntil = now + durationTicks;
	}

	public void startPush() {
		this.tamedState = TAMED_STATE_FOLLOW_PUSH;
		this.followUntil = 0L;
	}

	public void startWander() {
		this.tamedState = TAMED_STATE_WANDER;
		this.followUntil = 0L;
	}

	public void startClimbWander() {
		this.tamedState = TAMED_STATE_CLIMB_WANDER;
		this.followUntil = 0L;
		this.resetFollowTracking();
	}

	public long getNextPushMoodCheckTick() {
		return this.nextPushMoodCheckTick;
	}

	public void setNextPushMoodCheckTick(long nextPushMoodCheckTick) {
		this.nextPushMoodCheckTick = nextPushMoodCheckTick;
	}

	public long getNextClimbMoodCheckTick() {
		return this.nextClimbMoodCheckTick;
	}

	public void setNextClimbMoodCheckTick(long nextClimbMoodCheckTick) {
		this.nextClimbMoodCheckTick = nextClimbMoodCheckTick;
	}

	public long getNextLeashedRamCheckTick() {
		return this.nextLeashedRamCheckTick;
	}

	public void setNextLeashedRamCheckTick(long nextLeashedRamCheckTick) {
		this.nextLeashedRamCheckTick = nextLeashedRamCheckTick;
	}

	public long getNextWanderLimitTick() {
		return this.nextWanderLimitTick;
	}

	public void setNextWanderLimitTick(long nextWanderLimitTick) {
		this.nextWanderLimitTick = nextWanderLimitTick;
	}

	public int getWildLeashPhase() {
		return this.wildLeashPhase;
	}

	public void setWildLeashPhase(int wildLeashPhase) {
		this.wildLeashPhase = wildLeashPhase;
	}

	public long getWildLeashPhaseEndTick() {
		return this.wildLeashPhaseEndTick;
	}

	public void setWildLeashPhaseEndTick(long wildLeashPhaseEndTick) {
		this.wildLeashPhaseEndTick = wildLeashPhaseEndTick;
	}

	public long getWildLeashPlayerLaunchTick() {
		return this.wildLeashPlayerLaunchTick;
	}

	public void setWildLeashPlayerLaunchTick(long wildLeashPlayerLaunchTick) {
		this.wildLeashPlayerLaunchTick = wildLeashPlayerLaunchTick;
	}

	public boolean isWildLeashPlayerLaunched() {
		return this.wildLeashPlayerLaunched;
	}

	public void setWildLeashPlayerLaunched(boolean wildLeashPlayerLaunched) {
		this.wildLeashPlayerLaunched = wildLeashPlayerLaunched;
	}

	public @Nullable UUID getWildLeashPlayer() {
		return this.wildLeashPlayer;
	}

	public void setWildLeashPlayer(@Nullable UUID wildLeashPlayer) {
		this.wildLeashPlayer = wildLeashPlayer;
	}

	public void clearWildLeash() {
		this.wildLeashPhase = 0;
		this.wildLeashPhaseEndTick = 0L;
		this.wildLeashPlayerLaunchTick = 0L;
		this.wildLeashPlayerLaunched = false;
		this.wildLeashPlayer = null;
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

	public long getNextFollowClimbPlanTick() {
		return this.nextFollowClimbPlanTick;
	}

	public void setNextFollowClimbPlanTick(long nextFollowClimbPlanTick) {
		this.nextFollowClimbPlanTick = nextFollowClimbPlanTick;
	}

	public boolean isFollowJumpInProgress() {
		return this.followJumpInProgress;
	}

	public void setFollowJumpInProgress(boolean followJumpInProgress) {
		this.followJumpInProgress = followJumpInProgress;
	}

	public long getFollowJumpCooldownUntil() {
		return this.followJumpCooldownUntil;
	}

	public void setFollowJumpCooldownUntil(long followJumpCooldownUntil) {
		this.followJumpCooldownUntil = followJumpCooldownUntil;
	}

	public @Nullable BlockPos getFollowJumpStart() {
		return this.followJumpStart;
	}

	public void setFollowJumpStart(@Nullable BlockPos followJumpStart) {
		this.followJumpStart = followJumpStart;
	}

	public long getFollowJumpStartUntil() {
		return this.followJumpStartUntil;
	}

	public void setFollowJumpStartUntil(long followJumpStartUntil) {
		this.followJumpStartUntil = followJumpStartUntil;
	}

	public void resetFollowTracking() {
		this.nextFollowPathCheckTick = 0L;
		this.followUnreachableSince = 0L;
		this.nextTeleportAttemptTick = 0L;
		this.nextFollowClimbPlanTick = 0L;
		this.followJumpCooldownUntil = 0L;
		this.followJumpStart = null;
		this.followJumpStartUntil = 0L;
	}
}
