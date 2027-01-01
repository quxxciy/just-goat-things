package com.justgoatthings.taming;

import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageData;
import com.justgoatthings.startle.GoatStartle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Scripted reaction of a wild goat that is leashed to a player: both the goat and the player are launched upward
 * (the goat reaches the configured height), then the goat homes in and rams the player in the air. The lead snaps
 * when the airborne ram starts; after the hit (or timeout) the goat is offended and flees.
 */
public final class WildGoatLeash {
	public static final Activity ACTIVITY = new Activity("justgoatthings:wild_leash");
	private static final int PHASE_LAUNCH = 1;
	private static final int PHASE_AIR_RAM = 2;

	private WildGoatLeash() {
	}

	public static boolean isActive(Goat goat) {
		int phase = GoatTaming.data(goat).getWildLeashPhase();
		return phase == PHASE_LAUNCH || phase == PHASE_AIR_RAM;
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatTamingData data = GoatTaming.data(goat);
		long now = level.getGameTime();

		if (GoatStartle.isActive(goat)) {
			data.clearWildLeash();
			return;
		}

		UUID tracked = data.getWildLeashPlayer();

		if (tracked == null) {
			if (goat.getLeashHolder() instanceof Player player && isEligible(level, goat, player, data)) {
				start(level, goat, player, data, now);
			}

			return;
		}

		Player player = level.getServer().getPlayerList().getPlayer(tracked);

		if (player == null || !isStillValid(level, goat, player, data)) {
			data.clearWildLeash();
			return;
		}

		if (data.getWildLeashPhase() == PHASE_LAUNCH) {
			if (!(goat.getLeashHolder() instanceof Player holder) || !tracked.equals(holder.getUUID())) {
				data.clearWildLeash();
				return;
			}

			if (!data.isWildLeashPlayerLaunched()
				&& (now >= data.getWildLeashPlayerLaunchTick() || now >= data.getWildLeashPhaseEndTick())) {
				launchPlayer(player, data);
			}

			if (now >= data.getWildLeashPhaseEndTick()) {
				startAirRam(level, goat, data, now);
			}

			return;
		}

		if (data.getWildLeashPhase() == PHASE_AIR_RAM) {
			if (now >= data.getWildLeashPhaseEndTick()) {
				finish(level, goat, player, data, now, true);
				return;
			}

			if (goat.getBoundingBox().inflate(0.5).intersects(player.getBoundingBox())
				|| goat.distanceToSqr(player) <= 1.0) {
				finish(level, goat, player, data, now, false);
				return;
			}

			Vec3 target = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
			Vec3 self = goat.position().add(0.0, goat.getBbHeight() * 0.5, 0.0);
			Vec3 delta = target.subtract(self);
			double distance = delta.length();

			if (distance > 1.0E-4) {
				double step = Math.min(JustGoatThingsConfig.wildLeashAirRamSpeed(), distance);
				goat.setDeltaMovement(delta.normalize().scale(step));
			}
		}
	}

	private static boolean isEligible(ServerLevel level, Goat goat, Player player, GoatTamingData data) {
		if (data.isTamed() || goat.isBaby() || goat.isPassenger() || !goat.isAlive() || goat.isRemoved()) {
			return false;
		}

		if (GoatStartle.isActive(goat)) {
			return false;
		}

		if (GoatTaming.isTamingActive(goat) || GoatForage.isFighting(goat) || GoatClimb.isDriving(goat)) {
			return false;
		}

		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			return false;
		}

