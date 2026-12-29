package com.justgoatthings.mixin;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.startle.GoatStartle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * A lightning bolt is one startle event for every goat hit or close to the strike. The vanilla bolt damages entities
 * over several ticks (and may flash again), so the roll is guarded to run once per bolt.
 */
@Mixin(LightningBolt.class)
public abstract class LightningBoltMixin {
	@Shadow
	private int life;

	@Shadow
	private boolean visualOnly;

	@Unique
	private boolean jgt$startleProcessed;

	@Inject(method = "tick", at = @At("TAIL"))
	private void jgt$startleNearby(CallbackInfo ci) {
		LightningBolt bolt = (LightningBolt)(Object)this;

		if (!(bolt.level() instanceof ServerLevel level)) {
			return;
		}

		if (this.jgt$startleProcessed || this.visualOnly || this.life < 0) {
			return;
		}

		this.jgt$startleProcessed = true;
		double radius = JustGoatThingsConfig.startleLightningRadius();
		double radiusSqr = radius * radius;
		long now = level.getGameTime();
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			bolt.getBoundingBox().inflate(radius),
			goat -> goat.distanceToSqr(bolt) <= radiusSqr
		);

		for (Goat goat : goats) {
			GoatStartle.tryStart(level, goat, "lightning", now);
		}
	}
}
