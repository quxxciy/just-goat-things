package com.justgoatthings.taming;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Optional;

/**
 * Stage 4 leash rules for tamed goats. A goat tied to a fence keeps its tamed state and is still suppressed from
 * following, pushing and teleporting, but it roams with its normal WANDER activities. It may still ram players, but
 * never other mobs, and the leash snaps as soon as a ram against a player starts.
 */
public final class GoatLeash {
	private GoatLeash() {
	}

	public static boolean isTiedToFence(Goat goat) {
		return goat.getLeashHolder() instanceof LeashFenceKnotEntity;
	}

	public static boolean isTamedTiedToFence(Goat goat) {
		return GoatTaming.isTamed(goat) && isTiedToFence(goat);
	}

	/**
	 * Tamed goats tied to a fence suppress vanilla ram targets that are not players.
	 */
	public static boolean suppressMobRamTarget(Goat goat, LivingEntity target) {
		return isTamedTiedToFence(goat) && !(target instanceof Player);
	}

	/**
	 * Rolls the chance that a tamed goat tied to a fence starts a ram against a nearby player. The strike uses the
	 * normal custom fight and respects shift+salt protection; a successful roll snaps the leash at the start.
	 */
	public static void tickLeashedRamChance(ServerLevel level, Goat goat, GoatTamingData data, long now) {
		if (!isTamedTiedToFence(goat)) {
			return;
		}

		if (now < data.getNextLeashedRamCheckTick()) {
			return;
		}

		int interval = JustGoatThingsConfig.leashedRamCheckIntervalTicks();
		data.setNextLeashedRamCheckTick(now + interval);

		double chance = JustGoatThingsConfig.leashedRamChance();

		if (chance <= 0.0 || level.getRandom().nextDouble() >= chance) {
			return;
		}

		double radius = JustGoatThingsConfig.leashedRamTriggerRadius();
		double radiusSqr = radius * radius;
		List<Player> players = level.getEntitiesOfClass(
			Player.class,
			goat.getBoundingBox().inflate(radius),
			player -> player.isAlive()
				&& !player.isRemoved()
				&& !player.isSpectator()
				&& player.level() == level
				&& !GoatTaming.isProtected(player)
				&& player.distanceToSqr(goat) <= radiusSqr
		);

		if (players.isEmpty()) {
			return;
		}

		Player nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Player player : players) {
			double distance = player.distanceToSqr(goat);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = player;
			}
		}

		if (nearest != null) {
			GoatForage.startLeashedStrike(level, goat, nearest, now);
		}
	}

	/**
	 * Breaks the leash when a tamed goat tied to a fence starts a vanilla ram against a player. Vanilla keeps the
	 * chosen ram target in LOOK_TARGET while preparing and RAM_TARGET exists as soon as the charge starts.
	 */
	public static void reconcilePlayerRam(ServerLevel level, Goat goat) {
		if (!isTamedTiedToFence(goat)) {
			return;
		}

		Brain<?> brain = goat.getBrain();

		if (!brain.hasMemoryValue(MemoryModuleType.RAM_TARGET)) {
			return;
		}

		Optional<PositionTracker> look = brain.getMemory(MemoryModuleType.LOOK_TARGET);

		if (look.isPresent() && look.get() instanceof EntityTracker tracker && tracker.getEntity() instanceof Player) {
			breakLeash(level, goat, "ram_player");
		}
	}

	/**
	 * Drops the lead item when the leash snaps, like vanilla's too-far behaviour. The goat's tamed state is kept.
	 */
	public static void breakLeash(ServerLevel level, Goat goat, String reason) {
		if (!isTiedToFence(goat)) {
			return;
		}

		dropLeash(level, goat, reason);
	}

	/**
	 * Drops any lead attached to the goat, including a lead held by a player. The lead item is dropped.
	 */
	public static void dropLeash(ServerLevel level, Goat goat, String reason) {
		if (!goat.isLeashed()) {
			return;
		}

		goat.dropLeash();
		log("BREAK goat=" + GoatTaming.goatDesc(goat)
			+ " reason=" + reason
			+ " tick=" + level.getGameTime());
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[leash] {}", message);
	}
}
