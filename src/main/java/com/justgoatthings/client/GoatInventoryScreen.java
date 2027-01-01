package com.justgoatthings.client;

import com.justgoatthings.horn.GoatHorns;
import com.justgoatthings.riding.GoatInventoryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Goat inventory screen. It reuses the vanilla horse-inventory background and the vanilla generic slot sprite,
 * so no new GUI texture is introduced; the goat model is rendered into the dark preview area on the left.
 */
public final class GoatInventoryScreen extends AbstractContainerScreen<GoatInventoryMenu> {
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/horse.png");
	private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
	private static final int HORN_BAR_X = 84;
	private static final int HORN_BAR_WIDTH = 54;
	private static final int HORN_BAR_HEIGHT = 6;
	private static final int HORN_LEFT_BAR_Y = 18;
	private static final int HORN_RIGHT_BAR_Y = 30;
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
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, xo + 7, yo + 35, 18, 18);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, xo + 7, yo + 53, 18, 18);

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
			drawHornBars(graphics, goat, xo, yo);
		}
	}

	private static void drawHornBars(GuiGraphicsExtractor graphics, Goat goat, int xo, int yo) {
		drawHornBar(graphics, goat, true, xo + HORN_BAR_X, yo + HORN_LEFT_BAR_Y);
		drawHornBar(graphics, goat, false, xo + HORN_BAR_X, yo + HORN_RIGHT_BAR_Y);
	}

	private static void drawHornBar(GuiGraphicsExtractor graphics, Goat goat, boolean left, int x, int y) {
		if (!(left ? goat.hasLeftHorn() : goat.hasRightHorn())) {
			return;
		}

		int sharpness = GoatHorns.sharpness(goat, left);
		int max = GoatHorns.maxSharpnessRaw();
		graphics.fill(x, y, x + HORN_BAR_WIDTH, y + HORN_BAR_HEIGHT, 0xFF000000);

		if (max > 0) {
			int filled = (int)Math.round((HORN_BAR_WIDTH - 2) * (double)sharpness / max);

			if (filled > 0) {
				int color = 0xFF000000 | Mth.hsvToRgb(
					Math.max(0.0F, Math.min(1.0F, (float)sharpness / (float)max)) / 3.0F,
					1.0F,
					1.0F
				);
				graphics.fill(x + 1, y + 1, x + 1 + filled, y + HORN_BAR_HEIGHT, color);
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		this.xMouse = mouseX;
		this.yMouse = mouseY;
		super.extractRenderState(graphics, mouseX, mouseY, a);

		Goat goat = this.menu.getGoat();

		if (goat == null) {
			return;
		}

		int xo = this.leftPos;
		int yo = this.topPos;

		if (goat.hasLeftHorn() && isHornBarHovered(mouseX, mouseY, xo, yo, HORN_LEFT_BAR_Y)) {
			graphics.setComponentTooltipForNextFrame(
				this.font,
				List.of(GoatHorns.sideTooltip(true, GoatHorns.sharpness(goat, true))),
				mouseX,
				mouseY
			);
		} else if (goat.hasRightHorn() && isHornBarHovered(mouseX, mouseY, xo, yo, HORN_RIGHT_BAR_Y)) {
			graphics.setComponentTooltipForNextFrame(
				this.font,
				List.of(GoatHorns.sideTooltip(false, GoatHorns.sharpness(goat, false))),
				mouseX,
				mouseY
			);
		} else if (!this.menu.slots.get(1).hasItem() && this.isHovering(8, 36, 16, 16, mouseX, mouseY)) {
			graphics.setComponentTooltipForNextFrame(
				this.font,
				List.of(Component.translatable("container.justgoatthings.goat_boots")),
				mouseX,
				mouseY
			);
		} else if (!this.menu.slots.get(2).hasItem() && this.isHovering(8, 54, 16, 16, mouseX, mouseY)) {
			graphics.setComponentTooltipForNextFrame(
				this.font,
				List.of(Component.translatable("container.justgoatthings.goat_horn_caps")),
				mouseX,
				mouseY
			);
		}
	}

	private static boolean isHornBarHovered(double mouseX, double mouseY, int xo, int yo, int barY) {
		return mouseX >= xo + HORN_BAR_X
			&& mouseX < xo + HORN_BAR_X + HORN_BAR_WIDTH
			&& mouseY >= yo + barY
			&& mouseY < yo + barY + HORN_BAR_HEIGHT;
	}
}
