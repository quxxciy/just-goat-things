package com.justgoatthings.client;

import com.justgoatthings.riding.GoatInventoryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Inventory;

/**
 * Goat inventory screen. It reuses the vanilla horse-inventory background and the vanilla generic slot sprite,
 * so no new GUI texture is introduced; the goat model is rendered into the dark preview area on the left.
 */
public final class GoatInventoryScreen extends AbstractContainerScreen<GoatInventoryMenu> {
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/horse.png");
	private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
	private float xMouse;
	private float yMouse;

	public GoatInventoryScreen(GoatInventoryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, xo, yo, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, xo + 7, yo + 17, 18, 18);

		Goat goat = this.menu.getGoat();

		if (goat != null) {
			InventoryScreen.extractEntityInInventoryFollowsMouse(
				graphics,
				xo + 26,
				yo + 18,
				xo + 78,
				yo + 70,
				17,
				0.25F,
				this.xMouse,
				this.yMouse,
				goat
			);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		this.xMouse = mouseX;
		this.yMouse = mouseY;
		super.extractRenderState(graphics, mouseX, mouseY, a);
	}
}
