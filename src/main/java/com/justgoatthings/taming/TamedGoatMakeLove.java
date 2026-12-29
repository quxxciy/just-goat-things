package com.justgoatthings.taming;

import com.google.common.collect.ImmutableMap;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * Vanilla-like breeding for goats, but only between tamed goats. Wild goats never get
 * in love in this mod (isFood is always false), so this is an extra explicit guard.
 */
public class TamedGoatMakeLove extends Behavior<Goat> {
	private static final int BREED_RANGE = 3;
	private static final int MIN_DURATION = 60;
	private static final int MAX_DURATION = 110;
	private static final float SPEED_MODIFIER = 1.0F;
	private static final int CLOSE_ENOUGH_DISTANCE = 2;
	private long spawnChildAtTime;

	public TamedGoatMakeLove() {
		super(
			ImmutableMap.of(
				MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
				MemoryStatus.VALUE_PRESENT,
				MemoryModuleType.BREED_TARGET,
				MemoryStatus.VALUE_ABSENT,
				MemoryModuleType.WALK_TARGET,
				MemoryStatus.REGISTERED,
				MemoryModuleType.LOOK_TARGET,
				MemoryStatus.REGISTERED,
				MemoryModuleType.IS_PANICKING,
				MemoryStatus.VALUE_ABSENT
			),
			110
		);
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, Goat body) {
		return body.isInLove()
			&& !GoatTaming.data(body).isFollowPush()
			&& this.findValidBreedPartner(body).isPresent();
	}

	@Override
	protected void start(ServerLevel level, Goat body, long timestamp) {
		Goat partner = this.findValidBreedPartner(body).orElseThrow();
		body.getBrain().setMemory(MemoryModuleType.BREED_TARGET, partner);
		partner.getBrain().setMemory(MemoryModuleType.BREED_TARGET, body);
		BehaviorUtils.lockGazeAndWalkToEachOther(body, partner, SPEED_MODIFIER, CLOSE_ENOUGH_DISTANCE);
		this.spawnChildAtTime = timestamp + MIN_DURATION + body.getRandom().nextInt(MAX_DURATION - MIN_DURATION + 1);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		if (!this.hasBreedTargetOfRightType(body)) {
			return false;
		}

		Goat partner = this.getBreedTarget(body);
		return partner.isAlive()
			&& !GoatTaming.data(body).isFollowPush()
			&& !GoatTaming.data(partner).isFollowPush()
			&& body.canMate(partner)
			&& BehaviorUtils.entityIsVisible(body.getBrain(), partner)
			&& timestamp <= this.spawnChildAtTime
			&& !body.isPanicking()
			&& !partner.isPanicking();
	}

	@Override
	protected void tick(ServerLevel level, Goat body, long timestamp) {
		Goat partner = this.getBreedTarget(body);
		BehaviorUtils.lockGazeAndWalkToEachOther(body, partner, SPEED_MODIFIER, CLOSE_ENOUGH_DISTANCE);

		if (body.closerThan(partner, BREED_RANGE) && timestamp >= this.spawnChildAtTime) {
			body.spawnChildFromBreeding(level, partner);
			body.getBrain().eraseMemory(MemoryModuleType.BREED_TARGET);
			partner.getBrain().eraseMemory(MemoryModuleType.BREED_TARGET);
		}
	}

	@Override
	protected void stop(ServerLevel level, Goat body, long timestamp) {
		body.getBrain().eraseMemory(MemoryModuleType.BREED_TARGET);
		body.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		body.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
		this.spawnChildAtTime = 0L;
	}

	private Goat getBreedTarget(Goat body) {
		return (Goat)body.getBrain().getMemory(MemoryModuleType.BREED_TARGET).orElseThrow();
	}

	private boolean hasBreedTargetOfRightType(Goat body) {
		Brain<?> brain = body.getBrain();
		return brain.hasMemoryValue(MemoryModuleType.BREED_TARGET)
			&& brain.getMemory(MemoryModuleType.BREED_TARGET).orElse(null) instanceof Goat;
	}

	private Optional<Goat> findValidBreedPartner(Goat body) {
		return body.getBrain()
			.getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
			.flatMap(entities -> entities.findClosest(entity ->
				entity instanceof Goat goat
					&& GoatTaming.isTamed(goat)
					&& !GoatTaming.data(goat).isFollowPush()
					&& body.canMate(goat)
					&& !goat.isPanicking()
			))
			.map(Goat.class::cast);
	}
}
