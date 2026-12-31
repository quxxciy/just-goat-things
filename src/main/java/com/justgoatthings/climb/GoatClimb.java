package com.justgoatthings.climb;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.advancement.GoatActions;
import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.climb.GoatClimbData.Action;
import com.justgoatthings.climb.GoatClimbData.Route;
import com.justgoatthings.climb.GoatClimbData.RoutePurpose;
import com.justgoatthings.climb.GoatClimbData.Step;
import com.justgoatthings.climb.GoatClimbData.StepType;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.curse.GoatOutcastHunt;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageData;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.LongJumpUtil;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Burst climbing for goats.
 *
 * <p>A climb route is planned as a sequence of normal stand cells and "hang" cells next to blocks from
 * {@code #minecraft:goats_spawnable_on}. The goat moves up the wall in short vertical bursts with a pause between
 * them (not a continuous spider-like ascent), can skip a non-climbable block by grabbing the tag block above it, and
 * can vault from the wall onto a solid top. All state is server-side and transient; it is never written to NBT.</p>
 */
public final class GoatClimb {
	public static final Activity CLIMB_ACTIVITY = new Activity("justgoatthings:climbing");
	/**
	 * Minecraft has no dedicated climbing pose. CROAKING is unused by goats and by generic entity code, so it is
	 * reused as a synced marker that tells the renderer and the dimension code that the goat is lying on a wall.
	 */
	public static final Pose CLIMB_POSE = Pose.CROAKING;
	private static final int[] JUMP_ANGLES = {75, 70, 80, 65};

	private GoatClimb() {
	}

	public static GoatClimbData data(Goat goat) {
		return ((GoatClimbAccess)(Object)goat).jgt$getClimbData();
	}

	public static boolean isDriving(Goat goat) {
		return data(goat).hasRoute();
	}

	/**
	 * True once a hanging-goal route reached its final wall cell. The goat is held there while it licks; when the
	 * forage target is finished, the route is cancelled and the goat drops down.
	 */
	public static boolean isHoldingAtGoal(Goat goat) {
		Route route = data(goat).getRoute();
		return route != null && route.holdingAtGoal;
	}

	public static boolean isStandable(ServerLevel level, BlockPos pos) {
		if (!isPassable(level, pos) || !isPassable(level, pos.above())) {
			return false;
		}

		VoxelShape support = level.getBlockState(pos.below()).getCollisionShape(level, pos.below());
		double top = support.max(Direction.Axis.Y);
		return top >= 0.5 && top <= 1.0;
	}

	public static boolean isHangable(ServerLevel level, BlockPos pos) {
		if (isStandable(level, pos)) {
			return false;
		}

		if (!isPassable(level, pos) || !isPassable(level, pos.above())) {
			return false;
		}

		return hasTagWall(level, pos);
	}

	public static boolean isPassable(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		VoxelShape shape = state.getCollisionShape(level, pos);
		return shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.25;
	}

	public static boolean hasTagWall(ServerLevel level, BlockPos pos) {
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos side = pos.relative(direction);

			if (isClimbableFace(level, side) || isClimbableFace(level, side.above())) {
				return true;
			}
		}

		return false;
	}

	/**
	 * Side of the cell that holds the climbable wall. A direction with a full vertical face is preferred; otherwise
	 * any side that has a climbable block at the same or the next level is used.
	 */
	public static @Nullable Direction wallDirection(ServerLevel level, BlockPos pos) {
		Direction fallback = null;

		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos side = pos.relative(direction);
			boolean sameLevel = isClimbableFace(level, side);
			boolean above = isClimbableFace(level, side.above());

			if (sameLevel && above) {
				return direction;
			}

			if ((sameLevel || above) && fallback == null) {
				fallback = direction;
			}
		}

		return fallback;
	}

	public static boolean supportIsClimbable(ServerLevel level, BlockPos pos) {
		return isClimbableFace(level, pos.below());
	}

	public static boolean isClimbableFace(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);

		if (!state.is(BlockTags.GOATS_SPAWNABLE_ON)) {
			return false;
		}

		VoxelShape shape = state.getCollisionShape(level, pos);
		double top = shape.max(Direction.Axis.Y);
		return top >= 0.5 && top <= 1.0;
	}

	/**
	 * Starts a foraging climbing route when the goat can reach {@code goal} by wall bursts/jumps but vanilla navigation
	 * cannot.
	 *
	 * @return true if a route was started or already exists
	 */
	public static boolean tryPlanTo(
		ServerLevel level,
		Goat goat,
		BlockPos goal,
		BlockPos forageTarget,
		long now
	) {
		return tryPlanTo(level, goat, goal, forageTarget, now, false);
	}

	private static boolean tryPlanTo(
		ServerLevel level,
		Goat goat,
		BlockPos goal,
		BlockPos forageTarget,
		long now,
		boolean goalHang
	) {
		return startRoute(
			level,
			goat,
			RoutePurpose.FORAGE,
			forageTarget,
			goal,
			goalHang,
			now,
			false,
			goat.blockPosition(),
			true
		);
	}

	public static @Nullable RoutePurpose routePurpose(Goat goat) {
		Route route = data(goat).getRoute();
		return route == null ? null : route.purpose;
	}

	/**
	 * A self-directed climb in {@code CLIMB_WANDER}. This is the only place that picks a destination for the wander
	 * state; normal wandering/foraging remains unchanged and {@code WANDER}/{@code FOLLOW_*} never call it.
	 */
	public static boolean tryPlanWanderClimb(ServerLevel level, Goat goat, long now) {
		if (!canClimbWander(goat, now) || data(goat).hasRoute()) {
			return false;
		}

		if (GoatForage.hasForageTarget(goat) || GoatForage.isFighting(goat)) {
			return false;
		}

		if (!goat.onGround() || !isStandable(level, goat.blockPosition())) {
			return false;
		}

		BlockPos start = goat.blockPosition();
		List<BlockPos> candidates = collectStandCandidates(
			level,
			start,
			JustGoatThingsConfig.climbSearchRadius(),
			JustGoatThingsConfig.climbSearchVerticalRadius(),
			start.getY()
		);

		if (candidates.isEmpty()) {
			return false;
		}

		for (int i = candidates.size() - 1; i > 0; i--) {
			int j = goat.getRandom().nextInt(i + 1);
			Collections.swap(candidates, i, j);
		}

		int attempts = Math.min(candidates.size(), JustGoatThingsConfig.climbWanderGoalAttempts());

		for (int i = 0; i < attempts; i++) {
			BlockPos goal = candidates.get(i);

			if (startRoute(
				level,
				goat,
				RoutePurpose.CLIMB_WANDER,
				goal,
				goal,
				false,
				now,
				true,
				goat.blockPosition(),
				true
			)) {
				return true;
			}
		}

		return false;
	}

	/**
	 * Plans a climb to the owner for a following goat whose vanilla path to the owner is not reachable. Only goals
	 * above the goat are considered: climbing is a way to get up to a roof, not a replacement for ordinary walking.
	 */
	public static boolean tryPlanFollowToOwner(ServerLevel level, Goat goat, Player owner, long now) {
		GoatClimbData data = data(goat);
		GoatTamingData taming = GoatTaming.data(goat);

		if (!GoatTaming.isTamed(goat) || !taming.isFollowingOwner() || data.hasRoute()) {
			return false;
		}

		if (GoatTaming.isFollowSuppressed(goat, owner)) {
			return false;
		}

		if (goat.isInLove()
			|| goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)
			|| GoatForage.isFighting(goat)) {
			return false;
		}

		BlockPos start = goat.blockPosition();

		if (!isStandable(level, start)) {
			// A pushing goat often jumps against the wall while trying to reach the owner. Plan from the last
			// standable cell below it instead of waiting for the rare tick when it is on the ground.
			BlockPos below = start.below();

			if (!isStandable(level, below)) {
				return false;
			}

			start = below;
		}

		List<BlockPos> candidates = collectStandCandidates(
			level,
			owner.blockPosition(),
			JustGoatThingsConfig.followClimbGoalHorizontalRange(),
			JustGoatThingsConfig.followClimbGoalVerticalRange(),
			start.getY()
		);
		BlockPos ownerPos = owner.blockPosition();
		candidates.removeIf(pos -> pos.equals(ownerPos));

		if (candidates.isEmpty()) {
			return false;
		}

		BlockPos startPos = start;
		candidates.sort(Comparator.comparingDouble(pos -> pos.distSqr(startPos)));
		int attempts = Math.min(candidates.size(), JustGoatThingsConfig.followClimbGoalAttempts());

		for (int i = 0; i < attempts; i++) {
			BlockPos goal = candidates.get(i);

			if (startRoute(
				level,
				goat,
				RoutePurpose.FOLLOW,
				goal,
				goal,
				false,
				now,
				true,
				start,
				false
			)) {
				return true;
			}
		}

		return false;
	}

	private static boolean startRoute(
		ServerLevel level,
		Goat goat,
		RoutePurpose purpose,
		BlockPos anchor,
		BlockPos goal,
		boolean goalHang,
		long now,
		boolean requireClimb,
		BlockPos start,
		boolean requireOnGround
	) {
		GoatClimbData data = data(goat);

		if (data.hasRoute()) {
			Route existing = data.getRoute();
			return existing.purpose == purpose && existing.goal.equals(goal);
		}

		// Climbing is only a way to get higher. Vanilla pathfinding remains responsible for ordinary walking.
		if (goal.getY() <= start.getY()) {
			return false;
		}

		if (data.isTemporarilyFailed(anchor, now)) {
			return false;
		}

		if (requireOnGround && !goat.onGround()) {
			return false;
		}

		if (!isStandable(level, start)) {
			return false;
		}

		if (goalHang ? !isHangable(level, goal) : !isStandable(level, goal)) {
			return false;
		}

		List<Step> steps = ClimbPathPlanner.findPath(level, goat, start, goal, goalHang);

		if (steps == null) {
			if (purpose == RoutePurpose.FORAGE) {
				log("NO ROUTE goat=" + GoatTaming.goatDesc(goat)
					+ " start=" + start.toShortString()
					+ " goal=" + goal.toShortString());
			}

			return false;
		}

		if (steps.size() <= 1) {
			return false;
		}

		if (requireClimb && !containsClimbStep(steps)) {
			return false;
		}

		Route route = new Route(
			purpose,
			anchor,
			goal,
			steps,
			now + JustGoatThingsConfig.climbRouteTimeoutTicks()
		);
		data.setRoute(route);
		goat.getNavigation().stop();
		goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		goat.getMoveControl().setWait();
		goat.setNoGravity(false);
		goat.setDiscardFriction(false);
		StringBuilder path = new StringBuilder();

		for (Step step : steps) {
			if (path.length() > 0) {
				path.append(" > ");
			}

			path.append(step.pos().toShortString())
				.append(step.type() == StepType.HANG ? "H" : "S");
		}

		log("START goat=" + GoatTaming.goatDesc(goat)
			+ " purpose=" + purpose
			+ " goal=" + goal.toShortString()
			+ " anchor=" + anchor.toShortString()
			+ " steps=" + (steps.size() - 1)
			+ " path=[" + path + "]"
			+ " tick=" + now);
		return true;
	}

	/**
	 * A route is a real climb when it uses a wall grip or a jump of at least two blocks. A route made only of
	 * ordinary one-block steps is just walking and must not be taken by CLIMB_WANDER/FOLLOW.
	 */
	private static boolean containsClimbStep(List<Step> steps) {
		for (int i = 0; i < steps.size(); i++) {
			Step step = steps.get(i);

			if (step.type() == StepType.HANG) {
				return true;
			}

			if (i > 0 && step.pos().getY() - steps.get(i - 1).pos().getY() >= 2) {
				return true;
			}
		}

		return false;
	}

	private static List<BlockPos> collectStandCandidates(
		ServerLevel level,
		BlockPos center,
		int horizontal,
		int vertical,
		int minYExclusive
	) {
		List<BlockPos> candidates = new ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int dx = -horizontal; dx <= horizontal; dx++) {
			for (int dz = -horizontal; dz <= horizontal; dz++) {
				for (int dy = -vertical; dy <= vertical; dy++) {
					int y = center.getY() + dy;

					if (y <= minYExclusive) {
						continue;
					}

					pos.set(center.getX() + dx, y, center.getZ() + dz);

					if (!level.isLoaded(pos)) {
						continue;
					}

					if (isStandable(level, pos)) {
						candidates.add(pos.immutable());
					}
				}
			}
		}

		return candidates;
	}

	/**
	 * True while a supplied tamed goat may keep its self-directed climb route. Leashes, passengers, breeding and
	 * taming/punishment windows all cancel it, just like ordinary foraging.
	 */
	public static boolean canClimbWander(Goat goat, long now) {
		if (!GoatTaming.isTamed(goat)) {
			return false;
		}

		GoatTamingData taming = GoatTaming.data(goat);

		if (taming.getTamedState() != GoatTamingData.TAMED_STATE_CLIMB_WANDER) {
			return false;
		}

		if (goat.isPassenger() || goat.getLeashHolder() instanceof LeashFenceKnotEntity) {
			return false;
		}

		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			return false;
		}

		return now >= taming.getOffendedUntil();
	}

	private static boolean canClimbFollow(ServerLevel level, Goat goat) {
		if (!GoatTaming.isTamed(goat)) {
			return false;
		}

		GoatTamingData taming = GoatTaming.data(goat);

		if (!taming.isFollowingOwner()) {
			return false;
		}

		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			return false;
		}

		Player owner = GoatTaming.findOwner(level, goat);
		return owner != null && !GoatTaming.isFollowSuppressed(goat, owner);
	}

	/**
	 * Plans a route to a hanging cell next to the target, for targets that cannot be reached from above (for example
	 * salt embedded in a wall). The goat clings to the wall, licks, and is released when the visit ends.
	 */
	public static boolean tryPlanHangToTarget(ServerLevel level, Goat goat, BlockPos target, long now) {
		GoatClimbData data = data(goat);

		if (data.hasRoute() || data.isTemporarilyFailed(target, now)) {
			return false;
		}

		if (!goat.onGround() || !isStandable(level, goat.blockPosition())) {
			return false;
		}

		double lickDistance = JustGoatThingsConfig.forageLickDistance();
		double lickDistanceSqr = lickDistance * lickDistance;
		Vec3 targetCenter = Vec3.atCenterOf(target);
		BlockPos start = goat.blockPosition();
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;

		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos candidate = target.relative(direction);

			if (!isHangable(level, candidate) || candidate.getY() <= start.getY()) {
				continue;
			}

			Vec3 feet = new Vec3(candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5);

			if (feet.distanceToSqr(targetCenter) > lickDistanceSqr) {
				continue;
			}

			double distance = candidate.distSqr(start);

			if (distance < bestDistance) {
				bestDistance = distance;
				best = candidate;
			}
		}

		if (best == null) {
			return false;
		}

		return tryPlanTo(level, goat, best, target, now, true);
	}

	/**
	 * The vanilla look control runs after customServerAiStep and overwrites xRot/yRot. This is called from
	 * Goat.aiStep TAIL so the stored climbing orientation wins for the packet sent to the client.
	 */
	public static void reapplyPose(Goat goat) {
		if (goat.getPose() != CLIMB_POSE) {
			return;
		}

		GoatClimbData data = data(goat);
		goat.setYRot(data.getClimbYaw());
		goat.setYHeadRot(data.getClimbYaw());
		goat.setXRot(data.getClimbTilt());
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatClimbData data = data(goat);
		long now = level.getGameTime();

		if (GoatOutcastHunt.isHunting(goat)) {
			if (data.hasRoute()) {
				cancel(level, goat, "outcast hunt");
			}

			return;
		}

		if (GoatStartle.isActive(goat)) {
			if (data.hasRoute()) {
				cancel(level, goat, "startle");
			}

			return;
		}

		Route route = data.getRoute();
		updateClimbPose(level, goat, route);

		if (route == null) {
			if (canClimbWander(goat, now)
				&& !GoatForage.isSelfBuriedJumpActive(goat, now)
				&& now >= data.getNextWanderClimbTick()) {
				data.setNextWanderClimbTick(now + JustGoatThingsConfig.climbWanderIntervalTicks());
				tryPlanWanderClimb(level, goat, now);
			}

			return;
		}

		GoatForageData forageData = GoatForage.data(goat);

		boolean valid = switch (route.purpose) {
			case FORAGE -> route.anchor.equals(forageData.getForageBlock())
				&& !GoatTaming.isTamingActive(goat)
				&& GoatForage.canForage(goat, forageData, now);
			case CLIMB_WANDER -> canClimbWander(goat, now);
			case FOLLOW -> canClimbFollow(level, goat);
		};

		if (!valid) {
			cancel(level, goat, "conditions");
			return;
		}

		if (now > route.deadline) {
			failRoute(level, goat, data, route, "timeout", now);
			return;
		}

		goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		goat.getNavigation().stop();

		if (route.index >= route.steps.size()) {
			if (isHangGoal(route)) {
				holdAtHangGoal(level, goat, data, route, now);
			} else {
				finishRoute(level, goat, data, route, now);
			}

			return;
		}

		Step current = route.steps.get(route.index - 1);
		Step next = route.steps.get(route.index);

		if (route.action == Action.NONE) {
			if (current.type() == StepType.HANG) {
				if (!isHangable(level, current.pos())) {
					failRoute(level, goat, data, route, "wall lost", now);
					return;
				}

				holdHanging(goat, current.pos());
			} else {
				goat.setNoGravity(false);
			}

			if (now < route.nextActionTick) {
				return;
			}

			if (!beginAction(level, goat, route, current, next, now)) {
				failRoute(level, goat, data, route, "no jump vector", now);
				return;
			}
		}

		tickAction(level, goat, data, route, current, next, now);

		if (data.getRoute() == route && route.index >= route.steps.size()) {
			if (isHangGoal(route)) {
				holdAtHangGoal(level, goat, data, route, now);
			} else {
				finishRoute(level, goat, data, route, now);
			}
		}
	}

	private static void updateClimbPose(ServerLevel level, Goat goat, @Nullable Route route) {
		GoatClimbData data = data(goat);
		boolean wants = wantsClimbPose(route);
		boolean poseActive = goat.getPose() == CLIMB_POSE;

		if (wants) {
			if (!poseActive) {
				// Keep our own tilt/yaw state: the vanilla look control rewrites the entity's xRot/yRot every
				// tick, so advancing from the current entity value never accumulates the full 90 degrees.
				data.setClimbTilt(Mth.clamp(goat.getXRot(), 0.0F, 90.0F));
				data.setClimbYaw(goat.getYRot());
				goat.setPose(CLIMB_POSE);
			}

			Direction wall = route == null ? null : climbWallDirection(level, route);

			if (wall != null) {
				data.setClimbYaw(approachDegrees(data.getClimbYaw(), wall.toYRot()));
			}

			data.setClimbTilt(approach(data.getClimbTilt(), 90.0F));
			goat.setYRot(data.getClimbYaw());
			goat.setYHeadRot(data.getClimbYaw());
			goat.setXRot(data.getClimbTilt());
		} else if (poseActive) {
			data.setClimbTilt(approach(data.getClimbTilt(), 0.0F));
			goat.setYRot(data.getClimbYaw());
			goat.setYHeadRot(data.getClimbYaw());
			goat.setXRot(data.getClimbTilt());

			if (data.getClimbTilt() <= 1.0E-3F) {
				data.setClimbTilt(0.0F);
				goat.setXRot(0.0F);
				goat.setPose(Pose.STANDING);
			}
		}
	}

	/**
	 * The goat only lies flat while it is actually on a wall or in the air between wall cells. Walking along the
	 * ground toward a wall stays upright.
	 */
	private static boolean wantsClimbPose(@Nullable Route route) {
		if (route == null) {
			return false;
		}

		if (route.action == Action.VERTICAL || route.action == Action.VAULT || route.action == Action.BALLISTIC) {
			return true;
		}

		if (route.action == Action.WALK) {
			return false;
		}

		if (route.holdingAtGoal) {
			return true;
		}

		Step current = route.index > 0 && route.index - 1 < route.steps.size()
			? route.steps.get(route.index - 1)
			: null;
		Step next = route.index < route.steps.size() ? route.steps.get(route.index) : null;
		return (current != null && current.type() == StepType.HANG)
			|| (next != null && next.type() == StepType.HANG);
	}

	private static @Nullable Direction climbWallDirection(ServerLevel level, Route route) {
		Step current = route.index > 0 && route.index - 1 < route.steps.size()
			? route.steps.get(route.index - 1)
			: null;
		Step next = route.index < route.steps.size() ? route.steps.get(route.index) : null;
		Step preferred = current != null && current.type() == StepType.HANG
			? current
			: next != null && next.type() == StepType.HANG ? next : current != null ? current : next;

		if (preferred == null) {
			return null;
		}

		return wallDirection(level, preferred.pos());
	}

	private static float approachDegrees(float currentYaw, float targetYaw) {
		float step = JustGoatThingsConfig.climbTurnSpeedDegreesPerTick();
		float delta = Mth.wrapDegrees(targetYaw - currentYaw);

		if (Math.abs(delta) <= step) {
			return Mth.wrapDegrees(targetYaw);
		}

		return Mth.wrapDegrees(currentYaw + Math.copySign(step, delta));
	}

	private static float approach(float currentValue, float targetValue) {
		float step = JustGoatThingsConfig.climbTurnSpeedDegreesPerTick();
		float delta = targetValue - currentValue;

		if (Math.abs(delta) <= step) {
			return targetValue;
		}

		return currentValue + Math.copySign(step, delta);
	}

	private static boolean isHangGoal(Route route) {
		return !route.steps.isEmpty() && route.steps.get(route.steps.size() - 1).type() == StepType.HANG;
	}

	private static void holdAtHangGoal(
		ServerLevel level,
		Goat goat,
		GoatClimbData data,
		Route route,
		long now
	) {
		Step last = route.steps.get(route.steps.size() - 1);

		if (!isHangable(level, last.pos())) {
			failRoute(level, goat, data, route, "wall lost at goal", now);
			return;
		}

		if (!route.holdingAtGoal) {
			route.holdingAtGoal = true;
			log("HOLD goat=" + GoatTaming.goatDesc(goat)
				+ " goal=" + route.goal.toShortString()
				+ " anchor=" + route.anchor.toShortString()
				+ " tick=" + now);
		}

		holdHanging(goat, last.pos());
	}

	public static void cancel(ServerLevel level, Goat goat, String reason) {
		GoatClimbData data = data(goat);
		Route route = data.getRoute();

		if (route == null) {
			return;
		}

		log("CANCEL goat=" + GoatTaming.goatDesc(goat)
			+ " goal=" + route.goal.toShortString()
			+ " reason=" + reason
			+ " tick=" + level.getGameTime());
		cancelInternal(goat, data);
	}

	/**
	 * Drops all transient climbing state (used on load) and restores normal gravity.
	 */
	public static void resetAfterLoad(Goat goat) {
		GoatClimbData data = data(goat);
		data.resetTransient();
		goat.setNoGravity(false);
		goat.setDiscardFriction(false);
		goat.setPose(Pose.STANDING);
		goat.setXRot(0.0F);
	}

	private static boolean beginAction(
		ServerLevel level,
		Goat goat,
		Route route,
		Step current,
		Step next,
		long now
	) {
		route.actionStartedTick = now;
		route.actionStartY = goat.getY();

		if (next.type() == StepType.HANG) {
			route.action = Action.VERTICAL;
			route.targetY = next.pos().getY();
			goat.setNoGravity(false);
			goat.setDiscardFriction(false);
			goat.getMoveControl().setWait();
			double dy = Math.max(0.5, route.targetY - goat.getY());
			double velocity = Math.sqrt(2.0 * goat.getGravity() * (dy + 0.25));
			goat.setPos(next.pos().getX() + 0.5, goat.getY(), next.pos().getZ() + 0.5);
			goat.setDeltaMovement(0.0, velocity, 0.0);
			return true;
		}

		boolean launchFromWall = current.type() == StepType.HANG;
		boolean highJump = next.pos().getY() - current.pos().getY() >= 2;

		if (launchFromWall) {
			// From a wall the ballistic arc would usually clip the corner of the block being climbed. Pull up first,
			// then move sideways onto the solid top.
			beginVault(goat, route, next, now);
			return true;
		}

		if (highJump) {
			Vec3 jump = calculateJump(goat, next.pos());

			if (jump != null) {
				route.action = Action.BALLISTIC;
				route.ballTarget = next.pos();
				route.targetY = next.pos().getY();
				goat.setNoGravity(false);
				goat.setDiscardFriction(true);
				goat.getMoveControl().setWait();
				goat.setDeltaMovement(jump);
				return true;
			}

			beginVault(goat, route, next, now);
			return true;
		}

		route.action = Action.WALK;
		return true;
	}

	private static void beginVault(Goat goat, Route route, Step next, long now) {
		route.action = Action.VAULT;
		route.ballTarget = next.pos();
		route.targetY = next.pos().getY();
		route.vaultPhase = 0;
		goat.setDiscardFriction(false);
		goat.getMoveControl().setWait();

		if (route.targetY > goat.getY() + 0.05) {
			goat.setNoGravity(false);
			double dy = route.targetY - goat.getY();
			double velocity = Math.sqrt(2.0 * goat.getGravity() * (dy + 0.25));
			goat.setDeltaMovement(0.0, velocity, 0.0);
		} else {
			goat.setNoGravity(true);
			goat.setDeltaMovement(Vec3.ZERO);
			route.vaultPhase = 1;
		}
	}

	private static void tickAction(
		ServerLevel level,
		Goat goat,
		GoatClimbData data,
		Route route,
		Step current,
		Step next,
		long now
	) {
		int actionTimeout = JustGoatThingsConfig.climbActionTimeoutTicks();

		switch (route.action) {
			case WALK -> {
				goat.setNoGravity(false);
				goat.getMoveControl().setWantedPosition(
					next.pos().getX() + 0.5,
					next.pos().getY(),
					next.pos().getZ() + 0.5,
					1.2
				);

				double dx = goat.getX() - (next.pos().getX() + 0.5);
				double dz = goat.getZ() - (next.pos().getZ() + 0.5);
				double dy = goat.getY() - next.pos().getY();

				if (dx * dx + dz * dz < 0.16 && Math.abs(dy) < 0.6 && goat.onGround()) {
					goat.setPos(next.pos().getX() + 0.5, next.pos().getY(), next.pos().getZ() + 0.5);
					goat.setNoGravity(false);
					goat.setDiscardFriction(false);
					advance(route, now, false);
				} else if (now - route.actionStartedTick > actionTimeout) {
					failRoute(level, goat, data, route, "walk timeout", now);
				}
			}
			case VERTICAL -> {
				if (goat.getY() >= route.targetY - 0.02) {
					goat.setPos(next.pos().getX() + 0.5, route.targetY, next.pos().getZ() + 0.5);
					goat.setDeltaMovement(Vec3.ZERO);
					goat.setNoGravity(true);
					goat.setDiscardFriction(false);
					advance(route, now, true);
				} else if (now - route.actionStartedTick > actionTimeout
					|| goat.getY() < route.actionStartY - 0.75) {
					failRoute(level, goat, data, route, "vertical timeout", now);
				}
			}
			case VAULT -> {
				BlockPos target = route.ballTarget;

				if (target == null || !isStandable(level, target)) {
					failRoute(level, goat, data, route, "vault target lost", now);
					return;
				}

				if (route.vaultPhase == 0) {
					if (goat.getY() >= route.targetY - 0.02) {
						goat.setPos(goat.getX(), route.targetY, goat.getZ());
						goat.setDeltaMovement(Vec3.ZERO);
						goat.setNoGravity(true);
						route.vaultPhase = 1;
					} else if (now - route.actionStartedTick > actionTimeout
						|| goat.getY() < route.actionStartY - 0.75) {
						failRoute(level, goat, data, route, "vault rise timeout", now);
					}
				} else {
					double dx = target.getX() + 0.5 - goat.getX();
					double dz = target.getZ() + 0.5 - goat.getZ();

					if (dx * dx + dz * dz < 0.09) {
						goat.setPos(target.getX() + 0.5, route.targetY, target.getZ() + 0.5);
						goat.setDeltaMovement(Vec3.ZERO);
						goat.setNoGravity(false);
						goat.setDiscardFriction(false);
						advance(route, now, true);
					} else if (now - route.actionStartedTick > actionTimeout) {
						failRoute(level, goat, data, route, "vault move timeout", now);
					} else {
						goat.setNoGravity(true);
						goat.getMoveControl().setWantedPosition(
							target.getX() + 0.5,
							route.targetY,
							target.getZ() + 0.5,
							1.2
						);
					}
				}
			}
			case BALLISTIC -> {
				if (goat.onGround()) {
					double dx = goat.getX() - (next.pos().getX() + 0.5);
					double dz = goat.getZ() - (next.pos().getZ() + 0.5);
					double dy = goat.getY() - next.pos().getY();

					if (dx * dx + dz * dz < 1.0 && Math.abs(dy) < 0.75) {
						goat.setPos(next.pos().getX() + 0.5, next.pos().getY(), next.pos().getZ() + 0.5);
						goat.setDeltaMovement(Vec3.ZERO);
						goat.setNoGravity(false);
						goat.setDiscardFriction(false);
						advance(route, now, true);
					} else {
						failRoute(level, goat, data, route, "landed elsewhere", now);
					}
				} else if (now - route.actionStartedTick > actionTimeout) {
					failRoute(level, goat, data, route, "jump timeout", now);
				}
			}
			default -> {
			}
		}
	}

	private static void advance(Route route, long now, boolean burstPause) {
		route.index++;
		route.action = Action.NONE;
		route.nextActionTick = burstPause
			? now + JustGoatThingsConfig.climbBurstIntervalTicks()
			: now;
	}

	private static void holdHanging(Goat goat, BlockPos pos) {
		goat.setNoGravity(true);
		goat.setDeltaMovement(Vec3.ZERO);
		goat.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
	}

	private static @Nullable Vec3 calculateJump(Goat goat, BlockPos targetPos) {
		Vec3 target = new Vec3(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5);
		Vec3 horizontal = new Vec3(target.x - goat.getX(), 0.0, target.z - goat.getZ());
		Vec3 aim = target;

		// LongJumpUtil shortens the horizontal approach by half a block; compensate so short climb vaults aim at
		// the actual target cell instead of stopping at its edge.
		if (horizontal.lengthSqr() > 1.0E-6) {
			aim = target.add(horizontal.normalize().scale(0.5));
		}

		float maxVelocity = (float)(goat.getAttributeValue(Attributes.JUMP_STRENGTH)
			* JustGoatThingsConfig.climbJumpVelocityMultiplier());

		for (int angle : JUMP_ANGLES) {
			Optional<Vec3> vector = LongJumpUtil.calculateJumpVectorForAngle(goat, aim, maxVelocity, angle, true);

			if (vector.isPresent()) {
				return vector.get();
			}
		}

		return null;
	}

	private static void finishRoute(
		ServerLevel level,
		Goat goat,
		GoatClimbData data,
		Route route,
		long now
	) {
		if (route.purpose == RoutePurpose.FOLLOW
			&& GoatTaming.data(goat).isFollowingOwner()
			&& route.steps.stream().anyMatch(step -> step.type() == StepType.HANG)) {
			Player owner = GoatTaming.findOwner(level, goat);

			if (owner != null) {
				GoatAdvancements.award(owner, GoatActions.CLIMB_FOLLOW_HANG);
			}
		}

		if (route.purpose == RoutePurpose.CLIMB_WANDER) {
			data.setNextWanderClimbTick(now + JustGoatThingsConfig.climbWanderIntervalTicks());
		}

		cancelInternal(goat, data);
		log("DONE goat=" + GoatTaming.goatDesc(goat)
			+ " purpose=" + route.purpose
			+ " goal=" + route.goal.toShortString()
			+ " tick=" + now);
	}

	private static void failRoute(
		ServerLevel level,
		Goat goat,
		GoatClimbData data,
		Route route,
		String reason,
		long now
	) {
		if (route.purpose == RoutePurpose.FORAGE) {
			GoatForageData forageData = GoatForage.data(goat);

			if (route.anchor.equals(forageData.getForageBlock())) {
				forageData.cooldownBlock(
					route.anchor,
					now + JustGoatThingsConfig.forageVisitCooldownTicks()
				);
				forageData.clearForage();
			}

			data.markFailed(route.anchor, now + JustGoatThingsConfig.forageVisitCooldownTicks());
		} else if (route.purpose == RoutePurpose.CLIMB_WANDER) {
			data.setNextWanderClimbTick(now + JustGoatThingsConfig.climbWanderIntervalTicks());
		}

		cancelInternal(goat, data);
		log("FAIL goat=" + GoatTaming.goatDesc(goat)
			+ " purpose=" + route.purpose
			+ " goal=" + route.goal.toShortString()
			+ " anchor=" + route.anchor.toShortString()
			+ " reason=" + reason
			+ " tick=" + now);
	}

	private static void cancelInternal(Goat goat, GoatClimbData data) {
		data.setRoute(null);
		goat.setNoGravity(false);
		goat.setDiscardFriction(false);
		goat.getMoveControl().setWait();
		goat.getNavigation().stop();
		goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[climb] {}", message);
	}
}
