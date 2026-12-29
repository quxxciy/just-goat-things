package com.justgoatthings.mixin;

import com.justgoatthings.startle.GoatStartle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A normal jump (JumpControl / jumpFromGround) is a jump event for the post-landing startle roll. Vanilla long jumps
 * bypass this method and are detected through the LONG_JUMP_MID_JUMP memory in GoatStartle.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityJumpMixin {
	@Inject(method = "jumpFromGround", at = @At("HEAD"))
	private void jgt$notifyGoatJump(CallbackInfo ci) {
		LivingEntity self = (LivingEntity)(Object)this;

		if (self instanceof Goat goat && goat.level() instanceof ServerLevel level) {
			GoatStartle.notifyJump(level, goat, level.getGameTime());
		}
	}
}
