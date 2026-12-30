package com.justgoatthings.mixin.client;

import com.justgoatthings.fur.GoatShearing;
import com.justgoatthings.fur.client.GoatFurLayer;
import com.justgoatthings.fur.client.GoatFurRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GoatRenderer.class)
public abstract class GoatRendererMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void jgt$addFurLayer(EntityRendererProvider.Context context, CallbackInfo ci) {
		((LivingEntityRendererAccessor)(Object)this).jgt$addLayer(new GoatFurLayer((GoatRenderer)(Object)this));
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void jgt$extractSheared(Goat entity, GoatRenderState state, float partialTicks, CallbackInfo ci) {
		((GoatFurRenderState)(Object)state).jgt$setSheared(GoatShearing.isSheared(entity));
	}
}
