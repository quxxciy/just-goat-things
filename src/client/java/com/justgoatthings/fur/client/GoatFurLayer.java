package com.justgoatthings.fur.client;

import com.justgoatthings.JustGoatThings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.goat.GoatModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.resources.Identifier;

/**
 * Optional fur overlay on top of the unchanged base goat model, in the spirit of vanilla's sheep fur layer. The fur
 * uses its own texture files (separate from the base goat texture) so resource packs and ETF/EMF can handle the layer
 * independently. If the goat is sheared or invisible the layer returns immediately and draws nothing.
 */
public class GoatFurLayer extends RenderLayer<GoatRenderState, GoatModel> {
	private static final Identifier GOAT_FUR_LOCATION = JustGoatThings.id("textures/entity/goat/goat_fur.png");
	private static final Identifier BABY_GOAT_FUR_LOCATION = JustGoatThings.id("textures/entity/goat/goat_fur_baby.png");

	public GoatFurLayer(RenderLayerParent<GoatRenderState, GoatModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		GoatRenderState state,
		float yRot,
		float xRot
	) {
		if (((GoatFurRenderState)state).jgt$isSheared() || state.isInvisible) {
			return;
		}

		Identifier texture = state.isBaby ? BABY_GOAT_FUR_LOCATION : GOAT_FUR_LOCATION;
		renderColoredCutoutModel(
			this.getParentModel(),
			texture,
			poseStack,
			submitNodeCollector,
			lightCoords,
			state,
			0xFFFFFF,
			1
		);
	}
}
