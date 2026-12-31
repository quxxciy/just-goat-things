package com.justgoatthings.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A player riding a goat takes no fall damage. The goat itself still takes its normal fall damage (vanilla -10, or
 * zero with dipped boots); only the fall damage propagated from the mount to its rider is cancelled.
 */
@Mixin(Player.class)
public abstract class PlayerFallDamageMixin {
	@Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
	private void jgt$noFallDamageWhileRidingGoat(
		double fallDistance,
		float damageModifier,
		DamageSource damageSource,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (((Player)(Object)this).getVehicle() instanceof Goat) {
			cir.setReturnValue(false);
		}
	}
}
