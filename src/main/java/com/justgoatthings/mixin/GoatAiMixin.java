package com.justgoatthings.mixin;

import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.climb.GoatClimbBehavior;
import com.justgoatthings.climb.GoatClimbData;
import com.justgoatthings.curse.GoatOutcastHunt;
import com.justgoatthings.curse.GoatOutcastHuntBehavior;
import com.justgoatthings.forage.GoatFightBehavior;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageBehavior;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.herd.GoatHerdBehavior;
import com.justgoatthings.riding.GoatRiding;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatFollowOwnerBehavior;
import com.justgoatthings.taming.GoatLeash;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingBehavior;
import com.justgoatthings.taming.GoatTamingData;
import com.justgoatthings.taming.TamedGoatMakeLove;
import com.justgoatthings.taming.WildGoatLeash;
import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.behavior.AnimalMakeLove;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.FollowTemptation;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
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
				var withTamedBreeding = ImmutableList.<Pair<Integer, ? extends BehaviorControl<? super Goat>>>builder()
					.add(Pair.of(0, new TamedGoatMakeLove()))
					.addAll(filtered)
					.build();
				data = ActivityData.create(
					Activity.IDLE,
					withTamedBreeding,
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
		modified.add(ActivityData.create(
			GoatForage.FORAGE_ACTIVITY,
			0,
			ImmutableList.of(new GoatForageBehavior())
		));
		modified.add(ActivityData.create(
			GoatForage.FIGHT_ACTIVITY,
			0,
			ImmutableList.of(new GoatFightBehavior())
		));
		modified.add(ActivityData.create(
			GoatClimb.CLIMB_ACTIVITY,
			0,
			ImmutableList.of(new GoatClimbBehavior())
		));
		modified.add(ActivityData.create(
			GoatHerd.HERD_ACTIVITY,
			0,
			ImmutableList.of(new GoatHerdBehavior())
		));
		modified.add(ActivityData.create(
			WildGoatLeash.ACTIVITY,
			0,
			ImmutableList.of()
		));
		modified.add(ActivityData.create(
			GoatStartle.ACTIVITY,
			0,
			ImmutableList.of()
		));
		modified.add(ActivityData.create(
			GoatOutcastHunt.HUNT_ACTIVITY,
			0,
			ImmutableList.of(new GoatOutcastHuntBehavior())
		));
		modified.add(ActivityData.create(
			GoatRiding.ACTIVITY,
			0,
			ImmutableList.of()
		));
		cir.setReturnValue(modified);
	}

	@Inject(method = "updateActivity", at = @At("HEAD"), cancellable = true)
	private static void jgt$prioritizeTaming(Goat body, CallbackInfo ci) {
		if (GoatStartle.isActive(body)) {
			// Startle owns the goat completely: it must beat fights, wild-leash, taming, follow/push, forage and climb.
			body.getBrain().setActiveActivityToFirstValid(List.of(GoatStartle.ACTIVITY));
			ci.cancel();
			return;
		}

		if (GoatRiding.isRidden(body)) {
			// The rider owns movement. An empty riding activity prevents all ordinary goat brain behaviors from
			// running; the goat's own activities resume after dismounting.
			body.getBrain().setActiveActivityToFirstValid(List.of(GoatRiding.ACTIVITY));
			ci.cancel();
			return;
		}

		if (GoatForage.isFighting(body)) {
			// Includes the offended-taming butt: the ram activity must win over the taming/offended activity.
			body.getBrain().setActiveActivityToFirstValid(List.of(GoatForage.FIGHT_ACTIVITY));
			ci.cancel();
			return;
		}

		if (WildGoatLeash.isActive(body)) {
			// The scripted launch/air ram owns the goat; normal forage, herd and climb activities wait.
			body.getBrain().setActiveActivityToFirstValid(List.of(WildGoatLeash.ACTIVITY));
			ci.cancel();
			return;
		}

		if (GoatOutcastHunt.isHunting(body)
			&& !body.isBaby()
			&& !GoatTaming.isTamed(body)
			&& !GoatHerd.isMother(body)) {
			// The outcast hunt drops ordinary activities, but fights (including goat-vs-goat fights, which are checked
			// above) keep their priority. The hunt data clears itself if the target leaves the biome.
			body.getBrain().setActiveActivityToFirstValid(List.of(GoatOutcastHunt.HUNT_ACTIVITY));
			ci.cancel();
			return;
		}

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
			if (GoatLeash.isTiedToFence(body)) {
				// The state is kept, so following/pushing/teleport stay suppressed, but the goat roams with its
				// normal WANDER activities inside the leash radius. Ram targets are filtered separately.
				body.getBrain().setActiveActivityToFirstValid(jgt$wanderActivities(body));
				ci.cancel();
				return;
			}

			// A self-directed or owner-follow climb owns movement and must not be interrupted by ram/long-jump.
			// Foraging climbs keep the forage activity because it also performs the licking from a wall cell.
			GoatClimbData.RoutePurpose climbPurpose = GoatClimb.routePurpose(body);

			if (climbPurpose != null && climbPurpose != GoatClimbData.RoutePurpose.FORAGE) {
				body.getBrain().setActiveActivityToFirstValid(List.of(GoatClimb.CLIMB_ACTIVITY));
				ci.cancel();
				return;
			}

			GoatTamingData tamedData = GoatTaming.data(body);

			if (tamedData.getFollowJumpStart() != null || tamedData.isFollowJumpInProgress()) {
				// Approach/launch must not be preempted by the vanilla ram activity.
				body.getBrain().setActiveActivityToFirstValid(List.of(GoatTaming.FOLLOW_ACTIVITY, Activity.IDLE));
				ci.cancel();
				return;
			}

			int tamedState = tamedData.getTamedState();
			List<Activity> activities = switch (tamedState) {
				case GoatTamingData.TAMED_STATE_FOLLOW_PUSH -> body.getBrain().hasMemoryValue(MemoryModuleType.RAM_TARGET)
					// Only reachable when a leashed FOLLOW_PUSH goat started a vanilla ram at a player and the
					// leash snapped. Let that ram finish; ordinary FOLLOW_PUSH still has no ram activity.
					? List.of(Activity.RAM, GoatTaming.FOLLOW_ACTIVITY, Activity.IDLE)
					: List.of(GoatTaming.FOLLOW_ACTIVITY, Activity.IDLE);
				case GoatTamingData.TAMED_STATE_WANDER, GoatTamingData.TAMED_STATE_CLIMB_WANDER ->
					jgt$wanderActivities(body);
				default -> List.of(Activity.RAM, GoatTaming.FOLLOW_ACTIVITY, Activity.IDLE);
			};
			// WANDER behaves like a normal goat. FOLLOW_PUSH has no ram/long-jump activity on purpose.
			body.getBrain().setActiveActivityToFirstValid(activities);
			ci.cancel();
			return;
		}

		// Wild goat, not taming. Stage 3 adds optional fight/forage activities to the vanilla wandering order.
		body.getBrain().setActiveActivityToFirstValid(jgt$wanderActivities(body));
		ci.cancel();
	}

	private static List<Activity> jgt$wanderActivities(Goat body) {
		if (body.isBaby() && GoatHerd.isInHerd(body)) {
			// Kids follow their mother until they grow up instead of foraging or wandering away.
			return List.of(GoatHerd.HERD_ACTIVITY, Activity.IDLE);
		}

		GoatClimbData.RoutePurpose climbPurpose = GoatClimb.routePurpose(body);

		if (climbPurpose != null) {
			// A planned climb owns movement until it finishes or fails; ram/long-jump must not interrupt it.
			// Foraging climbs keep the forage activity because it also performs the licking from a wall cell.
			return List.of(climbPurpose == GoatClimbData.RoutePurpose.FORAGE
				? GoatForage.FORAGE_ACTIVITY
				: GoatClimb.CLIMB_ACTIVITY);
		}

		if (GoatForage.isSelfBuriedJumpActive(body, body.level().getGameTime())) {
			// Let the vanilla long-jump activity choose a target outside the snow hole the goat dug.
			return List.of(Activity.LONG_JUMP, Activity.IDLE);
		}

		List<Activity> activities = new ArrayList<>(5);
		boolean fighting = GoatForage.isFighting(body);

		if (fighting) {
			activities.add(GoatForage.FIGHT_ACTIVITY);
		}

		activities.add(Activity.RAM);

		if (!fighting
			&& (GoatForage.hasForageTarget(body) || GoatForage.isSeeking(body, body.level().getGameTime()))) {
			activities.add(GoatForage.FORAGE_ACTIVITY);
		}

		if (!fighting && GoatHerd.isInHerd(body)) {
			activities.add(GoatHerd.HERD_ACTIVITY);
		}

		activities.add(Activity.LONG_JUMP);
		activities.add(Activity.IDLE);
		return activities;
	}
}
