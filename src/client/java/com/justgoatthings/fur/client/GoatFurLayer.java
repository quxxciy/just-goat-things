package com.justgoatthings.fur.client;

import com.justgoatthings.JustGoatThings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.goat.GoatModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.resources.Identifier;

/**
 * Optional fur overlay on top of the unchanged base goat model, in the spirit of vanilla's sheep wool layer.
 *
 * <p>The adult layer uses its own inflated {@link GoatFurModel}; the baby uses the vanilla baby geometry (like
 * vanilla baby sheep wool). The fur texture is a separate file from the base goat texture. If the goat is sheared or
 * invisible the layer returns immediately and draws nothing. The base model/texture itself is switched by
 * {@code GoatRendererMixin} to the sheared texture when the flag is set.</p>
 */
public class GoatFurLayer extends RenderLayer<GoatRenderState, GoatModel> {
	public static final ModelLayerLocation ADULT_MODEL_LAYER = new ModelLayerLocation(
		JustGoatThings.id("goat_fur"),
		"main"
	);
	public static final ModelLayerLocation BABY_MODEL_LAYER = new ModelLayerLocation(
		JustGoatThings.id("goat_fur_baby"),
		"main"
	);

	private static final Identifier GOAT_FUR_LOCATION = JustGoatThings.id("textures/entity/goat/goat_fur.png");
	private static final Identifier BABY_GOAT_FUR_LOCATION = JustGoatThings.id("textures/entity/goat/goat_fur_baby.png");

	private final EntityModel<GoatRenderState> adultModel;
	private final EntityModel<GoatRenderState> babyModel;

	public GoatFurLayer(RenderLayerParent<GoatRenderState, GoatModel> renderer, EntityModelSet modelSet) {
		super(renderer);
		this.adultModel = new GoatFurModel(modelSet.bakeLayer(ADULT_MODEL_LAYER));
		this.babyModel = new BabyGoatFurModel(modelSet.bakeLayer(BABY_MODEL_LAYER));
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

		EntityModel<GoatRenderState> model = state.isBaby ? this.babyModel : this.adultModel;
		Identifier texture = state.isBaby ? BABY_GOAT_FUR_LOCATION : GOAT_FUR_LOCATION;
		renderColoredCutoutModel(
			model,
			texture,
			poseStack,
			submitNodeCollector,
			lightCoords,
			state,
			0xFFFFFF,
			state.isBaby ? 0 : 1
		);
	}
}
