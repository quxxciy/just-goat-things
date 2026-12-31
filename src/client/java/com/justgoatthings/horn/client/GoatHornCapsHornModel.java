package com.justgoatthings.horn.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.GoatRenderState;

/**
 * One horn cap in horn-local coordinates. The layer renders this model with the pose captured from the live goat
 * model, so the cap follows vanilla, EMF and resource-pack animations without any EMF dependency.
 */
public final class GoatHornCapsHornModel extends EntityModel<GoatRenderState> {
	public GoatHornCapsHornModel(ModelPart root) {
		super(root);
	}

	public static LayerDefinition createBodyLayer(boolean left) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		float x = left ? -0.26F : -3.24F;
		// The top face is one pixel above the vanilla horn top (-16), so the overlay never z-fights with it.
		root.addOrReplaceChild(
			"horn",
			CubeListBuilder.create()
				.texOffs(0, 0)
				.addBox(x, -17.0F, -10.26F, 2.5F, 8.5F, 2.5F),
			PartPose.ZERO
		);
		return LayerDefinition.create(mesh, 16, 16);
	}
}
