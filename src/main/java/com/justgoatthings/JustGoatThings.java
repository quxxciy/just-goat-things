package com.justgoatthings;

import com.justgoatthings.block.SaltHarvest;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.ForageVeinLocks;
import com.justgoatthings.registry.ModBlockEntities;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.registry.ModCreativeTab;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.world.ModWorldgen;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.BlockEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JustGoatThings implements ModInitializer {
	public static final String MOD_ID = "justgoatthings";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModBlocks.register();
		ModBlockEntities.register();
		ModItems.register();
		ModCreativeTab.register();
		JustGoatThingsConfig.register();
		BlockEvents.USE_ITEM_ON.register(SaltHarvest::useItemOn);
		ModWorldgen.register();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> ForageVeinLocks.clear());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ForageVeinLocks.clear());

		LOGGER.info("Just Goat Things initialized");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
