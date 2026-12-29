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
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lets a tamed following goat long-jump up to its owner when the owner is above and no normal path or climb route
 * exists. The jump uses the vanilla long-jump velocity and trajectory calculation, limited by config height/range.
 */
public final class GoatFollowJump {
	private static final int[] JUMP_ANGLES = {65, 70, 75, 80};

	private GoatFollowJump() {
	}

	public static boolean tryJumpToOwner(ServerLevel level, Goat goat, Player owner, long now) {
		if (!goat.onGround() || !owner.onGround()) {
			return false;
		}

		if (goat.getBrain().hasMemoryValue(MemoryModuleType.LONG_JUMP_MID_JUMP)
			|| goat.getBrain().hasMemoryValue(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS)) {
			return false;
		}

		double verticalGap = owner.getY() - goat.getY();

		if (verticalGap <= 1.5 || verticalGap > JustGoatThingsConfig.followJumpMaxHeight()) {
			return false;
		}

		double dx = owner.getX() - goat.getX();
		double dz = owner.getZ() - goat.getZ();
		double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
		double maxHorizontal = JustGoatThingsConfig.followJumpMaxHorizontalDistance();

		if (horizontalDistance > maxHorizontal) {
			return false;
		}

		List<BlockPos> landingSpots = findLandingSpots(level, owner);

		if (landingSpots.isEmpty()) {
			return false;
		}

		float jumpVelocity = (float)(goat.getAttributeValue(Attributes.JUMP_STRENGTH)
			* GoatAi.MAX_JUMP_VELOCITY_MULTIPLIER);

		for (BlockPos landing : landingSpots) {
			for (int angle : JUMP_ANGLES) {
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

				GoatTamingData data = GoatTaming.data(goat);
				goat.setDiscardFriction(true);
				goat.getNavigation().stop();
				goat.setDeltaMovement(vector.get());
				goat.getBrain().setMemory(MemoryModuleType.LONG_JUMP_MID_JUMP, true);

				if (JustGoatThingsConfig.followJumpCooldownTicks() > 0) {
					goat.getBrain().setMemory(
						MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS,
						JustGoatThingsConfig.followJumpCooldownTicks()
					);
				}

				goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
				data.setFollowJumpInProgress(true);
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
					+ " tick=" + now);
				return true;
			}
		}

		return false;
	}

	private static List<BlockPos> findLandingSpots(ServerLevel level, Player owner) {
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

		if (isStandable(level, base)) {
			spots.add(base);
		}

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
