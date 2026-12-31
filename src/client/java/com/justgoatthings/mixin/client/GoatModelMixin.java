package com.justgoatthings.mixin.client;

import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.fur.client.GoatFurRenderState;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Goat-specific corrections applied to the shared quadruped model.
 *
 * <p>While the whole goat model is tilted onto a wall, the head must not apply the same pitch again as a look angle.
 * A sheared adult goat hides its separate fur part; the body, head and legs stay vanilla.</p>
 */
@Mixin(QuadrupedModel.class)
public abstract class GoatModelMixin {
	@Shadow
	protected ModelPart head;

	@Shadow
	protected ModelPart body;

	@Inject(method = "setupAnim", at = @At("TAIL"))
	private void jgt$fixClimbHead(LivingEntityRenderState state, CallbackInfo ci) {
		if (!(state instanceof GoatRenderState goatState)) {
			return;
		}

		if (goatState.hasPose(GoatClimb.CLIMB_POSE)) {
			this.head.xRot = 0.0F;
			this.head.yRot = 0.0F;
		}

		// Only adult goats can be sheared, and only the adult GoatModel has the "body_fur" child.
		if (!goatState.isBaby) {
			boolean sheared = ((GoatFurRenderState)goatState).jgt$isSheared();
			this.body.getChild("body_fur").visible = !sheared;
		}
	}
}
