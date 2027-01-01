package com.justgoatthings.mixin.client;

import com.justgoatthings.client.GoatRideCamera;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the visual ride-ram camera lift after the camera has aligned with the player. The rendered pitch is
 * shifted upward (negative xRot) and clamped, but the player's own view rotation is never modified.
 */
@Mixin(Camera.class)
public abstract class GoatRideCameraMixin {
	@Shadow
	private float xRot;

	@Shadow
	private float yRot;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void jgt$rideCameraLift(float partialTicks, CallbackInfo ci) {
		float lift = GoatRideCamera.lift(partialTicks);

		if (lift != 0.0F) {
			this.setRotation(this.yRot, Mth.clamp(this.xRot - lift, -90.0F, 90.0F));
		}
	}
}
