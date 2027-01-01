package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.block.DepletedCalciteBlock;
import com.justgoatthings.block.GoatWhetstoneBlock;
import com.justgoatthings.block.RockSaltBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(JustGoatThings.MOD_ID);

	public static final ResourceKey<Block> DEPLETED_CALCITE_KEY = ResourceKey.create(
		Registries.BLOCK,
		JustGoatThings.id("depleted_calcite")
	);
	public static final DeferredBlock<DepletedCalciteBlock> DEPLETED_CALCITE = BLOCKS.register(
		"depleted_calcite",
		() -> new DepletedCalciteBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.TERRACOTTA_WHITE)
				.instrument(NoteBlockInstrument.BASEDRUM)
				.sound(SoundType.CALCITE)
				.requiresCorrectToolForDrops()
				.strength(0.75F)
				.setId(DEPLETED_CALCITE_KEY)
		)
	);

	public static final ResourceKey<Block> MOUNTAIN_CALCITE_KEY = ResourceKey.create(
		Registries.BLOCK,
		JustGoatThings.id("mountain_calcite")
	);
	public static final DeferredBlock<Block> MOUNTAIN_CALCITE = BLOCKS.register(
		"mountain_calcite",
		() -> new Block(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.TERRACOTTA_WHITE)
				.instrument(NoteBlockInstrument.BASEDRUM)
				.sound(SoundType.CALCITE)
				.requiresCorrectToolForDrops()
				.strength(0.75F)
				.setId(MOUNTAIN_CALCITE_KEY)
		)
	);

	public static final ResourceKey<Block> ROCK_SALT_KEY = ResourceKey.create(
		Registries.BLOCK,
		JustGoatThings.id("rock_salt")
	);
	public static final DeferredBlock<RockSaltBlock> ROCK_SALT = BLOCKS.register(
		"rock_salt",
		() -> new RockSaltBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.TERRACOTTA_WHITE)
				.instrument(NoteBlockInstrument.BASEDRUM)
				.sound(SoundType.CALCITE)
				.requiresCorrectToolForDrops()
				.strength(1.5F, 6.0F)
				.setId(ROCK_SALT_KEY)
		)
	);

	public static final ResourceKey<Block> GOAT_WHETSTONE_KEY = ResourceKey.create(
		Registries.BLOCK,
		JustGoatThings.id("goat_whetstone")
	);
	public static final DeferredBlock<GoatWhetstoneBlock> GOAT_WHETSTONE = BLOCKS.register(
		"goat_whetstone",
		() -> new GoatWhetstoneBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.instrument(NoteBlockInstrument.BASEDRUM)
				.sound(SoundType.STONE)
				.noOcclusion()
				.strength(2.0F)
				.setId(GOAT_WHETSTONE_KEY)
		)
	);

	private ModBlocks() {
	}

	public static void register(IEventBus modEventBus) {
		BLOCKS.register(modEventBus);
	}
}
