package com.justgoatthings.taming;

import com.google.common.collect.ImmutableMap;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;

/**
 * Follows the owner in one of two modes:
 * <ul>
 *     <li>{@code FOLLOW_DISTANCE} - stays at a dog-like distance and stops before touching the player;</li>
 *     <li>{@code FOLLOW_PUSH} - walks into the player's space on purpose to push with its collision box.</li>
 * </ul>
 * Both modes use a zero close-enough distance; the stop distance is chosen from the goat's state.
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
		if (GoatClimb.isDriving(goat)) {
			// The climb route drives movement itself; do not fight it with a walk target or direct push.
			goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
			return;
		}

		Player owner = GoatTaming.findOwner(level, goat);

		if (owner == null) {
			return;
		}

		Brain<?> brain = goat.getBrain();
		GoatTamingData data = GoatTaming.data(goat);
		brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(owner, true));

		if (data.isFollowJumpInProgress()) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
			return;
		}

		BlockPos jumpStart = data.getFollowJumpStart();

		if (jumpStart != null) {
			brain.setMemory(
				MemoryModuleType.WALK_TARGET,
				new WalkTarget(new BlockPosTracker(jumpStart), (float) JustGoatThingsConfig.followSpeed(), 0)
			);
			return;
		}

		jumpTowardOwnerIfNeeded(goat, owner);

		if (data.isFollowPush()) {
			// Path navigation stops once the target is in the same block as the goat, which is
			// exactly when the pushing should start. Drive the move control directly instead so
			// the goat keeps walking into the player's space.
			goat.getNavigation().stop();
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
			goat.getMoveControl().setWantedPosition(
				owner.getX(),
				owner.getY(),
				owner.getZ(),
				JustGoatThingsConfig.followSpeed()
			);
			return;
		}

		double stopDistance = JustGoatThingsConfig.followDistanceStopDistance();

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
		GoatTamingData data = GoatTaming.data(goat);

		if (data.getTamedState() == GoatTamingData.TAMED_STATE_WANDER) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
			brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
			return;
		}

		if (data.isFollowPush()) {
			if (!brain.hasMemoryValue(MemoryModuleType.BREED_TARGET)
				&& !brain.hasMemoryValue(MemoryModuleType.IS_PANICKING)) {
				brain.eraseMemory(MemoryModuleType.WALK_TARGET);
				brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
			}

			return;
		}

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

	/**
	 * A pushing following goat may be below a one-block ledge while its owner is already on top. Vanilla MoveControl
	 * only jumps when the owner is horizontally very close; this small assist lets it hop up a one-block step even
	 * when the owner is a little further back on the ledge.
	 */
	private static void jumpTowardOwnerIfNeeded(Goat goat, Player owner) {
		if (!goat.onGround()) {
			return;
		}

		double dy = owner.getY() - goat.getY();

		if (dy <= 0.5 || dy > 1.5) {
			return;
		}

		double dx = owner.getX() - goat.getX();
		double dz = owner.getZ() - goat.getZ();

		if (dx * dx + dz * dz <= 4.0) {
			goat.getJumpControl().jump();
		}
	}

	private static boolean canFollow(ServerLevel level, Goat goat) {
		if (!GoatTaming.isTamed(goat)) {
			return false;
		}

		GoatTamingData data = GoatTaming.data(goat);

		if (!data.isFollowingOwner()) {
			return false;
		}

		Brain<?> brain = goat.getBrain();

		if (brain.hasMemoryValue(MemoryModuleType.BREED_TARGET)
			|| brain.hasMemoryValue(MemoryModuleType.IS_PANICKING)) {
			return false;
		}

		// FOLLOW_DISTANCE lets the vanilla ram activity win when its cooldown is over.
		// FOLLOW_PUSH deliberately has no ram activity and always chases the owner.
		if (!data.isFollowPush()
			&& !brain.hasMemoryValue(MemoryModuleType.RAM_COOLDOWN_TICKS)
			&& data.getFollowJumpStart() == null
			&& !data.isFollowJumpInProgress()) {
			return false;
		}

		Player owner = GoatTaming.findOwner(level, goat);
		if (owner == null) {
			return false;
		}

		return !GoatTaming.isFollowSuppressed(goat, owner);
	}
}
