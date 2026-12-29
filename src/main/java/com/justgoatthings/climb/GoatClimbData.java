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

	public void resetTransient() {
		this.route = null;
		this.failedTarget = null;
		this.failedUntil = 0L;
	}

	/**
	 * A planned climbing route. {@code steps.get(0)} is the cell the goat already stands in.
	 */
	public static final class Route {
		public final BlockPos forageTarget;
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

		public Route(BlockPos forageTarget, BlockPos goal, List<Step> steps, long deadline) {
			this.forageTarget = forageTarget;
			this.goal = goal;
			this.steps = steps;
			this.deadline = deadline;
		}
	}
}
