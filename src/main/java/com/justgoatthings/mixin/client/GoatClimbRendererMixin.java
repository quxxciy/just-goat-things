package com.justgoatthings.mixin.client;

import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.startle.GoatStartle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Visual climbing pose for goats. The hitbox and game logic are server-side; this only makes the body lie flat with
 * its legs toward the wall and uses the smoothly turned head yaw as the body yaw while the goat hangs still.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class GoatClimbRendererMixin {
	@Inject(method = "setupRotations", at = @At("TAIL"))
	private void jgt$climbRotation(
		LivingEntityRenderState state,
		PoseStack poseStack,
		float bodyRot,
		float entityScale,
		CallbackInfo ci
	) {
		if (!(state instanceof GoatRenderState)) {
			return;
		}

		if (state.hasPose(GoatClimb.CLIMB_POSE)) {
			// The client-side body yaw lags while the goat is stationary on a wall. The head yaw is what the server
			// turns toward the wall, so use it as the body yaw as well.
			poseStack.mulPose(Axis.YP.rotationDegrees(-state.yRot));
			float tilt = state.xRot;

			if (tilt != 0.0F) {
				float center = state.boundingBoxHeight * 0.5F;
				poseStack.translate(0.0F, center, 0.0F);
				poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
				poseStack.translate(0.0F, -center, 0.0F);
			}
		} else if (state.hasPose(GoatStartle.STARTLE_POSE)) {
			// Lying on the side: roll the whole model around its forward axis. No new texture or animation is used.
			float center = state.boundingBoxHeight * 0.5F;
			poseStack.translate(0.0F, center, 0.0F);
			poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
			poseStack.translate(0.0F, -center, 0.0F);
		}
	}
}
