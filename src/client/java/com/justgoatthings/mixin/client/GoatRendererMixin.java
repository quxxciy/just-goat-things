package com.justgoatthings.mixin.client;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.boots.GoatBoots;
import com.justgoatthings.boots.client.GoatBootsRenderState;
import com.justgoatthings.boots.client.GoatFurBootsLayer;
import com.justgoatthings.fur.GoatShearing;
import com.justgoatthings.fur.client.GoatFurRenderState;
import net.minecraft.client.model.animal.goat.GoatModel;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GoatRenderer.class)
public abstract class GoatRendererMixin {
	@Shadow
	protected abstract boolean addLayer(RenderLayer<GoatRenderState, GoatModel> layer);

	// Draft first-pass art: these two textures were produced procedurally from the vanilla goat texture
	// (desaturation/contrast reduction on the body regions) and should be refined artistically later.
	private static final Identifier SHEARED_GOAT_LOCATION = JustGoatThings.id(
		"textures/entity/goat/goat_base_sheared.png"
	);
	private static final Identifier SHEARED_BABY_GOAT_LOCATION = JustGoatThings.id(
		"textures/entity/goat/goat_base_sheared_baby.png"
	);

	@Inject(method = "<init>", at = @At("RETURN"))
	private void jgt$addBootsLayer(CallbackInfo ci) {
		this.addLayer(new GoatFurBootsLayer((GoatRenderer)(Object)this));
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void jgt$extractSheared(Goat entity, GoatRenderState state, float partialTicks, CallbackInfo ci) {
		((GoatFurRenderState)(Object)state).jgt$setSheared(GoatShearing.isSheared(entity));
		((GoatBootsRenderState)(Object)state).jgt$setHasGoatBoots(GoatBoots.hasBoots(entity));
	}

	/**
	 * Sheared goats use the separate "short hair" body texture. Non-sheared goats keep the vanilla texture path.
	 */
	@Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
	private void jgt$shearedBaseTexture(GoatRenderState state, CallbackInfoReturnable<Identifier> cir) {
		if (((GoatFurRenderState)(Object)state).jgt$isSheared()) {
			cir.setReturnValue(state.isBaby ? SHEARED_BABY_GOAT_LOCATION : SHEARED_GOAT_LOCATION);
		}
	}
}
