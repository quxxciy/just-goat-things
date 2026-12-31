package com.justgoatthings.horn.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * Standalone overlay with both horn pairs from the player model. Coordinates are in the vanilla {@code head} part
 * space (the head cube is {@code -4..4} x {@code -8..0} x {@code -4..4}); the layer applies the live head pose and
 * aligns the model to the live head cube, so the same model works with vanilla and EMF/Fresh Animations player models.
 *
 * <p>The Blockbench export used {@code invertAxis: "xy"}, so the boxes below already have the same X/Y inversion that
 * EMF would apply to the {@code player.jem} parts. The mirrored submodels become separate mirrored cubes.</p>
 */
public final class PlayerGoatHornsModel extends EntityModel<AvatarRenderState> {
	public PlayerGoatHornsModel(ModelPart root) {
		super(root);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		CubeListBuilder normal = CubeListBuilder.create()
			// bone group, main part (inverted side)
			.texOffs(0, 0).addBox(4.0F, -6.0F, -1.0F, 2.0F, 2.0F, 2.0F)
			.texOffs(0, 0).addBox(6.0F, -7.0F, -1.0F, 2.0F, 2.0F, 2.0F)
			.texOffs(0, 0).addBox(7.0F, -8.0F, -1.0F, 3.0F, 2.0F, 2.0F)
			// horns group, main part
			.texOffs(0, 10).addBox(1.0F, -10.0F, -1.0F, 2.0F, 2.0F, 2.0F)
			.texOffs(0, 10).addBox(2.0F, -12.0F, 0.0F, 2.0F, 2.0F, 2.0F)
			.texOffs(0, 0).addBox(3.0F, -13.0F, 2.0F, 3.0F, 2.0F, 3.0F)
			.texOffs(0, 5).addBox(-6.0F, -13.0F, 2.0F, 3.0F, 2.0F, 3.0F);
		root.addOrReplaceChild("horns", normal, PartPose.ZERO);

		CubeListBuilder mirrored = CubeListBuilder.create().mirror()
			// bone group, mirrored submodel
			.texOffs(0, 0).addBox(-6.0F, -6.0F, -1.0F, 2.0F, 2.0F, 2.0F)
			.texOffs(0, 0).addBox(-8.0F, -7.0F, -1.0F, 2.0F, 2.0F, 2.0F)
			.texOffs(0, 0).addBox(-10.0F, -8.0F, -1.0F, 3.0F, 2.0F, 2.0F)
			// horns group, mirrored submodel
			.texOffs(0, 10).addBox(-3.0F, -10.0F, -1.0F, 2.0F, 2.0F, 2.0F)
			.texOffs(0, 10).addBox(-4.0F, -12.0F, 0.0F, 2.0F, 2.0F, 2.0F);
		root.addOrReplaceChild("horns_mirrored", mirrored, PartPose.ZERO);

		return LayerDefinition.create(mesh, 16, 16);
	}
}
