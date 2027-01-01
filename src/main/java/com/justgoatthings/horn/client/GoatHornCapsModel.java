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
 * Overlay model with only the head pivot and the two horn boxes, slightly inflated. The overlay texture is translucent,
 * so the normal goat horn texture remains visible underneath. The head pivot and animation mirror the vanilla adult
 * {@code GoatModel}; the layer is skipped for babies.
 */
public final class GoatHornCapsModel extends EntityModel<GoatRenderState> {
	private final ModelPart head;
	private final ModelPart leftHorn;
	private final ModelPart rightHorn;

	public GoatHornCapsModel(ModelPart root) {
		super(root);
		this.head = root.getChild("head");
		this.leftHorn = this.head.getChild("left_horn");
		this.rightHorn = this.head.getChild("right_horn");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.addOrReplaceChild(
			"head",
			CubeListBuilder.create(),
			PartPose.offset(1.0F, 14.0F, 0.0F)
		);
		// The top face is one pixel above the vanilla horn top (-16), so the overlay never z-fights with it.
		head.addOrReplaceChild(
			"left_horn",
			CubeListBuilder.create()
				.texOffs(0, 0)
				.addBox(-0.26F, -17.0F, -10.26F, 2.5F, 8.5F, 2.5F),
			PartPose.ZERO
		);
		head.addOrReplaceChild(
			"right_horn",
			CubeListBuilder.create()
				.texOffs(0, 0)
				.addBox(-3.24F, -17.0F, -10.26F, 2.5F, 8.5F, 2.5F),
			PartPose.ZERO
		);
		return LayerDefinition.create(mesh, 16, 16);
	}

	@Override
	public void setupAnim(GoatRenderState state) {
		super.setupAnim(state);
		this.head.yRot = state.yRot * ((float)Math.PI / 180.0F);
		this.head.xRot = state.xRot * ((float)Math.PI / 180.0F);

		if (state.rammingXHeadRot != 0.0F) {
			this.head.xRot = state.rammingXHeadRot;
		}

		this.leftHorn.visible = state.hasLeftHorn;
		this.rightHorn.visible = state.hasRightHorn;
	}
}
