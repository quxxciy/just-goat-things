package com.justgoatthings.mixin.client;

import net.minecraft.client.model.animal.goat.GoatModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Splits the vanilla goat body into the body itself and a separate fur child.
 *
 * <p>Vanilla adds both the body and the fur as two boxes of the same {@code "body"} part. Keeping the fur in a
 * separate {@code "body_fur"} child lets the client hide only the fur when an adult goat is sheared, without
 * touching the body proportions or any other part.</p>
 */
@Mixin(GoatModel.class)
public abstract class GoatModelLayerMixin {
	@Redirect(
		method = "createBodyLayer",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/model/geom/builders/PartDefinition;addOrReplaceChild(Ljava/lang/String;Lnet/minecraft/client/model/geom/builders/CubeListBuilder;Lnet/minecraft/client/model/geom/PartPose;)Lnet/minecraft/client/model/geom/builders/PartDefinition;"
		)
	)
	private static PartDefinition jgt$splitBodyFur(
		PartDefinition parent, String name, CubeListBuilder cubes, PartPose pose
	) {
		if (!"body".equals(name)) {
			return parent.addOrReplaceChild(name, cubes, pose);
		}

		PartDefinition body = parent.addOrReplaceChild(
			"body",
			CubeListBuilder.create().texOffs(1, 1).addBox(-4.0F, -17.0F, -7.0F, 9.0F, 11.0F, 16.0F),
			pose
		);
		body.addOrReplaceChild(
			"body_fur",
			CubeListBuilder.create().texOffs(0, 28).addBox(-5.0F, -18.0F, -8.0F, 11.0F, 14.0F, 11.0F),
			PartPose.ZERO
		);
		return body;
	}
}
