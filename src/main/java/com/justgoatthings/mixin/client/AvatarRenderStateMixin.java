package com.justgoatthings.mixin.client;

import com.justgoatthings.horn.client.PlayerGoatHornsRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class AvatarRenderStateMixin implements PlayerGoatHornsRenderState {
	@Unique
	private boolean jgt$wearingGoatHorns;

	@Override
	public boolean jgt$wearingGoatHorns() {
		return this.jgt$wearingGoatHorns;
	}

	@Override
	public void jgt$setWearingGoatHorns(boolean wearing) {
		this.jgt$wearingGoatHorns = wearing;
	}
}
