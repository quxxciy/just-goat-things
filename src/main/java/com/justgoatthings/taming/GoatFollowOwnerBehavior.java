package com.justgoatthings.taming;

import com.google.common.collect.ImmutableMap;
import com.justgoatthings.config.JustGoatThingsConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;

/**
 * Keeps a tamed goat as close to its owner as its collision box allows.
 * The walking target uses a zero close-enough distance on purpose: the goat should try to
 * occupy the owner's space and push the player with its collision box.
 */
public class GoatFollowOwnerBehavior extends Behavior<Goat> {
	public GoatFollowOwnerBehavior() {
		super(ImmutableMap.of(
			MemoryModuleType.WALK_TARGET,
			MemoryStatus.REGISTERED,
			MemoryModuleType.LOOK_TARGET,
			MemoryStatus.REGISTERED,
			MemoryModuleType.BREED_TARGET,
			MemoryStatus.VALUE_ABSENT,
			MemoryModuleType.IS_PANICKING,
			MemoryStatus.VALUE_ABSENT
		));
	}

	@Override
	protected boolean timedOut(long timestamp) {
		return false;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, Goat body) {
		return canFollow(level, body);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		return canFollow(level, body);
	}

	@Override
	protected void tick(ServerLevel level, Goat goat, long timestamp) {
		Player owner = GoatTaming.findOwner(level, goat);

		if (owner == null) {
			return;
		}

		Brain<?> brain = goat.getBrain();
		brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(owner, true));

		double stopDistance = JustGoatThingsConfig.followStopDistance();

		if (goat.distanceToSqr(owner) <= stopDistance * stopDistance) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		} else {
			brain.setMemory(
				MemoryModuleType.WALK_TARGET,
				new WalkTarget(new EntityTracker(owner, false), (float) JustGoatThingsConfig.followSpeed(), 0)
			);
		}
	}

	@Override
	protected void stop(ServerLevel level, Goat goat, long timestamp) {
		Brain<?> brain = goat.getBrain();

		// Do not erase targets that belong to breeding, panic or the vanilla ram activity.
		// The follow activity is only supposed to stop setting its own target in those cases.
		if (brain.hasMemoryValue(MemoryModuleType.BREED_TARGET)
			|| brain.hasMemoryValue(MemoryModuleType.IS_PANICKING)
			|| !brain.hasMemoryValue(MemoryModuleType.RAM_COOLDOWN_TICKS)) {
			return;
		}

		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
	}

	private static boolean canFollow(ServerLevel level, Goat goat) {
		if (!GoatTaming.isTamed(goat)) {
			return false;
		}

		Brain<?> brain = goat.getBrain();

		if (brain.hasMemoryValue(MemoryModuleType.BREED_TARGET)
			|| brain.hasMemoryValue(MemoryModuleType.IS_PANICKING)) {
			return false;
		}

		// While the ram activity is available (cooldown absent) vanilla gets to choose a ram
		// position and has priority over following. When the cooldown is present, following resumes.
		if (!brain.hasMemoryValue(MemoryModuleType.RAM_COOLDOWN_TICKS)) {
			return false;
		}

		Player owner = GoatTaming.findOwner(level, goat);
		if (owner == null) {
			return false;
		}

		return !GoatTaming.isFollowSuppressed(goat, owner);
	}
}
