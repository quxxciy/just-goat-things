package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

public final class ModItems {
	public static final Item SALT_DUST = register(
		"salt_dust",
		new Item(new Item.Properties().setId(itemKey("salt_dust")))
	);
	public static final Item SALTED_WHEAT = register(
		"salted_wheat",
		new Item(new Item.Properties().setId(itemKey("salted_wheat")))
	);
	public static final Item ROCK_SALT = register(
		"rock_salt",
		new BlockItem(
			ModBlocks.ROCK_SALT,
			new Item.Properties().setId(itemKey("rock_salt")).useBlockDescriptionPrefix()
		)
	);
	public static final Item MOUNTAIN_CALCITE = register(
		"mountain_calcite",
		new BlockItem(
			ModBlocks.MOUNTAIN_CALCITE,
			new Item.Properties().setId(itemKey("mountain_calcite")).useBlockDescriptionPrefix()
		)
	);
	public static final Item DEPLETED_CALCITE = register(
		"depleted_calcite",
		new BlockItem(
			ModBlocks.DEPLETED_CALCITE,
			new Item.Properties().setId(itemKey("depleted_calcite")).useBlockDescriptionPrefix()
		)
	);

	private ModItems() {
	}

	private static Item register(String path, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, itemKey(path), item);
	}

	private static ResourceKey<Item> itemKey(String path) {
		return ResourceKey.create(Registries.ITEM, JustGoatThings.id(path));
	}

	public static void register() {
		// Static initialisation registers the items.
	}
}
