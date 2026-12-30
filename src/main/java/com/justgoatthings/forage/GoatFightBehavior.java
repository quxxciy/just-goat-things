package com.justgoatthings.forage;

import com.google.common.collect.ImmutableMap;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.goat.GoatAi;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Custom fight ram for stage 3. It follows the vanilla goat ram numbers (4-7 block run-up, 20 tick preparation,
 * speed 3.0, ATTACK_DAMAGE, knockback 2.5) but targets only the goat's fight rival, so vanilla ram target conditions
 * (which exclude goats) remain untouched.
 */
public class GoatFightBehavior extends Behavior<Goat> {
	private static final float PREPARE_SPEED = 1.25F;
	private static final float RAM_SPEED = 3.0F;
	private static final int CHARGE_TIMEOUT_TICKS = 100;

	private @Nullable BlockPos ramStartPos;
	private @Nullable BlockPos rivalBlockPos;
	private long reachedStartSince;
	private boolean charging;
	private long chargeStartTick;
	private long nextPathCheckTick;
	private int startFailures;

	public GoatFightBehavior() {
		super(ImmutableMap.of());
	}

	@Override
	protected boolean timedOut(long timestamp) {
		return false;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, Goat body) {
		return GoatForage.isFighting(body);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		return GoatForage.isFighting(body);
	}

	@Override
	protected void start(ServerLevel level, Goat body, long timestamp) {
		this.reset();
		GoatForage.log("FIGHT move start goat=" + GoatTaming.goatDesc(body)
			+ " rival=" + GoatForage.data(body).getFightRival()
			+ " tick=" + timestamp);
	}

