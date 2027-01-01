package com.justgoatthings.config;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.ConfigHolder;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import com.justgoatthings.JustGoatThings;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

import java.util.concurrent.CompletableFuture;

/**
 * Server-side configuration persisted by Cloth Config AutoConfig as {@code config/justgoatthings.json}.
 *
 * <p>Values are loaded when AutoConfig registers the config, reloaded on server start and after a
 * successful {@code /reload}. The ModMenu screen is client-side: in singleplayer / an integrated
 * server it edits the config of the same JVM (so the local server sees the new values), but on a
 * dedicated server it only edits the client's own config file and does not change the server.</p>
 */
@Config(name = "justgoatthings")
public final class JustGoatThingsConfig implements ConfigData {
	private static ConfigHolder<JustGoatThingsConfig> holder;

	public JustGoatThingsConfig() {
	}

	public static synchronized void register() {
		if (holder != null) {
			return;
		}

		holder = AutoConfig.register(JustGoatThingsConfig.class, GsonConfigSerializer::new);

		NeoForge.EVENT_BUS.addListener(ServerStartingEvent.class, event -> load());
		NeoForge.EVENT_BUS.addListener(AddServerReloadListenersEvent.class, event -> event.addListener(
			JustGoatThings.id("config"),
			// Apply on the reload worker thread: scheduling on reloadExecutor can deadlock while the server thread
			// waits for the reload to finish.
			(currentReload, taskExecutor, preparationBarrier, reloadExecutor) ->
				CompletableFuture.supplyAsync(() -> null, taskExecutor)
					.thenCompose(preparationBarrier::wait)
					.thenRun(JustGoatThingsConfig::load)
		));
	}

	/**
	 * Re-reads the config file through the AutoConfig holder. A failed read makes AutoConfig fall
	 * back to defaults; file contents are not overwritten on a failed reload.
	 */
	public static synchronized void load() {
		ConfigHolder<JustGoatThingsConfig> current = holder;
		if (current == null) {
			throw new IllegalStateException("JustGoatThingsConfig is not registered");
		}

		current.load();
	}

	private static JustGoatThingsConfig config() {
		ConfigHolder<JustGoatThingsConfig> current = holder;
		if (current == null) {
			throw new IllegalStateException("JustGoatThingsConfig is not registered");
		}

		return current.getConfig();
	}

	/**
	 * Enables the full Mod Menu config screen with every option. Hidden from the GUI on purpose:
	 * it can only be switched by hand in {@code config/justgoatthings.json}, so a regular player
	 * cannot unlock the advanced settings from the screen itself.
	 */
	@ConfigEntry.Gui.Excluded
	public boolean developerMode = false;

