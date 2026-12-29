package com.justgoatthings.mixin;

import com.justgoatthings.taming.GoatFollowOwnerBehavior;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingBehavior;
import com.justgoatthings.taming.TamedGoatMakeLove;
import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.behavior.AnimalMakeLove;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.FollowTemptation;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.goat.GoatAi;
import net.minecraft.world.entity.schedule.Activity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(GoatAi.class)
public abstract class GoatAiMixin {
	@Inject(method = "getActivities", at = @At("RETURN"), cancellable = true)
	private static void jgt$addTamingActivity(CallbackInfoReturnable<List<ActivityData<Goat>>> cir) {
		List<ActivityData<Goat>> original = cir.getReturnValue();
		List<ActivityData<Goat>> modified = new ArrayList<>(original.size() + 1);

		for (ActivityData<Goat> data : original) {
			if (data.activityType() == Activity.IDLE) {
				var filtered = data.behaviorPriorityPairs()
					.stream()
					.filter(pair -> !(pair.getSecond() instanceof AnimalMakeLove)
						&& !(pair.getSecond() instanceof FollowTemptation))
					.collect(ImmutableList.toImmutableList());
				data = ActivityData.create(
					Activity.IDLE,
					filtered,
					data.conditions(),
					data.memoriesToEraseWhenStopped()
				);
			}

			modified.add(data);
		}

		modified.add(ActivityData.create(
			GoatTaming.TAMING_ACTIVITY,
			0,
			ImmutableList.of(new GoatTamingBehavior())
		));
		modified.add(ActivityData.create(
			GoatTaming.FOLLOW_ACTIVITY,
			0,
			ImmutableList.of(new TamedGoatMakeLove(), new GoatFollowOwnerBehavior())
		));
		cir.setReturnValue(modified);
	}

	@Inject(method = "updateActivity", at = @At("HEAD"), cancellable = true)
	private static void jgt$prioritizeTaming(Goat body, CallbackInfo ci) {
		if (GoatTaming.isTamingActive(body)) {
			body.getBrain().setActiveActivityToFirstValid(List.of(
				GoatTaming.TAMING_ACTIVITY,
				Activity.RAM,
				Activity.LONG_JUMP,
				Activity.IDLE
			));
			ci.cancel();
			return;
		}

		if (GoatTaming.isTamed(body)) {
			// RAM stays above following so the vanilla ram can walk away and pick a target.
			// Following replaces idle and long jumps for tamed goats.
			body.getBrain().setActiveActivityToFirstValid(List.of(
				Activity.RAM,
				GoatTaming.FOLLOW_ACTIVITY,
				Activity.IDLE
			));
			ci.cancel();
		}
	}
}
