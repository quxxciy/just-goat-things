package com.justgoatthings.taming;

import com.justgoatthings.GoatHealing;
import com.justgoatthings.JustGoatThings;
import com.justgoatthings.advancement.GoatActions;
import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.block.RockSaltBlock;
import com.justgoatthings.block.RockSaltBlockEntity;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.curse.GoatCurse;
import com.justgoatthings.curse.GoatOutcastHunt;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageData;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.patience.GoatPatience;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.registry.ModTags;
import com.justgoatthings.startle.GoatStartle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class GoatTaming {
	public static final Activity TAMING_ACTIVITY = new Activity("justgoatthings:taming");
	public static final Activity FOLLOW_ACTIVITY = new Activity("justgoatthings:following");
	public static final double ACTIVE_TAMING_SCAN_RADIUS = 64.0;
	private static final double LICK_DISTANCE_SQR = 6.25;

	private GoatTaming() {
	}

	public static GoatTamingData data(Goat goat) {
		return ((GoatTamingAccess)(Object)goat).jgt$getTamingData();
	}

	public static boolean isTamingActive(Goat goat) {
		GoatTamingData data = data(goat);
		return !data.isTamed() && data.getTamingState() != GoatTamingData.STATE_NONE;
	}

	public static boolean isTamed(Goat goat) {
		return data(goat).isTamed();
	}

	public static int hornCount(Goat goat) {
		return (goat.hasLeftHorn() ? 1 : 0) + (goat.hasRightHorn() ? 1 : 0);
	}

	/**
	 * Finds the tamed goat's owner when that player is online in the same dimension.
	 * The owner is stored server-side in NBT; no synced owner field is required for stage 2.
	 */
	public static @Nullable Player findOwner(ServerLevel level, Goat goat) {
		UUID owner = data(goat).getOwner();

		if (owner == null) {
			return null;
		}

		Player player = level.getServer().getPlayerList().getPlayer(owner);

		if (player == null || player.level() != level || !player.isAlive() || player.isRemoved()) {
			return null;
		}

		return player;
	}

	public static boolean isFollowSuppressed(Goat goat, Player owner) {
		return goat.isPassenger()
			|| goat.isVehicle()
			|| goat.getLeashHolder() instanceof LeashFenceKnotEntity
			|| owner.isSpectator();
	}

	/**
	 * Offspring inherits taming and the owner of the tamed parent that produced it.
	 * If the producing parent is somehow not tamed, the other tamed parent is used.
	 */
	public static void inheritOwnership(Goat child, Goat parent, AgeableMob partner) {
		UUID owner = null;
		GoatTamingData parentData = data(parent);

		if (parentData.isTamed()) {
			owner = parentData.getOwner();
		}

		if (owner == null && partner instanceof Goat other && data(other).isTamed()) {
			owner = data(other).getOwner();
		}

		if (owner == null) {
			return;
		}

		data(child).markTamed(owner);
		child.setPersistenceRequired();
		normalizeTamedBrain(child);
		log("INHERIT owner=" + owner + " child=" + goatDesc(child)
			+ " parent=" + goatDesc(parent)
			+ " partner=" + (partner instanceof Goat other ? goatDesc(other) : "non-goat"));
	}

	public static boolean isSalt(ItemStack stack) {
		return stack.is(ModTags.SALT_DUSTS) || stack.is(ModItems.ROCK_SALT.get());
	}

	public static boolean holdsSalt(Player player) {
		return isSalt(player.getMainHandItem()) || isSalt(player.getOffhandItem());
	}

	/**
	 * Shift+salt calms goats around a normal player. A mountain outcast gets no such protection: goats ignore the
	 * gesture, and the same rule makes taming impossible for an outcast because the taming interest requires it.
	 */
	public static boolean isProtected(Player player) {
		return player.isShiftKeyDown() && holdsSalt(player) && !GoatCurse.isOutcast(player);
	}

	public static boolean isOwnerHit(Goat goat, DamageSource source) {
		GoatTamingData data = data(goat);

		if (!data.isTamed() || data.getOwner() == null) {
			return false;
		}

		var attacker = source.getEntity();
		return attacker != null && data.getOwner().equals(attacker.getUUID());
	}

	public static void log(String message) {
		JustGoatThings.logInfo("[taming] {}", message);
	}

	public static String goatDesc(Goat goat) {
		return "goat#" + goat.getId() + "/" + goat.getUUID();
	}

	public static String playerDesc(@Nullable Player player) {
		if (player == null) {
			return "null";
		}

		return player.getName().getString()
			+ "(creative=" + player.isCreative()
			+ ",shift=" + player.isShiftKeyDown()
			+ ",salt=" + holdsSalt(player)
			+ ")";
	}

	public static String fmt(double value) {
		return String.format(Locale.ROOT, "%.2f", value);
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatTamingData data = data(goat);

		if (GoatStartle.isActive(goat)) {
			// Startle pauses taming/follow processing without discarding the taming state, tamed state or offended
			// window. The state resumes after the goat gets up.
			return;
		}

		if (GoatOutcastHunt.isHunting(goat)) {
			// Taming is paused, not discarded, while the goat is busy hunting an outcast.
			return;
		}

		if (data.isTamed()) {
			if (data.getTamingState() != GoatTamingData.STATE_NONE) {
				log("TAMED cleanup goat=" + goatDesc(goat) + " staleState=" + data.getTamingState());
				data.clearActiveTaming();
			}

			tickTamed(level, goat, data);
			return;
		}

		long now = level.getGameTime();

		switch (data.getTamingState()) {
			case GoatTamingData.STATE_NONE -> {
				if (now < data.getOffendedUntil()) {
					return;
				}

				if (now % 5L != Math.floorMod(goat.getId(), 5)) {
					return;
				}

				tryStartTaming(level, goat, data, now);
			}
			case GoatTamingData.STATE_INTERESTED -> tickInterested(level, goat, data, now);
			case GoatTamingData.STATE_LICKING -> tickLicking(level, goat, data, now);
			case GoatTamingData.STATE_OFFENDED -> {
				if (now >= data.getOffendedUntil()) {
					log("OFFENDED end goat=" + goatDesc(goat) + " now=" + now);
					data.clearActiveTaming();
				}
			}
			default -> {
				log("CLEAR invalid state goat=" + goatDesc(goat) + " state=" + data.getTamingState());
				data.clearActiveTaming();
			}
		}
	}

	private static void tickTamed(ServerLevel level, Goat goat, GoatTamingData data) {
		long now = level.getGameTime();

		GoatLeash.reconcilePlayerRam(level, goat);
		GoatLeash.tickLeashedRamChance(level, goat, data, now);

		if (data.isFollowJumpInProgress() && goat.onGround()) {
			data.setFollowJumpInProgress(false);
			goat.getBrain().eraseMemory(MemoryModuleType.LONG_JUMP_MID_JUMP);
			goat.setDiscardFriction(false);
			log("FOLLOW jump end goat=" + goatDesc(goat) + " tick=" + now);
		}

		boolean pushMoodTriggered = rollPushMood(level, goat, data, now);

		if (!pushMoodTriggered) {
			rollClimbMood(level, goat, data, now);
		}

		int state = data.getTamedState();

		if (state == GoatTamingData.TAMED_STATE_WANDER || state == GoatTamingData.TAMED_STATE_CLIMB_WANDER) {
			data.resetFollowTracking();
			tickWanderMaxDistance(level, goat, data, now);
			return;
		}

		if (state == GoatTamingData.TAMED_STATE_FOLLOW_DISTANCE) {
			if (data.getFollowUntil() == 0L) {
				data.setFollowUntil(now + JustGoatThingsConfig.followDurationTicks());
			} else if (now >= data.getFollowUntil()) {
				data.startWander();
				data.resetFollowTracking();
				log("FOLLOW end goat=" + goatDesc(goat) + " reason=timeout");
				return;
			}
		}

		Player owner = findOwner(level, goat);

		if (owner == null || isFollowSuppressed(goat, owner)) {
			data.resetFollowTracking();
			return;
		}

		// A goat busy with breeding should not abandon its partner by teleporting to the owner.
		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			data.resetFollowTracking();
			return;
		}

		if (data.isFollowJumpInProgress()) {
			// The long jump owns movement until landing; do not plan a climb or teleport out of it.
			data.setFollowUnreachableSince(0L);
			return;
		}

		if (data.getFollowJumpStart() != null) {
			BlockPos start = data.getFollowJumpStart();

			if (now >= data.getFollowJumpStartUntil()) {
				data.setFollowJumpStart(null);
				data.setFollowJumpStartUntil(0L);
				data.setNextFollowClimbPlanTick(now + JustGoatThingsConfig.followUnreachableTeleportTicks());
				log("FOLLOW jump approach timeout goat=" + goatDesc(goat) + " start=" + start.toShortString());
			} else {
				double startDx = goat.getX() - (start.getX() + 0.5);
				double startDz = goat.getZ() - (start.getZ() + 0.5);
				boolean atStart = goat.onGround()
					&& startDx * startDx + startDz * startDz <= 2.25
					&& Math.abs(goat.getY() - start.getY()) <= 1.0;

				if (atStart) {
					if (GoatFollowJump.tryJumpToOwner(level, goat, owner, now)) {
						data.setFollowUnreachableSince(0L);
						return;
					}

					data.setFollowJumpStart(null);
					data.setFollowJumpStartUntil(0L);
					data.setNextFollowClimbPlanTick(now + JustGoatThingsConfig.followUnreachableTeleportTicks());
					log("FOLLOW jump approach failed goat=" + goatDesc(goat) + " start=" + start.toShortString());
				} else {
					// Let the follow activity walk to the chosen launch point instead of teleporting.
					data.setFollowUnreachableSince(0L);
					return;
				}
			}
		}

		// While a climb route is active the goat is making its own way up to the owner. Do not teleport it out of
		// the route and do not count those ticks as a stuck/unreachable path. GoatClimb cancels the route itself if
		// the owner or the goat's state stops justifying it.
		if (GoatClimb.isDriving(goat)) {
			data.setFollowUnreachableSince(0L);
			return;
		}

		double teleportDistance = JustGoatThingsConfig.followTeleportDistance();
		double distanceSqr = goat.distanceToSqr(owner);
		boolean tooFar = distanceSqr >= teleportDistance * teleportDistance;
		boolean ownerAbove = owner.blockPosition().getY() > goat.blockPosition().getY();
		boolean waitingForClimb = tooFar && ownerAbove;
		boolean unreachableLongEnough = false;
		double pathMinDistance = JustGoatThingsConfig.followPathTeleportMinDistance();

		// A following goat whose owner is above gets a chance to climb, regardless of distance and regardless of
		// whether vanilla pathfinding can find a detour. This keeps the goat from teleporting too early on a hill
		// and lets it plan from its last ground cell while it is jumping against a wall in FOLLOW_PUSH.
		if (ownerAbove && now >= data.getNextFollowClimbPlanTick()) {
			data.setNextFollowClimbPlanTick(now + JustGoatThingsConfig.followClimbPlanIntervalTicks());

			if (GoatClimb.tryPlanFollowToOwner(level, goat, owner, now)) {
				data.setFollowUnreachableSince(0L);
				return;
			}

			if (now >= data.getFollowJumpCooldownUntil()) {
				if (GoatFollowJump.tryJumpToOwner(level, goat, owner, now)) {
					data.setFollowUnreachableSince(0L);
					return;
				}

				BlockPos jumpStart = GoatFollowJump.findApproachStart(level, goat, owner);

				if (jumpStart != null) {
					data.setFollowJumpStart(jumpStart);
					data.setFollowJumpStartUntil(now + JustGoatThingsConfig.followJumpApproachTicks());
					data.setFollowUnreachableSince(0L);
					log("FOLLOW jump approach goat=" + goatDesc(goat)
						+ " start=" + jumpStart.toShortString()
						+ " until=" + data.getFollowJumpStartUntil()
						+ " tick=" + now);
					return;
				}
			}
		}

		if (!tooFar && distanceSqr > pathMinDistance * pathMinDistance) {
			long checkInterval = JustGoatThingsConfig.followPathCheckIntervalTicks();

			if (now >= data.getNextFollowPathCheckTick()) {
				data.setNextFollowPathCheckTick(now + checkInterval);

				if (canReachOwner(goat, owner)) {
					data.setFollowUnreachableSince(0L);
				} else if (data.getFollowUnreachableSince() == 0L) {
					data.setFollowUnreachableSince(now);
				}
			}

			unreachableLongEnough = data.getFollowUnreachableSince() != 0L
				&& now - data.getFollowUnreachableSince() >= JustGoatThingsConfig.followUnreachableTeleportTicks();
		} else if (!waitingForClimb) {
			data.setFollowUnreachableSince(0L);
		}

		// Even at distance teleport range, a goat whose owner is above gets a grace period for a climb route.
		// If no route appears within it, the usual distance teleport still fires.
		if (waitingForClimb) {
			if (data.getFollowUnreachableSince() == 0L) {
				data.setFollowUnreachableSince(now);
			}

			unreachableLongEnough = now - data.getFollowUnreachableSince()
				>= JustGoatThingsConfig.followUnreachableTeleportTicks();
		}

		if (!tooFar && !unreachableLongEnough) {
			return;
		}

		if (waitingForClimb && !unreachableLongEnough) {
			return;
		}

		if (now < data.getNextTeleportAttemptTick()) {
			return;
		}

		data.setNextTeleportAttemptTick(now + JustGoatThingsConfig.followTeleportIntervalTicks());

		if (teleportToOwner(level, goat, owner)) {
			data.setFollowUnreachableSince(0L);
			data.setNextFollowPathCheckTick(0L);
		}
	}

	/**
	 * A tamed goat in WANDER or CLIMB_WANDER may roam and forage on its own, but it is not allowed to leave its owner
	 * farther than {@code wanderMaxDistance}. This is not FOLLOW_DISTANCE: it does not make the goat follow, it only
	 * catches it when roaming has carried it too far and returns it with the same safe teleport used by following.
	 * Fence leashes, passengers, spectators and breeding keep their existing suppression rules.
	 */
	private static void tickWanderMaxDistance(ServerLevel level, Goat goat, GoatTamingData data, long now) {
		Player owner = findOwner(level, goat);

		if (owner == null || isFollowSuppressed(goat, owner)) {
			return;
		}

		double limit = JustGoatThingsConfig.wanderMaxDistance();

		if (limit <= 0.0) {
			return;
		}

		double distanceSqr = goat.distanceToSqr(owner);

		if (distanceSqr <= limit * limit) {
			return;
		}

		// Like the follow teleport, do not pull a goat away from its breeding partner.
		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			return;
		}

		if (now < data.getNextWanderLimitTick()) {
			return;
		}

		data.setNextWanderLimitTick(now + JustGoatThingsConfig.followTeleportIntervalTicks());

		if (GoatClimb.isDriving(goat)) {
			GoatClimb.cancel(level, goat, "wander max distance");
		}

		if (teleportToOwner(level, goat, owner)) {
			log("WANDER limit goat=" + goatDesc(goat)
				+ " owner=" + playerDesc(owner)
				+ " limit=" + fmt(limit)
				+ " distance=" + fmt(Math.sqrt(distanceSqr))
				+ " tick=" + now);
		}
	}

	private static boolean rollPushMood(ServerLevel level, Goat goat, GoatTamingData data, long now) {
		if (data.isFollowPush()) {
			return false;
		}

		double chance = JustGoatThingsConfig.pushMoodChance();

		if (chance <= 0.0) {
			return false;
		}

		if (now < data.getNextPushMoodCheckTick()) {
			return false;
		}

		data.setNextPushMoodCheckTick(now + JustGoatThingsConfig.pushMoodCheckIntervalTicks());

		if (level.getRandom().nextDouble() < chance) {
			data.startPush();
			log("MOOD push goat=" + goatDesc(goat) + " now=" + now);
			return true;
		}

		return false;
	}

	/**
	 * Separate random mood that sends a tamed goat into CLIMB_WANDER. It is checked in WANDER, FOLLOW_DISTANCE and
	 * FOLLOW_PUSH, so FOLLOW_PUSH can end on its own. CLIMB_WANDER itself is skipped. Push mood is rolled first and
	 * keeps priority: when it triggers, the climb mood is not rolled in the same tick.
	 */
	private static void rollClimbMood(ServerLevel level, Goat goat, GoatTamingData data, long now) {
		int state = data.getTamedState();

		if (state != GoatTamingData.TAMED_STATE_WANDER
			&& state != GoatTamingData.TAMED_STATE_FOLLOW_DISTANCE
			&& state != GoatTamingData.TAMED_STATE_FOLLOW_PUSH) {
			return;
		}

		double chance = JustGoatThingsConfig.climbMoodChance();

		if (chance <= 0.0) {
			return;
		}

		if (now < data.getNextClimbMoodCheckTick()) {
			return;
		}

		data.setNextClimbMoodCheckTick(now + JustGoatThingsConfig.climbMoodCheckIntervalTicks());

		if (level.getRandom().nextDouble() < chance) {
			data.startClimbWander();
			log("MOOD climb goat=" + goatDesc(goat) + " now=" + now);
		}
	}

	/**
	 * Salted wheat ends FOLLOW_PUSH: the goat returns to WANDER and stops pushing. The push mood check is postponed by
	 * one full interval so the same-tick push roll cannot put the goat straight back into FOLLOW_PUSH.
	 */
	/**
	 * Reaction to a direct player hit on a wild adult goat. If the hit itself did not start a startle, the goat
	 * becomes offended, tries to ram the attacker when close enough and then flees. Tamed goats and babies are not
	 * affected; a startle in progress is never overridden.
	 */
	public static void startHitReaction(ServerLevel level, Goat goat, Player player, long now) {
		startHitReaction(level, goat, player, now, false, null);
	}

	/**
	 * Same reaction as a direct hit. {@code allowTamed} is used by horn shears: shearing another player's tamed goat
	 * is denied and must provoke the same ram, while ordinary direct hits still affect only wild goats.
	 */
	public static void startHitReaction(ServerLevel level, Goat goat, Player player, long now, boolean allowTamed) {
		startHitReaction(level, goat, player, now, allowTamed, null);
	}

	/**
	 * @param reason optional cause included in both the taming and forage log lines, for example {@code horn_caps}
	 */
	public static void startHitReaction(
		ServerLevel level,
		Goat goat,
		Player player,
		long now,
		boolean allowTamed,
		@Nullable String reason
	) {
		GoatTamingData data = data(goat);

		if ((!allowTamed && data.isTamed())
			|| goat.isBaby()
			|| goat.isRemoved()
			|| !goat.isAlive()
			|| GoatStartle.isActive(goat)) {
			return;
		}

		GoatForageData forage = GoatForage.data(goat);

		if (forage.isOffendedStrike() && GoatForage.isFighting(goat)) {
			// Already retaliating after an earlier hit: do not restart the run-up on every click. Keep the fight
			// going and only refresh the offended state/window so the goat still flees after the ram.
			data.startOffended(Math.max(
				data.getOffendedUntil(),
				now + JustGoatThingsConfig.offendedDurationTicks()
			));
			return;
		}

		if (GoatForage.isFighting(goat)) {
			GoatForage.abortFight(level, goat, now, "hit by player");
		}

		if (GoatClimb.isDriving(goat)) {
			GoatClimb.cancel(level, goat, "hit by player");
		}

		clearBlockSession(level, data);
		data.clearWildLeash();
		data.startOffended(now + JustGoatThingsConfig.offendedDurationTicks());
		log("HIT OFFENDED start goat=" + goatDesc(goat)
			+ " player=" + playerDesc(player)
			+ " until=" + data.getOffendedUntil()
			+ " now=" + now
			+ (reason == null ? "" : " reason=" + reason));

		if (!isUsableTarget(player, level)) {
			return;
		}

		double radius = JustGoatThingsConfig.offendedButtRadius();
		double distanceSqr = goat.distanceToSqr(player);

		if (radius > 0.0 && distanceSqr <= radius * radius) {
			if (!GoatForage.startHitStrike(
				level,
				goat,
				player,
				now,
				JustGoatThingsConfig.fightDurationTicks(),
				reason
			)) {
				log("HIT ram not started goat=" + goatDesc(goat) + " player=" + playerDesc(player));
			}
		} else {
			log("HIT no ram: target too far goat=" + goatDesc(goat)
				+ " dist=" + fmt(Math.sqrt(distanceSqr))
				+ " radius=" + fmt(radius));
		}
	}

	public static void leaveFollowPushAfterFeeding(ServerLevel level, Goat goat) {
		GoatTamingData data = data(goat);

		if (!data.isFollowPush()) {
			return;
		}

		long now = level.getGameTime();
		data.startWander();
		data.resetFollowTracking();
		data.setNextPushMoodCheckTick(now + JustGoatThingsConfig.pushMoodCheckIntervalTicks());

		// The follow activity drove MoveControl directly in FOLLOW_PUSH; clear its target so the goat stops pushing.
		Brain<?> brain = goat.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		goat.getNavigation().stop();
		goat.getMoveControl().setWait();

		log("FEED leave push goat=" + goatDesc(goat) + " now=" + now);
	}

	/**
	 * A goat horn calls the nearest tamed goat owned by the player into FOLLOW_DISTANCE.
	 * A goat already in FOLLOW_PUSH is ignored: only a fence knot can stop that state.
	 */
	public static void callGoats(ServerLevel level, Player player) {
		double radius = JustGoatThingsConfig.hornCallRadius();
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			player.getBoundingBox().inflate(radius),
			goat -> {
				GoatTamingData data = data(goat);
				return data.isTamed()
					&& player.getUUID().equals(data.getOwner())
					&& !data.isFollowPush()
					&& goat.distanceToSqr(player) <= radius * radius;
			}
		);

		if (goats.isEmpty()) {
			return;
		}

		Goat nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Goat goat : goats) {
			double distance = goat.distanceToSqr(player);
			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = goat;
			}
		}

		if (nearest == null) {
			return;
		}

		GoatTamingData data = data(nearest);
		data.startFollowDistance(level.getGameTime(), JustGoatThingsConfig.followDurationTicks());
		log("CALL goat=" + goatDesc(nearest)
			+ " player=" + playerDesc(player)
			+ " distance=" + fmt(Math.sqrt(bestDistance))
			+ " state=" + data.getTamedState());
	}

	private static boolean canReachOwner(Goat goat, Player owner) {
		Path path = goat.getNavigation().createPath(owner.blockPosition(), 0);
		return path != null && path.canReach();
	}

	private static boolean teleportToOwner(ServerLevel level, Goat goat, Player owner) {
		BlockPos targetPos = owner.blockPosition();
		int attempts = JustGoatThingsConfig.followTeleportAttempts();
		int horizontalRange = JustGoatThingsConfig.followTeleportHorizontalRange();
		int verticalRange = JustGoatThingsConfig.followTeleportVerticalRange();

		for (int attempt = 0; attempt < attempts; attempt++) {
			int xOffset = goat.getRandom().nextIntBetweenInclusive(-horizontalRange, horizontalRange);
			int zOffset = goat.getRandom().nextIntBetweenInclusive(-horizontalRange, horizontalRange);

			// Keep the same minimum separation as TamableAnimal: do not land on the owner's block.
			if (Math.abs(xOffset) < 2 && Math.abs(zOffset) < 2) {
				continue;
			}

			int yOffset = goat.getRandom().nextIntBetweenInclusive(-verticalRange, verticalRange);
			int x = targetPos.getX() + xOffset;
			int y = targetPos.getY() + yOffset;
			int z = targetPos.getZ() + zOffset;

			if (canTeleportTo(level, goat, new BlockPos(x, y, z))) {
				Vec3 from = goat.position();
				goat.snapTo(x + 0.5, y, z + 0.5, goat.getYRot(), goat.getXRot());
				goat.getNavigation().stop();
				Brain<?> brain = goat.getBrain();
				brain.eraseMemory(MemoryModuleType.RAM_TARGET);
				brain.eraseMemory(MemoryModuleType.WALK_TARGET);
				brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
				brain.eraseMemory(MemoryModuleType.PATH);
				log("TELEPORT goat=" + goatDesc(goat)
					+ " owner=" + playerDesc(owner)
					+ " from=" + fmt(from.x) + "," + fmt(from.y) + "," + fmt(from.z)
					+ " to=" + x + "," + y + "," + z
					+ " distance=" + fmt(Math.sqrt(goat.distanceToSqr(owner))));
				return true;
			}
		}

		return false;
	}

	private static boolean canTeleportTo(ServerLevel level, Goat goat, BlockPos pos) {
		if (WalkNodeEvaluator.getPathTypeStatic(goat, pos) != PathType.WALKABLE) {
			return false;
		}

		if (level.getBlockState(pos.below()).getBlock() instanceof LeavesBlock) {
			return false;
		}

		BlockPos delta = pos.subtract(goat.blockPosition());
		return level.noCollision(goat, goat.getBoundingBox().move(delta));
	}

	public static void onSaltBlockPlaced(ServerLevel level, Player player, BlockPos pos, BlockState state) {
		if (!state.is(ModBlocks.ROCK_SALT.get())) {
			return;
		}

		if (state.getValue(RockSaltBlock.TAMING_USED)) {
			log("PLACE ignored used block pos=" + pos.toShortString() + " player=" + playerDesc(player) + " state=" + state);
			return;
		}

		if (GoatCurse.isOutcast(player)) {
			log("PLACE ignored outcast player pos=" + pos.toShortString() + " player=" + playerDesc(player));
			return;
		}

		double radius = JustGoatThingsConfig.tamingBlockPlaceRadius();
		Vec3 center = Vec3.atCenterOf(pos);
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			new AABB(pos).inflate(radius),
			goat -> {
				GoatTamingData data = data(goat);
				return data.getTamingState() == GoatTamingData.STATE_INTERESTED
					&& goat.distanceToSqr(center) <= radius * radius;
			}
		);
		log("PLACE salt pos=" + pos.toShortString()
			+ " player=" + playerDesc(player)
			+ " state=" + state
			+ " radius=" + fmt(radius)
			+ " interested=" + goats.size());

		for (Goat goat : goats) {
			GoatTamingData data = data(goat);
			log("PLACE candidate goat=" + goatDesc(goat)
				+ " state=" + data.getTamingState()
				+ " target=" + data.getTamingPlayer()
				+ " dist=" + fmt(Math.sqrt(goat.distanceToSqr(center)))
				+ " deadline=" + data.getTamingDeadline());
		}

		if (goats.isEmpty()) {
			log("PLACE no interested goats within radius");
			return;
		}

		Goat chosen = null;
		double bestDistance = Double.MAX_VALUE;

		for (Goat goat : goats) {
			GoatTamingData data = data(goat);
			if (player.getUUID().equals(data.getTamingPlayer())) {
				double distance = goat.distanceToSqr(center);
				if (distance < bestDistance) {
					bestDistance = distance;
					chosen = goat;
				}
			}
		}

		long now = level.getGameTime();

		for (Goat goat : goats) {
			if (goat == chosen) {
				continue;
			}

			GoatTamingData data = data(goat);
			boolean targetsPlacer = player.getUUID().equals(data.getTamingPlayer());
			fail(
				level,
				goat,
				data,
				getTargetPlayer(level, data),
				now,
				targetsPlacer ? "another goat chosen for this player" : "another player placed salt block"
			);
		}

		if (chosen == null) {
			log("PLACE no interested goat targets placer; licking not started");
			return;
		}

		GoatTamingData data = data(chosen);

		if (level.getBlockEntity(pos) instanceof RockSaltBlockEntity rockSalt) {
			UUID session = UUID.randomUUID();
			rockSalt.setTamingSessionId(session);
			data.startLicking(pos, session, now + JustGoatThingsConfig.lickIntervalTicks());
			log("LICKING start goat=" + goatDesc(chosen)
				+ " player=" + playerDesc(player)
				+ " block=" + pos.toShortString()
				+ " session=" + session
				+ " tick=" + now);
		} else {
			fail(level, chosen, data, getTargetPlayer(level, data), now, "block entity missing on placement");
		}
	}

	public static void save(Goat goat, ValueOutput output) {
		GoatTamingData data = data(goat);
		ValueOutput section = output.child("JustGoatThings");
		section.putBoolean("Tamed", data.isTamed());

		if (data.getOwner() != null) {
			section.putString("Owner", data.getOwner().toString());
		}

		section.putInt("TamedState", data.getTamedState());
		section.putLong("FollowUntil", data.getFollowUntil());
		section.putInt("TamingState", data.getTamingState());

		if (data.getTamingPlayer() != null) {
			section.putString("TamingPlayer", data.getTamingPlayer().toString());
		}

		if (data.getTamingBlockPos() != null) {
			section.putLong("TamingBlockPos", data.getTamingBlockPos().asLong());
		}

		if (data.getTamingBlockSession() != null) {
			section.putString("TamingBlockSession", data.getTamingBlockSession().toString());
		}

		section.putLong("TamingDeadline", data.getTamingDeadline());
		section.putInt("LickCount", data.getLickCount());
		section.putLong("NextLickTick", data.getNextLickTick());
		section.putLong("OffendedUntil", data.getOffendedUntil());
		GoatHerd.save(goat, section);
		GoatPatience.save(goat, output.child("JustGoatPatience"));
		ValueOutput forage = output.child("JustGoatForaging");
		GoatForage.save(goat, forage);
	}

	public static void load(Goat goat, ValueInput input) {
		GoatTamingData data = data(goat);
		data.clearActiveTaming();
		data.clearWildLeash();
		data.setTamed(false);
		data.setOwner(null);

		ValueInput section = input.childOrEmpty("JustGoatThings");
		data.setTamed(section.getBooleanOr("Tamed", false));
		data.setOwner(readUuid(section, "Owner"));

		int tamedState = section.getIntOr("TamedState", GoatTamingData.TAMED_STATE_FOLLOW_DISTANCE);

		if (tamedState < GoatTamingData.TAMED_STATE_WANDER || tamedState > GoatTamingData.TAMED_STATE_CLIMB_WANDER) {
			tamedState = GoatTamingData.TAMED_STATE_FOLLOW_DISTANCE;
		}

		data.setTamedState(tamedState);
		data.setFollowUntil(section.getLongOr("FollowUntil", 0L));
		data.setNextPushMoodCheckTick(0L);
		data.setNextClimbMoodCheckTick(0L);
		data.setNextLeashedRamCheckTick(0L);
		data.setNextWanderLimitTick(0L);

		if (!data.isTamed()) {
			data.startWander();
		}

		int state = section.getIntOr("TamingState", GoatTamingData.STATE_NONE);
		data.setTamingState(state >= GoatTamingData.STATE_NONE && state <= GoatTamingData.STATE_OFFENDED
			? state
			: GoatTamingData.STATE_NONE);
		data.setTamingPlayer(readUuid(section, "TamingPlayer"));
		data.setTamingBlockPos(section.getLong("TamingBlockPos").map(BlockPos::of).orElse(null));
		data.setTamingBlockSession(readUuid(section, "TamingBlockSession"));
		data.setTamingDeadline(section.getLongOr("TamingDeadline", 0L));
		data.setLickCount(section.getIntOr("LickCount", 0));
		data.setNextLickTick(section.getLongOr("NextLickTick", 0L));
		data.setOffendedUntil(section.getLongOr("OffendedUntil", 0L));
		GoatHerd.load(goat, section);
		GoatPatience.load(goat, input.childOrEmpty("JustGoatPatience"));

		if (data.isTamed()) {
			goat.setPersistenceRequired();
			normalizeTamedBrain(goat);
		}

		GoatForage.load(goat, input.childOrEmpty("JustGoatForaging"));
	}

	private static void tryStartTaming(ServerLevel level, Goat goat, GoatTamingData data, long now) {
		double radius = JustGoatThingsConfig.tamingInterestRadius();
		List<Player> players = level.getEntitiesOfClass(
			Player.class,
			goat.getBoundingBox().inflate(radius),
			player -> isValidTamer(player, goat, radius, level)
		);

		if (players.isEmpty()) {
			return;
		}

		Player target = null;
		double bestDistance = Double.MAX_VALUE;

		for (Player player : players) {
			double distance = goat.distanceToSqr(player);
			if (distance < bestDistance) {
				bestDistance = distance;
				target = player;
			}
		}

		if (target == null) {
			return;
		}

		if (hasActiveGoatFor(level, target, goat)) {
			return;
		}

		if (!isNearestEligibleGoat(level, goat, target, radius, now)) {
			return;
		}

		long deadline = now + JustGoatThingsConfig.tamingWindowTicks();
		data.startTaming(target.getUUID(), deadline);
		log("INTEREST start goat=" + goatDesc(goat)
			+ " player=" + playerDesc(target)
			+ " dist=" + fmt(Math.sqrt(bestDistance))
			+ " window=" + JustGoatThingsConfig.tamingWindowTicks()
			+ " deadline=" + deadline
			+ " tick=" + now);
	}

	private static void tickInterested(ServerLevel level, Goat goat, GoatTamingData data, long now) {
		Player player = getTargetPlayer(level, data);

		if (player == null) {
			fail(level, goat, data, null, now, "target player offline/removed (taming1)");
			return;
		}

		if (!isUsableTarget(player, level)) {
			fail(level, goat, data, player, now, "target player unavailable (dead/spectator/other dimension) (taming1)");
			return;
		}

		if (GoatCurse.isOutcast(player)) {
			fail(level, goat, data, player, now, "target player is a mountain outcast (taming1)");
			return;
		}

		if (!player.isShiftKeyDown()) {
			fail(level, goat, data, player, now, "player stopped sneaking (taming1)");
			return;
		}

		if (!holdsSalt(player)) {
			fail(level, goat, data, player, now, "player no longer holds salt (taming1)");
			return;
		}

		if (now >= data.getTamingDeadline()) {
			fail(level, goat, data, player, now, "timeout waiting for salt block (taming1)");
		}
	}

	private static void tickLicking(ServerLevel level, Goat goat, GoatTamingData data, long now) {
		Player player = getTargetPlayer(level, data);

		if (player == null) {
			fail(level, goat, data, null, now, "target player offline/removed (taming2)");
			return;
		}

		if (!isUsableTarget(player, level)) {
			fail(level, goat, data, player, now, "target player unavailable (dead/spectator/other dimension) (taming2)");
			return;
		}

		if (GoatCurse.isOutcast(player)) {
			fail(level, goat, data, player, now, "target player is a mountain outcast (taming2)");
			return;
		}

		if (!player.isShiftKeyDown()) {
			fail(level, goat, data, player, now, "player stopped sneaking while licking");
			return;
		}

		BlockPos blockPos = data.getTamingBlockPos();

		if (blockPos == null) {
			fail(level, goat, data, player, now, "block position missing");
			return;
		}

		if (!level.isLoaded(blockPos)) {
			fail(level, goat, data, player, now, "block chunk not loaded");
			return;
		}

		BlockState state = level.getBlockState(blockPos);

		if (!state.is(ModBlocks.ROCK_SALT.get())) {
			fail(level, goat, data, player, now, "block is no longer rock_salt");
			return;
		}

		if (!(level.getBlockEntity(blockPos) instanceof RockSaltBlockEntity rockSalt)) {
			fail(level, goat, data, player, now, "block entity missing");
			return;
		}

		UUID session = data.getTamingBlockSession();

		if (session == null) {
			fail(level, goat, data, player, now, "block session missing on goat");
			return;
		}

		if (!session.equals(rockSalt.getTamingSessionId())) {
			fail(level, goat, data, player, now, "block session mismatch (block broken/replaced)");
			return;
		}

		if (state.getValue(RockSaltBlock.TAMING_USED)) {
			fail(level, goat, data, player, now, "block already marked taming_used");
			return;
		}

		if (state.getValue(RockSaltBlock.STAGE) <= 0) {
			fail(level, goat, data, player, now, "block became stone before second lick");
			return;
		}

		double distanceSqr = goat.distanceToSqr(Vec3.atCenterOf(blockPos));

		if (now >= data.getNextLickTick() && distanceSqr <= LICK_DISTANCE_SQR) {
			performLick(level, goat, data, player, blockPos, state, now);
		} else if (now % 20L == 0L && distanceSqr > LICK_DISTANCE_SQR) {
			log("LICKING wait goat=" + goatDesc(goat)
				+ " block=" + blockPos.toShortString()
				+ " dist=" + fmt(Math.sqrt(distanceSqr))
				+ " licks=" + data.getLickCount()
				+ " nextLick=" + data.getNextLickTick()
				+ " tick=" + now);
		}
	}

	private static void performLick(
		ServerLevel level,
		Goat goat,
		GoatTamingData data,
		Player player,
		BlockPos blockPos,
		BlockState state,
		long now
	) {
		GoatHealing.tryHealFromLick(level, goat);
		int stage = state.getValue(RockSaltBlock.STAGE);
		int nextLick = data.getLickCount() + 1;
		int nextStage = stage - 1;
		boolean success = nextLick >= 2;

		if (!success && nextStage <= 0) {
			log("LICK first lick turns block to stone: goat=" + goatDesc(goat)
				+ " block=" + blockPos.toShortString()
				+ " stage=" + stage + "->0 licks=" + nextLick + " (failure)");
			level.setBlock(blockPos, state.setValue(RockSaltBlock.STAGE, 0), 3);
			playLickSound(level, blockPos);

			if (level.getBlockEntity(blockPos) instanceof RockSaltBlockEntity rockSalt) {
				rockSalt.setTamingSessionId(null);
				rockSalt.startStoneTimer(now);
			}

			fail(level, goat, data, player, now, "block became stone on first lick");
			return;
		}

		BlockState nextState = state.setValue(RockSaltBlock.STAGE, Math.max(0, nextStage));

		if (success) {
			nextState = nextState.setValue(RockSaltBlock.TAMING_USED, true);
		}

		level.setBlock(blockPos, nextState, 3);
		playLickSound(level, blockPos);

		if (success) {
			if (level.getBlockEntity(blockPos) instanceof RockSaltBlockEntity rockSalt) {
				rockSalt.setTamingSessionId(null);

				if (nextState.getValue(RockSaltBlock.STAGE) == 0) {
					rockSalt.startStoneTimer(now);
				} else {
					rockSalt.clearStoneTimer();
				}
			}

			log("LICK success goat=" + goatDesc(goat)
				+ " player=" + playerDesc(player)
				+ " block=" + blockPos.toShortString()
				+ " stage=" + stage + "->" + nextStage
				+ " licks=" + nextLick
				+ " used=true");
			data.setLickCount(nextLick);
			data.setNextLickTick(now + JustGoatThingsConfig.lickIntervalTicks());
			data.markTamed(player.getUUID());
			GoatAdvancements.award(player, GoatActions.TAME_GOAT);
			GoatHerd.onGoatTamed(level, goat);
			goat.setPersistenceRequired();
			spawnTamingHearts(level, goat);
			normalizeTamedBrain(goat);
			log("TAMED goat=" + goatDesc(goat) + " owner=" + player.getUUID() + " player=" + playerDesc(player));
		} else {
			// Keep the block session alive: this was only the first of two licks.
			data.setLickCount(nextLick);
			data.setNextLickTick(now + JustGoatThingsConfig.lickIntervalTicks());
			log("LICK intermediate goat=" + goatDesc(goat)
				+ " block=" + blockPos.toShortString()
				+ " stage=" + stage + "->" + nextStage
				+ " licks=" + nextLick
				+ " nextLick=" + data.getNextLickTick()
				+ " session=" + data.getTamingBlockSession());
		}
	}

	private static void fail(ServerLevel level, Goat goat, GoatTamingData data, @Nullable Player target, long now, String reason) {
		BlockPos blockPos = data.getTamingBlockPos();
		String blockInfo = "none";

		if (blockPos != null) {
			if (level.isLoaded(blockPos)) {
				blockInfo = blockPos.toShortString() + " " + level.getBlockState(blockPos);
			} else {
				blockInfo = blockPos.toShortString() + " (not loaded)";
			}
		}

		log("FAIL reason=\"" + reason + "\""
			+ " goat=" + goatDesc(goat)
			+ " state=" + data.getTamingState()
			+ " target=" + playerDesc(target)
			+ " targetDist=" + (target == null ? "n/a" : fmt(Math.sqrt(goat.distanceToSqr(target))))
			+ " block=" + blockInfo
			+ " session=" + data.getTamingBlockSession()
			+ " licks=" + data.getLickCount()
			+ " deadline=" + data.getTamingDeadline()
			+ " now=" + now);

		clearBlockSession(level, data);
		data.startOffended(now + JustGoatThingsConfig.offendedDurationTicks());

		if (target != null && isUsableTarget(target, level)) {
			double radius = JustGoatThingsConfig.offendedButtRadius();
			double distanceSqr = goat.distanceToSqr(target);

			if (radius > 0.0 && distanceSqr <= radius * radius) {
				log("FAIL ram goat=" + goatDesc(goat)
					+ " target=" + playerDesc(target)
					+ " dist=" + fmt(Math.sqrt(distanceSqr))
					+ " radius=" + fmt(radius));

				if (!GoatForage.startTamingFailureStrike(
					level,
					goat,
					target,
					now,
					JustGoatThingsConfig.fightDurationTicks()
				)) {
					log("FAIL ram not started goat=" + goatDesc(goat) + " target=" + playerDesc(target));
				}
			} else {
				log("FAIL no ram: target too far goat=" + goatDesc(goat)
					+ " dist=" + fmt(Math.sqrt(distanceSqr))
					+ " radius=" + fmt(radius));
			}
		} else if (target != null) {
			log("FAIL no ram: target unusable goat=" + goatDesc(goat) + " target=" + playerDesc(target));
		} else {
			log("FAIL no ram: target null goat=" + goatDesc(goat));
		}

		log("OFFENDED start goat=" + goatDesc(goat)
			+ " until=" + data.getOffendedUntil()
			+ " target=" + data.getTamingPlayer()
			+ " now=" + now);
	}

	private static void clearBlockSession(ServerLevel level, GoatTamingData data) {
		BlockPos blockPos = data.getTamingBlockPos();
		UUID session = data.getTamingBlockSession();

		if (blockPos == null || session == null || !level.isLoaded(blockPos)) {
			return;
		}

		if (level.getBlockEntity(blockPos) instanceof RockSaltBlockEntity rockSalt
			&& session.equals(rockSalt.getTamingSessionId())) {
			rockSalt.setTamingSessionId(null);
		}
	}

	private static boolean hasActiveGoatFor(ServerLevel level, Player player, Goat current) {
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			player.getBoundingBox().inflate(ACTIVE_TAMING_SCAN_RADIUS),
			goat -> goat != current && isActivelyTamingWith(goat, player)
		);
		return !goats.isEmpty();
	}

	private static boolean isActivelyTamingWith(Goat goat, Player player) {
		GoatTamingData data = data(goat);
		int state = data.getTamingState();
		return (state == GoatTamingData.STATE_INTERESTED || state == GoatTamingData.STATE_LICKING)
			&& player.getUUID().equals(data.getTamingPlayer());
	}

	private static boolean isNearestEligibleGoat(
		ServerLevel level,
		Goat current,
		Player player,
		double radius,
		long now
	) {
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			player.getBoundingBox().inflate(radius),
			goat -> isEligibleWildGoat(goat, now) && goat.distanceToSqr(player) <= radius * radius
		);

		Goat nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Goat goat : goats) {
			double distance = goat.distanceToSqr(player);
			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = goat;
			}
		}

		return nearest == current;
	}

	private static boolean isEligibleWildGoat(Goat goat, long now) {
		GoatTamingData data = data(goat);
		return !data.isTamed()
			&& data.getTamingState() == GoatTamingData.STATE_NONE
			&& now >= data.getOffendedUntil();
	}

	private static boolean isValidTamer(Player player, Goat goat, double radius, ServerLevel level) {
		return isUsableTarget(player, level)
			&& isProtected(player)
			&& goat.distanceToSqr(player) <= radius * radius;
	}

	private static boolean isUsableTarget(Player player, @Nullable ServerLevel level) {
		return level != null
			&& player.level() == level
			&& player.isAlive()
			&& !player.isRemoved()
			&& !player.isSpectator();
	}

	private static @Nullable Player getTargetPlayer(ServerLevel level, GoatTamingData data) {
		UUID uuid = data.getTamingPlayer();
		if (uuid == null) {
			return null;
		}

		Player player = level.getServer().getPlayerList().getPlayer(uuid);
		if (player == null || player.level() != level) {
			return null;
		}

		return player;
	}

	private static @Nullable UUID readUuid(ValueInput input, String key) {
		return input.getString(key)
			.map(value -> {
				try {
					return UUID.fromString(value);
				} catch (IllegalArgumentException e) {
					return null;
				}
			})
			.orElse(null);
	}

	private static void playLickSound(ServerLevel level, BlockPos pos) {
		level.playSound(null, pos, SoundEvents.GOAT_EAT, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	private static void spawnTamingHearts(ServerLevel level, Goat goat) {
		Vec3 center = goat.getBoundingBox().getCenter();
		level.sendParticles(
			ParticleTypes.HEART,
			center.x,
			center.y + 0.3,
			center.z,
			7,
			0.4,
			0.4,
			0.4,
			0.02
		);
	}

	public static void normalizeTamedBrain(Goat goat) {
		var brain = goat.getBrain();
		String before = String.valueOf(brain.getActiveActivities());
		brain.eraseMemory(MemoryModuleType.TEMPTING_PLAYER);
		brain.eraseMemory(MemoryModuleType.BREED_TARGET);
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		brain.setMemory(MemoryModuleType.RAM_COOLDOWN_TICKS, 600);
		brain.setMemory(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS, 600);
		brain.useDefaultActivity();
		log("TAMED brain reset goat=" + goatDesc(goat)
			+ " before=" + before
			+ " after=" + brain.getActiveActivities()
			+ " ramCooldown=" + brain.hasMemoryValue(MemoryModuleType.RAM_COOLDOWN_TICKS)
			+ " longJumpCooldown=" + brain.hasMemoryValue(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS));
	}
}
