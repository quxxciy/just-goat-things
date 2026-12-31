package com.justgoatthings.boots.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.util.Mth;

/**
 * Cuff-only overlay for an adult goat. The four parts use the same pivots as the vanilla leg parts, so they swing with
 * the walk animation while only the cuffs themselves are submitted with the boot texture.
 */
public final class GoatFurBootsModel extends EntityModel<GoatRenderState> {
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;

	public GoatFurBootsModel(ModelPart root) {
		super(root);
		this.rightHindLeg = root.getChild("right_hind_leg");
		this.leftHindLeg = root.getChild("left_hind_leg");
		this.rightFrontLeg = root.getChild("right_front_leg");
		this.leftFrontLeg = root.getChild("left_front_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild(
			"left_hind_leg",
			CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 6.0F, -0.5F, 4.0F, 4.0F, 4.0F),
			PartPose.offset(1.0F, 14.0F, 4.0F)
		);
		root.addOrReplaceChild(
			"right_hind_leg",
			CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 6.0F, -0.5F, 4.0F, 4.0F, 4.0F),
			PartPose.offset(-3.0F, 14.0F, 4.0F)
		);
		root.addOrReplaceChild(
			"left_front_leg",
			CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 6.0F, -0.5F, 4.0F, 4.0F, 4.0F),
			PartPose.offset(1.0F, 14.0F, -6.0F)
		);
		root.addOrReplaceChild(
			"right_front_leg",
			CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 6.0F, -0.5F, 4.0F, 4.0F, 4.0F),
			PartPose.offset(-3.0F, 14.0F, -6.0F)
		);
		return LayerDefinition.create(mesh, 16, 16);
	}

	@Override
	public void setupAnim(GoatRenderState state) {
		super.setupAnim(state);
		float animationPos = state.walkAnimationPos;
		float animationSpeed = state.walkAnimationSpeed;
		this.rightHindLeg.xRot = Mth.cos(animationPos * 0.6662F) * 1.4F * animationSpeed;
		this.leftHindLeg.xRot = Mth.cos(animationPos * 0.6662F + (float)Math.PI) * 1.4F * animationSpeed;
		this.rightFrontLeg.xRot = Mth.cos(animationPos * 0.6662F + (float)Math.PI) * 1.4F * animationSpeed;
		this.leftFrontLeg.xRot = Mth.cos(animationPos * 0.6662F) * 1.4F * animationSpeed;
	}
}
