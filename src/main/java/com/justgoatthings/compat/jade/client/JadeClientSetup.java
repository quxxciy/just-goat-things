package com.justgoatthings.compat.jade.client;

import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.IWailaClientRegistration;

/**
 * Client-only half of the Jade plugin. Loaded reflectively from the common plugin after Jade starts.
 */
public final class JadeClientSetup {
	private JadeClientSetup() {
	}

	public static void register(IWailaClientRegistration registration) {
		registration.registerBlockComponent(SaltVeinClientProvider.INSTANCE, Block.class);
		registration.registerEntityComponent(GoatHornClientProvider.INSTANCE, Goat.class);
	}
}
