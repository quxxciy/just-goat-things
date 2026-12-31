package com.justgoatthings.mixin.client;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.boots.GoatBoots;
import com.justgoatthings.boots.client.GoatBootsRenderState;
import com.justgoatthings.boots.client.GoatFurBootsLayer;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.config.ShearedGoatRenderMode;
import com.justgoatthings.fur.GoatShearing;
import com.justgoatthings.fur.client.GoatFurRenderState;
import com.justgoatthings.horn.GoatHornCaps;
import com.justgoatthings.horn.client.GoatHornCapsLayer;
import com.justgoatthings.horn.client.GoatHornCapsRenderState;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GoatRenderer.class)
public abstract class GoatRendererMixin {
	// Legacy sheared art: these two textures are the draft first pass produced procedurally from the
	// vanilla goat texture. Default mode hides body_fur and never uses them.
	private static final Identifier SHEARED_GOAT_LOCATION = JustGoatThings.id(
		"textures/entity/goat/goat_base_sheared.png"
	);
	private static final Identifier SHEARED_BABY_GOAT_LOCATION = JustGoatThings.id(
		"textures/entity/goat/goat_base_sheared_baby.png"
	);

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

	/**
	 * Legacy mode keeps the old sheared texture switch for EMF/ETF resource packs. Default mode renders
	 * both sheared and unsheared goats on the vanilla texture path.
	 */
	@Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
	private void jgt$legacyShearedBaseTexture(GoatRenderState state, CallbackInfoReturnable<Identifier> cir) {
		if (JustGoatThingsConfig.shearedGoatRenderMode() == ShearedGoatRenderMode.LEGACY
				&& ((GoatFurRenderState)(Object)state).jgt$isSheared()) {
			cir.setReturnValue(state.isBaby ? SHEARED_BABY_GOAT_LOCATION : SHEARED_GOAT_LOCATION);
		}
	}
}
