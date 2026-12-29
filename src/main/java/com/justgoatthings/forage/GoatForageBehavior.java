package com.justgoatthings.forage;

import com.google.common.collect.ImmutableMap;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Moves the goat to a selected salt-bearing block, clears snow above it and licks it.
 * The target itself is chosen by {@link GoatForage} on a timer, so this behavior does not scan the world.
 */
public class GoatForageBehavior extends Behavior<Goat> {
	private long nextPathCheckTick;
	private long nextSnowClearTick;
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
		return GoatForage.hasForageTarget(body);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		return GoatForage.hasForageTarget(body);
	}

	@Override
	protected void start(ServerLevel level, Goat body, long timestamp) {
		this.nextPathCheckTick = 0L;
		this.nextSnowClearTick = 0L;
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

		if (target == null) {
			return;
		}

		if (!GoatForage.isValidTarget(level, goat, data, target, timestamp)) {
			data.clearForage();
			return;
		}

		if (this.lastTarget == null || !this.lastTarget.equals(target)) {
			this.lastTarget = target;
			this.pathFailures = 0;
			this.nextPathCheckTick = timestamp;
			this.nextSnowClearTick = timestamp;
		}

		double distanceSqr = goat.distanceToSqr(Vec3.atCenterOf(target));
		double clearDistance = JustGoatThingsConfig.forageSnowClearDistance();
		boolean snowAbove = GoatForage.hasSnowAbove(level, target);

		if (timestamp >= this.nextSnowClearTick && distanceSqr <= clearDistance * clearDistance) {
			this.nextSnowClearTick = timestamp + 10L;

			if (snowAbove) {
				GoatForage.clearSnowAbove(level, goat, target, timestamp);
				snowAbove = GoatForage.hasSnowAbove(level, target);
			}
		}

		Brain<?> brain = goat.getBrain();
		double lickDistance = JustGoatThingsConfig.forageLickDistance();

		if (distanceSqr <= lickDistance * lickDistance) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
			brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(target));
			GoatForage.tryLick(level, goat, target, timestamp);
			return;
		}

		BlockPos approach = GoatForage.findApproachPos(level, goat, target);

		if (approach == null) {
			GoatForage.clearSnowAbove(level, goat, target, timestamp);
			data.cooldownBlock(target, timestamp + JustGoatThingsConfig.forageVisitCooldownTicks());
			data.clearForage();
			GoatForage.log("MOVE no approach goat=" + GoatTaming.goatDesc(goat)
				+ " target=" + target.toShortString());
			return;
		}

		brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(target));
		brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new BlockPosTracker(approach), 1.2F, 1));

		if (timestamp >= this.nextPathCheckTick) {
			this.nextPathCheckTick = timestamp + 20L;

			// Before the snow is cleared the goat may be walking to the top of the snow stack; do not blacklist
			// the target just because the cells immediately around it are still snowy.
			if (snowAbove && distanceSqr > clearDistance * clearDistance) {
				this.pathFailures = 0;
			} else {
				Path path = goat.getNavigation().createPath(approach, 0);

				if (path != null && path.canReach()) {
					this.pathFailures = 0;
				} else {
					this.pathFailures++;

					if (this.pathFailures >= 3) {
						data.cooldownBlock(target, timestamp + JustGoatThingsConfig.forageVisitCooldownTicks());
						data.clearForage();
						GoatForage.log("MOVE unreachable goat=" + GoatTaming.goatDesc(goat)
							+ " target=" + target.toShortString()
							+ " approach=" + approach.toShortString());
					}
				}
			}
		}
	}

	@Override
	protected void stop(ServerLevel level, Goat body, long timestamp) {
		Brain<?> brain = body.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		this.lastTarget = null;
	}
}
