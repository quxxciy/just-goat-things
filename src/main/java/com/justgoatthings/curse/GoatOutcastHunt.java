package com.justgoatthings.curse;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.WildGoatLeash;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistent outcast hunt: while a wild adult goat (not a herd mother) and its cursed target are in the same biome,
 * the goat drops its ordinary activities, chases the player and repeatedly starts the normal fight/run-up system.
 *
 * <p>The goat never follows the target out of the biome in which the hunt started. If the target crosses a biome
 * border (or the goat does), the hunt is cleared and the goat returns to its usual activities. Goat-vs-goat fights
 * still take priority over the hunt (see {@code GoatAiMixin}), so the ordinary random/crowd fight chances remain.</p>
 */
public final class GoatOutcastHunt {
	public static final Activity HUNT_ACTIVITY = new Activity("justgoatthings:outcast_hunt");

	private GoatOutcastHunt() {
	}

	public static GoatOutcastHuntData data(Goat goat) {
		return ((GoatOutcastHuntAccess)(Object)goat).jgt$getOutcastHuntData();
	}

	public static boolean isHunting(Goat goat) {
		return data(goat).hasTarget();
	}

	public static boolean sameBiome(ServerLevel level, Goat goat, Player player) {
		return level.getBiome(goat.blockPosition()).equals(level.getBiome(player.blockPosition()));
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatOutcastHuntData data = data(goat);
		long now = level.getGameTime();

		if (goat.isBaby()
			|| GoatTaming.isTamed(goat)
			|| GoatHerd.isMother(goat)
			|| GoatStartle.isActive(goat)
			|| WildGoatLeash.isActive(goat)) {
			data.clear();
			return;
		}

		UUID targetId = data.getTargetPlayer();
		ResourceKey<Biome> targetBiome = data.getTargetBiome();

		if (targetId != null) {
			Player target = level.getServer().getPlayerList().getPlayer(targetId);

			if (!isValidTarget(level, goat, target, targetBiome)) {
				clearTarget(level, goat);
			}
		}

		if (now < data.getNextSearchTick()) {
			return;
		}

		int interval = JustGoatThingsConfig.cursedHuntSearchIntervalTicks();
		data.setNextSearchTick(now + interval + Math.floorMod(goat.getId(), interval));

		if (data.hasTarget() || !GoatCurse.hasCursedPlayers()) {
			return;
		}

		double radius = JustGoatThingsConfig.cursedHuntRadius();

		if (radius <= 0.0) {
			return;
		}

		Optional<ResourceKey<Biome>> biome = level.getBiome(goat.blockPosition()).unwrapKey();

		if (biome.isEmpty()) {
			return;
		}

		Player nearest = findNearestTarget(level, goat, biome.get(), radius);

		if (nearest == null) {
			return;
		}

		data.setTargetPlayer(nearest.getUUID());
		data.setTargetBiome(biome.get());

		if (GoatClimb.isDriving(goat)) {
			GoatClimb.cancel(level, goat, "outcast hunt");
		}

		JustGoatThings.LOGGER.info("[curse] HUNT start goat={} player={} biome={}",
			GoatTaming.goatDesc(goat),
			GoatTaming.playerDesc(nearest),
			biome.get().identifier()
		);
	}

	public static @Nullable Player getTarget(ServerLevel level, Goat goat) {
		GoatOutcastHuntData data = data(goat);
		UUID targetId = data.getTargetPlayer();

		if (targetId == null) {
			return null;
		}

		Player target = level.getServer().getPlayerList().getPlayer(targetId);

		if (!isValidTarget(level, goat, target, data.getTargetBiome())) {
			clearTarget(level, goat);
			return null;
		}

		return target;
	}

	private static void clearTarget(ServerLevel level, Goat goat) {
		GoatOutcastHuntData data = data(goat);
		data.clear();
		int interval = JustGoatThingsConfig.cursedHuntSearchIntervalTicks();
		data.setNextSearchTick(level.getGameTime() + interval);
	}

	private static @Nullable Player findNearestTarget(
		ServerLevel level,
		Goat goat,
		ResourceKey<Biome> biome,
		double radius
	) {
		double radiusSqr = radius * radius;
		Player nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Player candidate : level.getEntitiesOfClass(
			Player.class,
			goat.getBoundingBox().inflate(radius),
			player -> player.level() == level
				&& player.isAlive()
				&& !player.isRemoved()
				&& !player.isSpectator()
				&& GoatCurse.isCursed(player)
				&& level.getBiome(player.blockPosition()).is(biome)
				&& goat.distanceToSqr(player) <= radiusSqr
		)) {
			double distance = goat.distanceToSqr(candidate);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = candidate;
			}
		}

		return nearest;
	}

	private static boolean isValidTarget(
		ServerLevel level,
		Goat goat,
		@Nullable Player player,
		@Nullable ResourceKey<Biome> targetBiome
	) {
		if (targetBiome == null || player == null) {
			return false;
		}

		if (player.level() != level
			|| !player.isAlive()
			|| player.isRemoved()
			|| player.isSpectator()
			|| !GoatCurse.isCursed(player)) {
			return false;
		}

		return level.getBiome(goat.blockPosition()).is(targetBiome)
			&& level.getBiome(player.blockPosition()).is(targetBiome);
	}
}
