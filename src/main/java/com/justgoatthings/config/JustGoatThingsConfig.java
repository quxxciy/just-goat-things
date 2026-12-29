package com.justgoatthings.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.justgoatthings.JustGoatThings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-side configuration. Values are reloaded on server start and on a successful /reload.
 */
public final class JustGoatThingsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("justgoatthings.json");
	private static volatile Values values = new Values();

	private JustGoatThingsConfig() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> load());
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (success) {
				load();
			}
		});
	}

	public static synchronized void load() {
		Values loaded = new Values();

		try {
			if (Files.exists(PATH)) {
				try (Reader reader = Files.newBufferedReader(PATH)) {
					JsonElement root = JsonParser.parseReader(reader);
					if (root == null || !root.isJsonObject()) {
						throw new IllegalArgumentException("Config root must be a JSON object");
					}

					JsonObject object = root.getAsJsonObject();
					loaded.rainRestoreIntervalTicks = getInt(object, "rainRestoreIntervalTicks", loaded.rainRestoreIntervalTicks);
					loaded.stoneRestoreDelayTicks = getInt(object, "stoneRestoreDelayTicks", loaded.stoneRestoreDelayTicks);
					loaded.tamingWindowTicks = getInt(object, "tamingWindowTicks", loaded.tamingWindowTicks);
					loaded.tamingInterestRadius = getDouble(object, "tamingInterestRadius", loaded.tamingInterestRadius);
					loaded.tamingBlockPlaceRadius = getDouble(object, "tamingBlockPlaceRadius", loaded.tamingBlockPlaceRadius);
					loaded.shiftSaltRamImmunityRadius = getDouble(object, "shiftSaltRamImmunityRadius", loaded.shiftSaltRamImmunityRadius);
					loaded.offendedDurationTicks = getInt(object, "offendedDurationTicks", loaded.offendedDurationTicks);
					loaded.offendedButtRadius = getDouble(object, "offendedButtRadius", loaded.offendedButtRadius);
					loaded.lickIntervalTicks = getInt(object, "lickIntervalTicks", loaded.lickIntervalTicks);
					loaded.followDistanceStopDistance = getDouble(object, "followDistanceStopDistance", loaded.followDistanceStopDistance);
					loaded.followDurationTicks = getInt(object, "followDurationTicks", loaded.followDurationTicks);
					loaded.pushMoodCheckIntervalTicks = getInt(object, "pushMoodCheckIntervalTicks", loaded.pushMoodCheckIntervalTicks);
					loaded.pushMoodChance = getDouble(object, "pushMoodChance", loaded.pushMoodChance);
					loaded.hornCallRadius = getDouble(object, "hornCallRadius", loaded.hornCallRadius);
					loaded.followSpeed = getDouble(object, "followSpeed", loaded.followSpeed);
					loaded.followTeleportDistance = getDouble(object, "followTeleportDistance", loaded.followTeleportDistance);
					loaded.followTeleportAttempts = getInt(object, "followTeleportAttempts", loaded.followTeleportAttempts);
					loaded.followTeleportHorizontalRange = getInt(object, "followTeleportHorizontalRange", loaded.followTeleportHorizontalRange);
					loaded.followTeleportVerticalRange = getInt(object, "followTeleportVerticalRange", loaded.followTeleportVerticalRange);
					loaded.followTeleportIntervalTicks = getInt(object, "followTeleportIntervalTicks", loaded.followTeleportIntervalTicks);
					loaded.followPathCheckIntervalTicks = getInt(object, "followPathCheckIntervalTicks", loaded.followPathCheckIntervalTicks);
					loaded.followUnreachableTeleportTicks = getInt(object, "followUnreachableTeleportTicks", loaded.followUnreachableTeleportTicks);
					loaded.followPathTeleportMinDistance = getDouble(object, "followPathTeleportMinDistance", loaded.followPathTeleportMinDistance);
					loaded.forageSearchIntervalTicks = getInt(object, "forageSearchIntervalTicks", loaded.forageSearchIntervalTicks);
					loaded.forageSearchRadius = getDouble(object, "forageSearchRadius", loaded.forageSearchRadius);
					loaded.forageSearchVerticalRadius = getInt(object, "forageSearchVerticalRadius", loaded.forageSearchVerticalRadius);
					loaded.forageLickDistance = getDouble(object, "forageLickDistance", loaded.forageLickDistance);
					loaded.forageLickIntervalTicks = getInt(object, "forageLickIntervalTicks", loaded.forageLickIntervalTicks);
					loaded.forageLicksPerVisit = getInt(object, "forageLicksPerVisit", loaded.forageLicksPerVisit);
					loaded.forageVisitCooldownTicks = getInt(object, "forageVisitCooldownTicks", loaded.forageVisitCooldownTicks);
					loaded.forageSeekDurationTicks = getInt(object, "forageSeekDurationTicks", loaded.forageSeekDurationTicks);
					loaded.forageRelaxDurationTicks = getInt(object, "forageRelaxDurationTicks", loaded.forageRelaxDurationTicks);
					loaded.forageSnowDigIntervalTicks = getInt(object, "forageSnowDigIntervalTicks", loaded.forageSnowDigIntervalTicks);
					loaded.forageMaxSnowDepth = getInt(object, "forageMaxSnowDepth", loaded.forageMaxSnowDepth);
					loaded.conflictCheckIntervalTicks = getInt(object, "conflictCheckIntervalTicks", loaded.conflictCheckIntervalTicks);
					loaded.conflictFightChance = getDouble(object, "conflictFightChance", loaded.conflictFightChance);
					loaded.calciteConflictFightChance = getDouble(object, "calciteConflictFightChance", loaded.calciteConflictFightChance);
					loaded.conflictFightCooldownTicks = getInt(object, "conflictFightCooldownTicks", loaded.conflictFightCooldownTicks);
					loaded.randomFightCheckIntervalTicks = getInt(object, "randomFightCheckIntervalTicks", loaded.randomFightCheckIntervalTicks);
					loaded.randomFightChance = getDouble(object, "randomFightChance", loaded.randomFightChance);
					loaded.randomFightRadius = getDouble(object, "randomFightRadius", loaded.randomFightRadius);
					loaded.randomFightCooldownTicks = getInt(object, "randomFightCooldownTicks", loaded.randomFightCooldownTicks);
					loaded.fightDurationTicks = getInt(object, "fightDurationTicks", loaded.fightDurationTicks);
					loaded.fightBreakDistance = getDouble(object, "fightBreakDistance", loaded.fightBreakDistance);
					loaded.fightRamCooldownTicks = getInt(object, "fightRamCooldownTicks", loaded.fightRamCooldownTicks);
				}
			}

			loaded.validate();
			values = loaded;
			write(loaded);
		} catch (Exception e) {
			JustGoatThings.LOGGER.error("Could not read config {}. Using defaults.", PATH, e);
			values = new Values();
		}
	}

	private static void write(Values loaded) throws IOException {
		Path parent = PATH.getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}

		try (Writer writer = Files.newBufferedWriter(PATH)) {
			GSON.toJson(loaded, writer);
		}
	}

	private static int getInt(JsonObject object, String key, int fallback) {
		if (!object.has(key)) {
			return fallback;
		}

		try {
			return object.get(key).getAsInt();
		} catch (RuntimeException e) {
			return fallback;
		}
	}

	private static double getDouble(JsonObject object, String key, double fallback) {
		if (!object.has(key)) {
			return fallback;
		}

		try {
			return object.get(key).getAsDouble();
		} catch (RuntimeException e) {
			return fallback;
		}
	}

	public static int rainRestoreIntervalTicks() {
		return values.rainRestoreIntervalTicks;
	}

	public static int stoneRestoreDelayTicks() {
		return values.stoneRestoreDelayTicks;
	}

	public static int tamingWindowTicks() {
		return values.tamingWindowTicks;
	}

	public static double tamingInterestRadius() {
		return values.tamingInterestRadius;
	}

	public static double tamingBlockPlaceRadius() {
		return values.tamingBlockPlaceRadius;
	}

	public static double shiftSaltRamImmunityRadius() {
		return values.shiftSaltRamImmunityRadius;
	}

	public static int offendedDurationTicks() {
		return values.offendedDurationTicks;
	}

	public static double offendedButtRadius() {
		return values.offendedButtRadius;
	}

	public static int lickIntervalTicks() {
		return values.lickIntervalTicks;
	}

	public static double followDistanceStopDistance() {
		return values.followDistanceStopDistance;
	}

	public static int followDurationTicks() {
		return values.followDurationTicks;
	}

	public static int pushMoodCheckIntervalTicks() {
		return values.pushMoodCheckIntervalTicks;
	}

	public static double pushMoodChance() {
		return values.pushMoodChance;
	}

	public static double hornCallRadius() {
		return values.hornCallRadius;
	}

	public static double followSpeed() {
		return values.followSpeed;
	}

	public static double followTeleportDistance() {
		return values.followTeleportDistance;
	}

	public static int followTeleportAttempts() {
		return values.followTeleportAttempts;
	}

	public static int followTeleportHorizontalRange() {
		return values.followTeleportHorizontalRange;
	}

	public static int followTeleportVerticalRange() {
		return values.followTeleportVerticalRange;
	}

	public static int followTeleportIntervalTicks() {
		return values.followTeleportIntervalTicks;
	}

	public static int followPathCheckIntervalTicks() {
		return values.followPathCheckIntervalTicks;
	}

	public static int followUnreachableTeleportTicks() {
		return values.followUnreachableTeleportTicks;
	}

	public static double followPathTeleportMinDistance() {
		return values.followPathTeleportMinDistance;
	}

	public static int forageSearchIntervalTicks() {
		return values.forageSearchIntervalTicks;
	}

	public static double forageSearchRadius() {
		return values.forageSearchRadius;
	}

	public static int forageSearchVerticalRadius() {
		return values.forageSearchVerticalRadius;
	}

	public static double forageLickDistance() {
		return values.forageLickDistance;
	}

	public static int forageLickIntervalTicks() {
		return values.forageLickIntervalTicks;
	}

	public static int forageLicksPerVisit() {
		return values.forageLicksPerVisit;
	}

	public static int forageVisitCooldownTicks() {
		return values.forageVisitCooldownTicks;
	}

	public static int forageSeekDurationTicks() {
		return values.forageSeekDurationTicks;
	}

	public static int forageRelaxDurationTicks() {
		return values.forageRelaxDurationTicks;
	}

	public static int forageSnowDigIntervalTicks() {
		return values.forageSnowDigIntervalTicks;
	}

	public static int forageMaxSnowDepth() {
		return values.forageMaxSnowDepth;
	}

	public static int conflictCheckIntervalTicks() {
		return values.conflictCheckIntervalTicks;
	}

	public static double conflictFightChance() {
		return values.conflictFightChance;
	}

	public static int conflictFightCooldownTicks() {
		return values.conflictFightCooldownTicks;
	}

	public static double calciteConflictFightChance() {
		return values.calciteConflictFightChance;
	}

	public static int randomFightCheckIntervalTicks() {
		return values.randomFightCheckIntervalTicks;
	}

	public static double randomFightChance() {
		return values.randomFightChance;
	}

	public static double randomFightRadius() {
		return values.randomFightRadius;
	}

	public static int randomFightCooldownTicks() {
		return values.randomFightCooldownTicks;
	}

	public static int fightDurationTicks() {
		return values.fightDurationTicks;
	}

	public static double fightBreakDistance() {
		return values.fightBreakDistance;
	}

	public static int fightRamCooldownTicks() {
		return values.fightRamCooldownTicks;
	}

	public static final class Values {
		public int rainRestoreIntervalTicks = 2400;
		public int stoneRestoreDelayTicks = 24000;
		public int tamingWindowTicks = 200;
		public double tamingInterestRadius = 8.0;
		public double tamingBlockPlaceRadius = 8.0;
		public double shiftSaltRamImmunityRadius = 16.0;
		public int offendedDurationTicks = 100;
		public double offendedButtRadius = 6.0;
		public int lickIntervalTicks = 20;
		public double followDistanceStopDistance = 2.5;
		public int followDurationTicks = 1200;
		public int pushMoodCheckIntervalTicks = 200;
		public double pushMoodChance = 0.01;
		public double hornCallRadius = 64.0;
		public double followSpeed = 1.25;
		public double followTeleportDistance = 12.0;
		public int followTeleportAttempts = 10;
		public int followTeleportHorizontalRange = 3;
		public int followTeleportVerticalRange = 1;
		public int followTeleportIntervalTicks = 20;
		public int followPathCheckIntervalTicks = 20;
		public int followUnreachableTeleportTicks = 60;
		public double followPathTeleportMinDistance = 3.0;
		public int forageSearchIntervalTicks = 80;
		public double forageSearchRadius = 10.0;
		public int forageSearchVerticalRadius = 4;
		public double forageLickDistance = 1.8;
		public int forageLickIntervalTicks = 20;
		public int forageLicksPerVisit = 4;
		public int forageVisitCooldownTicks = 600;
		public int forageSeekDurationTicks = 600;
		public int forageRelaxDurationTicks = 100;
		public int forageSnowDigIntervalTicks = 10;
		public int forageMaxSnowDepth = 4;
		public int conflictCheckIntervalTicks = 40;
		public double conflictFightChance = 0.25;
		public double calciteConflictFightChance = 0.08;
		public int conflictFightCooldownTicks = 1200;
		public int randomFightCheckIntervalTicks = 200;
		public double randomFightChance = 0.005;
		public double randomFightRadius = 8.0;
		public int randomFightCooldownTicks = 2400;
		public int fightDurationTicks = 200;
		public double fightBreakDistance = 12.0;
		public int fightRamCooldownTicks = 80;

		private void validate() {
			this.rainRestoreIntervalTicks = Math.max(1, this.rainRestoreIntervalTicks);
			this.stoneRestoreDelayTicks = Math.max(1, this.stoneRestoreDelayTicks);
			this.tamingWindowTicks = Math.max(1, this.tamingWindowTicks);
			this.tamingInterestRadius = Math.max(0.5, this.tamingInterestRadius);
			this.tamingBlockPlaceRadius = Math.max(0.5, this.tamingBlockPlaceRadius);
			this.shiftSaltRamImmunityRadius = Math.max(0.0, this.shiftSaltRamImmunityRadius);
			this.offendedDurationTicks = Math.max(0, this.offendedDurationTicks);
			this.offendedButtRadius = Math.max(0.0, this.offendedButtRadius);
			this.lickIntervalTicks = Math.max(1, this.lickIntervalTicks);
			this.followDistanceStopDistance = Math.max(0.0, this.followDistanceStopDistance);
			this.followDurationTicks = Math.max(1, this.followDurationTicks);
			this.pushMoodCheckIntervalTicks = Math.max(1, this.pushMoodCheckIntervalTicks);
			this.pushMoodChance = Math.max(0.0, Math.min(1.0, this.pushMoodChance));
			this.hornCallRadius = Math.max(1.0, this.hornCallRadius);
			this.followSpeed = Math.max(0.1, this.followSpeed);
			this.followTeleportDistance = Math.max(1.0, this.followTeleportDistance);
			this.followTeleportAttempts = Math.max(1, this.followTeleportAttempts);
			this.followTeleportHorizontalRange = Math.max(1, this.followTeleportHorizontalRange);
			this.followTeleportVerticalRange = Math.max(0, this.followTeleportVerticalRange);
			this.followTeleportIntervalTicks = Math.max(1, this.followTeleportIntervalTicks);
			this.followPathCheckIntervalTicks = Math.max(1, this.followPathCheckIntervalTicks);
			this.followUnreachableTeleportTicks = Math.max(1, this.followUnreachableTeleportTicks);
			this.followPathTeleportMinDistance = Math.max(0.0, this.followPathTeleportMinDistance);
			this.forageSearchIntervalTicks = Math.max(1, this.forageSearchIntervalTicks);
			this.forageSearchRadius = Math.max(1.0, this.forageSearchRadius);
			this.forageSearchVerticalRadius = Math.max(0, this.forageSearchVerticalRadius);
			this.forageLickDistance = Math.max(0.5, this.forageLickDistance);
			this.forageLickIntervalTicks = Math.max(1, this.forageLickIntervalTicks);
			this.forageLicksPerVisit = Math.max(1, this.forageLicksPerVisit);
			this.forageVisitCooldownTicks = Math.max(0, this.forageVisitCooldownTicks);
			this.forageSeekDurationTicks = Math.max(1, this.forageSeekDurationTicks);
			this.forageRelaxDurationTicks = Math.max(0, this.forageRelaxDurationTicks);
			this.forageSnowDigIntervalTicks = Math.max(1, this.forageSnowDigIntervalTicks);
			this.forageMaxSnowDepth = Math.max(0, this.forageMaxSnowDepth);
			this.conflictCheckIntervalTicks = Math.max(1, this.conflictCheckIntervalTicks);
			this.conflictFightChance = Math.max(0.0, Math.min(1.0, this.conflictFightChance));
			this.calciteConflictFightChance = Math.max(0.0, Math.min(1.0, this.calciteConflictFightChance));
			this.conflictFightCooldownTicks = Math.max(0, this.conflictFightCooldownTicks);
			this.randomFightCheckIntervalTicks = Math.max(1, this.randomFightCheckIntervalTicks);
			this.randomFightChance = Math.max(0.0, Math.min(1.0, this.randomFightChance));
			this.randomFightRadius = Math.max(1.0, this.randomFightRadius);
			this.randomFightCooldownTicks = Math.max(0, this.randomFightCooldownTicks);
			this.fightDurationTicks = Math.max(1, this.fightDurationTicks);
			this.fightBreakDistance = Math.max(1.0, this.fightBreakDistance);
			this.fightRamCooldownTicks = Math.max(0, this.fightRamCooldownTicks);
		}
	}
}
