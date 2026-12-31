package com.justgoatthings.mixin;

import com.justgoatthings.boots.BootsFalls;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Redirects the final fall-damage call so dipped boots can absorb part of the already calculated damage. The redirect
 * keeps the vanilla fall sound, impulse reset and the Goat -10 reduction untouched.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityBootsMixin {
	@Redirect(
		method = "causeFallDamage",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"
		)
	)
	private void jgt$absorbBootsFallDamage(LivingEntity entity, DamageSource source, float damage) {
		BootsFalls.handleFallDamage(entity, source, damage);
	}
}
