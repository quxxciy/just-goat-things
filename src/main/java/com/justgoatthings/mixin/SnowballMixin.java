package com.justgoatthings.mixin;

import com.justgoatthings.startle.GoatStartle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A snowball that actually hits a goat is one startle event.
 */
@Mixin(Snowball.class)
public abstract class SnowballMixin {
	@Inject(method = "onHitEntity", at = @At("TAIL"))
	private void jgt$startleOnHit(EntityHitResult result, CallbackInfo ci) {
		if (result.getEntity() instanceof Goat goat && goat.level() instanceof ServerLevel level) {
			GoatStartle.tryStart(level, goat, "snowball", level.getGameTime());
		}
	}
}
