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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.Collections;

public final class JustGoatThingsClient {
	private JustGoatThingsClient() {
	}

	public static void init(IEventBus modEventBus, ModContainer modContainer) {
		// NeoForge's mod list opens this screen; this replaces the Fabric Mod Menu entrypoint.
		IConfigScreenFactory configScreenFactory = (container, parent) -> JustGoatThingsConfigScreen.create(parent);
		modContainer.registerExtensionPoint(IConfigScreenFactory.class, configScreenFactory);
		registerConfigGuiProviders();
		modEventBus.addListener(RegisterMenuScreensEvent.class, event ->
			event.register(ModMenus.GOAT_INVENTORY.get(), GoatInventoryScreen::new)
		);
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> GoatRideCamera.tick());
		registerItemTooltips();
	}

	private static void registerItemTooltips() {
		NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, event -> {
			var stack = event.getItemStack();
			var lines = event.getToolTip();

			if (stack.is(Items.GOAT_HORN) && GoatHorns.hasSharpnessData(stack)) {
				lines.add(GoatHorns.itemTooltip(stack));
			}

			if (stack.is(ModItems.HORN_SHEARS.get())) {
				lines.add(Component.translatable("tooltip.justgoatthings.horn_shears"));
			}

			if (stack.is(ModBlocks.GOAT_WHETSTONE.get().asItem())) {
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
