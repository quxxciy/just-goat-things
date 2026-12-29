package com.justgoatthings.mixin;

import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingAccess;
import com.justgoatthings.taming.GoatTamingData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Goat.class)
public abstract class GoatMixin implements GoatTamingAccess {
	@Unique
	private GoatTamingData jgt$tamingData;

	@Override
	public GoatTamingData jgt$getTamingData() {
		if (this.jgt$tamingData == null) {
			this.jgt$tamingData = new GoatTamingData();
		}

		return this.jgt$tamingData;
	}

	@Inject(method = "isFood", at = @At("HEAD"), cancellable = true)
	private void jgt$removeWheatFood(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(false);
	}

	@Inject(method = "customServerAiStep", at = @At("TAIL"))
	private void jgt$tickTaming(ServerLevel level, CallbackInfo ci) {
		GoatTaming.tick(level, (Goat)(Object)this);
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void jgt$saveTaming(ValueOutput output, CallbackInfo ci) {
		GoatTaming.save((Goat)(Object)this, output);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void jgt$loadTaming(ValueInput input, CallbackInfo ci) {
		GoatTaming.load((Goat)(Object)this, input);
	}
}
