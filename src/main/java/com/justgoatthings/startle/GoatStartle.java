package com.justgoatthings.startle;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.climb.GoatClimbData;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageData;
import com.justgoatthings.taming.GoatLeash;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingData;
import com.justgoatthings.taming.WildGoatLeash;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;

/**
 * Realistic startle reaction of mountain goats.
 *
 * <p>On a successful trigger the goat lies on its side, freezes for a configured duration and then gets up and
 * returns to its normal activity. The tamed state, taming state, offended window, herd membership and patience data
 * are kept; only the current action (fight, forage, climb route, wild-leash scenario) is aborted and is not resumed.
 * The startle state is transient and server-side; the pose is synced to the client for rendering.</p>
 */
public final class GoatStartle {
	public static final Activity ACTIVITY = new Activity("justgoatthings:startled");
	/**
	 * Minecraft has no dedicated lying-on-side pose. SLIDING is not used by goats or generic entity code, so it is
	 * reused as a synced marker for the renderer.
	 */
	public static final Pose STARTLE_POSE = Pose.SLIDING;

	private GoatStartle() {
	}

	public static GoatStartleData data(Goat goat) {
		return ((GoatStartleAccess)(Object)goat).jgt$getStartleData();
	}

	public static boolean isActive(Goat goat) {
		return data(goat).isStartling();
	}

/**
	 * Rolls the configured chance for one startle event. A goat that is already startled, dead or removed is left
	 * untouched: the event neither starts, extends nor resets the current startle.
	 *
	 * @return true only when this call actually started a new startle
	 */
	public static boolean tryStart(ServerLevel level, Goat goat, String source, long now) {
		GoatStartleData data = data(goat);

		if (goat.isRemoved() || !goat.isAlive()) {
			log("SKIP goat=" + GoatTaming.goatDesc(goat)
				+ " source=" + source
				+ " reason=dead_or_removed");
			return false;
		}

		if (data.isStartling()) {
			log("SKIP goat=" + GoatTaming.goatDesc(goat)
				+ " source=" + source
				+ " reason=already_startled");
			return false;
		}

		double chance = JustGoatThingsConfig.startleChance();

		if (chance <= 0.0 || level.getRandom().nextDouble() >= chance) {
			log("SKIP goat=" + GoatTaming.goatDesc(goat)
				+ " source=" + source
				+ " reason=roll"
				+ " chance=" + GoatTaming.fmt(chance));
			return false;
		}

		start(level, goat, data, source, now);
		return true;
	}

	private static void start(ServerLevel level, Goat goat, GoatStartleData data, String source, long now) {
		int duration = JustGoatThingsConfig.startleDurationTicks();
		boolean interruptedWildLeash = WildGoatLeash.isActive(goat);

		data.start(now + duration, source);

		// Abort the current fight (including an in-progress ram), but keep tamed/taming/offended/herd/patience state.
		GoatForageData forage = GoatForage.data(goat);

		if (forage.isFighting()) {
			GoatForage.abortFight(level, goat, now, "startle");
		}

		forage.clearForage();
		forage.setSelfBuriedJumpUntil(0L);

		// Cancel a current climb route and drop the climb pose data so the startle pose is rendered cleanly.
		GoatClimb.cancel(level, goat, "startle");
		GoatClimbData climb = GoatClimb.data(goat);
		climb.setClimbTilt(0.0F);
		climb.setClimbYaw(goat.getYRot());

		GoatTamingData taming = GoatTaming.data(goat);
		taming.clearWildLeash();

		if (interruptedWildLeash) {
			// The scripted wild-leash launch was interrupted. Drop the lead so the scenario does not immediately
			// restart after the startle; an already-dropped lead makes this a no-op.
			GoatLeash.dropLeash(level, goat, "startle");
		}

		// A follow jump owns movement until landing; the startle interrupts it and it must not resume afterwards.
		if (taming.isFollowJumpInProgress() || taming.getFollowJumpStart() != null) {
			taming.setFollowJumpInProgress(false);
			taming.setFollowJumpStart(null);
			taming.setFollowJumpStartUntil(0L);
		}

		clearMovement(goat);
		goat.setXRot(0.0F);
		goat.setPose(STARTLE_POSE);

		log("START goat=" + GoatTaming.goatDesc(goat)
			+ " source=" + source
			+ " duration=" + duration
			+ " until=" + data.getStartleUntil());
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatStartleData data = data(goat);

		if (!data.isStartling()) {
			return;
		}

		if (goat.isRemoved() || !goat.isAlive()) {
			data.stop();
			goat.setPose(Pose.STANDING);
			return;
		}

		holdStill(goat);
		long now = level.getGameTime();

		if (now >= data.getStartleUntil() && goat.onGround()) {
			String source = data.getStartleSource();
			data.stop();
			goat.setPose(Pose.STANDING);
			log("END goat=" + GoatTaming.goatDesc(goat)
				+ " source=" + source
				+ " tick=" + now);
		}
	}

	/**
	 * Keeps the goat motionless in the startle pose and clears any brain navigation left by the interrupted action.
	 * Vertical motion is kept while airborne so the goat falls normally; horizontal drift is stopped.
	 */
	private static void holdStill(Goat goat) {
		clearMovement(goat);
		goat.setPose(STARTLE_POSE);
		Vec3 motion = goat.getDeltaMovement();

		if (motion.x != 0.0 || motion.z != 0.0) {
			goat.setDeltaMovement(0.0, motion.y, 0.0);
		}
	}

	private static void clearMovement(Goat goat) {
		Brain<?> brain = goat.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		brain.eraseMemory(MemoryModuleType.PATH);
		brain.eraseMemory(MemoryModuleType.RAM_TARGET);
		brain.eraseMemory(MemoryModuleType.LONG_JUMP_MID_JUMP);
		goat.getNavigation().stop();
		goat.getMoveControl().setWait();
		goat.setNoGravity(false);
		goat.setDiscardFriction(false);
		Vec3 motion = goat.getDeltaMovement();
		goat.setDeltaMovement(0.0, motion.y, 0.0);
	}

	/**
	 * Clears transient startle state on load. The pose is reset by {@link GoatClimb#resetAfterLoad(Goat)}.
	 */
	public static void resetAfterLoad(Goat goat) {
		data(goat).stop();
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[startle] {}", message);
	}
}
