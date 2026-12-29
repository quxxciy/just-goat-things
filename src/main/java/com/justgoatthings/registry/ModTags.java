package com.justgoatthings.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
	public static final TagKey<Item> SALT_DUSTS = TagKey.create(
		Registries.ITEM,
		Identifier.fromNamespaceAndPath("c", "dusts/salt")
	);

	private ModTags() {
	}
}