		return isUsablePlayer(level, player);
	}

	private static boolean isStillValid(ServerLevel level, Goat goat, Player player, GoatTamingData data) {
		return !data.isTamed()
			&& !goat.isRemoved()
			&& goat.isAlive()
			&& !GoatStartle.isActive(goat)
			&& isUsablePlayer(level, player);
	}

	private static boolean isUsablePlayer(ServerLevel level, Player player) {
		return player.level() == level
			&& player.isAlive()
			&& !player.isRemoved()
			&& !player.isSpectator();
	}

	private static void start(ServerLevel level, Goat goat, Player player, GoatTamingData data, long now) {
		double launchVelocity = launchVelocityForHeight(JustGoatThingsConfig.wildLeashJumpHeight());

		Brain<?> brain = goat.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		goat.getNavigation().stop();
		goat.setDeltaMovement(0.0, launchVelocity, 0.0);
		goat.needsSync = true;

		data.setWildLeashPlayer(player.getUUID());
		data.setWildLeashPhase(PHASE_LAUNCH);
		data.setWildLeashPhaseEndTick(now + JustGoatThingsConfig.wildLeashLaunchDelayTicks());
		data.setWildLeashPlayerLaunchTick(now + JustGoatThingsConfig.wildLeashPlayerLaunchDelayTicks());
		data.setWildLeashPlayerLaunched(false);
		GoatLeash.log("WILD launch goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player)
			+ " height=" + JustGoatThingsConfig.wildLeashJumpHeight());
	}

	private static void launchPlayer(Player player, GoatTamingData data) {
		double launchVelocity = launchVelocityForHeight(JustGoatThingsConfig.wildLeashJumpHeight())
			* JustGoatThingsConfig.wildLeashPlayerLaunchMultiplier();
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(motion.x, launchVelocity, motion.z);
		// ServerEntity sends this velocity to tracking players and to the player themselves.
		// In 26.1.2 the flag is called hurtMarked; it was renamed to syncVelocity in 26.3.
		player.hurtMarked = true;
		data.setWildLeashPlayerLaunched(true);
		GoatLeash.log("WILD player launch player=" + GoatTaming.playerDesc(player)
			+ " velocity=" + launchVelocity);
	}

	private static void startAirRam(ServerLevel level, Goat goat, GoatTamingData data, long now) {
		data.setWildLeashPhase(PHASE_AIR_RAM);
		data.setWildLeashPhaseEndTick(now + JustGoatThingsConfig.wildLeashAirRamTimeoutTicks());
		GoatLeash.dropLeash(level, goat, "wild_leash");
		GoatLeash.log("WILD air ram start goat=" + GoatTaming.goatDesc(goat));
	}

	private static void finish(
		ServerLevel level,
		Goat goat,
		Player player,
		GoatTamingData data,
		long now,
		boolean timeout
	) {
		if (timeout) {
			GoatLeash.log("WILD air ram timeout goat=" + GoatTaming.goatDesc(goat)
				+ " player=" + GoatTaming.playerDesc(player));
			data.startOffended(now + JustGoatThingsConfig.offendedDurationTicks());
		} else {
			GoatForageData forageData = GoatForage.data(goat);
			boolean previousIgnore = forageData.isIgnorePlayerProtection();
			forageData.setIgnorePlayerProtection(true);
			forageData.setPatienceStrike(false);
			forageData.setSprintStrike(false);
			GoatForage.performFightRam(level, goat, player, now, "wild_leash");
			forageData.setIgnorePlayerProtection(previousIgnore);

			// The startle roll happens only after the actual hit, never on the timeout path. A successful startle
			// replaces the offended/flee outcome; the hit may have extended offendedUntil, so reset it explicitly.
			boolean alreadyStartled = GoatStartle.isActive(goat);
			boolean started = GoatStartle.tryStart(level, goat, "leash", now);

			if (alreadyStartled || started) {
				// performFightRam may have restored the offended state from the hit; a successful startle must not
				// leave the goat offended, so clear it completely.
				GoatTaming.data(goat).clearActiveTaming();
			} else {
				data.startOffended(now + JustGoatThingsConfig.offendedDurationTicks());
			}
		}

		data.clearWildLeash();
	}

	private static double launchVelocityForHeight(double height) {
		double low = 0.0;
		double high = 3.0;

		for (int i = 0; i < 32; i++) {
			double middle = (low + high) * 0.5;

			if (apexHeight(middle) < height) {
				low = middle;
			} else {
				high = middle;
			}
		}

		return high;
	}

	private static double apexHeight(double velocity) {
		double y = 0.0;
		double max = 0.0;
		double v = velocity;

		for (int tick = 0; tick < 200; tick++) {
			y += v;

			if (y > max) {
				max = y;
			}

			v = (v - 0.08) * 0.98;

			if (v <= 0.0 && y <= 0.0) {
				break;
			}
		}

		return max;
	}
}
