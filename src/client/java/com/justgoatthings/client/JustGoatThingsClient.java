package com.justgoatthings.client;

import com.justgoatthings.boots.GoatFurBootsItem;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.horn.GoatHorns;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.registry.ModMenus;
import me.shedaniel.autoconfig.AutoConfigClient;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.util.Utils;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.Collections;

public class JustGoatThingsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		registerConfigGuiProviders();
		MenuScreens.register(ModMenus.GOAT_INVENTORY, GoatInventoryScreen::new);
		ClientTickEvents.END_CLIENT_TICK.register(client -> GoatRideCamera.tick());
		registerItemTooltips();
	}

	private static void registerItemTooltips() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (stack.is(Items.GOAT_HORN) && GoatHorns.hasSharpnessData(stack)) {
				lines.add(GoatHorns.itemTooltip(stack));
			}

			if (stack.is(ModItems.HORN_SHEARS)) {
				lines.add(Component.translatable("tooltip.justgoatthings.horn_shears"));
			}

			if (stack.is(ModBlocks.GOAT_WHETSTONE.asItem())) {
				lines.add(Component.translatable("tooltip.justgoatthings.goat_whetstone"));
			}

			if (GoatFurBootsItem.isBoots(stack)) {
				lines.add(Component.translatable(
					GoatFurBootsItem.isDipped(stack)
						? "tooltip.justgoatthings.goat_fur_boots.dipped"
						: "tooltip.justgoatthings.goat_fur_boots.regular"
				));
			}
		});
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
