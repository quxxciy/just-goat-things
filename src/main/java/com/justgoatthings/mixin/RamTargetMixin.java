package com.justgoatthings.mixin;

import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.horn.GoatHornCaps;
import com.justgoatthings.horn.GoatHorns;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.behavior.RamTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Vanilla goat ram (wild/tamed WANDER and FOLLOW_DISTANCE) also goes through the horn sharpness system. The custom
 * fight, patience, leash and ridden rams call the same GoatHorns helpers from their own code paths.
 */
@Mixin(RamTarget.class)
public abstract class RamTargetMixin {
	@Redirect(
		method = "tick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/animal/goat/Goat;getAttributeValue(Lnet/minecraft/core/Holder;)D"
		)
	)
	private double jgt$hornRamDamage(Goat body, Holder<Attribute> attribute) {
		double baseDamage = body.getAttributeValue(attribute);
		return GoatHorns.ramDamage(body, (float)baseDamage, false);
	}

	@Redirect(
		method = "tick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"
		)
	)
	private boolean jgt$dullAfterRam(LivingEntity target, ServerLevel level, DamageSource source, float amount) {
		// Record the mark before damage: a lethal hit fires AFTER_DEATH from inside hurtServer.
		if (source.getDirectEntity() instanceof Goat goat) {
			GoatAdvancements.onGoatRamHit(level, goat, target);
		}

		boolean hurt = target.hurtServer(level, source, amount);

		if (source.getDirectEntity() instanceof Goat goat
			&& (hurt || GoatHornCaps.isCapped(goat))) {
			GoatHorns.onSuccessfulRam(goat, "vanilla", amount);
		}

		return hurt;
	}
}
