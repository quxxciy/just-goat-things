package com.justgoatthings.boots.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.GoatRenderState;

/**
 * One boot cuff built from the actual bounds of a leg cube in the live goat model. The layer renders it in the pose
 * captured from that same cube, so the cuffs follow vanilla, EMF and resource-pack leg animations and fit the real leg
 * geometry instead of assuming vanilla pivots and coordinates.
 */
public final class GoatFurBootsCuffModel extends EntityModel<GoatRenderState> {
	/** Horizontal padding matches the old fixed cuffs, which were 1 unit wider than the 3-unit vanilla leg. */
	public static final float HORIZONTAL_INFLATION = 0.5F;
	/** A small vertical padding keeps the cuff from z-fighting with the leg's top/bottom faces. */
	public static final float VERTICAL_INFLATION = 0.25F;
	public static final float CUFF_HEIGHT = 4.0F;

	public GoatFurBootsCuffModel(ModelPart root) {
		super(root);
	}

	public static LayerDefinition createBodyLayer(Bounds bounds) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		float height = bounds.maxY() - bounds.minY();
		float cuffHeight = Math.min(CUFF_HEIGHT, height);
		float minX = bounds.minX() - HORIZONTAL_INFLATION;
		float minZ = bounds.minZ() - HORIZONTAL_INFLATION;
		float sizeX = bounds.maxX() - bounds.minX() + HORIZONTAL_INFLATION * 2.0F;
		float sizeZ = bounds.maxZ() - bounds.minZ() + HORIZONTAL_INFLATION * 2.0F;
		float maxY = bounds.maxY() + VERTICAL_INFLATION;
		float minY = Math.max(bounds.minY() - VERTICAL_INFLATION, bounds.maxY() - cuffHeight - VERTICAL_INFLATION);
		root.addOrReplaceChild(
			"cuff",
			CubeListBuilder.create()
				.texOffs(0, 0)
				.addBox(minX, minY, minZ, sizeX, maxY - minY, sizeZ),
			PartPose.ZERO
		);
		return LayerDefinition.create(mesh, 16, 16);
	}

	/** The local bounds of the real leg cube, used as the cache key for the dynamically built cuff model. */
	public record Bounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
	}
}
