package com.justgoatthings.item;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Blocks;

/**
 * Matches pickaxe-like items from any mod. The vanilla and convention tags are not enough: a modded pickaxe only
 * appears in them if its author populated the tag. The {@link DataComponents#TOOL} component is the actual behavior,
 * so an untagged tool that can correctly mine pickaxe blocks is accepted too.
 */
public final class PickaxeMatcher {
	private PickaxeMatcher() {
	}

	public static boolean isPickaxe(ItemStack stack) {
		if (stack.is(ItemTags.PICKAXES) || stack.is(ConventionalItemTags.MINING_TOOL_TOOLS)) {
			return true;
		}

		Tool tool = stack.get(DataComponents.TOOL);
		return tool != null && tool.isCorrectForDrops(Blocks.STONE.defaultBlockState());
	}
}
