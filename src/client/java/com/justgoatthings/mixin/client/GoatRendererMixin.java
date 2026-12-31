package com.justgoatthings.mixin.client;

import com.justgoatthings.boots.GoatBoots;
import com.justgoatthings.boots.client.GoatBootsRenderState;
import com.justgoatthings.boots.client.GoatFurBootsLayer;
import com.justgoatthings.fur.GoatShearing;
import com.justgoatthings.fur.client.GoatFurRenderState;
import com.justgoatthings.horn.GoatHornCaps;
import com.justgoatthings.horn.client.GoatHornCapsLayer;
import com.justgoatthings.horn.client.GoatHornCapsRenderState;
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
	private void jgt$addBootsLayer(CallbackInfo ci) {
		((LivingEntityRendererInvoker)(Object)this).jgt$addLayer(
			new GoatFurBootsLayer((GoatRenderer)(Object)this)
		);
		((LivingEntityRendererInvoker)(Object)this).jgt$addLayer(
			new GoatHornCapsLayer((GoatRenderer)(Object)this)
		);
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void jgt$extractSheared(Goat entity, GoatRenderState state, float partialTicks, CallbackInfo ci) {
		((GoatFurRenderState)(Object)state).jgt$setSheared(GoatShearing.isSheared(entity));
		((GoatBootsRenderState)(Object)state).jgt$setHasGoatBoots(GoatBoots.hasBoots(entity));
		((GoatHornCapsRenderState)(Object)state).jgt$setHornCaps(GoatHornCaps.isCapped(entity));
	}

}
