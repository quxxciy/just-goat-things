package com.justgoatthings.compat.jade;

import com.justgoatthings.JustGoatThings;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade integration for salt-vein tooltips. The client provider lives in the client source set and is loaded through
 * reflection so the common plugin class can still load on a dedicated server.
 */
@WailaPlugin("justgoatthings")
public class JustGoatThingsJadePlugin implements IWailaPlugin {
	private static final String CLIENT_SETUP = "com.justgoatthings.compat.jade.client.JadeClientSetup";

	@Override
	public void register(IWailaCommonRegistration registration) {
		registration.registerBlockDataProvider(SaltVeinServerDataProvider.INSTANCE, Block.class);
		registration.registerEntityDataProvider(GoatHornServerDataProvider.INSTANCE, Goat.class);
	}

	@Override
	public void registerClient(IWailaClientRegistration registration) {
		try {
			Class<?> setup = Class.forName(CLIENT_SETUP);
			setup.getMethod("register", IWailaClientRegistration.class).invoke(null, registration);
		} catch (ReflectiveOperationException e) {
			JustGoatThings.LOGGER.error("Failed to register the Jade client provider", e);
		}
	}
}
