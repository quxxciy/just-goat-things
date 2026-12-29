package com.justgoatthings.forage;

import com.google.common.collect.ImmutableMap;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Foraging is the main occupation of a wild goat: it searches for salt-bearing blocks, walks to them,
 * digs snow from directly above the block while looking down, and licks the block from a short distance.
 * When no block is in range it performs a slow search stroll instead of idling.
 */
public class GoatForageBehavior extends Behavior<Goat> {
	private long nextPathCheckTick;
	private long nextSnowDigTick;
	private long nextSearchStrollTick;
	private long nextSearchLookTick;
	private int pathFailures;
	private @Nullable BlockPos lastTarget;

	public GoatForageBehavior() {
		super(ImmutableMap.of());
	}

	@Override
	protected boolean timedOut(long timestamp) {
		return false;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, Goat body) {
		return GoatForage.hasForageTarget(body) || GoatForage.isSeeking(body, level.getGameTime());
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		return GoatForage.hasForageTarget(body) || GoatForage.isSeeking(body, timestamp);
	}

	@Override
	protected void start(ServerLevel level, Goat body, long timestamp) {
		this.nextPathCheckTick = 0L;
		this.nextSnowDigTick = 0L;
		this.nextSearchStrollTick = 0L;
		this.nextSearchLookTick = 0L;
		this.pathFailures = 0;
		this.lastTarget = null;
		GoatForage.log("MOVE start goat=" + GoatTaming.goatDesc(body)
			+ " target=" + GoatForage.data(body).getForageBlock()
			+ " tick=" + timestamp);
	}

	@Override
	protected void tick(ServerLevel level, Goat goat, long timestamp) {
		GoatForageData data = GoatForage.data(goat);
		BlockPos target = data.getForageBlock();
		Brain<?> brain = goat.getBrain();

		if (target == null) {
			if (GoatForage.isSeeking(goat, timestamp)) {
				this.tickSearchStroll(goat, brain, timestamp);
			}

			return;
		}

		if (!GoatForage.isValidTarget(level, goat, data, target, timestamp)) {
			data.clearForage();
			this.lastTarget = null;
			return;
		}

		if (this.lastTarget == null || !this.lastTarget.equals(target)) {
			this.lastTarget = target;
			this.pathFailures = 0;
			this.nextPathCheckTick = timestamp;
			this.nextSnowDigTick = timestamp;
		}

		if (GoatClimb.isDriving(goat)) {
			// The climb route owns movement (and may hold the goat on a wall between bursts).
			brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(target));

			if (GoatClimb.isHoldingAtGoal(goat)) {
				brain.eraseMemory(MemoryModuleType.WALK_TARGET);
				double lickDistance = JustGoatThingsConfig.forageLickDistance();

				if (goat.distanceToSqr(Vec3.atCenterOf(target)) <= lickDistance * lickDistance) {
					GoatForage.tryLick(level, goat, target, timestamp);
				}
			}

			return;
		}

		boolean snowAbove = GoatForage.hasSnowAbove(level, target);

		if (snowAbove) {
			BlockPos standingPos = GoatForage.snowStandingPos(level, target);
			BlockPos topSnow = GoatForage.topSnow(level, target);

			if (standingPos == null || topSnow == null) {
				data.clearForage();
				this.lastTarget = null;
				return;
			}

			// The goat looks at the block below the snow while digging, so its head is pointed down.
			brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(target));

			if (goat.blockPosition().equals(standingPos)) {
				brain.eraseMemory(MemoryModuleType.WALK_TARGET);

				if (timestamp >= this.nextSnowDigTick) {
					this.nextSnowDigTick = timestamp + JustGoatThingsConfig.forageSnowDigIntervalTicks();
					GoatForage.clearSnowBlock(level, goat, topSnow, timestamp);
				}

				return;
			}

			brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new BlockPosTracker(standingPos), 1.2F, 0));
			this.checkPath(level, goat, data, target, standingPos, timestamp);
			return;
		}

		double lickDistance = JustGoatThingsConfig.forageLickDistance();
		double distanceSqr = goat.distanceToSqr(Vec3.atCenterOf(target));

		if (distanceSqr <= lickDistance * lickDistance) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
			brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(target));
			GoatForage.tryLick(level, goat, target, timestamp);
			return;
		}

		BlockPos approach = GoatForage.findApproachPos(level, goat, target);

		if (approach == null) {
			if (GoatClimb.tryPlanHangToTarget(level, goat, target, timestamp)) {
				brain.eraseMemory(MemoryModuleType.WALK_TARGET);
				return;
			}

			BlockPos top = target.above();

			if (top.getY() > goat.blockPosition().getY()
				&& goat.onGround()
				&& GoatClimb.isStandable(level, top)
				&& GoatClimb.tryPlanTo(level, goat, top, target, timestamp)) {
				brain.eraseMemory(MemoryModuleType.WALK_TARGET);
				return;
			}

			data.cooldownBlock(target, timestamp + JustGoatThingsConfig.forageVisitCooldownTicks());
			data.clearForage();
			this.lastTarget = null;
			GoatForage.log("MOVE no approach goat=" + GoatTaming.goatDesc(goat)
				+ " target=" + target.toShortString());
			return;
		}

		brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(target));
		brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new BlockPosTracker(approach), 1.2F, 0));
		this.checkPath(level, goat, data, target, approach, timestamp);
	}

	private void tickSearchStroll(Goat goat, Brain<?> brain, long timestamp) {
		if (timestamp >= this.nextSearchStrollTick) {
			this.nextSearchStrollTick = timestamp + 50L + goat.getRandom().nextInt(40);

			if (goat.getNavigation().isDone()) {
				Vec3 pos = DefaultRandomPos.getPos(goat, 6, 3);

				if (pos != null) {
					brain.setMemory(
						MemoryModuleType.WALK_TARGET,
						new WalkTarget(new BlockPosTracker(BlockPos.containing(pos)), 0.8F, 1)
					);
				}
			}
		}

		if (timestamp >= this.nextSearchLookTick) {
			this.nextSearchLookTick = timestamp + 30L + goat.getRandom().nextInt(40);
			double dx = goat.getRandom().nextDouble() * 8.0 - 4.0;
			double dy = goat.getRandom().nextDouble() * 3.0 - 2.0;
			double dz = goat.getRandom().nextDouble() * 8.0 - 4.0;
			brain.setMemory(
				MemoryModuleType.LOOK_TARGET,
				new BlockPosTracker(BlockPos.containing(goat.getX() + dx, goat.getY() + dy, goat.getZ() + dz))
			);
		}
	}

	private void checkPath(
		ServerLevel level,
		Goat goat,
		GoatForageData data,
		BlockPos target,
		BlockPos approach,
		long timestamp
	) {
		if (timestamp < this.nextPathCheckTick) {
			return;
		}

		this.nextPathCheckTick = timestamp + 20L;
		Path path = goat.getNavigation().createPath(approach, 0);

		if (path != null && path.canReach()) {
			this.pathFailures = 0;
			return;
		}

		this.pathFailures++;

		if (this.pathFailures >= 3) {
			if (approach.getY() > goat.blockPosition().getY()) {
				if (!goat.onGround()) {
					return;
				}

				if (GoatClimb.tryPlanTo(level, goat, approach, target, timestamp)) {
					this.pathFailures = 0;
					this.lastTarget = null;
					goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
					return;
				}

				if (GoatClimb.tryPlanHangToTarget(level, goat, target, timestamp)) {
					this.pathFailures = 0;
					this.lastTarget = null;
					goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
					return;
				}
			}

			data.cooldownBlock(target, timestamp + JustGoatThingsConfig.forageVisitCooldownTicks());
			data.clearForage();
			this.lastTarget = null;
			GoatForage.log("MOVE unreachable goat=" + GoatTaming.goatDesc(goat)
				+ " target=" + target.toShortString()
				+ " approach=" + approach.toShortString());
		}
	}

	@Override
	protected void stop(ServerLevel level, Goat body, long timestamp) {
		GoatClimb.cancel(level, body, "forage stop");
		Brain<?> brain = body.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		this.lastTarget = null;
	}
}
