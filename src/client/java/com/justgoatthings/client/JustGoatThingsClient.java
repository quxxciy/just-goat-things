package com.justgoatthings.client;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.registry.ModMenus;
import me.shedaniel.autoconfig.AutoConfigClient;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.util.Utils;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;

import java.util.Collections;

public class JustGoatThingsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		registerConfigGuiProviders();
		MenuScreens.register(ModMenus.GOAT_INVENTORY, GoatInventoryScreen::new);
		ClientTickEvents.END_CLIENT_TICK.register(client -> GoatRideCamera.tick());
	}

	private static void registerConfigGuiProviders() {
		// Cloth Config's default rendering for @BoundedDiscrete is a slider. Most integer fields
		// here are tick counters with only a lower bound (max = Integer.MAX_VALUE), which makes a
		// slider unusable for entering exact values. Keep the annotation's bounds, but render
		// those integers as validated text fields instead.
		AutoConfigClient.getGuiRegistry(JustGoatThingsConfig.class).registerPredicateProvider(
				(i18n, field, config, defaults, guiRegistry) -> {
					ConfigEntry.BoundedDiscrete bounds = field.getAnnotation(ConfigEntry.BoundedDiscrete.class);

					AbstractConfigListEntry entry = ConfigEntryBuilder.create()
							.startIntField(Component.translatable(i18n), Utils.getUnsafely(field, config, 0))
							.setMin((int) bounds.min())
							.setMax((int) bounds.max())
							.setDefaultValue(() -> Utils.getUnsafely(field, defaults, 0))
							.setSaveConsumer(value -> Utils.setUnsafely(field, config, value))
							.build();

					return Collections.singletonList(entry);
				},
				field -> (field.getType() == int.class || field.getType() == Integer.class)
						&& field.isAnnotationPresent(ConfigEntry.BoundedDiscrete.class)
		);
	}
}
