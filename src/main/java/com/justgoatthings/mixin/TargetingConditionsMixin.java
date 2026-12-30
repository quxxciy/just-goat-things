package com.justgoatthings.mixin;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.taming.GoatLeash;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TargetingConditions.class)
public abstract class TargetingConditionsMixin {
	@Inject(method = "test", at = @At("HEAD"), cancellable = true)
	private void jgt$protectSaltHolder(
		ServerLevel level,
		LivingEntity targeter,
		LivingEntity target,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (targeter instanceof Goat goat && GoatTaming.isTamed(goat) && GoatTaming.hornCount(goat) < 1) {
			// A tamed goat with no horns never picks a ram target. A one-horned tamed goat may ram players and mobs just
			// like a wild one; wild goats keep vanilla behavior.
			cir.setReturnValue(false);
			return;
		}

		if (targeter instanceof Goat goat && GoatLeash.suppressMobRamTarget(goat, target)) {
			// A tamed goat tied to a fence may still ram players, but never other mobs.
			cir.setReturnValue(false);
			return;
		}

		if (targeter instanceof Goat && target instanceof Player player && GoatTaming.isProtected(player)) {
			double radius = JustGoatThingsConfig.shiftSaltRamImmunityRadius();

			if (targeter.distanceToSqr(player) <= radius * radius) {
				cir.setReturnValue(false);
			}
		}
	}
}
