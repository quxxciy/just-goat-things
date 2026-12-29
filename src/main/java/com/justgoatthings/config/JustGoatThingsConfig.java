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
		}
	}
}
