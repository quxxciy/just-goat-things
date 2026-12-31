package com.justgoatthings.mixin.client;

import com.justgoatthings.boots.client.GoatBootsRenderState;
import com.justgoatthings.fur.client.GoatFurRenderState;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GoatRenderState.class)
public abstract class GoatRenderStateMixin implements GoatFurRenderState, GoatBootsRenderState {
	@Unique
	private boolean jgt$sheared;

	@Unique
	private boolean jgt$hasGoatBoots;

	@Override
	public boolean jgt$isSheared() {
		return this.jgt$sheared;
	}

	@Override
	public void jgt$setSheared(boolean sheared) {
		this.jgt$sheared = sheared;
	}

	@Override
	public boolean jgt$hasGoatBoots() {
		return this.jgt$hasGoatBoots;
	}

	@Override
	public void jgt$setHasGoatBoots(boolean hasBoots) {
		this.jgt$hasGoatBoots = hasBoots;
	}
}
