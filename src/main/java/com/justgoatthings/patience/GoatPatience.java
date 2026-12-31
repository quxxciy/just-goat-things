package com.justgoatthings.patience;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.curse.GoatCurse;
import com.justgoatthings.curse.GoatOutcastHunt;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.horn.PlayerGoatHornsItem;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.WildGoatLeash;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Patience/aggression of wild goats towards a player who lingers near their forage activity.
 *
 * <p>The timer grows by the check interval while the goat is pathing to or licking a salt/calcite target and the
 * nearest player is not protected by shift+salt. Progress is frozen during taming and while the tracked player has
 * the shift+salt immunity. A completed deadline starts the normal goat fight activity against that player.</p>
 */
public final class GoatPatience {
	private GoatPatience() {
	}

	public static GoatPatienceData data(Goat goat) {
		return ((GoatPatienceAccess)(Object)goat).jgt$getPatienceData();
	}

	public static boolean isAlert(Goat goat) {
		GoatPatienceData data = data(goat);
		return data.getTrackedPlayer() != null
			&& data.getPatienceTicks() >= currentAlertThreshold(goat);
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatPatienceData data = data(goat);
		long now = level.getGameTime();

		if (GoatStartle.isActive(goat) || WildGoatLeash.isActive(goat)) {
			return;
		}

		if (GoatOutcastHunt.isHunting(goat)) {
			// The hunt owns the goat's attention; do not let patience pick a different player meanwhile.
			reset(level, goat, data, "outcast hunt");
			return;
		}

		data.pruneCooldowns(now);

		if (goat.isBaby() || GoatTaming.isTamed(goat)) {
			reset(level, goat, data, "not wild adult");
			return;
		}

		// Patience is intentionally independent of the goat's current activity/state: wild adult goats accumulate
		// it in forage, idle, taming, offended, leashed, fight and breeding states alike. Only tamed goats and
		// babies are excluded (checked above); shift+salt still freezes the counter below.
		double radius = GoatHerd.isMother(goat)
			? JustGoatThingsConfig.herdMotherPatienceTriggerRadius()
			: JustGoatThingsConfig.patienceTriggerRadius();
		UUID trackedId = data.getTrackedPlayer();
		Player tracked = trackedId == null ? null : level.getServer().getPlayerList().getPlayer(trackedId);

		if (tracked != null && (!isUsableTarget(level, tracked)
			|| goat.distanceToSqr(tracked) > radius * radius
			|| (GoatHerd.isMother(goat) && GoatCurse.isCursed(tracked)))) {
			reset(level, goat, data, "left radius");
			tracked = null;
		}

		if (now >= data.getNextCheckTick()) {
			Player nearest = findNearestPlayer(level, goat, radius, data, now);

			if (nearest == null) {
				if (tracked != null) {
					reset(level, goat, data, "left radius");
				}

				return;
			}

			UUID nearestId = nearest.getUUID();

			if (trackedId == null || !trackedId.equals(nearestId)) {
				if (trackedId != null) {
					reset(level, goat, data, "player changed");
				}

				data.setTrackedPlayer(nearestId);
				data.setPatienceTicks(0);
				data.setDeadlineTicks(rollDeadline(level, goat));
				data.setNextCheckTick(now + JustGoatThingsConfig.patienceCheckIntervalTicks());
				return;
			}

			data.setNextCheckTick(now + JustGoatThingsConfig.patienceCheckIntervalTicks());
			tracked = nearest;

			if (data.getDeadlineTicks() <= 0) {
				data.setDeadlineTicks(rollDeadline(level, goat));
			}

			if (!GoatTaming.isProtected(tracked)) {
				int previous = data.getPatienceTicks();
				int step = JustGoatThingsConfig.patienceCheckIntervalTicks();

				if (isPlayerJumping(tracked)) {
					step = Math.max(1, (int)Math.round(step * JustGoatThingsConfig.patienceJumpTickMultiplier()));
				}

				step = applyGoatHornsMultiplier(goat, tracked, step);
				int next = Math.min(currentDeadline(goat, data), previous + step);
				data.setPatienceTicks(next);

				int alertThreshold = currentAlertThreshold(goat);

				if (previous < alertThreshold
					&& next >= alertThreshold) {
					log("ALERT goat=" + goat.getUUID()
						+ " player=" + tracked.getName().getString()
						+ " ticks=" + next);
					data.setNextAlertSoundTick(now);
				}
			}
		}

		trackedId = data.getTrackedPlayer();

		if (trackedId == null) {
			return;
		}

		tracked = level.getServer().getPlayerList().getPlayer(trackedId);

		if (tracked == null || !isUsableTarget(level, tracked)) {
			reset(level, goat, data, "player gone");
			return;
		}

		if (GoatHerd.isMother(goat) && GoatCurse.isCursed(tracked)) {
			// The herd mother is completely blind to the cursed player, even if the curse was picked up mid-tracking.
			reset(level, goat, data, "cursed ignored");
			return;
		}

		int ticks = data.getPatienceTicks();

		if (ticks >= currentAlertThreshold(goat)) {
			Brain<?> brain = goat.getBrain();
			brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(tracked, true));
			int soundInterval = JustGoatThingsConfig.patienceAlertSoundIntervalTicks();

			if (soundInterval > 0 && now >= data.getNextAlertSoundTick()) {
				playAlertSound(level, goat);
				data.setNextAlertSoundTick(now + soundInterval);
			}
		}

