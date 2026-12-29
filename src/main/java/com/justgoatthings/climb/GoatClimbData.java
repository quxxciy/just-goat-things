package com.justgoatthings.climb;

import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Transient climbing state of one goat. A route is a short planned sequence of stand cells and wall-hang cells.
 * It is not persisted: after a restart the goat simply plans again if it still wants to forage above itself.
 */
public final class GoatClimbData {
	public enum StepType {
		STAND,
		HANG
	}

	/**
	 * Why a route was planned. Foraging routes are tied to a salt/calcite target, wander routes are self-directed
	 * exploration in {@code CLIMB_WANDER}, and follow routes bring a tamed goat up to its owner.
	 */
	public enum RoutePurpose {
		FORAGE,
		CLIMB_WANDER,
		FOLLOW
	}

	public record Step(BlockPos pos, StepType type) {
	}

	public enum Action {
		NONE,
		WALK,
		VERTICAL,
		BALLISTIC,
		VAULT
	}

	private @Nullable Route route;
	private @Nullable BlockPos failedTarget;
	private long failedUntil;
	private long nextWanderClimbTick;
	private float climbTilt;
	private float climbYaw;

	public @Nullable Route getRoute() {
		return this.route;
	}

	public void setRoute(@Nullable Route route) {
		this.route = route;
	}

	public boolean hasRoute() {
		return this.route != null;
	}

	public boolean isTemporarilyFailed(BlockPos target, long now) {
		return now < this.failedUntil && target.equals(this.failedTarget);
	}

	public void markFailed(BlockPos target, long until) {
		this.failedTarget = target;
		this.failedUntil = until;
	}

	public long getNextWanderClimbTick() {
		return this.nextWanderClimbTick;
	}

	public void setNextWanderClimbTick(long nextWanderClimbTick) {
		this.nextWanderClimbTick = nextWanderClimbTick;
	}

	public float getClimbTilt() {
		return this.climbTilt;
	}

	public void setClimbTilt(float climbTilt) {
		this.climbTilt = climbTilt;
	}

	public float getClimbYaw() {
		return this.climbYaw;
	}

	public void setClimbYaw(float climbYaw) {
		this.climbYaw = climbYaw;
	}

	public void resetTransient() {
		this.route = null;
		this.failedTarget = null;
		this.failedUntil = 0L;
		this.nextWanderClimbTick = 0L;
		this.climbTilt = 0.0F;
		this.climbYaw = 0.0F;
	}

	/**
	 * A planned climbing route. {@code steps.get(0)} is the cell the goat already stands in.
	 */
	public static final class Route {
		public final RoutePurpose purpose;
		/** For forage routes the salt/calcite block, otherwise the goal cell the route was planned to. */
		public final BlockPos anchor;
		public final BlockPos goal;
		public final List<Step> steps;
		public int index = 1;
		public long nextActionTick;
		public long deadline;
		public long actionStartedTick;
		public Action action = Action.NONE;
		public double targetY;
		public double actionStartY;
		public @Nullable BlockPos ballTarget;
		public int vaultPhase;
		public boolean holdingAtGoal;

		public Route(RoutePurpose purpose, BlockPos anchor, BlockPos goal, List<Step> steps, long deadline) {
			this.purpose = purpose;
			this.anchor = anchor;
			this.goal = goal;
			this.steps = steps;
			this.deadline = deadline;
		}
	}
}
