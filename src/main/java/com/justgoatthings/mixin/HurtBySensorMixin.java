package com.justgoatthings.mixin;

import com.justgoatthings.taming.GoatTaming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.HurtBySensor;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HurtBySensor.class)
public abstract class HurtBySensorMixin {
	@Inject(method = "doTick", at = @At("HEAD"), cancellable = true)
	private void jgt$ignoreOwnerHurt(ServerLevel level, LivingEntity body, CallbackInfo ci) {
		if (!(body instanceof Goat goat)) {
			return;
		}

		DamageSource source = body.getLastDamageSource();

		if (source == null || !GoatTaming.isOwnerHit(goat, source)) {
			return;
		}

		// An owner hitting their own tamed goat should not start or refresh the panic reaction.
		body.getBrain().eraseMemory(MemoryModuleType.HURT_BY);
		body.getBrain().eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
		ci.cancel();
	}
}
