package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.block.DepletedCalciteBlockEntity;
import com.justgoatthings.block.GoatWhetstoneBlockEntity;
import com.justgoatthings.block.RockSaltBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		JustGoatThings.MOD_ID
	);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RockSaltBlockEntity>> ROCK_SALT =
		BLOCK_ENTITY_TYPES.register("rock_salt", () -> new BlockEntityType<>(
			RockSaltBlockEntity::new,
			ModBlocks.ROCK_SALT.get()
		));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DepletedCalciteBlockEntity>> DEPLETED_CALCITE =
		BLOCK_ENTITY_TYPES.register("depleted_calcite", () -> new BlockEntityType<>(
			DepletedCalciteBlockEntity::new,
			ModBlocks.DEPLETED_CALCITE.get()
		));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GoatWhetstoneBlockEntity>> WHETSTONE =
		BLOCK_ENTITY_TYPES.register("goat_whetstone", () -> new BlockEntityType<>(
			GoatWhetstoneBlockEntity::new,
			ModBlocks.GOAT_WHETSTONE.get()
		));

	private ModBlockEntities() {
	}

	public static void register(IEventBus modEventBus) {
		BLOCK_ENTITY_TYPES.register(modEventBus);
	}
}
