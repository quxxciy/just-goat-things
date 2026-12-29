package com.justgoatthings.world;

import com.justgoatthings.JustGoatThings;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public final class ModWorldgen {
	private static final ResourceKey<PlacedFeature> CALCITE_ORE = ResourceKey.create(
		Registries.PLACED_FEATURE,
		JustGoatThings.id("calcite_ore")
	);
	private static final ResourceKey<PlacedFeature> ROCK_SALT_ORE = ResourceKey.create(
		Registries.PLACED_FEATURE,
		JustGoatThings.id("rock_salt_ore")
	);

	private ModWorldgen() {
	}

	public static void register() {
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS, Biomes.SNOWY_SLOPES),
			GenerationStep.Decoration.UNDERGROUND_ORES,
			CALCITE_ORE
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS, Biomes.SNOWY_SLOPES),
			GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
			ROCK_SALT_ORE
		);
	}
}
