package com.justgoatthings.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Blocks;

/**
 * Matches pickaxe-like items from any mod. The vanilla and convention tags are not enough: a modded pickaxe only
 * appears in them if its author populated the tag. The {@link DataComponents#TOOL} component is the actual behavior,
 * so an untagged tool that can correctly mine pickaxe blocks is accepted too.
 */
public final class PickaxeMatcher {
	/** Loader-agnostic convention tag; NeoForge ships the same {@code c:tools/mining_tool} items. */
	private static final TagKey<Item> MINING_TOOLS = TagKey.create(
		Registries.ITEM,
		Identifier.fromNamespaceAndPath("c", "tools/mining_tool")
	);

	private PickaxeMatcher() {
	}

	public static boolean isPickaxe(ItemStack stack) {
		if (stack.is(ItemTags.PICKAXES) || stack.is(MINING_TOOLS)) {
			return true;
		}

		Tool tool = stack.get(DataComponents.TOOL);
		return tool != null && tool.isCorrectForDrops(Blocks.STONE.defaultBlockState());
	}
}
