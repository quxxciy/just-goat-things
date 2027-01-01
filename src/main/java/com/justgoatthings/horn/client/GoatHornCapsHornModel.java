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
 * One horn cap built from the actual bounds of the horn cube in the live goat model. The layer renders this model with
 * the pose captured from that same cube, so the cap follows vanilla, EMF and resource-pack animations and always wraps
 * the real horn geometry instead of assuming vanilla coordinates.
 */
public final class GoatHornCapsHornModel extends EntityModel<GoatRenderState> {
	public static final float INFLATION = 0.25F;

	public GoatHornCapsHornModel(ModelPart root) {
		super(root);
	}

	public static LayerDefinition createBodyLayer(Bounds bounds) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		float minX = bounds.minX() - INFLATION;
		float minY = bounds.minY() - INFLATION;
		float minZ = bounds.minZ() - INFLATION;
		float sizeX = bounds.maxX() - bounds.minX() + INFLATION * 2.0F;
		float sizeY = bounds.maxY() - bounds.minY() + INFLATION * 2.0F;
		float sizeZ = bounds.maxZ() - bounds.minZ() + INFLATION * 2.0F;
		root.addOrReplaceChild(
			"horn",
			CubeListBuilder.create()
				.texOffs(0, 0)
				.addBox(minX, minY, minZ, sizeX, sizeY, sizeZ),
			PartPose.ZERO
		);
		return LayerDefinition.create(mesh, 16, 16);
	}

	/** The local bounds of the real horn cube, used as the cache key for the dynamically built cap model. */
	public record Bounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
	}
}
