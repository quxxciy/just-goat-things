package com.justgoatthings.client;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.fur.client.BabyGoatFurModel;
import com.justgoatthings.fur.client.GoatFurLayer;
import com.justgoatthings.fur.client.GoatFurModel;
import me.shedaniel.autoconfig.AutoConfigClient;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.util.Utils;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.network.chat.Component;

import java.util.Collections;

public class JustGoatThingsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		registerConfigGuiProviders();
		ModelLayerRegistry.registerModelLayer(GoatFurLayer.ADULT_MODEL_LAYER, GoatFurModel::createFurLayer);
		ModelLayerRegistry.registerModelLayer(GoatFurLayer.BABY_MODEL_LAYER, BabyGoatFurModel::createFurLayer);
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
