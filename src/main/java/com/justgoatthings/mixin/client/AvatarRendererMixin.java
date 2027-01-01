package com.justgoatthings.mixin.client;

import com.justgoatthings.horn.PlayerGoatHornsItem;
import com.justgoatthings.horn.client.PlayerGoatHornsLayer;
import com.justgoatthings.horn.client.PlayerGoatHornsRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void jgt$addGoatHornsLayer(CallbackInfo ci) {
		((LivingEntityRendererInvoker)(Object)this).jgt$addLayer(
			new PlayerGoatHornsLayer((AvatarRenderer<?>)(Object)this)
		);
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void jgt$extractGoatHorns(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		((PlayerGoatHornsRenderState)(Object)state).jgt$setWearingGoatHorns(
			PlayerGoatHornsItem.isWearing(entity.getItemBySlot(EquipmentSlot.HEAD))
		);
	}
}
