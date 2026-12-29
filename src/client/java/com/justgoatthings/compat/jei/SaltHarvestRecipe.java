package com.justgoatthings.compat.jei;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;

/**
 * JEI representation of a right-click harvest: a block plus the salt dust it yields with any pickaxe.
 */
public record SaltHarvestRecipe(Block input, ItemStack result) {
}
