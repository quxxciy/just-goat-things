package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.block.DepletedCalciteBlockEntity;
import com.justgoatthings.block.GoatWhetstoneBlockEntity;
import com.justgoatthings.block.RockSaltBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static final BlockEntityType<RockSaltBlockEntity> ROCK_SALT = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		JustGoatThings.id("rock_salt"),
		FabricBlockEntityTypeBuilder.create(RockSaltBlockEntity::new, ModBlocks.ROCK_SALT).build()
	);

	public static final BlockEntityType<DepletedCalciteBlockEntity> DEPLETED_CALCITE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		JustGoatThings.id("depleted_calcite"),
		FabricBlockEntityTypeBuilder.create(DepletedCalciteBlockEntity::new, ModBlocks.DEPLETED_CALCITE).build()
	);

	public static final BlockEntityType<GoatWhetstoneBlockEntity> WHETSTONE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		JustGoatThings.id("goat_whetstone"),
		FabricBlockEntityTypeBuilder.create(GoatWhetstoneBlockEntity::new, ModBlocks.GOAT_WHETSTONE).build()
	);

	private ModBlockEntities() {
	}

	public static void register() {
		// Static initialisation registers the block entity type.
	}
}
