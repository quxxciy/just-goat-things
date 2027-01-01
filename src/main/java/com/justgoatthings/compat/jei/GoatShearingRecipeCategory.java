package com.justgoatthings.compat.jei;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * JEI category for shearing a goat with shears. The catalyst is shears, the input is a goat (shown as its spawn
 * egg because this JEI version has no entity ingredient), and the result is goat fur.
 */
public class GoatShearingRecipeCategory extends AbstractRecipeCategory<GoatShearingRecipe> {
	public static final IRecipeType<GoatShearingRecipe> RECIPE_TYPE = IRecipeType.create(
		JustGoatThings.id("goat_shearing"),
		GoatShearingRecipe.class
	);

	private static final String TITLE_KEY = "jei.justgoatthings.goat_shearing";
	private static final int WIDTH = 100;
	private static final int HEIGHT = 46;
	private static final int SLOT_Y = 8;
	private static final int CATALYST_X = 4;
	private static final int INPUT_X = 28;
	private static final int ARROW_X = 51;
	private static final int ARROW_Y = 9;
	private static final int OUTPUT_X = 79;
	private static final int RIGHT_CLICK_ICON_X = 48;
	private static final int RIGHT_CLICK_ICON_Y = 27;
	private final IDrawable rightClickIcon;

	public GoatShearingRecipeCategory(IGuiHelper guiHelper) {
		super(
			RECIPE_TYPE,
			Component.translatable(TITLE_KEY),
			guiHelper.createDrawableItemStack(new ItemStack(ModItems.GOAT_FUR.get())),
			WIDTH,
			HEIGHT
		);
		this.rightClickIcon = guiHelper.drawableBuilder(
			JustGoatThings.id("textures/gui/right_click.png"),
			0,
			0,
			16,
			16
		).setTextureSize(16, 16).build();
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, GoatShearingRecipe recipe, IFocusGroup focuses) {
		IRecipeSlotBuilder catalyst = builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, CATALYST_X, SLOT_Y);
		catalyst.setStandardSlotBackground();
		catalyst.add(new ItemStack(Items.SHEARS));

		builder.addInputSlot(INPUT_X, SLOT_Y)
			.setStandardSlotBackground()
			.add(recipe.input());
		builder.addOutputSlot(OUTPUT_X, SLOT_Y)
			.setOutputSlotBackground()
			.add(recipe.result());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, GoatShearingRecipe recipe, IFocusGroup focuses) {
		builder.addRecipeArrowWidget().setPosition(ARROW_X, ARROW_Y);
	}

	@Override
	public void draw(
		GoatShearingRecipe recipe,
		IRecipeSlotsView recipeSlotsView,
		GuiGraphicsExtractor guiGraphics,
		double mouseX,
		double mouseY
	) {
		this.rightClickIcon.draw(guiGraphics, RIGHT_CLICK_ICON_X, RIGHT_CLICK_ICON_Y);
	}

	@Override
	public Identifier getIdentifier(GoatShearingRecipe recipe) {
		return JustGoatThings.id("goat_shearing");
	}
}
