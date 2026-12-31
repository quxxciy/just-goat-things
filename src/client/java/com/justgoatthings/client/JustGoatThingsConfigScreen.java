package com.justgoatthings.client;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.config.ShearedGoatRenderMode;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.AutoConfigClient;
import me.shedaniel.autoconfig.ConfigHolder;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Client-side Mod Menu config screen gate.
 *
 * <p>With {@code developerMode = false} the screen exposes only a small curated list of
 * options that make sense to a regular player. Everything else stays in
 * {@code config/justgoatthings.json} and is editable only when {@code developerMode = true},
 * which opens the normal AutoConfig screen with all options.</p>
 */
public final class JustGoatThingsConfigScreen {
	private static final String OPTION_PREFIX = "text.autoconfig.justgoatthings.option.";

	private JustGoatThingsConfigScreen() {
	}

	public static Screen create(Screen parent) {
		ConfigHolder<JustGoatThingsConfig> holder = AutoConfig.getConfigHolder(JustGoatThingsConfig.class);
		JustGoatThingsConfig config = holder.getConfig();

		if (config.developerMode) {
			return AutoConfigClient.getConfigScreen(JustGoatThingsConfig.class, parent).get();
		}

		return buildBasicScreen(parent, holder, config);
	}

	private static Screen buildBasicScreen(
			Screen parent,
			ConfigHolder<JustGoatThingsConfig> holder,
			JustGoatThingsConfig config) {
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(Component.translatable("text.autoconfig.justgoatthings.title"))
				.setSavingRunnable(() -> {
					config.validatePostLoad();
					holder.save();
				});

		ConfigCategory category = builder.getOrCreateCategory(
				Component.translatable("text.autoconfig.justgoatthings.category.default"));
		ConfigEntryBuilder entries = builder.entryBuilder();

		category.addEntry(entries.startTextDescription(
				Component.translatable("text.autoconfig.justgoatthings.description.basic")).build());
		category.addEntry(entries.startEnumSelector(
						label("shearedGoatRenderMode"),
						ShearedGoatRenderMode.class,
						config.shearedGoatRenderMode)
				.setDefaultValue(ShearedGoatRenderMode.DEFAULT)
				.setEnumNameProvider(value -> Component.translatable(value.toString()))
				.setTooltip(tooltip("shearedGoatRenderMode"))
				.setSaveConsumer(value -> config.shearedGoatRenderMode = value)
				.build());

		category.addEntry(entries.startIntField(label("rainRestoreIntervalTicks"), config.rainRestoreIntervalTicks)
				.setMin(1)
				.setMax(Integer.MAX_VALUE)
				.setDefaultValue(2400)
				.setTooltip(tooltip("rainRestoreIntervalTicks"))
				.setSaveConsumer(value -> config.rainRestoreIntervalTicks = value)
				.build());
		category.addEntry(entries.startIntField(label("stoneRestoreDelayTicks"), config.stoneRestoreDelayTicks)
				.setMin(1)
				.setMax(Integer.MAX_VALUE)
				.setDefaultValue(24000)
				.setTooltip(tooltip("stoneRestoreDelayTicks"))
				.setSaveConsumer(value -> config.stoneRestoreDelayTicks = value)
				.build());
		category.addEntry(entries.startIntField(label("tamingWindowTicks"), config.tamingWindowTicks)
				.setMin(1)
				.setMax(Integer.MAX_VALUE)
				.setDefaultValue(200)
				.setTooltip(tooltip("tamingWindowTicks"))
				.setSaveConsumer(value -> config.tamingWindowTicks = value)
				.build());
		category.addEntry(entries.startDoubleField(label("tamingInterestRadius"), config.tamingInterestRadius)
				.setMin(0.5)
				.setDefaultValue(8.0)
				.setTooltip(tooltip("tamingInterestRadius"))
				.setSaveConsumer(value -> config.tamingInterestRadius = value)
				.build());
		category.addEntry(entries.startDoubleField(label("hornCallRadius"), config.hornCallRadius)
				.setMin(1.0)
				.setDefaultValue(64.0)
				.setTooltip(tooltip("hornCallRadius"))
				.setSaveConsumer(value -> config.hornCallRadius = value)
				.build());
		category.addEntry(entries.startIntField(label("hornMaxSharpness"), config.hornMaxSharpness)
				.setMin(1)
				.setMax(100)
				.setDefaultValue(12)
				.setTooltip(tooltip("hornMaxSharpness"))
				.setSaveConsumer(value -> config.hornMaxSharpness = value)
				.build());
		category.addEntry(entries.startIntField(label("herdMaxSize"), config.herdMaxSize)
				.setMin(2)
				.setMax(32)
				.setDefaultValue(5)
				.setTooltip(tooltip("herdMaxSize"))
				.setSaveConsumer(value -> config.herdMaxSize = value)
				.build());
		category.addEntry(entries.startDoubleField(label("herdMotherSpawnChance"), config.herdMotherSpawnChance)
				.setMin(0.0)
				.setMax(1.0)
				.setDefaultValue(0.15)
				.setTooltip(tooltip("herdMotherSpawnChance"))
				.setSaveConsumer(value -> config.herdMotherSpawnChance = value)
				.build());
		category.addEntry(entries.startDoubleField(label("rideSpeedMultiplier"), config.rideSpeedMultiplier)
				.setMin(0.1)
				.setMax(3.0)
				.setDefaultValue(0.8)
				.setTooltip(tooltip("rideSpeedMultiplier"))
				.setSaveConsumer(value -> config.rideSpeedMultiplier = value)
				.build());
		category.addEntry(entries.startDoubleField(label("goatFurBootsAbsorbPercent"), config.goatFurBootsAbsorbPercent)
				.setMin(0.0)
				.setMax(1.0)
				.setDefaultValue(0.7)
				.setTooltip(tooltip("goatFurBootsAbsorbPercent"))
				.setSaveConsumer(value -> config.goatFurBootsAbsorbPercent = value)
				.build());
		category.addEntry(entries.startDoubleField(label("startleChance"), config.startleChance)
				.setMin(0.0)
				.setMax(1.0)
				.setDefaultValue(0.7)
				.setTooltip(tooltip("startleChance"))
				.setSaveConsumer(value -> config.startleChance = value)
				.build());

		return builder.build();
	}

	private static Component label(String field) {
		return Component.translatable(OPTION_PREFIX + field);
	}

	private static Component tooltip(String field) {
		return Component.translatable(OPTION_PREFIX + field + ".@Tooltip");
	}
}
