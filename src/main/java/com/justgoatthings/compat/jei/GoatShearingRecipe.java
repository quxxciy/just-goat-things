package com.justgoatthings.compat.jei;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * JEI representation of shearing a goat with shears: a goat plus the fur it yields on right-click.
 *
 * <p>JEI 31.25 has no entity ingredient, so the goat is represented by its spawn egg.</p>
 */
public record GoatShearingRecipe(ItemLike input, ItemStack result) {
}
