package com.justgoatthings;

import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.block.SaltHarvest;
import com.justgoatthings.boots.BootsDipping;
import com.justgoatthings.boots.BootsFreezing;
import com.justgoatthings.boots.GoatBoots;
import com.justgoatthings.client.JustGoatThingsClient;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.crowd.GoatCrowdBrawl;
import com.justgoatthings.curse.GoatCurse;
import com.justgoatthings.forage.ForageVeinLocks;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.horn.GoatHornCaps;
import com.justgoatthings.registry.ModAttachments;
import com.justgoatthings.registry.ModBlockEntities;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.registry.ModCreativeTab;
import com.justgoatthings.registry.ModDataComponents;
import com.justgoatthings.registry.ModEffects;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.registry.ModMenus;
import com.justgoatthings.riding.GoatRiding;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(JustGoatThings.MOD_ID)
public class JustGoatThings {
	public static final String MOD_ID = "justgoatthings";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public JustGoatThings(IEventBus modEventBus, ModContainer modContainer) {
		// Config is registered first so item properties that come from config (horn shears durability) see the file
		// loaded during registry initialization.
		JustGoatThingsConfig.register();
		ModAttachments.register(modEventBus);
		ModBlocks.register(modEventBus);
		GoatAdvancements.register(modEventBus);
		ModBlockEntities.register(modEventBus);
		ModDataComponents.register(modEventBus);
		ModItems.register(modEventBus);
		ModMenus.register(modEventBus);
		ModEffects.register(modEventBus);
		ModCreativeTab.register(modEventBus);

		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, JustGoatThings::onRightClickBlock);
		NeoForge.EVENT_BUS.addListener(GoatHerd::onEntityJoinLevel);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, JustGoatThings::onLivingDeath);
		NeoForge.EVENT_BUS.addListener(JustGoatThings::onLivingDamagePost);
		NeoForge.EVENT_BUS.addListener(JustGoatThings::onLevelTickPost);
		NeoForge.EVENT_BUS.addListener(JustGoatThings::onServerTickPost);
		NeoForge.EVENT_BUS.addListener(JustGoatThings::onServerStarting);
		NeoForge.EVENT_BUS.addListener(JustGoatThings::onServerStopped);

		if (FMLEnvironment.getDist() == Dist.CLIENT) {
			JustGoatThingsClient.init(modEventBus, modContainer);
		}

		logInfo("Just Goat Things initialized");
	}

	private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (event.isCanceled()) {
			return;
		}

		Player player = event.getEntity();
		InteractionHand hand = event.getHand();
		BlockHitResult hitResult = event.getHitVec();
		InteractionResult result = SaltHarvest.useItemOn(
			player.getItemInHand(hand),
			event.getLevel().getBlockState(event.getPos()),
			event.getLevel(),
			event.getPos(),
			player,
			hand,
			hitResult
		);

		if (result == null) {
			result = BootsDipping.useItemOn(
				player.getItemInHand(hand),
				event.getLevel().getBlockState(event.getPos()),
				event.getLevel(),
				event.getPos(),
				player,
				hand,
				hitResult
			);
		}

		if (result == null || result == InteractionResult.PASS) {
			return;
		}

		event.setCanceled(true);
		event.setCancellationResult(result);
	}

	private static void onLivingDeath(LivingDeathEvent event) {
		if (event.isCanceled()) {
			return;
		}

		LivingEntity entity = event.getEntity();

		if (!(entity.level() instanceof ServerLevel)) {
			return;
		}

		DamageSource source = event.getSource();
		GoatHerd.onAfterDeath(entity, source);
		GoatAdvancements.onAfterDeath(entity, source);

		if (entity instanceof Goat goat) {
			GoatRiding.dropSaddleOnDeath(goat);
			GoatBoots.dropBootsOnDeath(goat);
			GoatHornCaps.dropOnDeath(goat);
		}
	}

	private static void onLivingDamagePost(LivingDamageEvent.Post event) {
		if (!(event.getEntity() instanceof Goat goat) || !(goat.level() instanceof ServerLevel level)) {
			return;
		}

		DamageSource source = event.getSource();

		if (GoatStartle.isEventDamageSource(source)) {
			return;
		}

		long now = level.getGameTime();

		if (source.getEntity() instanceof Player player) {
			// Damage caused by the player never rolls the damage startle. A direct hit instead triggers the
			// offended "ram and flee" reaction (the reaction itself ignores an already active startle).
			if (source.getDirectEntity() == player) {
				GoatTaming.startHitReaction(level, goat, player, now);
			}

			return;
		}

		GoatStartle.tryStartFromDamage(level, goat, "damage", now);
	}

	private static void onLevelTickPost(LevelTickEvent.Post event) {
		if (event.getLevel() instanceof ServerLevel level) {
			GoatCrowdBrawl.tick(level);
		}
	}

	private static void onServerTickPost(ServerTickEvent.Post event) {
		GoatCurse.tick(event.getServer());
		GoatBoots.tickPlayers(event.getServer());
		BootsFreezing.tick(event.getServer());
	}

	private static void onServerStarting(ServerStartingEvent event) {
		GoatAdvancements.clear();
		ForageVeinLocks.clear();
		GoatCrowdBrawl.clear();
		GoatCurse.clear();
		GoatBoots.clearPlayerTracking();
		BootsFreezing.clear();
	}

	private static void onServerStopped(ServerStoppedEvent event) {
		GoatAdvancements.clear();
		ForageVeinLocks.clear();
		GoatCrowdBrawl.clear();
		GoatCurse.clear();
		GoatBoots.clearPlayerTracking();
		BootsFreezing.clear();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/**
	 * Diagnostic logging is opt-in through the server config ({@code logging}). All mod log lines go
	 * through these helpers so a regular player does not get diagnostic noise in the log.
	 */
	public static void logInfo(String format, Object... args) {
		if (JustGoatThingsConfig.logging()) {
			LOGGER.info(format, args);
		}
	}

	public static void logWarn(String format, Object... args) {
		if (JustGoatThingsConfig.logging()) {
			LOGGER.warn(format, args);
		}
	}

	public static void logError(String format, Object... args) {
		if (JustGoatThingsConfig.logging()) {
			LOGGER.error(format, args);
		}
	}
}
