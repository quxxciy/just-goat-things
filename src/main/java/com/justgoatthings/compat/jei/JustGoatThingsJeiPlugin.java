package com.justgoatthings.compat.jei;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.block.RockSaltBlock;
import com.justgoatthings.boots.GoatFurBootsItem;
import com.justgoatthings.item.PickaxeMatcher;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * JEI integration: a custom "pickaxe + salt vein" category with all blocks found in the block registry.
 */
@JeiPlugin
public class JustGoatThingsJeiPlugin implements IModPlugin {
	private static final Identifier PLUGIN_UID = JustGoatThings.id("jei");

	@Override
	public Identifier getPluginUid() {
		return PLUGIN_UID;
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		registration.addRecipeCategories(
			new SaltHarvestRecipeCategory(registration.getJeiHelpers().getGuiHelper(), pickaxes()),
			new GoatShearingRecipeCategory(registration.getJeiHelpers().getGuiHelper())
		);
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		List<SaltHarvestRecipe> recipes = BuiltInRegistries.BLOCK.stream()
			.filter(JustGoatThingsJeiPlugin::isSaltSource)
			.map(block -> new SaltHarvestRecipe(block, new ItemStack(ModItems.SALT_DUST.get())))
			.toList();
		registration.addRecipes(SaltHarvestRecipeCategory.RECIPE_TYPE, recipes);
		registration.addRecipes(
			GoatShearingRecipeCategory.RECIPE_TYPE,
			List.of(new GoatShearingRecipe(Items.GOAT_SPAWN_EGG, new ItemStack(ModItems.GOAT_FUR.get())))
		);
		// JEI 31.25 has a built-in ingredient info page (plain text, no input -> output grid). Registering the dipped
		// stack here makes the dipped variant its own card and keeps the page focused on the interaction instruction.
		registration.addItemStackInfo(
			GoatFurBootsItem.createDippedStack(),
			Component.translatable("jei.justgoatthings.goat_fur_boots.dip"),
			Component.translatable("jei.justgoatthings.goat_fur_boots.dip.details")
		);
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addCraftingStations(
			SaltHarvestRecipeCategory.RECIPE_TYPE,
			VanillaTypes.ITEM_STACK,
			pickaxes()
		);
		registration.addCraftingStations(
			GoatShearingRecipeCategory.RECIPE_TYPE,
			VanillaTypes.ITEM_STACK,
			List.of(new ItemStack(Items.SHEARS))
		);
	}

	private static boolean isSaltSource(Block block) {
		return block == ModBlocks.MOUNTAIN_CALCITE.get() || block instanceof RockSaltBlock;
	}

	private static List<ItemStack> pickaxes() {
		return BuiltInRegistries.ITEM.stream()
			.map(ItemStack::new)
			.filter(PickaxeMatcher::isPickaxe)
			.toList();
	}
}
