package com.justgoatthings.curse;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.patience.GoatPatience;
import com.justgoatthings.registry.ModEffects;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.WildGoatLeash;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The "horn of a killed goat" curse.
 *
 * <p>The source of truth is the owner UUID stored in the horn stack itself. A player is cursed while they have a horn
 * with their UUID in their inventory, or while a loaded item entity on the ground still carries a horn with their UUID.
 * Dropping the horn does not clear the curse; another player picking it up overwrites the owner. Containers are not
 * scanned, so putting the horn away (or destroying it) ends the curse. The visible "Mountain Outcast" effect is only
 * an indicator and is refreshed from that periodic scan.</p>
 */
public final class GoatCurse {
	private static final String OWNER_TAG = "CursedOwner";
	private static final int EFFECT_DURATION_MULTIPLIER = 2;

	private static Set<UUID> cursedPlayers = Set.of();
	private static boolean checkRequested;

	private GoatCurse() {
	}

	public static boolean isCursedHorn(ItemStack stack) {
		return stack.is(ModItems.CURSED_GOAT_HORN);
	}

	public static Optional<UUID> getOwner(ItemStack stack) {
		if (!isCursedHorn(stack)) {
			return Optional.empty();
		}

		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
			.copyTag()
			.getString(OWNER_TAG)
			.flatMap(GoatCurse::parseUuid);
	}

	public static void setOwner(ItemStack stack, UUID owner) {
		if (!isCursedHorn(stack)) {
			return;
		}

		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(OWNER_TAG, owner.toString()));
		checkRequested = true;
	}

	public static void onInventoryTick(ItemStack stack, @Nullable Player player) {
		if (player == null || !isCursedHorn(stack)) {
			return;
		}

		UUID playerId = player.getUUID();

		if (!playerId.equals(getOwner(stack).orElse(null))) {
			setOwner(stack, playerId);
		}
	}

	public static boolean isCursed(Player player) {
		return cursedPlayers.contains(player.getUUID());
	}

	/**
	 * True while the player is an outcast: the cursed horn is present or the visible "Mountain Outcast" effect is
	 * active. The effect is the marker the curse scan gives out, but checking it as well keeps the gameplay behaviour
	 * in sync with the visible effect (and lets the effect alone, e.g. from a command, trigger the same behaviour).
	 */
	public static boolean isOutcast(Player player) {
		return isCursed(player) || player.hasEffect(ModEffects.MOUNTAIN_OUTCAST);
	}

	public static boolean hasCursedPlayers() {
		return !cursedPlayers.isEmpty();
	}

	public static void tick(MinecraftServer server) {
		int interval = JustGoatThingsConfig.curseCheckIntervalTicks();

		if (!checkRequested && server.getTickCount() % interval != 0) {
			return;
		}

		checkRequested = false;
		Set<UUID> groundOwners = new HashSet<>();

		for (ServerLevel level : server.getAllLevels()) {
			for (ItemEntity item : level.getEntities(EntityTypes.ITEM, entity -> isCursedHorn(entity.getItem()))) {
				getOwner(item.getItem()).ifPresent(groundOwners::add);
			}
		}

		Set<UUID> cursed = new HashSet<>();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID playerId = player.getUUID();
			boolean ownedInInventory = false;
			Inventory inventory = player.getInventory();

			for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
				ItemStack stack = inventory.getItem(slot);

				if (!isCursedHorn(stack)) {
					continue;
				}

				if (!playerId.equals(getOwner(stack).orElse(null))) {
					setOwner(stack, playerId);
				}

				ownedInInventory = true;
			}

			if (ownedInInventory || groundOwners.contains(playerId)) {
				cursed.add(playerId);
			}
		}

		Set<UUID> previous = cursedPlayers;
		cursedPlayers = cursed;
		int effectDuration = Math.max(40, interval * EFFECT_DURATION_MULTIPLIER + 20);

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			boolean active = cursed.contains(player.getUUID());

			if (active) {
				// Refresh only when needed so the effect does not flicker between scan intervals.
				MobEffectInstance current = player.getEffect(ModEffects.MOUNTAIN_OUTCAST);

				if (current == null || current.getDuration() <= interval) {
					player.addEffect(new MobEffectInstance(
						ModEffects.MOUNTAIN_OUTCAST,
						effectDuration,
						0,
						false,
						true,
						true
					));
				}
			} else if (player.hasEffect(ModEffects.MOUNTAIN_OUTCAST)) {
				player.removeEffect(ModEffects.MOUNTAIN_OUTCAST);
			}
		}

		if (!previous.equals(cursed)) {
			JustGoatThings.LOGGER.info("[curse] active players={}", cursed);
		}

		// Any owner writes performed by this scan are already reflected in the freshly computed set.
		checkRequested = false;
	}

	/**
	 * Wild adult goats (except the herd mother) may charge a cursed player out of the blue. The check is staggered by
	 * goat id and reuses the normal fight/run-up system. Tamed goats and kids never take part; the herd mother is
	 * completely blind to cursed players.
	 */
	public static void tickGoat(ServerLevel level, Goat goat) {
		if (cursedPlayers.isEmpty()
			|| goat.isBaby()
			|| GoatTaming.isTamed(goat)
			|| GoatHerd.isMother(goat)
			|| GoatStartle.isActive(goat)
			|| WildGoatLeash.isActive(goat)) {
			return;
		}

		long now = level.getGameTime();
		int interval = JustGoatThingsConfig.patienceCheckIntervalTicks();

		if (Math.floorMod(now + goat.getId(), interval) != 0L) {
			return;
		}

		double radius = JustGoatThingsConfig.cursedRamRadius();

		if (radius <= 0.0) {
			return;
		}

		double radiusSqr = radius * radius;
		Player nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Player player : level.getEntitiesOfClass(
			Player.class,
			goat.getBoundingBox().inflate(radius),
			candidate -> candidate.isAlive()
				&& !candidate.isRemoved()
				&& !candidate.isSpectator()
				&& candidate.level() == level
				&& isCursed(candidate)
				&& GoatOutcastHunt.sameBiome(level, goat, candidate)
				&& !GoatTaming.isProtected(candidate)
				&& goat.distanceToSqr(candidate) <= radiusSqr
		)) {
			double distance = goat.distanceToSqr(player);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = player;
			}
		}

		if (nearest == null) {
			return;
		}

		if (level.getRandom().nextDouble() >= JustGoatThingsConfig.cursedRamChance()) {
			return;
		}

		if (GoatForage.startPlayerStrike(
			level,
			goat,
			nearest,
			now,
			JustGoatThingsConfig.fightDurationTicks()
		)) {
			GoatPatience.data(goat).reset();
			JustGoatThings.LOGGER.info("[curse] STRIKE goat={} player={}",
				GoatTaming.goatDesc(goat),
				GoatTaming.playerDesc(nearest)
			);
		}
	}

	public static void clear() {
		cursedPlayers = Set.of();
		checkRequested = false;
	}

	private static Optional<UUID> parseUuid(String text) {
		try {
			return Optional.of(UUID.fromString(text));
		} catch (IllegalArgumentException e) {
			return Optional.empty();
		}
	}
}
