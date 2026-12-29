package com.justgoatthings.taming;

import com.google.common.collect.ImmutableMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public class GoatTamingBehavior extends Behavior<Goat> {
	private long nextFleeTargetTick;
	private long nextLickingDebugTick;

	public GoatTamingBehavior() {
		super(ImmutableMap.of());
	}

	@Override
	protected boolean timedOut(long timestamp) {
		return false;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, Goat body) {
		return GoatTaming.isTamingActive(body);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		return GoatTaming.isTamingActive(body);
	}

	@Override
	protected void start(ServerLevel level, Goat body, long timestamp) {
		this.nextFleeTargetTick = 0L;
		this.nextLickingDebugTick = 0L;
		GoatTaming.log("MOVE start goat=" + GoatTaming.goatDesc(body)
			+ " state=" + GoatTaming.data(body).getTamingState()
			+ " tick=" + timestamp);
	}

	@Override
	protected void tick(ServerLevel level, Goat goat, long timestamp) {
		GoatTamingData data = GoatTaming.data(goat);
		Brain<?> brain = goat.getBrain();

		switch (data.getTamingState()) {
			case GoatTamingData.STATE_INTERESTED -> {
				Player player = getTargetPlayer(level, data);

				if (player == null) {
					return;
				}

				brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true));

				if (goat.distanceToSqr(player) > 9.0) {
					brain.setMemory(
						MemoryModuleType.WALK_TARGET,
						new WalkTarget(new EntityTracker(player, false), 1.2F, 2)
					);
				} else {
					brain.eraseMemory(MemoryModuleType.WALK_TARGET);
				}
			}
			case GoatTamingData.STATE_LICKING -> {
				BlockPos blockPos = data.getTamingBlockPos();

				if (blockPos == null) {
					return;
				}

				BlockPos approachPos = findApproachPos(goat, blockPos);
				brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(blockPos));
				double distanceSqr = goat.distanceToSqr(Vec3.atCenterOf(blockPos));

				if (distanceSqr > 6.25) {
					brain.setMemory(
						MemoryModuleType.WALK_TARGET,
						new WalkTarget(new BlockPosTracker(approachPos), 1.2F, 1)
					);
				} else {
					brain.eraseMemory(MemoryModuleType.WALK_TARGET);
				}

				if (timestamp >= this.nextLickingDebugTick) {
					this.nextLickingDebugTick = timestamp + 20L;
					GoatTaming.log("MOVE licking goat=" + GoatTaming.goatDesc(goat)
						+ " block=" + blockPos.toShortString()
						+ " approach=" + approachPos.toShortString()
						+ " dist=" + GoatTaming.fmt(Math.sqrt(distanceSqr))
						+ " navDone=" + goat.getNavigation().isDone()
						+ " navStuck=" + goat.getNavigation().isStuck()
						+ " hasPath=" + (goat.getNavigation().getPath() != null)
						+ " licks=" + data.getLickCount()
						+ " nextLick=" + data.getNextLickTick()
						+ " tick=" + timestamp);
				}
			}
			case GoatTamingData.STATE_OFFENDED -> {
				if (timestamp < this.nextFleeTargetTick) {
					return;
				}

				this.nextFleeTargetTick = timestamp + 10L;
				Player player = getTargetPlayer(level, data);
				Vec3 target = findFleeTarget(goat, player);

				if (target != null) {
					brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 1.5F, 0));
					GoatTaming.log("MOVE flee goat=" + GoatTaming.goatDesc(goat)
						+ " player=" + GoatTaming.playerDesc(player)
						+ " target=" + GoatTaming.fmt(target.x) + "," + GoatTaming.fmt(target.y) + "," + GoatTaming.fmt(target.z)
						+ " tick=" + timestamp);
				} else {
					brain.eraseMemory(MemoryModuleType.WALK_TARGET);
					GoatTaming.log("MOVE flee no target goat=" + GoatTaming.goatDesc(goat)
						+ " player=" + GoatTaming.playerDesc(player)
						+ " tick=" + timestamp);
				}
			}
			default -> {
				// No movement while idle.
			}
		}
	}

	@Override
	protected void stop(ServerLevel level, Goat body, long timestamp) {
		Brain<?> brain = body.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		GoatTaming.log("MOVE stop goat=" + GoatTaming.goatDesc(body) + " tick=" + timestamp);
	}

	private static BlockPos findApproachPos(Goat goat, BlockPos blockPos) {
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;

		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos candidate = blockPos.relative(direction);

			if (!goat.getNavigation().isStableDestination(candidate)) {
				continue;
			}

			double distance = candidate.distSqr(goat.blockPosition());

			if (distance < bestDistance) {
				bestDistance = distance;
				best = candidate;
			}
		}

		return best != null ? best : blockPos;
	}

	private static @Nullable Vec3 findFleeTarget(Goat goat, @Nullable Player player) {
		Vec3 target = null;

		if (player != null) {
			target = DefaultRandomPos.getPosAway(goat, 8, 5, player.position());
		}

		if (target == null) {
			target = DefaultRandomPos.getPos(goat, 8, 5);
		}

		if (target == null && player != null) {
			Vec3 away = goat.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);

			if (away.lengthSqr() > 1.0E-4) {
				Vec3 candidate = goat.position().add(away.normalize().scale(6.0));
				target = new Vec3(candidate.x, goat.getY(), candidate.z);
			}
		}

		return target;
	}

	private static @Nullable Player getTargetPlayer(ServerLevel level, GoatTamingData data) {
		UUID uuid = data.getTamingPlayer();

		if (uuid == null) {
			return null;
		}

		Player player = level.getServer().getPlayerList().getPlayer(uuid);

		return player != null && player.level() == level ? player : null;
	}
}