	/**
	 * Enables the mod's diagnostic log lines. Hidden from the default Mod Menu screen on purpose
	 * ({@code JustGoatThingsConfigScreen} only shows the curated whitelist), so a regular player's
	 * log stays clean unless the flag is enabled in {@code config/justgoatthings.json} or through
	 * {@code developerMode}.
	 */
	@ConfigEntry.Gui.Tooltip
	public boolean logging = false;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int rainRestoreIntervalTicks = 2400;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int stoneRestoreDelayTicks = 24000;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int calciteRestoreMinTicks = 3600;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int calciteRestoreMaxTicks = 4800;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int tamingWindowTicks = 200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double tamingInterestRadius = 8.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double tamingBlockPlaceRadius = 8.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double shiftSaltRamImmunityRadius = 16.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int sprintSaltCheckIntervalTicks = 5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double sprintSaltTriggerRadius = 6.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int sprintSaltCooldownTicks = 600;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int leashedRamCheckIntervalTicks = 200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double leashedRamChance = 0.4;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double leashedRamTriggerRadius = 7.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double wildLeashJumpHeight = 10.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int wildLeashLaunchDelayTicks = 10;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int wildLeashPlayerLaunchDelayTicks = 4;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double wildLeashPlayerLaunchMultiplier = 1.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int wildLeashAirRamTimeoutTicks = 60;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double wildLeashAirRamSpeed = 0.8;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double startleChance = 0.7;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double startleDamageChance = 0.1;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int startleDurationTicks = 60;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double startleLightningRadius = 6.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double startleExplosionRadius = 32.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int crowdCheckIntervalTicks = 5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int crowdContactTicks = 100;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int crowdContactGraceTicks = 20;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 2, max = 16)
	public int crowdBrawlMinGoats = 2;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int crowdBrawlCooldownTicks = 1200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double crowdBlockClaimRadius = 16.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int crowdBlockClaimTicks = 1200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int offendedDurationTicks = 100;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double offendedButtRadius = 6.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int lickIntervalTicks = 20;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double followDistanceStopDistance = 2.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int followDurationTicks = 1200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int pushMoodCheckIntervalTicks = 200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double pushMoodChance = 0.01;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int climbMoodCheckIntervalTicks = 200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double climbMoodChance = 0.01;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double hornCallRadius = 104.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double hornDullChance = 0.9;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 100)
	public int hornMaxSharpness = 12;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 100)
	public int hornSharpenPercentMin = 6;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 100)
	public int hornSharpenPercentMax = 10;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public int hornDefaultSharpness = 3;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double hornFullSharpnessDamage = 8.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 1000)
	public int hornShearsDurability = 12;

	@ConfigEntry.Gui.Tooltip
	public boolean hornSharpnessDamagesAllRams = true;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double hornCapsDropChance = 0.6;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 1000)
	public int whetstoneDurability = 16;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double whetstoneWearChance = 0.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double followSpeed = 1.25;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double followTeleportDistance = 12.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int followTeleportAttempts = 10;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int followTeleportHorizontalRange = 3;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int followTeleportVerticalRange = 1;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int followTeleportIntervalTicks = 20;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int followPathCheckIntervalTicks = 20;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int followUnreachableTeleportTicks = 60;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double followPathTeleportMinDistance = 3.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int followClimbPlanIntervalTicks = 40;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 32)
	public int followClimbGoalAttempts = 4;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 16)
	public int followClimbGoalHorizontalRange = 2;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = 8)
	public int followClimbGoalVerticalRange = 1;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 10)
	public int followJumpMaxHeight = 10;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double followJumpMaxHorizontalDistance = 10.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int followJumpCooldownTicks = 40;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 20, max = 1200)
	public int followJumpApproachTicks = 120;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int forageSearchIntervalTicks = 80;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double forageSearchRadius = 10.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int forageSearchVerticalRadius = 4;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double forageLickDistance = 1.8;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int forageLickIntervalTicks = 20;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int forageLicksPerVisit = 4;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int forageVisitCooldownTicks = 600;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int forageSeekDurationTicks = 600;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int forageRelaxDurationTicks = 100;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int forageSnowDigIntervalTicks = 10;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int forageMaxSnowDepth = 4;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double forageSelfBuriedJumpChance = 0.6;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 16)
	public int forageSelfBuriedJumpMinDepth = 1;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double calciteDepleteChance = 0.33;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 3)
	public int forageSaltLicksMin = 1;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 3)
	public int forageSaltLicksMax = 3;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = 4)
	public int forageSaltMinStage = 1;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 16)
	public int forageVeinBlocks = 2;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double forageVeinRadius = 5.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int forageVeinCooldownTicks = 600;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double forageCenterTolerance = 0.12;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double forageCenterSpeed = 0.6;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double lickHealChance = 0.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double healAmount = 1.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int climbBurstIntervalTicks = 10;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 8)
	public int climbMaxJumpBlocks = 3;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 32)
	public int climbSearchRadius = 6;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 32)
	public int climbSearchVerticalRadius = 6;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 100, max = 50000)
	public int climbMaxSearchNodes = 6000;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double climbJumpVelocityMultiplier = 2.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 5, max = 600)
	public int climbActionTimeoutTicks = 60;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 20, max = 6000)
	public int climbRouteTimeoutTicks = 600;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int climbWanderIntervalTicks = 100;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 32)
	public int climbWanderGoalAttempts = 4;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 90)
	public int climbTurnSpeedDegreesPerTick = 15;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int conflictCheckIntervalTicks = 40;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double conflictFightChance = 0.25;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double calciteConflictFightChance = 0.08;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int conflictFightCooldownTicks = 1200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int randomFightCheckIntervalTicks = 200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double randomFightChance = 0.005;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double randomFightRadius = 8.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int randomFightCooldownTicks = 2400;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int fightDurationTicks = 200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double fightBreakDistance = 12.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int fightRamCooldownTicks = 80;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double patienceTriggerRadius = 6.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int patienceCheckIntervalTicks = 10;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int patienceAlertThresholdTicks = 400;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int patienceDeadlineMinTicks = 400;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int patienceDeadlineMaxTicks = 600;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double patienceJumpTickMultiplier = 2.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int patienceAlertSoundIntervalTicks = 60;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int patienceCooldownTicks = 400;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double goatHornsPatienceMultiplier = 0.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double goatHornsMotherPatienceMultiplier = 2.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdMotherSpawnChance = 0.15;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdMotherChildSpawnRadius = 3.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = 16)
	public int herdMotherChildCountMin = 1;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = 16)
	public int herdMotherChildCountMax = 4;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdMotherChildFollowDistance = 3.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int herdMotherPatienceDeadlineTicks = 300;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int herdMotherPatienceAlertThresholdTicks = 200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdMotherPatienceTriggerRadius = 8.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdMotherOutsiderFightChanceMultiplier = 3.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int herdFormationCheckIntervalTicks = 200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdFormationChance = 0.02;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdFormationSearchRadius = 10.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdJoinRadius = 6.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdJoinChance = 0.05;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 2, max = 32)
	public int herdMaxSize = 5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdCohesionDistance = 6.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int herdFightCheckIntervalTicks = 400;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdInternalFightChance = 0.13;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int herdReformCooldownTicks = 1200;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double herdDisbandDistance = 20.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double furRegrowLickChance = 0.15;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int curseCheckIntervalTicks = 20;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double cursedRamChance = 0.05;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double cursedRamRadius = 16.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int dripRestoreMinTicks = 9600;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int dripRestoreMaxTicks = 10800;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double cursedHuntRadius = 32.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double cursedHuntSpeed = 1.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int cursedHuntSearchIntervalTicks = 20;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double rideSpeedMultiplier = 0.8;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double rideJumpMaxHeight = 10.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double rideRamSpeedMultiplier = 2.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int rideRamDurationTicks = 10;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int rideRamCooldownTicks = 80;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double rideRamDamageMultiplier = 1.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double rideRamKnockback = 5.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = 20)
	public int rideRamEaseTicks = 1;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double rideRamCameraLiftDegrees = 4.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 20)
	public int rideRamCameraSmoothTicks = 3;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double goatFurBootsAbsorbPercent = 0.7;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double goatFurBootsDurabilityPerDamage = 1.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double frostbittenBootsFreezeTicksPerTick = 0.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double goatFurBootsPowderSnowSpeedMultiplier = 0.5;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double wanderMaxDistance = 60.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = Integer.MAX_VALUE)
	public int traderAggroCheckIntervalTicks = 100;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double traderAggroChance = 0.35;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.Gui.PrefixText
	public double traderAggroRadius = 16.0;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = Integer.MAX_VALUE)
	public int traderAggroCooldownTicks = 600;

	@Override
	public void validatePostLoad() {
		// AutoConfig's BoundedDiscrete annotation only configures the GUI in Cloth Config 26.3;
		// it does not clamp deserialized values. Keep the old validate() semantics here, including
		// the double bounds (Cloth Config has no built-in bounded annotation for doubles).
		this.rainRestoreIntervalTicks = Math.max(1, this.rainRestoreIntervalTicks);

		this.stoneRestoreDelayTicks = Math.max(1, this.stoneRestoreDelayTicks);
		this.calciteRestoreMinTicks = Math.max(1, this.calciteRestoreMinTicks);
		this.calciteRestoreMaxTicks = Math.max(1, this.calciteRestoreMaxTicks);

		if (this.calciteRestoreMinTicks > this.calciteRestoreMaxTicks) {
			int swap = this.calciteRestoreMinTicks;
			this.calciteRestoreMinTicks = this.calciteRestoreMaxTicks;
			this.calciteRestoreMaxTicks = swap;
		}

		this.tamingWindowTicks = Math.max(1, this.tamingWindowTicks);
		this.tamingInterestRadius = Math.max(0.5, this.tamingInterestRadius);
		this.tamingBlockPlaceRadius = Math.max(0.5, this.tamingBlockPlaceRadius);
		this.shiftSaltRamImmunityRadius = Math.max(0.0, this.shiftSaltRamImmunityRadius);
		this.sprintSaltCheckIntervalTicks = Math.max(1, this.sprintSaltCheckIntervalTicks);
		this.sprintSaltTriggerRadius = Math.max(1.0, this.sprintSaltTriggerRadius);
		this.sprintSaltCooldownTicks = Math.max(0, this.sprintSaltCooldownTicks);
		this.leashedRamCheckIntervalTicks = Math.max(1, this.leashedRamCheckIntervalTicks);
		this.leashedRamChance = Math.max(0.0, Math.min(1.0, this.leashedRamChance));
		this.leashedRamTriggerRadius = Math.max(1.0, this.leashedRamTriggerRadius);
		this.wildLeashJumpHeight = Math.max(1.0, Math.min(10.0, this.wildLeashJumpHeight));
		this.wildLeashLaunchDelayTicks = Math.max(1, this.wildLeashLaunchDelayTicks);
		this.wildLeashPlayerLaunchDelayTicks = Math.max(0, this.wildLeashPlayerLaunchDelayTicks);
		this.wildLeashPlayerLaunchMultiplier = Math.max(0.0, Math.min(1.0, this.wildLeashPlayerLaunchMultiplier));
		this.wildLeashAirRamTimeoutTicks = Math.max(1, this.wildLeashAirRamTimeoutTicks);
		this.wildLeashAirRamSpeed = Math.max(0.1, Math.min(2.0, this.wildLeashAirRamSpeed));
		this.startleChance = Math.max(0.0, Math.min(1.0, this.startleChance));
		this.startleDamageChance = Math.max(0.0, Math.min(1.0, this.startleDamageChance));
		this.startleDurationTicks = Math.max(1, this.startleDurationTicks);
		this.startleLightningRadius = Math.max(1.0, this.startleLightningRadius);
		this.startleExplosionRadius = Math.max(0.0, this.startleExplosionRadius);
		this.crowdCheckIntervalTicks = Math.max(1, this.crowdCheckIntervalTicks);
		this.crowdContactTicks = Math.max(1, this.crowdContactTicks);
		this.crowdContactGraceTicks = Math.max(0, this.crowdContactGraceTicks);
		this.crowdBrawlMinGoats = Math.max(2, Math.min(16, this.crowdBrawlMinGoats));
		this.crowdBrawlCooldownTicks = Math.max(0, this.crowdBrawlCooldownTicks);
		this.crowdBlockClaimRadius = Math.max(1.0, this.crowdBlockClaimRadius);
		this.crowdBlockClaimTicks = Math.max(0, this.crowdBlockClaimTicks);
		this.offendedDurationTicks = Math.max(0, this.offendedDurationTicks);
		this.offendedButtRadius = Math.max(0.0, this.offendedButtRadius);
		this.lickIntervalTicks = Math.max(1, this.lickIntervalTicks);
		this.followDistanceStopDistance = Math.max(0.0, this.followDistanceStopDistance);
		this.followDurationTicks = Math.max(1, this.followDurationTicks);
		this.pushMoodCheckIntervalTicks = Math.max(1, this.pushMoodCheckIntervalTicks);
		this.pushMoodChance = Math.max(0.0, Math.min(1.0, this.pushMoodChance));
		this.climbMoodCheckIntervalTicks = Math.max(1, this.climbMoodCheckIntervalTicks);
		this.climbMoodChance = Math.max(0.0, Math.min(1.0, this.climbMoodChance));
		this.hornCallRadius = Math.max(1.0, this.hornCallRadius);
		this.hornDullChance = Math.max(0.0, Math.min(1.0, this.hornDullChance));
		this.hornMaxSharpness = Math.max(1, Math.min(100, this.hornMaxSharpness));
		this.hornDefaultSharpness = Math.max(0, Math.min(this.hornMaxSharpness, this.hornDefaultSharpness));
		this.hornSharpenPercentMin = Math.max(1, Math.min(100, this.hornSharpenPercentMin));
		this.hornSharpenPercentMax = Math.max(1, Math.min(100, this.hornSharpenPercentMax));

		if (this.hornSharpenPercentMin > this.hornSharpenPercentMax) {
			int swap = this.hornSharpenPercentMin;
			this.hornSharpenPercentMin = this.hornSharpenPercentMax;
			this.hornSharpenPercentMax = swap;
		}
		this.hornFullSharpnessDamage = Math.max(0.0, this.hornFullSharpnessDamage);
		this.hornCapsDropChance = Math.max(0.0, Math.min(1.0, this.hornCapsDropChance));
		this.hornShearsDurability = Math.max(1, Math.min(1000, this.hornShearsDurability));
		this.whetstoneDurability = Math.max(1, Math.min(1000, this.whetstoneDurability));
		this.whetstoneWearChance = Math.max(0.0, Math.min(1.0, this.whetstoneWearChance));
		this.followSpeed = Math.max(0.1, this.followSpeed);
		this.followTeleportDistance = Math.max(1.0, this.followTeleportDistance);
		this.followTeleportAttempts = Math.max(1, this.followTeleportAttempts);
		this.followTeleportHorizontalRange = Math.max(1, this.followTeleportHorizontalRange);
		this.followTeleportVerticalRange = Math.max(0, this.followTeleportVerticalRange);
		this.followTeleportIntervalTicks = Math.max(1, this.followTeleportIntervalTicks);
		this.followPathCheckIntervalTicks = Math.max(1, this.followPathCheckIntervalTicks);
		this.followUnreachableTeleportTicks = Math.max(1, this.followUnreachableTeleportTicks);
		this.followPathTeleportMinDistance = Math.max(0.0, this.followPathTeleportMinDistance);
		this.followClimbPlanIntervalTicks = Math.max(1, this.followClimbPlanIntervalTicks);
		this.followClimbGoalAttempts = Math.max(1, Math.min(32, this.followClimbGoalAttempts));
		this.followClimbGoalHorizontalRange = Math.max(1, Math.min(16, this.followClimbGoalHorizontalRange));
		this.followClimbGoalVerticalRange = Math.max(0, Math.min(8, this.followClimbGoalVerticalRange));
		this.followJumpMaxHeight = Math.max(1, Math.min(10, this.followJumpMaxHeight));
		this.followJumpMaxHorizontalDistance = Math.max(0.5, this.followJumpMaxHorizontalDistance);
		this.followJumpCooldownTicks = Math.max(0, this.followJumpCooldownTicks);
		this.followJumpApproachTicks = Math.max(20, Math.min(1200, this.followJumpApproachTicks));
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
		this.forageSelfBuriedJumpChance = Math.max(0.0, Math.min(1.0, this.forageSelfBuriedJumpChance));
		this.forageSelfBuriedJumpMinDepth = Math.max(1, Math.min(16, this.forageSelfBuriedJumpMinDepth));
		this.calciteDepleteChance = Math.max(0.0, Math.min(1.0, this.calciteDepleteChance));
		this.forageSaltLicksMin = Math.max(1, Math.min(3, this.forageSaltLicksMin));
		this.forageSaltLicksMax = Math.max(1, Math.min(3, this.forageSaltLicksMax));

		if (this.forageSaltLicksMin > this.forageSaltLicksMax) {
			int swap = this.forageSaltLicksMin;
			this.forageSaltLicksMin = this.forageSaltLicksMax;
			this.forageSaltLicksMax = swap;
		}

		this.forageSaltMinStage = Math.max(0, Math.min(4, this.forageSaltMinStage));
		this.forageVeinBlocks = Math.max(1, Math.min(16, this.forageVeinBlocks));
		this.forageVeinRadius = Math.max(0.5, Math.min(16.0, this.forageVeinRadius));
		this.forageVeinCooldownTicks = Math.max(0, this.forageVeinCooldownTicks);
		this.forageCenterTolerance = Math.max(0.01, Math.min(0.45, this.forageCenterTolerance));
		this.forageCenterSpeed = Math.max(0.1, Math.min(2.0, this.forageCenterSpeed));
		this.lickHealChance = Math.max(0.0, Math.min(1.0, this.lickHealChance));
		this.healAmount = Math.max(0.0, Math.min(20.0, this.healAmount));
		this.climbBurstIntervalTicks = Math.max(1, this.climbBurstIntervalTicks);
		this.climbMaxJumpBlocks = Math.max(1, Math.min(8, this.climbMaxJumpBlocks));
		this.climbSearchRadius = Math.max(1, Math.min(32, this.climbSearchRadius));
		this.climbSearchVerticalRadius = Math.max(1, Math.min(32, this.climbSearchVerticalRadius));
		this.climbMaxSearchNodes = Math.max(100, Math.min(50000, this.climbMaxSearchNodes));
		this.climbJumpVelocityMultiplier = Math.max(0.5, Math.min(5.0, this.climbJumpVelocityMultiplier));
		this.climbActionTimeoutTicks = Math.max(5, Math.min(600, this.climbActionTimeoutTicks));
		this.climbRouteTimeoutTicks = Math.max(20, Math.min(6000, this.climbRouteTimeoutTicks));
		this.climbWanderIntervalTicks = Math.max(1, this.climbWanderIntervalTicks);
		this.climbWanderGoalAttempts = Math.max(1, Math.min(32, this.climbWanderGoalAttempts));
		this.climbTurnSpeedDegreesPerTick = Math.max(1, Math.min(90, this.climbTurnSpeedDegreesPerTick));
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
		this.patienceTriggerRadius = Math.max(0.0, this.patienceTriggerRadius);
		this.patienceCheckIntervalTicks = Math.max(1, this.patienceCheckIntervalTicks);
		this.patienceAlertThresholdTicks = Math.max(1, this.patienceAlertThresholdTicks);
		this.patienceDeadlineMinTicks = Math.max(1, this.patienceDeadlineMinTicks);
		this.patienceDeadlineMaxTicks = Math.max(1, this.patienceDeadlineMaxTicks);

		if (this.patienceDeadlineMinTicks > this.patienceDeadlineMaxTicks) {
			int swap = this.patienceDeadlineMinTicks;
			this.patienceDeadlineMinTicks = this.patienceDeadlineMaxTicks;
			this.patienceDeadlineMaxTicks = swap;
		}

		this.patienceJumpTickMultiplier = Math.max(1.0, this.patienceJumpTickMultiplier);
		this.patienceAlertSoundIntervalTicks = Math.max(0, this.patienceAlertSoundIntervalTicks);
		this.patienceCooldownTicks = Math.max(0, this.patienceCooldownTicks);
		this.goatHornsPatienceMultiplier = Math.max(0.05, Math.min(10.0, this.goatHornsPatienceMultiplier));
		this.goatHornsMotherPatienceMultiplier = Math.max(0.05, Math.min(10.0, this.goatHornsMotherPatienceMultiplier));
		this.herdMotherSpawnChance = Math.max(0.0, Math.min(1.0, this.herdMotherSpawnChance));
		this.herdMotherChildSpawnRadius = Math.max(0.0, this.herdMotherChildSpawnRadius);
		this.herdMotherChildCountMin = Math.max(0, Math.min(16, this.herdMotherChildCountMin));
		this.herdMotherChildCountMax = Math.max(0, Math.min(16, this.herdMotherChildCountMax));

		if (this.herdMotherChildCountMin > this.herdMotherChildCountMax) {
			int swap = this.herdMotherChildCountMin;
			this.herdMotherChildCountMin = this.herdMotherChildCountMax;
			this.herdMotherChildCountMax = swap;
		}

		this.herdMotherChildFollowDistance = Math.max(0.5, Math.min(16.0, this.herdMotherChildFollowDistance));
		this.herdMotherPatienceDeadlineTicks = Math.max(1, this.herdMotherPatienceDeadlineTicks);
		this.herdMotherPatienceAlertThresholdTicks = Math.max(
			1,
			Math.min(this.herdMotherPatienceAlertThresholdTicks, this.herdMotherPatienceDeadlineTicks)
		);
		this.herdMotherPatienceTriggerRadius = Math.max(0.0, this.herdMotherPatienceTriggerRadius);
		this.herdMotherOutsiderFightChanceMultiplier = Math.max(0.0, this.herdMotherOutsiderFightChanceMultiplier);
		this.herdFormationCheckIntervalTicks = Math.max(1, this.herdFormationCheckIntervalTicks);
		this.herdFormationChance = Math.max(0.0, Math.min(1.0, this.herdFormationChance));
		this.herdFormationSearchRadius = Math.max(0.5, this.herdFormationSearchRadius);
		this.herdJoinRadius = Math.max(0.5, this.herdJoinRadius);
		this.herdJoinChance = Math.max(0.0, Math.min(1.0, this.herdJoinChance));
		this.herdMaxSize = Math.max(2, Math.min(32, this.herdMaxSize));
		this.herdCohesionDistance = Math.max(0.5, this.herdCohesionDistance);
		this.herdFightCheckIntervalTicks = Math.max(1, this.herdFightCheckIntervalTicks);
		this.herdInternalFightChance = Math.max(0.0, Math.min(1.0, this.herdInternalFightChance));
		this.herdReformCooldownTicks = Math.max(0, this.herdReformCooldownTicks);
		this.herdDisbandDistance = Math.max(0.5, this.herdDisbandDistance);
		this.herdCohesionDistance = Math.min(this.herdCohesionDistance, this.herdDisbandDistance);
		this.furRegrowLickChance = Math.max(0.0, Math.min(1.0, this.furRegrowLickChance));
		this.curseCheckIntervalTicks = Math.max(1, this.curseCheckIntervalTicks);
		this.cursedRamChance = Math.max(0.0, Math.min(1.0, this.cursedRamChance));
		this.cursedRamRadius = Math.max(0.0, this.cursedRamRadius);
		this.dripRestoreMinTicks = Math.max(1, this.dripRestoreMinTicks);
		this.dripRestoreMaxTicks = Math.max(1, this.dripRestoreMaxTicks);
		this.cursedHuntRadius = Math.max(0.0, this.cursedHuntRadius);
		this.cursedHuntSpeed = Math.max(0.1, Math.min(3.0, this.cursedHuntSpeed));
		this.cursedHuntSearchIntervalTicks = Math.max(1, this.cursedHuntSearchIntervalTicks);
		this.rideSpeedMultiplier = Math.max(0.1, Math.min(3.0, this.rideSpeedMultiplier));
		this.rideJumpMaxHeight = Math.max(1.0, Math.min(10.0, this.rideJumpMaxHeight));
		this.rideRamSpeedMultiplier = Math.max(0.1, Math.min(4.0, this.rideRamSpeedMultiplier));
		this.rideRamDurationTicks = Math.max(1, this.rideRamDurationTicks);
		this.rideRamCooldownTicks = Math.max(0, this.rideRamCooldownTicks);
		this.rideRamDamageMultiplier = Math.max(0.1, Math.min(10.0, this.rideRamDamageMultiplier));
		this.rideRamKnockback = Math.max(0.0, this.rideRamKnockback);
		this.rideRamEaseTicks = Math.max(0, Math.min(20, this.rideRamEaseTicks));
		this.rideRamCameraLiftDegrees = Math.max(0.0, Math.min(20.0, this.rideRamCameraLiftDegrees));
		this.rideRamCameraSmoothTicks = Math.max(1, Math.min(20, this.rideRamCameraSmoothTicks));
		this.goatFurBootsAbsorbPercent = Math.max(0.0, Math.min(1.0, this.goatFurBootsAbsorbPercent));
		this.goatFurBootsDurabilityPerDamage = Math.max(0.0, Math.min(100.0, this.goatFurBootsDurabilityPerDamage));
		this.frostbittenBootsFreezeTicksPerTick = Math.max(0.0, Math.min(10.0, this.frostbittenBootsFreezeTicksPerTick));
		this.goatFurBootsPowderSnowSpeedMultiplier = Math.max(0.1, Math.min(1.0, this.goatFurBootsPowderSnowSpeedMultiplier));
		this.wanderMaxDistance = Math.max(1.0, this.wanderMaxDistance);
		this.traderAggroCheckIntervalTicks = Math.max(1, this.traderAggroCheckIntervalTicks);
		this.traderAggroChance = Math.max(0.0, Math.min(1.0, this.traderAggroChance));
		this.traderAggroRadius = Math.max(1.0, this.traderAggroRadius);
		this.traderAggroCooldownTicks = Math.max(0, this.traderAggroCooldownTicks);

		if (this.dripRestoreMinTicks > this.dripRestoreMaxTicks) {
			int swap = this.dripRestoreMinTicks;
			this.dripRestoreMinTicks = this.dripRestoreMaxTicks;
			this.dripRestoreMaxTicks = swap;
		}

		if (this.patienceDeadlineMinTicks < this.patienceAlertThresholdTicks) {
			this.patienceDeadlineMinTicks = this.patienceAlertThresholdTicks;
		}

		if (this.patienceDeadlineMaxTicks < this.patienceDeadlineMinTicks) {
			this.patienceDeadlineMaxTicks = this.patienceDeadlineMinTicks;
		}
	}

	public static int rainRestoreIntervalTicks() {
		return config().rainRestoreIntervalTicks;
	}

	public static int stoneRestoreDelayTicks() {
		return config().stoneRestoreDelayTicks;
	}

	public static int calciteRestoreMinTicks() {
		return config().calciteRestoreMinTicks;
	}

	public static int calciteRestoreMaxTicks() {
		return config().calciteRestoreMaxTicks;
	}

	public static int tamingWindowTicks() {
		return config().tamingWindowTicks;
	}

	public static double tamingInterestRadius() {
		return config().tamingInterestRadius;
	}

	public static double tamingBlockPlaceRadius() {
		return config().tamingBlockPlaceRadius;
	}

	public static double shiftSaltRamImmunityRadius() {
		return config().shiftSaltRamImmunityRadius;
	}

	public static int sprintSaltCheckIntervalTicks() {
		return config().sprintSaltCheckIntervalTicks;
	}

	public static double sprintSaltTriggerRadius() {
		return config().sprintSaltTriggerRadius;
	}

	public static int sprintSaltCooldownTicks() {
		return config().sprintSaltCooldownTicks;
	}

	public static int leashedRamCheckIntervalTicks() {
		return config().leashedRamCheckIntervalTicks;
	}

	public static double leashedRamChance() {
		return config().leashedRamChance;
	}

	public static double leashedRamTriggerRadius() {
		return config().leashedRamTriggerRadius;
	}

	public static double wildLeashJumpHeight() {
		return config().wildLeashJumpHeight;
	}

	public static int wildLeashLaunchDelayTicks() {
		return config().wildLeashLaunchDelayTicks;
	}

	public static int wildLeashPlayerLaunchDelayTicks() {
		return config().wildLeashPlayerLaunchDelayTicks;
	}

	public static double wildLeashPlayerLaunchMultiplier() {
		return config().wildLeashPlayerLaunchMultiplier;
	}

	public static int wildLeashAirRamTimeoutTicks() {
		return config().wildLeashAirRamTimeoutTicks;
	}

	public static double wildLeashAirRamSpeed() {
		return config().wildLeashAirRamSpeed;
	}

	public static double startleChance() {
		return config().startleChance;
	}

	public static double startleDamageChance() {
		return config().startleDamageChance;
	}

	public static int startleDurationTicks() {
		return config().startleDurationTicks;
	}

	public static double startleLightningRadius() {
		return config().startleLightningRadius;
	}

	public static double startleExplosionRadius() {
		return config().startleExplosionRadius;
	}

	public static int crowdCheckIntervalTicks() {
		return config().crowdCheckIntervalTicks;
	}

	public static int crowdContactTicks() {
		return config().crowdContactTicks;
	}

	public static int crowdContactGraceTicks() {
		return config().crowdContactGraceTicks;
	}

	public static int crowdBrawlMinGoats() {
		return config().crowdBrawlMinGoats;
	}

	public static int crowdBrawlCooldownTicks() {
		return config().crowdBrawlCooldownTicks;
	}

	public static double crowdBlockClaimRadius() {
		return config().crowdBlockClaimRadius;
	}

	public static int crowdBlockClaimTicks() {
		return config().crowdBlockClaimTicks;
	}

	public static int offendedDurationTicks() {
		return config().offendedDurationTicks;
	}

	public static double offendedButtRadius() {
		return config().offendedButtRadius;
	}

	public static int lickIntervalTicks() {
		return config().lickIntervalTicks;
	}

	public static double followDistanceStopDistance() {
		return config().followDistanceStopDistance;
	}

	public static int followDurationTicks() {
		return config().followDurationTicks;
	}

	public static int pushMoodCheckIntervalTicks() {
		return config().pushMoodCheckIntervalTicks;
	}

	public static double pushMoodChance() {
		return config().pushMoodChance;
	}

	public static int climbMoodCheckIntervalTicks() {
		return config().climbMoodCheckIntervalTicks;
	}

	public static double climbMoodChance() {
		return config().climbMoodChance;
	}

	public static double hornCallRadius() {
		return config().hornCallRadius;
	}

	public static double hornDullChance() {
		return config().hornDullChance;
	}

	public static int hornMaxSharpness() {
		return config().hornMaxSharpness;
	}

	public static int hornSharpenPercentMin() {
		return config().hornSharpenPercentMin;
	}

	public static int hornSharpenPercentMax() {
		return config().hornSharpenPercentMax;
	}

	public static int hornDefaultSharpness() {
		return config().hornDefaultSharpness;
	}

	public static double hornFullSharpnessDamage() {
		return config().hornFullSharpnessDamage;
	}

	public static int hornShearsDurability() {
		return config().hornShearsDurability;
	}

	public static boolean hornSharpnessDamagesAllRams() {
		return config().hornSharpnessDamagesAllRams;
	}

	public static double hornCapsDropChance() {
		return config().hornCapsDropChance;
	}

	public static int whetstoneDurability() {
		return config().whetstoneDurability;
	}

	public static double whetstoneWearChance() {
		return config().whetstoneWearChance;
	}

	public static double followSpeed() {
		return config().followSpeed;
	}

	public static double followTeleportDistance() {
		return config().followTeleportDistance;
	}

	public static int followTeleportAttempts() {
		return config().followTeleportAttempts;
	}

	public static int followTeleportHorizontalRange() {
		return config().followTeleportHorizontalRange;
	}

	public static int followTeleportVerticalRange() {
		return config().followTeleportVerticalRange;
	}

	public static int followTeleportIntervalTicks() {
		return config().followTeleportIntervalTicks;
	}

	public static int followPathCheckIntervalTicks() {
		return config().followPathCheckIntervalTicks;
	}

	public static int followUnreachableTeleportTicks() {
		return config().followUnreachableTeleportTicks;
	}

	public static double followPathTeleportMinDistance() {
		return config().followPathTeleportMinDistance;
	}

	public static int followClimbPlanIntervalTicks() {
		return config().followClimbPlanIntervalTicks;
	}

	public static int followClimbGoalAttempts() {
		return config().followClimbGoalAttempts;
	}

	public static int followClimbGoalHorizontalRange() {
		return config().followClimbGoalHorizontalRange;
	}

	public static int followClimbGoalVerticalRange() {
		return config().followClimbGoalVerticalRange;
	}

	public static int followJumpMaxHeight() {
		return config().followJumpMaxHeight;
	}

	public static double followJumpMaxHorizontalDistance() {
		return config().followJumpMaxHorizontalDistance;
	}

	public static int followJumpCooldownTicks() {
		return config().followJumpCooldownTicks;
	}

	public static int followJumpApproachTicks() {
		return config().followJumpApproachTicks;
	}

	public static int forageSearchIntervalTicks() {
		return config().forageSearchIntervalTicks;
	}

	public static double forageSearchRadius() {
		return config().forageSearchRadius;
	}

	public static int forageSearchVerticalRadius() {
		return config().forageSearchVerticalRadius;
	}

	public static double forageLickDistance() {
		return config().forageLickDistance;
	}

	public static int forageLickIntervalTicks() {
		return config().forageLickIntervalTicks;
	}

	public static int forageLicksPerVisit() {
		return config().forageLicksPerVisit;
	}

	public static int forageVisitCooldownTicks() {
		return config().forageVisitCooldownTicks;
	}

	public static int forageSeekDurationTicks() {
		return config().forageSeekDurationTicks;
	}

	public static int forageRelaxDurationTicks() {
		return config().forageRelaxDurationTicks;
	}

	public static int forageSnowDigIntervalTicks() {
		return config().forageSnowDigIntervalTicks;
	}

	public static int forageMaxSnowDepth() {
		return config().forageMaxSnowDepth;
	}

	public static double forageSelfBuriedJumpChance() {
		return config().forageSelfBuriedJumpChance;
	}

	public static int forageSelfBuriedJumpMinDepth() {
		return config().forageSelfBuriedJumpMinDepth;
	}

	public static double calciteDepleteChance() {
		return config().calciteDepleteChance;
	}

	public static int forageSaltLicksMin() {
		return config().forageSaltLicksMin;
	}

	public static int forageSaltLicksMax() {
		return config().forageSaltLicksMax;
	}

	public static int forageSaltMinStage() {
		return config().forageSaltMinStage;
	}

	public static int forageVeinBlocks() {
		return config().forageVeinBlocks;
	}

	public static double forageVeinRadius() {
		return config().forageVeinRadius;
	}

	public static int forageVeinCooldownTicks() {
		return config().forageVeinCooldownTicks;
	}

	public static double forageCenterTolerance() {
		return config().forageCenterTolerance;
	}

	public static double forageCenterSpeed() {
		return config().forageCenterSpeed;
	}

	public static double lickHealChance() {
		return config().lickHealChance;
	}

	public static double healAmount() {
		return config().healAmount;
	}

	public static int climbBurstIntervalTicks() {
		return config().climbBurstIntervalTicks;
	}

	public static int climbMaxJumpBlocks() {
		return config().climbMaxJumpBlocks;
	}

	public static int climbSearchRadius() {
		return config().climbSearchRadius;
	}

	public static int climbSearchVerticalRadius() {
		return config().climbSearchVerticalRadius;
	}

	public static int climbMaxSearchNodes() {
		return config().climbMaxSearchNodes;
	}

	public static double climbJumpVelocityMultiplier() {
		return config().climbJumpVelocityMultiplier;
	}

	public static int climbActionTimeoutTicks() {
		return config().climbActionTimeoutTicks;
	}

	public static int climbRouteTimeoutTicks() {
		return config().climbRouteTimeoutTicks;
	}

	public static int climbWanderIntervalTicks() {
		return config().climbWanderIntervalTicks;
	}

	public static int climbWanderGoalAttempts() {
		return config().climbWanderGoalAttempts;
	}

	public static int climbTurnSpeedDegreesPerTick() {
		return config().climbTurnSpeedDegreesPerTick;
	}

	public static int conflictCheckIntervalTicks() {
		return config().conflictCheckIntervalTicks;
	}

	public static double conflictFightChance() {
		return config().conflictFightChance;
	}

	public static int conflictFightCooldownTicks() {
		return config().conflictFightCooldownTicks;
	}

	public static double calciteConflictFightChance() {
		return config().calciteConflictFightChance;
	}

	public static int randomFightCheckIntervalTicks() {
		return config().randomFightCheckIntervalTicks;
	}

	public static double randomFightChance() {
		return config().randomFightChance;
	}

	public static double randomFightRadius() {
		return config().randomFightRadius;
	}

	public static int randomFightCooldownTicks() {
		return config().randomFightCooldownTicks;
	}

	public static int fightDurationTicks() {
		return config().fightDurationTicks;
	}

	public static double fightBreakDistance() {
		return config().fightBreakDistance;
	}

	public static int fightRamCooldownTicks() {
		return config().fightRamCooldownTicks;
	}

	public static double patienceTriggerRadius() {
		return config().patienceTriggerRadius;
	}

	public static int patienceCheckIntervalTicks() {
		return config().patienceCheckIntervalTicks;
	}

	public static int patienceAlertThresholdTicks() {
		return config().patienceAlertThresholdTicks;
	}

	public static int patienceDeadlineMinTicks() {
		return config().patienceDeadlineMinTicks;
	}

	public static int patienceDeadlineMaxTicks() {
		return config().patienceDeadlineMaxTicks;
	}

	public static double patienceJumpTickMultiplier() {
		return config().patienceJumpTickMultiplier;
	}

	public static int patienceAlertSoundIntervalTicks() {
		return config().patienceAlertSoundIntervalTicks;
	}

	public static int patienceCooldownTicks() {
		return config().patienceCooldownTicks;
	}

	public static double goatHornsPatienceMultiplier() {
		return config().goatHornsPatienceMultiplier;
	}

	public static double goatHornsMotherPatienceMultiplier() {
		return config().goatHornsMotherPatienceMultiplier;
	}

	public static double herdMotherSpawnChance() {
		return config().herdMotherSpawnChance;
	}

	public static double herdMotherChildSpawnRadius() {
		return config().herdMotherChildSpawnRadius;
	}

	public static int herdMotherChildCountMin() {
		return config().herdMotherChildCountMin;
	}

	public static int herdMotherChildCountMax() {
		return config().herdMotherChildCountMax;
	}

	public static double herdMotherChildFollowDistance() {
		return config().herdMotherChildFollowDistance;
	}

	public static int herdMotherPatienceDeadlineTicks() {
		return config().herdMotherPatienceDeadlineTicks;
	}

	public static int herdMotherPatienceAlertThresholdTicks() {
		return config().herdMotherPatienceAlertThresholdTicks;
	}

	public static double herdMotherPatienceTriggerRadius() {
		return config().herdMotherPatienceTriggerRadius;
	}

	public static double herdMotherOutsiderFightChanceMultiplier() {
		return config().herdMotherOutsiderFightChanceMultiplier;
	}

	public static int herdFormationCheckIntervalTicks() {
		return config().herdFormationCheckIntervalTicks;
	}

	public static double herdFormationChance() {
		return config().herdFormationChance;
	}

	public static double herdFormationSearchRadius() {
		return config().herdFormationSearchRadius;
	}

	public static double herdJoinRadius() {
		return config().herdJoinRadius;
	}

	public static double herdJoinChance() {
		return config().herdJoinChance;
	}

	public static int herdMaxSize() {
		return config().herdMaxSize;
	}

	public static double herdCohesionDistance() {
		return config().herdCohesionDistance;
	}

	public static int herdFightCheckIntervalTicks() {
		return config().herdFightCheckIntervalTicks;
	}

	public static double herdInternalFightChance() {
		return config().herdInternalFightChance;
	}

	public static int herdReformCooldownTicks() {
		return config().herdReformCooldownTicks;
	}

	public static double herdDisbandDistance() {
		return config().herdDisbandDistance;
	}

	public static double furRegrowLickChance() {
		return config().furRegrowLickChance;
	}

	public static int curseCheckIntervalTicks() {
		return config().curseCheckIntervalTicks;
	}

	public static double cursedRamChance() {
		return config().cursedRamChance;
	}

	public static double cursedRamRadius() {
		return config().cursedRamRadius;
	}

	public static int dripRestoreMinTicks() {
		return config().dripRestoreMinTicks;
	}

	public static int dripRestoreMaxTicks() {
		return config().dripRestoreMaxTicks;
	}

	public static double cursedHuntRadius() {
		return config().cursedHuntRadius;
	}

	public static double cursedHuntSpeed() {
		return config().cursedHuntSpeed;
	}

	public static int cursedHuntSearchIntervalTicks() {
		return config().cursedHuntSearchIntervalTicks;
	}

	public static double rideSpeedMultiplier() {
		return config().rideSpeedMultiplier;
	}

	public static double rideJumpMaxHeight() {
		return config().rideJumpMaxHeight;
	}

	public static double rideRamSpeedMultiplier() {
		return config().rideRamSpeedMultiplier;
	}

	public static int rideRamDurationTicks() {
		return config().rideRamDurationTicks;
	}

	public static int rideRamCooldownTicks() {
		return config().rideRamCooldownTicks;
	}

	public static double rideRamDamageMultiplier() {
		return config().rideRamDamageMultiplier;
	}

	public static double rideRamKnockback() {
		return config().rideRamKnockback;
	}

	public static int rideRamEaseTicks() {
		return config().rideRamEaseTicks;
	}

	public static double rideRamCameraLiftDegrees() {
		return config().rideRamCameraLiftDegrees;
	}

	public static int rideRamCameraSmoothTicks() {
		return config().rideRamCameraSmoothTicks;
	}

	public static double goatFurBootsAbsorbPercent() {
		return config().goatFurBootsAbsorbPercent;
	}

	public static double goatFurBootsDurabilityPerDamage() {
		return config().goatFurBootsDurabilityPerDamage;
	}

	public static double frostbittenBootsFreezeTicksPerTick() {
		return config().frostbittenBootsFreezeTicksPerTick;
	}

	public static double goatFurBootsPowderSnowSpeedMultiplier() {
		return config().goatFurBootsPowderSnowSpeedMultiplier;
	}

	public static double wanderMaxDistance() {
		return config().wanderMaxDistance;
	}

	public static int traderAggroCheckIntervalTicks() {
		return config().traderAggroCheckIntervalTicks;
	}

	public static double traderAggroChance() {
		return config().traderAggroChance;
	}

	public static double traderAggroRadius() {
		return config().traderAggroRadius;
	}

	public static int traderAggroCooldownTicks() {
		return config().traderAggroCooldownTicks;
	}

	public static boolean logging() {
		return config().logging;
	}
}
