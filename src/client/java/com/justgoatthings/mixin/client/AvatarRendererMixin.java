package com.justgoatthings.mixin.client;

import com.justgoatthings.horn.client.PlayerGoatHornsLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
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
}
