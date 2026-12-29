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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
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
	 * Rolls the configured event chance for one startle event (snowball, lightning, explosion, wild-leash hit).
	 * A goat that is already startled, dead or removed is left untouched: the event neither starts, extends nor resets
	 * the current startle.
	 *
	 * @return true only when this call actually started a new startle
	 */
	public static boolean tryStart(ServerLevel level, Goat goat, String source, long now) {
		return tryStartWithChance(level, goat, source, now, JustGoatThingsConfig.startleChance(), "roll");
	}

	/**
	 * Rolls the separate damage chance for a generic damage event. Damage sources already covered by an event trigger
	 * are filtered out by {@link #isEventDamageSource(DamageSource)} at the event registration, so an explosion or a
	 * lightning strike still uses the event chance only.
	 */
	public static boolean tryStartFromDamage(ServerLevel level, Goat goat, String source, long now) {
		return tryStartWithChance(level, goat, source, now, JustGoatThingsConfig.startleDamageChance(), "damage_roll");
	}

	private static boolean tryStartWithChance(
		ServerLevel level,
		Goat goat,
		String source,
		long now,
		double chance,
		String rollReason
	) {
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

		if (chance <= 0.0 || level.getRandom().nextDouble() >= chance) {
			log("SKIP goat=" + GoatTaming.goatDesc(goat)
				+ " source=" + source
				+ " reason=" + rollReason
				+ " chance=" + GoatTaming.fmt(chance));
			return false;
		}

		start(level, goat, data, source, now);
		return true;
	}

	/**
	 * Starts a startle whose chance was already rolled elsewhere (for example the jump-landing roll).
	 */
	public static boolean startIfIdle(ServerLevel level, Goat goat, String source, long now) {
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

		start(level, goat, data, source, now);
		return true;
	}

	/**
	 * True for damage that is already handled by one of the event triggers. The generic damage trigger skips these,
	 * so one explosion/lightning/snowball event never gets both an event roll and a damage roll.
	 */
	public static boolean isEventDamageSource(DamageSource source) {
		return source.is(DamageTypes.LIGHTNING_BOLT)
			|| source.is(DamageTypes.EXPLOSION)
			|| source.is(DamageTypes.PLAYER_EXPLOSION)
			|| source.getDirectEntity() instanceof Snowball;
	}

	/**
	 * Called when a goat starts a normal jump or a vanilla long jump. The configured chance is rolled once per
	 * airborne phase; if it succeeds, the goat falls into the startle on landing.
	 */
	public static void notifyJump(ServerLevel level, Goat goat, long now) {
		GoatStartleData data = data(goat);

		if (data.isStartling() || data.isJumpRolledThisAirborne() || goat.isRemoved() || !goat.isAlive()) {
			return;
		}

		data.setJumpRolledThisAirborne(true);
		double chance = JustGoatThingsConfig.startleJumpLandingChance();

		if (chance > 0.0 && level.getRandom().nextDouble() < chance) {
			data.setJumpLandingPending(true);
			log("JUMP pending goat=" + GoatTaming.goatDesc(goat)
				+ " chance=" + GoatTaming.fmt(chance));
		}
	}

	private static void start(ServerLevel level, Goat goat, GoatStartleData data, String source, long now) {
		int duration = JustGoatThingsConfig.startleDurationTicks();
		boolean interruptedWildLeash = WildGoatLeash.isActive(goat);

		data.start(now + duration, source);
		data.clearJumpState();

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
		long now = level.getGameTime();

		if (goat.isRemoved() || !goat.isAlive()) {
			if (data.isStartling()) {
				data.stop();
				goat.setPose(Pose.STANDING);
			}

			data.clearJumpState();
			return;
		}

		updateJumpState(level, goat, data, now);

		if (!data.isStartling()) {
			return;
		}

		holdStill(goat);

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
	 * Tracks normal jumps (via {@code JumpFromGroundMixin}) and vanilla long jumps (via the {@code LONG_JUMP_MID_JUMP}
	 * memory). The 5% landing roll is made once per airborne phase; on landing it either starts the startle or clears.
	 */
	private static void updateJumpState(ServerLevel level, Goat goat, GoatStartleData data, long now) {
		boolean onGround = goat.onGround();
		boolean longJumping = goat.getBrain().hasMemoryValue(MemoryModuleType.LONG_JUMP_MID_JUMP);

		if (!data.isStartling()) {
			if (onGround && data.isJumpRolledThisAirborne()) {
				boolean pending = data.isJumpLandingPending();
				boolean landed = !data.wasOnGround();
				data.setJumpRolledThisAirborne(false);
				data.setJumpLandingPending(false);

				if (pending && landed) {
					startIfIdle(level, goat, "jump_landing", now);
				}
			}

			if (longJumping) {
				if (!data.isLongJumpActive()) {
					data.setLongJumpActive(true);
					notifyJump(level, goat, now);
				}
			} else {
				data.setLongJumpActive(false);
			}
		} else if (!longJumping) {
			data.setLongJumpActive(false);
		}

		data.setWasOnGround(onGround);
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
