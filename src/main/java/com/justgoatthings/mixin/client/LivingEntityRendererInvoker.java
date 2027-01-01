package com.justgoatthings.mixin.client;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes the protected {@code addLayer} method of {@link LivingEntityRenderer}. A shadow in {@code GoatRendererMixin}
 * cannot target it because the method is declared in the superclass, not in {@code GoatRenderer}.
 */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker {
	@Invoker("addLayer")
	boolean jgt$addLayer(RenderLayer<?, ?> layer);
}
