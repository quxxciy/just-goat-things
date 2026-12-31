package com.justgoatthings.horn.client;

import com.justgoatthings.JustGoatThings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.goat.GoatModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Semi-transparent green caps rendered over each present horn. This is a separate overlay layer, like the boot cuffs,
 * so the vanilla goat model and its animated horns are not modified.
 */
public final class GoatHornCapsLayer extends RenderLayer<GoatRenderState, GoatModel> {
	private static final Identifier CAPS_TEXTURE = JustGoatThings.id(
		"textures/entity/goat/goat_horn_caps.png"
	);
	private final GoatHornCapsModel capsModel;

	public GoatHornCapsLayer(RenderLayerParent<GoatRenderState, GoatModel> renderer) {
		super(renderer);
		this.capsModel = new GoatHornCapsModel(GoatHornCapsModel.createBodyLayer().bakeRoot());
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
		if (state.isBaby
			|| !((GoatHornCapsRenderState)state).jgt$hasHornCaps()
			|| (!state.hasLeftHorn && !state.hasRightHorn)) {
			return;
		}

		submitNodeCollector.order(1).submitModel(
			this.capsModel,
			state,
			poseStack,
			RenderTypes.entityTranslucent(CAPS_TEXTURE),
			lightCoords,
			LivingEntityRenderer.getOverlayCoords(state, 0.0F),
			-1,
			null,
			state.outlineColor
		);
	}
}
