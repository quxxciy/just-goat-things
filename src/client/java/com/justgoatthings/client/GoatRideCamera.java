package com.justgoatthings.client;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.riding.GoatRiding;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * Client-only camera kick during a ride ram. It only changes the rendered camera pitch; the player's own xRot and
 * movement input are untouched. The value is smoothly approached each client tick and interpolated for rendering.
 */
public final class GoatRideCamera {
	private static float previousLift;
	private static float currentLift;

	private GoatRideCamera() {
	}

	public static void tick() {
		previousLift = currentLift;
		Minecraft minecraft = Minecraft.getInstance();
		float target = 0.0F;

		if (minecraft.player != null
			&& minecraft.player.getVehicle() instanceof Goat goat
			&& GoatRiding.isSaddled(goat)
			&& GoatRiding.getRamTicks(goat) > 0) {
			target = (float)JustGoatThingsConfig.rideRamCameraLiftDegrees();
		}

		int smoothTicks = Math.max(1, JustGoatThingsConfig.rideRamCameraSmoothTicks());
		float lift = (float)JustGoatThingsConfig.rideRamCameraLiftDegrees();
		float step = Math.max(0.0F, lift / smoothTicks);

		if (step > 0.0F) {
			currentLift = Mth.approach(currentLift, target, step);
		} else {
			currentLift = target;
		}
	}

	public static float lift(float partialTicks) {
		return Mth.lerp(partialTicks, previousLift, currentLift);
	}
}
