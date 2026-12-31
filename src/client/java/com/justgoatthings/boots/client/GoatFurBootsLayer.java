package com.justgoatthings.boots.client;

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
 * Renders the dipped-boot cuffs over a goat. This is a separate overlay model because 26.3 submits models through
 * {@link SubmitNodeCollector}; attaching a second texture to the protected leg parts of {@code GoatModel} would need
 * invasive model-part surgery and another submission.
 */
public final class GoatFurBootsLayer extends RenderLayer<GoatRenderState, GoatModel> {
	private static final Identifier CUFF_TEXTURE = JustGoatThings.id(
		"textures/entity/goat/goat_fur_boots_cuffs.png"
	);
	private final GoatFurBootsModel bootsModel;

	public GoatFurBootsLayer(RenderLayerParent<GoatRenderState, GoatModel> renderer) {
		super(renderer);
		this.bootsModel = new GoatFurBootsModel(GoatFurBootsModel.createBodyLayer().bakeRoot());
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
		if (state.isBaby || !((GoatBootsRenderState)state).jgt$hasGoatBoots()) {
			return;
		}

		submitNodeCollector.order(1).submitModel(
			this.bootsModel,
			state,
			poseStack,
			RenderTypes.entityCutout(CUFF_TEXTURE),
			lightCoords,
			LivingEntityRenderer.getOverlayCoords(state, 0.0F),
			-1,
			null,
			state.outlineColor
		);
	}
}
