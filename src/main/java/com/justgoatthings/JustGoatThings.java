package com.justgoatthings;

import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.block.SaltHarvest;
import com.justgoatthings.boots.BootsDipping;
import com.justgoatthings.boots.BootsFreezing;
import com.justgoatthings.boots.GoatBoots;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.crowd.GoatCrowdBrawl;
import com.justgoatthings.curse.GoatCurse;
import com.justgoatthings.forage.ForageVeinLocks;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.horn.GoatHornCaps;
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
import com.justgoatthings.world.ModWorldgen;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.BlockEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JustGoatThings implements ModInitializer {
	public static final String MOD_ID = "justgoatthings";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Config is registered first so item properties that come from config (horn shears durability) see the file
		// loaded during registry initialization.
		JustGoatThingsConfig.register();
		ModBlocks.register();
		GoatAdvancements.register();
		ModBlockEntities.register();
		ModDataComponents.register();
		ModItems.register();
		ModMenus.register();
		ModEffects.register();
		ModCreativeTab.register();
		BlockEvents.USE_ITEM_ON.register(SaltHarvest::useItemOn);
		BlockEvents.USE_ITEM_ON.register(BootsDipping::useItemOn);
		ModWorldgen.register();
		ServerEntityEvents.ENTITY_LOAD.register(GoatHerd::onEntityLoad);
		ServerLivingEntityEvents.AFTER_DEATH.register(GoatHerd::onAfterDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(GoatAdvancements::onAfterDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Goat goat) {
				GoatRiding.dropSaddleOnDeath(goat);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Goat goat) {
				GoatBoots.dropBootsOnDeath(goat);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Goat goat) {
				GoatHornCaps.dropOnDeath(goat);
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, amount, taken, blocked) -> {
			if (!(entity instanceof Goat goat) || !(entity.level() instanceof ServerLevel level)) {
				return;
			}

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
		});
		ServerTickEvents.END_LEVEL_TICK.register(GoatCrowdBrawl::tick);
		ServerTickEvents.END_SERVER_TICK.register(GoatCurse::tick);
		ServerTickEvents.END_SERVER_TICK.register(GoatBoots::tickPlayers);
		ServerTickEvents.END_SERVER_TICK.register(BootsFreezing::tick);
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			GoatAdvancements.clear();
			ForageVeinLocks.clear();
			GoatCrowdBrawl.clear();
			GoatCurse.clear();
			GoatBoots.clearPlayerTracking();
			BootsFreezing.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			GoatAdvancements.clear();
			ForageVeinLocks.clear();
			GoatCrowdBrawl.clear();
			GoatCurse.clear();
			GoatBoots.clearPlayerTracking();
			BootsFreezing.clear();
		});

		logInfo("Just Goat Things initialized");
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