	@Override
	protected void tick(ServerLevel level, Goat goat, long timestamp) {
		GoatForageData data = GoatForage.data(goat);

		if (!data.isFighting()) {
			return;
		}

		Entity entity = level.getEntity(data.getFightRival());

		if (!(entity instanceof LivingEntity rival) || !rival.isAlive() || rival.isRemoved()) {
			return;
		}

		Brain<?> brain = goat.getBrain();

		if (this.charging) {
			if (goat.getBoundingBox().intersects(rival.getBoundingBox())) {
				GoatForage.performFightRam(level, goat, rival, timestamp);
				this.finishCharge(level, goat, data, timestamp);
				return;
			}

			if (timestamp - this.chargeStartTick > CHARGE_TIMEOUT_TICKS) {
				this.finishCharge(level, goat, data, timestamp);
				return;
			}

			brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(rival, false), RAM_SPEED, 0));
			brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(rival, true));
			return;
		}

		brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(rival, true));
		BlockPos rivalPos = rival.blockPosition();

		// Do not discard the run-up position whenever the rival moves: both goats are fighting and therefore moving,
		// and constantly recalculating the start position would prevent either of them from ever reaching it.
		if (this.ramStartPos == null) {
			if (timestamp < this.nextPathCheckTick) {
				brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(rival, false), PREPARE_SPEED, 2));
				return;
			}

			this.nextPathCheckTick = timestamp + 20L;
			BlockPos candidate = this.calculateRamStartPosition(level, goat, rival);
			this.rivalBlockPos = rivalPos;

			if (candidate == null) {
				this.startFailures++;

				if (this.startFailures >= 3 && timestamp >= data.getNextFightRamTick()) {
					this.startChargeWithoutRunUp(level, goat, rival, timestamp, "no ram start position");
					return;
				}

				brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(rival, false), PREPARE_SPEED, 2));
				return;
			}

			this.ramStartPos = candidate;
			this.startFailures = 0;
			this.reachedStartSince = 0L;
			GoatForage.log("FIGHT run-up goat=" + GoatTaming.goatDesc(goat)
				+ " rival=" + targetDesc(rival)
				+ " start=" + candidate.toShortString()
				+ " tick=" + timestamp);
		}

		if (goat.blockPosition().equals(this.ramStartPos)) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);

			if (this.reachedStartSince == 0L) {
				this.reachedStartSince = timestamp;
			}

			if (timestamp - this.reachedStartSince >= GoatAi.RAM_PREPARE_TIME
				&& timestamp >= data.getNextFightRamTick()) {
				this.charging = true;
				this.chargeStartTick = timestamp;
				level.broadcastEntityEvent(goat, (byte)58);
				GoatForage.log("FIGHT charge goat=" + GoatTaming.goatDesc(goat)
					+ " rival=" + targetDesc(rival)
					+ " from=" + this.ramStartPos.toShortString()
					+ " tick=" + timestamp);
			}

			return;
		}

		this.reachedStartSince = 0L;
		brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new BlockPosTracker(this.ramStartPos), PREPARE_SPEED, 0));

		if (timestamp >= this.nextPathCheckTick) {
			this.nextPathCheckTick = timestamp + 40L;
			Path path = goat.getNavigation().createPath(this.ramStartPos, 0);

			if (path == null || !path.canReach()) {
				this.startFailures++;

				if (this.startFailures >= 3 && timestamp >= data.getNextFightRamTick()) {
					this.startChargeWithoutRunUp(level, goat, rival, timestamp, "ram start unreachable");
					return;
				}

				this.ramStartPos = null;
				this.reachedStartSince = 0L;
			}
		}
	}

	/**
	 * The goat has no reachable 4-7 block run-up position. Charge directly from where it stands instead of dropping
	 * the whole fight ("таранить без разбега").
	 */
	private void startChargeWithoutRunUp(
		ServerLevel level,
		Goat goat,
		LivingEntity rival,
		long timestamp,
		String reason
	) {
		this.charging = true;
		this.chargeStartTick = timestamp;
		this.ramStartPos = null;
		this.rivalBlockPos = null;
		this.reachedStartSince = 0L;
		this.nextPathCheckTick = 0L;
		this.startFailures = 0;
		Brain<?> brain = goat.getBrain();
		brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(rival, false), RAM_SPEED, 0));
		brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(rival, true));
		level.broadcastEntityEvent(goat, (byte)58);
		GoatForage.log("FIGHT charge goat=" + GoatTaming.goatDesc(goat)
			+ " rival=" + targetDesc(rival)
			+ " from=" + goat.blockPosition().toShortString()
			+ " withoutRunUp=" + reason
			+ " tick=" + timestamp);
	}

	private void finishCharge(ServerLevel level, Goat goat, GoatForageData data, long timestamp) {
		this.charging = false;
		this.chargeStartTick = 0L;
		this.ramStartPos = null;
		this.rivalBlockPos = null;
		this.reachedStartSince = 0L;
		this.nextPathCheckTick = 0L;
		data.setNextFightRamTick(timestamp + JustGoatThingsConfig.fightRamCooldownTicks());
		Brain<?> brain = goat.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		goat.getNavigation().stop();
		level.broadcastEntityEvent(goat, (byte)59);
	}

	private @Nullable BlockPos calculateRamStartPosition(ServerLevel level, Goat goat, LivingEntity rival) {
		BlockPos targetPos = this.findRamTargetBase(goat, rival);

		if (targetPos == null) {
			return null;
		}

		List<BlockPos> candidates = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = targetPos.mutable();

		for (Direction direction : Direction.Plane.HORIZONTAL) {
			cursor.set(targetPos);

			for (int distance = 0; distance < GoatAi.RAM_MAX_DISTANCE; distance++) {
				if (!this.isWalkable(goat, cursor.move(direction))) {
					cursor.move(direction.getOpposite());
					break;
				}
			}

			if (cursor.distManhattan(targetPos) >= GoatAi.RAM_MIN_DISTANCE) {
				candidates.add(cursor.immutable());
			}
		}

		BlockPos straight = this.findReachableStart(goat, candidates);

		if (straight != null) {
			return straight;
		}

		// The rival may be jumping, standing in a corner or on uneven ground where no straight 4-7 block run-up
		// line exists. Fall back to any reachable stand cell in the 4-7 block ring around the rival's support cell.
		candidates.clear();
		int minDistance = GoatAi.RAM_MIN_DISTANCE;
		int maxDistance = GoatAi.RAM_MAX_DISTANCE;

		for (int dx = -maxDistance; dx <= maxDistance; dx++) {
			for (int dz = -maxDistance; dz <= maxDistance; dz++) {
				int distance = Math.abs(dx) + Math.abs(dz);

				if (distance < minDistance || distance > maxDistance) {
					continue;
				}

				BlockPos candidate = targetPos.offset(dx, 0, dz);

				if (this.isWalkable(goat, candidate)) {
					candidates.add(candidate);
				}
			}
		}

		return this.findReachableStart(goat, candidates);
	}

	/**
	 * The rival's block position is the air cell it occupies. While the rival is jumping, that cell has no support
	 * below it and is not walkable, so look for the standing cell at or below the rival instead.
	 */
	private @Nullable BlockPos findRamTargetBase(Goat goat, LivingEntity rival) {
		BlockPos pos = rival.blockPosition();

		for (int drop = 0; drop <= 4; drop++) {
			BlockPos candidate = pos.below(drop);

			if (this.isWalkable(goat, candidate)) {
				return candidate;
			}
		}

		return null;
	}

	private @Nullable BlockPos findReachableStart(Goat goat, List<BlockPos> candidates) {
		candidates.sort(Comparator.comparingDouble(pos -> goat.blockPosition().distSqr(pos)));

		for (BlockPos candidate : candidates) {
			Path path = goat.getNavigation().createPath(candidate, 0);

			if (path != null && path.canReach()) {
				return candidate;
			}
		}

		return null;
	}

	private static String targetDesc(LivingEntity target) {
		return target instanceof Goat goat ? GoatTaming.goatDesc(goat) : target.getName().getString();
	}

	private boolean isWalkable(Goat goat, BlockPos pos) {
		return goat.getNavigation().isStableDestination(pos)
			&& goat.getPathfindingMalus(WalkNodeEvaluator.getPathTypeStatic(goat, pos)) == 0.0F;
	}

	@Override
	protected void stop(ServerLevel level, Goat body, long timestamp) {
		this.reset();
		Brain<?> brain = body.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		level.broadcastEntityEvent(body, (byte)59);
	}

	private void reset() {
		this.ramStartPos = null;
		this.rivalBlockPos = null;
		this.reachedStartSince = 0L;
		this.charging = false;
		this.chargeStartTick = 0L;
		this.nextPathCheckTick = 0L;
		this.startFailures = 0;
	}
}