		if (ticks >= currentDeadline(goat, data) && !GoatTaming.isProtected(tracked)) {
			if (GoatForage.startPlayerStrike(level, goat, tracked, now, JustGoatThingsConfig.fightDurationTicks())) {
				log("STRIKE goat=" + goat.getUUID() + " player=" + tracked.getName().getString());
				data.reset();
			}
		}
	}

	public static void onStrikeHit(ServerLevel level, Goat goat, Player player, long now) {
		GoatPatienceData data = data(goat);
		data.reset();

		if (JustGoatThingsConfig.patienceCooldownTicks() > 0) {
			data.setCooldown(player.getUUID(), now + JustGoatThingsConfig.patienceCooldownTicks());
		}

		log("RESET goat=" + goat.getUUID()
			+ " player=" + player.getName().getString()
			+ " reason=strike");
	}

	private static @Nullable Player findNearestPlayer(
		ServerLevel level,
		Goat goat,
		double radius,
		GoatPatienceData data,
		long now
	) {
		Player nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Player player : level.getEntitiesOfClass(
			Player.class,
			goat.getBoundingBox().inflate(radius),
			candidate -> isUsableTarget(level, candidate)
				&& goat.distanceToSqr(candidate) <= radius * radius
				&& !data.isOnCooldown(candidate.getUUID(), now)
				&& !(GoatHerd.isMother(goat) && GoatCurse.isCursed(candidate))
		)) {
			double distance = goat.distanceToSqr(player);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = player;
			}
		}

		return nearest;
	}

	private static boolean isPlayerJumping(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			return serverPlayer.getLastClientInput() != null && serverPlayer.getLastClientInput().jump();
		}

		return player.isJumping();
	}

	/**
	 * The player's decorative goat horns make ordinary wild goats more patient, but the herd mother less patient. The
	 * modifier applies only while the horns are actually in the head slot of the tracked player. The alert threshold
	 * and rolled deadline stay the same; only the rate at which patience fills changes.
	 */
	private static int applyGoatHornsMultiplier(Goat goat, Player player, int step) {
		if (!PlayerGoatHornsItem.isWearing(player)) {
			return step;
		}

		double multiplier = GoatHerd.isMother(goat)
			? JustGoatThingsConfig.goatHornsMotherPatienceMultiplier()
			: JustGoatThingsConfig.goatHornsPatienceMultiplier();
		return Math.max(1, (int)Math.round(step * multiplier));
	}

	private static boolean isUsableTarget(ServerLevel level, Player player) {
		return player.level() == level
			&& player.isAlive()
			&& !player.isRemoved()
			&& !player.isSpectator();
	}

	private static void playAlertSound(ServerLevel level, Goat goat) {
		level.playSound(
			null,
			goat,
			goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_PREPARE_RAM : SoundEvents.GOAT_PREPARE_RAM,
			SoundSource.NEUTRAL,
			1.0F,
			1.0F
		);
	}

	public static void reset(ServerLevel level, Goat goat, GoatPatienceData data, String reason) {
		UUID playerId = data.getTrackedPlayer();
		int ticks = data.getPatienceTicks();
		data.reset();

		if (playerId == null && ticks == 0) {
			return;
		}

		String playerName = "none";

		if (playerId != null) {
			Player player = level.getServer().getPlayerList().getPlayer(playerId);
			playerName = player == null ? playerId.toString() : player.getName().getString();
		}

		log("RESET goat=" + goat.getUUID() + " player=" + playerName + " reason=" + reason);
	}

	private static int rollDeadline(ServerLevel level, Goat goat) {
		if (GoatHerd.isMother(goat)) {
			return JustGoatThingsConfig.herdMotherPatienceDeadlineTicks();
		}

		return level.getRandom().nextIntBetweenInclusive(
			JustGoatThingsConfig.patienceDeadlineMinTicks(),
			JustGoatThingsConfig.patienceDeadlineMaxTicks()
		);
	}

	private static int currentDeadline(Goat goat, GoatPatienceData data) {
		if (GoatHerd.isMother(goat)) {
			return JustGoatThingsConfig.herdMotherPatienceDeadlineTicks();
		}

		int deadline = data.getDeadlineTicks();
		return deadline > 0 ? deadline : JustGoatThingsConfig.patienceDeadlineMinTicks();
	}

	private static int currentAlertThreshold(Goat goat) {
		if (GoatHerd.isMother(goat)) {
			return JustGoatThingsConfig.herdMotherPatienceAlertThresholdTicks();
		}

		return JustGoatThingsConfig.patienceAlertThresholdTicks();
	}

	public static void save(Goat goat, ValueOutput output) {
		GoatPatienceData data = data(goat);
		output.putInt("PatienceTicks", data.getPatienceTicks());
		output.putInt("DeadlineTicks", data.getDeadlineTicks());

		if (data.getTrackedPlayer() != null) {
			output.putString("PatiencePlayer", data.getTrackedPlayer().toString());
		}

		ValueOutput.ValueOutputList cooldowns = output.childrenList("Cooldowns");

		for (Map.Entry<UUID, Long> entry : data.getCooldowns().entrySet()) {
			ValueOutput child = cooldowns.addChild();
			child.putString("Player", entry.getKey().toString());
			child.putLong("Until", entry.getValue());
		}
	}

	public static void load(Goat goat, ValueInput input) {
		GoatPatienceData data = data(goat);
		data.reset();
		data.getCooldowns().clear();
		data.setPatienceTicks(input.getIntOr("PatienceTicks", 0));

		int deadline = input.getIntOr("DeadlineTicks", 0);

		if (deadline < JustGoatThingsConfig.patienceDeadlineMinTicks()
			|| deadline > JustGoatThingsConfig.patienceDeadlineMaxTicks()) {
			deadline = 0;
		}

		data.setDeadlineTicks(deadline);
		data.setTrackedPlayer(readUuid(input.getString("PatiencePlayer")).orElse(null));

		for (ValueInput child : input.childrenListOrEmpty("Cooldowns")) {
			Optional<UUID> player = readUuid(child.getString("Player"));

			if (player.isPresent()) {
				data.setCooldown(player.get(), child.getLongOr("Until", 0L));
			}
		}

		data.resetTransient();
	}

	private static Optional<UUID> readUuid(Optional<String> value) {
		return value.flatMap(text -> {
			try {
				return Optional.of(UUID.fromString(text));
			} catch (IllegalArgumentException e) {
				return Optional.empty();
			}
		});
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[patience] {}", message);
	}
}
