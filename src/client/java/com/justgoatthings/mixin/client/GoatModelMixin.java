package com.justgoatthings.mixin.client;

import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.config.ShearedGoatRenderMode;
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

import java.util.Map;

/**
 * Goat-specific corrections applied to the shared quadruped model.
 *
 * <p>While the whole goat model is tilted onto a wall, the head must not apply the same pitch again as a look angle.
 * A sheared adult goat either hides its separate fur part or uses the legacy body scale, depending on config.</p>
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
			ShearedGoatRenderMode mode = JustGoatThingsConfig.shearedGoatRenderMode();
			if (this.body.hasChild("body_fur")) {
				this.body.getChild("body_fur").visible = mode == ShearedGoatRenderMode.LEGACY || !sheared;
			}

			// Fresh Animations keeps its coat under body/EMF_body/EMF_coat. Search the whole body subtree and ignore
			// EMF_'s name prefixes instead of relying on a direct vanilla child name.
			ModelPart emfCoat = jgt$findChildByNormalizedName(this.body, "coat");

			if (emfCoat != null) {
				emfCoat.visible = !sheared;
			}

			if (mode == ShearedGoatRenderMode.LEGACY && sheared) {
				this.body.xScale = 0.82F;
				this.body.yScale = 0.90F;
				this.body.y = 23.6F;
			}
		}
	}

	private static ModelPart jgt$findChildByNormalizedName(ModelPart node, String target) {
		for (Map.Entry<String, ModelPart> entry : ((ModelPartAccessor)(Object)node).jgt$getChildren().entrySet()) {
			String normalized = entry.getKey().startsWith("EMF_")
				? entry.getKey().substring(4)
				: entry.getKey();

			if (normalized.equals(target)) {
				return entry.getValue();
			}

			ModelPart found = jgt$findChildByNormalizedName(entry.getValue(), target);

			if (found != null) {
				return found;
			}
		}

		return null;
	}
}
