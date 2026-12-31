package com.justgoatthings.mixin;

import com.justgoatthings.boots.GoatBoots;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A goat wearing dipped fur boots stands on powder snow instead of sinking into it. The slowdown is applied separately
 * by {@code BootsPowderSnow} once the goat is actually walking on the powder-snow surface.
 */
@Mixin(PowderSnowBlock.class)
public abstract class PowderSnowBootsMixin {
	@Inject(method = "canEntityWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
	private static void jgt$goatBootsWalkOnPowderSnow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof Goat goat && GoatBoots.hasBoots(goat)) {
			cir.setReturnValue(true);
		}
	}
}
