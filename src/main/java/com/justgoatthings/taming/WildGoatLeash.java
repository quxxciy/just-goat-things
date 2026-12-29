package com.justgoatthings.taming;

import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Scripted reaction of a wild goat that is leashed to a player: it jumps away, drags the player about three blocks
 * (the pull strength is configurable), snaps the lead and starts its normal offended ram. Tamed goats and goats tied
 * to a fence are not affected by this scenario.
 */
public final class WildGoatLeash {
	public static final Activity ACTIVITY = new Activity("justgoatthings:wild_leash");
	private static final int PHASE_PULL = 1;

	private WildGoatLeash() {
	}

	public static boolean isPulling(Goat goat) {
		return GoatTaming.data(goat).getWildLeashPhase() == PHASE_PULL;
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatTamingData data = GoatTaming.data(goat);
		long now = level.getGameTime();
		UUID tracked = data.getWildLeashPlayer();

		if (tracked != null) {
			if (data.getWildLeashPhase() != PHASE_PULL) {
				data.clearWildLeash();
				return;
			}

			if (!(goat.getLeashHolder() instanceof Player player)
				|| !tracked.equals(player.getUUID())
				|| !isEligible(level, goat, player, data)) {
				data.clearWildLeash();
				return;
			}

			if (now >= data.getWildLeashPullEndTick()) {
				finish(level, goat, player, data, now);
			}

			return;
		}

		if (goat.getLeashHolder() instanceof Player player && isEligible(level, goat, player, data)) {
			start(level, goat, player, data, now);
		}
	}

	private static boolean isEligible(ServerLevel level, Goat goat, Player player, GoatTamingData data) {
		if (data.isTamed() || goat.isBaby() || goat.isPassenger() || !goat.isAlive() || goat.isRemoved()) {
			return false;
		}

		if (GoatTaming.isTamingActive(goat) || GoatForage.isFighting(goat) || GoatClimb.isDriving(goat)) {
			return false;
		}

		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			return false;
		}

		return player.level() == level
			&& player.isAlive()
			&& !player.isRemoved()
			&& !player.isSpectator();
	}

	private static void start(ServerLevel level, Goat goat, Player player, GoatTamingData data, long now) {
		Vec3 direction = new Vec3(goat.getX() - player.getX(), 0.0, goat.getZ() - player.getZ());

		if (direction.lengthSqr() < 1.0E-4) {
			Vec3 look = goat.getLookAngle();
			direction = new Vec3(look.x, 0.0, look.z);
		}

		if (direction.lengthSqr() < 1.0E-4) {
			direction = new Vec3(1.0, 0.0, 0.0);
		}

		direction = direction.normalize();

		Brain<?> brain = goat.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		goat.getNavigation().stop();

		goat.getJumpControl().jump();
		Vec3 motion = goat.getDeltaMovement();
		double forward = JustGoatThingsConfig.wildLeashJumpForwardSpeed();
		goat.setDeltaMovement(
			motion.x + direction.x * forward,
			motion.y,
			motion.z + direction.z * forward
		);

		player.knockback(
			JustGoatThingsConfig.wildLeashPullStrength(),
			-direction.x,
			-direction.z,
			level.damageSources().mobAttack(goat),
			0.0F
		);

		data.setWildLeashPlayer(player.getUUID());
		data.setWildLeashPhase(PHASE_PULL);
		data.setWildLeashPullEndTick(now + JustGoatThingsConfig.wildLeashPullTicks());
		GoatLeash.log("WILD pull goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player)
			+ " ticks=" + JustGoatThingsConfig.wildLeashPullTicks());
	}

	private static void finish(ServerLevel level, Goat goat, Player player, GoatTamingData data, long now) {
		data.startOffended(now + JustGoatThingsConfig.offendedDurationTicks());
		boolean started = GoatForage.startWildLeashStrike(
			level,
			goat,
			player,
			now,
			JustGoatThingsConfig.fightDurationTicks()
		);
		GoatLeash.dropLeash(level, goat, "wild_leash");
		data.clearWildLeash();

		if (!started) {
			GoatLeash.log("WILD strike failed goat=" + GoatTaming.goatDesc(goat)
				+ " player=" + GoatTaming.playerDesc(player));
		}
	}
}
