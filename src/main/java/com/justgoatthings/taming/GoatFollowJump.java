package com.justgoatthings.taming;

import com.justgoatthings.config.JustGoatThingsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.LongJumpUtil;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.goat.GoatAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lets a tamed following goat long-jump up to its owner when the owner is above and no normal path or climb route
 * exists. The jump uses the vanilla long-jump velocity and trajectory calculation, limited by config height/range.
 */
public final class GoatFollowJump {
	private static final int MIN_JUMP_ANGLE = 65;
	private static final int MAX_JUMP_ANGLE = 90;

	private GoatFollowJump() {
	}

	public static boolean tryJumpToOwner(ServerLevel level, Goat goat, Player owner, long now) {
		GoatTamingData data = GoatTaming.data(goat);

		if (!goat.onGround()
			|| goat.getBrain().hasMemoryValue(MemoryModuleType.LONG_JUMP_MID_JUMP)
			|| now < data.getFollowJumpCooldownUntil()) {
			return false;
		}

		double verticalGap = owner.getY() - goat.getY();

		if (verticalGap <= 1.5 || verticalGap > JustGoatThingsConfig.followJumpMaxHeight()) {
			return false;
		}

		double dx = owner.getX() - goat.getX();
		double dz = owner.getZ() - goat.getZ();
		double horizontalDistance = Math.sqrt(dx * dx + dz * dz);

		if (horizontalDistance > JustGoatThingsConfig.followJumpMaxHorizontalDistance()) {
			return false;
		}

		List<BlockPos> landingSpots = findLandingSpots(level, owner, goat);

		if (landingSpots.isEmpty()) {
			GoatTaming.log("FOLLOW jump skip goat=" + GoatTaming.goatDesc(goat)
				+ " reason=no landing spot owner=" + GoatTaming.playerDesc(owner));
			return false;
		}

		float jumpVelocity = (float)(goat.getAttributeValue(Attributes.JUMP_STRENGTH)
			* GoatAi.MAX_JUMP_VELOCITY_MULTIPLIER);

		for (BlockPos landing : landingSpots) {
			for (int angle = MIN_JUMP_ANGLE; angle <= MAX_JUMP_ANGLE; angle++) {
				Optional<Vec3> vector = LongJumpUtil.calculateJumpVectorForAngle(
					goat,
					Vec3.atCenterOf(landing),
					jumpVelocity,
					angle,
					true
				);

				if (vector.isEmpty()) {
					continue;
				}

				goat.setDiscardFriction(true);
				goat.getNavigation().stop();
				goat.setDeltaMovement(vector.get());
				goat.getBrain().setMemory(MemoryModuleType.LONG_JUMP_MID_JUMP, true);
				data.setFollowJumpCooldownUntil(now + JustGoatThingsConfig.followJumpCooldownTicks());

				if (JustGoatThingsConfig.followJumpCooldownTicks() > 0) {
					goat.getBrain().setMemory(
						MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS,
						JustGoatThingsConfig.followJumpCooldownTicks()
					);
				}

				goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
				data.setFollowJumpInProgress(true);
				data.setFollowJumpStart(null);
				data.setFollowJumpStartUntil(0L);
				data.setFollowUnreachableSince(0L);
				level.playSound(
					null,
					goat,
					goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_LONG_JUMP : SoundEvents.GOAT_LONG_JUMP,
					SoundSource.NEUTRAL,
					1.0F,
					1.0F
				);
				GoatTaming.log("FOLLOW jump goat=" + GoatTaming.goatDesc(goat)
					+ " owner=" + GoatTaming.playerDesc(owner)
					+ " dy=" + GoatTaming.fmt(verticalGap)
					+ " dxz=" + GoatTaming.fmt(horizontalDistance)
					+ " landing=" + landing.toShortString()
					+ " angle=" + angle
					+ " tick=" + now);
				return true;
			}
		}

		GoatTaming.log("FOLLOW jump skip goat=" + GoatTaming.goatDesc(goat)
			+ " reason=no trajectory owner=" + GoatTaming.playerDesc(owner)
			+ " dy=" + GoatTaming.fmt(verticalGap)
			+ " dxz=" + GoatTaming.fmt(horizontalDistance));
		return false;
	}

	/**
	 * Finds a reachable ground cell near the owner's horizontal position from which the long jump can be attempted.
	 * Cells directly under the owner's platform are skipped: the goat would hit the platform from below.
	 */
	public static @Nullable BlockPos findApproachStart(ServerLevel level, Goat goat, Player owner) {
		BlockPos ownerBase = owner.blockPosition();
		int groundY = goat.blockPosition().getY();

		for (int radius = 2; radius <= 4; radius++) {
			List<BlockPos> candidates = new ArrayList<>();

			for (int x = -radius; x <= radius; x++) {
				for (int z = -radius; z <= radius; z++) {
					if (Math.max(Math.abs(x), Math.abs(z)) != radius) {
						continue;
					}

					BlockPos pos = new BlockPos(ownerBase.getX() + x, groundY, ownerBase.getZ() + z);

					if (pos.equals(goat.blockPosition()) || !isStandable(level, pos)) {
						continue;
					}

					BlockPos overhead = new BlockPos(pos.getX(), ownerBase.getY() - 1, pos.getZ());

					if (level.isLoaded(overhead) && level.getBlockState(overhead).isSolid()) {
						continue;
					}

					if (!canWalkTo(goat, pos)) {
						continue;
					}

					candidates.add(pos);
				}
			}

			if (!candidates.isEmpty()) {
				candidates.sort((first, second) -> Double.compare(
					Vec3.atCenterOf(first).distanceToSqr(goat.position()),
					Vec3.atCenterOf(second).distanceToSqr(goat.position())
				));
				return candidates.get(0);
			}
		}

		return null;
	}

	private static boolean canWalkTo(Goat goat, BlockPos pos) {
		Path path = goat.getNavigation().createPath(pos, 0);
		return path != null && path.canReach();
	}

	private static List<BlockPos> findLandingSpots(ServerLevel level, Player owner, Goat goat) {
		BlockPos base = owner.blockPosition();
		List<BlockPos> spots = new ArrayList<>();

		// Prefer a spot next to the owner so FOLLOW_DISTANCE does not land inside the player.
		for (int distance = 1; distance <= 2; distance++) {
			for (int x = -distance; x <= distance; x++) {
				for (int z = -distance; z <= distance; z++) {
					if (Math.max(Math.abs(x), Math.abs(z)) != distance) {
						continue;
					}

					BlockPos pos = base.offset(x, 0, z);

					if (isStandable(level, pos)) {
						spots.add(pos);
					}
				}
			}
		}

		if (spots.isEmpty() && isStandable(level, base)) {
			spots.add(base);
		}

		spots.sort((first, second) -> Double.compare(
			Vec3.atCenterOf(first).distanceToSqr(goat.position()),
			Vec3.atCenterOf(second).distanceToSqr(goat.position())
		));
		return spots;
	}

	private static boolean isStandable(ServerLevel level, BlockPos pos) {
		if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
			return false;
		}

		BlockState state = level.getBlockState(pos);

		if (!state.isAir() || !level.getBlockState(pos.above()).isAir()) {
			return false;
		}

		return level.getBlockState(pos.below()).isSolid();
	}
}
