package com.justgoatthings.mixin.client;

import com.justgoatthings.fur.client.GoatFurRenderState;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GoatRenderState.class)
public abstract class GoatRenderStateMixin implements GoatFurRenderState {
	@Unique
	private boolean jgt$sheared;

	@Override
	public boolean jgt$isSheared() {
		return this.jgt$sheared;
	}

	@Override
	public void jgt$setSheared(boolean sheared) {
		this.jgt$sheared = sheared;
	}
}
