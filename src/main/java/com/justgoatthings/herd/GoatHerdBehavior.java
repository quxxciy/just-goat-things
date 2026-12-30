package com.justgoatthings.herd;

import com.google.common.collect.ImmutableMap;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.patience.GoatPatience;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import org.jspecify.annotations.Nullable;

/**
 * Keeps a herd member near its closest herd neighbor when no higher-priority activity (forage, fight, climb) is
 * active. During the active forage search phase the search stroll itself is biased toward the herd (see
 * {@code GoatForageBehavior}).
 */
public class GoatHerdBehavior extends Behavior<Goat> {
	private static final long MEMBER_SEARCH_INTERVAL_TICKS = 20L;

	private long nextMemberSearchTick;
	private @Nullable Goat neighbor;
	private @Nullable Goat mother;

	public GoatHerdBehavior() {
		super(ImmutableMap.of());
	}

	@Override
	protected boolean timedOut(long timestamp) {
		return false;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, Goat body) {
		return canHerd(body);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		return canHerd(body);
	}

	@Override
	protected void start(ServerLevel level, Goat body, long timestamp) {
		this.nextMemberSearchTick = 0L;
		this.neighbor = null;
		this.mother = null;
	}

	@Override
	protected void tick(ServerLevel level, Goat goat, long timestamp) {
		if (timestamp >= this.nextMemberSearchTick
			|| this.neighbor == null
			|| !this.neighbor.isAlive()
			|| !GoatHerd.sameGroup(goat, this.neighbor)
			|| (this.mother != null && !goat.isBaby())) {
			this.nextMemberSearchTick = timestamp + MEMBER_SEARCH_INTERVAL_TICKS;
			this.mother = goat.isBaby() ? GoatHerd.findMother(level, goat) : null;
			this.neighbor = this.mother != null
				? this.mother
				: GoatHerd.findNearestMember(level, goat);
		}

		if (this.neighbor == null) {
			goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
			return;
		}

		Brain<?> brain = goat.getBrain();
		boolean followsMother = this.mother != null
			&& this.mother.isAlive()
			&& GoatHerd.sameGroup(goat, this.mother);
		double followDistance = followsMother
			? JustGoatThingsConfig.herdMotherChildFollowDistance()
			: JustGoatThingsConfig.herdCohesionDistance();

		if (goat.distanceToSqr(this.neighbor) > followDistance * followDistance) {
			if (!GoatPatience.isAlert(goat)) {
				brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(this.neighbor, false));
			}

			brain.setMemory(
				MemoryModuleType.WALK_TARGET,
				new WalkTarget(
					new EntityTracker(this.neighbor, false),
					followsMother ? 1.2F : 1.0F,
					1
				)
			);
		} else {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		}
	}

	@Override
	protected void stop(ServerLevel level, Goat body, long timestamp) {
		Brain<?> brain = body.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		this.neighbor = null;
		this.mother = null;
		this.nextMemberSearchTick = 0L;
	}

	private static boolean canHerd(Goat goat) {
		return GoatHerd.isInHerd(goat)
			&& !GoatTaming.isTamed(goat)
			&& !goat.isPassenger()
			&& goat.getLeashHolder() == null
			&& !GoatTaming.isTamingActive(goat)
			&& !GoatForage.hasForageTarget(goat)
			&& !GoatForage.isFighting(goat)
			&& !GoatClimb.isDriving(goat);
	}
}
