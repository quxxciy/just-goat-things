package com.justgoatthings.riding;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageData;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Riding a tamed adult goat with a mod saddle.
 *
 * <p>The saddle flag and charge timers are synced and the player's vehicle movement is client-authoritative in
 * this Minecraft version. The actual charge, target selection, damage and knockback are computed on the server.</p>
 */
public final class GoatRiding {
	private static final String SADDLED_TAG = "Saddled";

	private GoatRiding() {
	}

	public static GoatRidingData data(Goat goat) {
		return ((GoatRidingAccess)(Object)goat).jgt$getRidingData();
	}

	public static boolean isSaddled(Goat goat) {
		return ((GoatRidingAccess)(Object)goat).jgt$isSaddled();
	}

	public static void setSaddled(Goat goat, boolean saddled) {
		((GoatRidingAccess)(Object)goat).jgt$setSaddled(saddled);
	}

	public static @Nullable Player getRider(Goat goat) {
		return goat.getFirstPassenger() instanceof Player player ? player : null;
	}

	/**
	 * True for any player passenger, including a passenger that somehow mounted without owning the goat. Such a
	 * passenger cannot steer, but the goat must not keep running its own AI while carrying someone.
	 */
	public static boolean isRidden(Goat goat) {
		return getRider(goat) != null;
	}

	public static boolean isHoldingControl(Player player) {
		return player.getMainHandItem().is(ModItems.SALT_ON_A_STICK)
			|| player.getOffhandItem().is(ModItems.SALT_ON_A_STICK);
	}

	public static boolean isOwner(Goat goat, Player player) {
		UUID owner = GoatTaming.data(goat).getOwner();
		return owner != null && owner.equals(player.getUUID());
	}

	public static boolean canSaddle(Goat goat, Player player) {
		if (goat.isBaby() || goat.isVehicle() || isSaddled(goat)) {
			return false;
		}

		if (goat.level() instanceof ServerLevel) {
			return GoatTaming.isTamed(goat) && isOwner(goat, player);
		}

		return true;
	}

	public static void saddle(ServerLevel level, Goat goat, Player player, ItemStack saddleStack) {
		saddleStack.consume(1, player);
		setSaddled(goat, true);
		level.playSound(null, goat, SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 1.0F, 1.0F);
		log("SADDLE goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player)
			+ " remaining=" + saddleStack.getCount());
	}

	public static boolean canMount(Goat goat, Player player) {
		if (player.isSecondaryUseActive() || goat.isBaby() || goat.isVehicle() || !isSaddled(goat)) {
			return false;
		}

		if (goat.level() instanceof ServerLevel) {
			return GoatTaming.isTamed(goat) && isOwner(goat, player);
		}

		return true;
	}

	public static void mount(ServerLevel level, Goat goat, Player player) {
		if (!canMount(goat, player)) {
			return;
		}

		if (!player.startRiding(goat)) {
			log("MOUNT failed goat=" + GoatTaming.goatDesc(goat) + " player=" + GoatTaming.playerDesc(player));
			return;
		}

		onMount(level, goat, player);
	}

	/**
	 * Drops all ordinary goat activities when a rider takes over. The tamed state, owner and current tamed state
	 * are intentionally kept so they resume after the rider dismounts.
	 */
	private static void onMount(ServerLevel level, Goat goat, Player player) {
		long now = level.getGameTime();
		GoatForageData forage = GoatForage.data(goat);

		if (forage.isFighting()) {
			GoatForage.abortFight(level, goat, now, "mounted");
		}

		forage.clearForage();
		GoatClimb.cancel(level, goat, "mounted");

		GoatTamingData taming = GoatTaming.data(goat);
		taming.resetFollowTracking();
		taming.setFollowJumpInProgress(false);
		taming.setFollowJumpStart(null);
		taming.setFollowJumpStartUntil(0L);
		taming.clearWildLeash();

		Brain<?> brain = goat.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		brain.eraseMemory(MemoryModuleType.PATH);
		brain.eraseMemory(MemoryModuleType.RAM_TARGET);
		brain.useDefaultActivity();
		goat.getNavigation().stop();
		goat.getMoveControl().setWait();
		log("MOUNT goat=" + GoatTaming.goatDesc(goat) + " player=" + GoatTaming.playerDesc(player) + " tick=" + now);
	}

	public static @Nullable LivingEntity getControllingPassenger(Goat goat) {
		if (!isSaddled(goat)) {
			return null;
		}

		return getRider(goat);
	}

	public static Vec3 getRiddenInput(Goat goat, Player controller, Vec3 selfInput) {
		boolean charging = getChargeTicks(goat) > 0;

		if (!isSaddled(goat) || (!isHoldingControl(controller) && !charging)) {
			return Vec3.ZERO;
		}

		float forward = controller.zza;

		if (charging) {
			// The charge lurches forward even while space was only tapped and W is not held. It also keeps going
			// if the salt on a stick broke on the very use that started the charge.
			forward = Math.max(forward, 1.0F);
		}

		return new Vec3(controller.xxa * 0.5F, 0.0, forward);
	}

	public static float getRiddenSpeed(Goat goat) {
		double multiplier = JustGoatThingsConfig.rideSpeedMultiplier();

		if (getChargeTicks(goat) > 0) {
			multiplier *= JustGoatThingsConfig.rideChargeSpeedMultiplier();
		}

		return (float)(goat.getAttributeValue(Attributes.MOVEMENT_SPEED) * multiplier);
	}

	public static void tickRidden(Goat goat, Player controller) {
		// Vanilla LivingEntity.tickRidden is empty; a rideable animal has to turn to the rider itself.
		goat.setYRot(controller.getYRot());
		goat.setXRot(controller.getXRot() * 0.5F);
		goat.yRotO = goat.yBodyRot = goat.yHeadRot = goat.getYRot();
	}

	/**
	 * Server-side tick for charge timers and the charge ram. Called even when the goat is not ridden so the
	 * cooldown keeps running; any leftover charge is cancelled when the rider leaves.
	 */
	public static void tick(ServerLevel level, Goat goat) {
		GoatRidingData data = data(goat);
		int cooldown = getChargeCooldownTicks(goat);

		if (cooldown > 0) {
			setChargeCooldownTicks(goat, cooldown - 1);
		}

		if (!isRidden(goat)) {
			if (getChargeTicks(goat) != 0) {
				setChargeTicks(goat, 0);
			}

			data.setChargeRammed(false);
			return;
		}

		int chargeTicks = getChargeTicks(goat);

		if (chargeTicks <= 0) {
			data.setChargeRammed(false);
			return;
		}

		if (!data.isChargeRammed()) {
			Player rider = getRider(goat);

			if (rider != null && tryRam(level, goat, rider)) {
				data.setChargeRammed(true);
			}
		}

		setChargeTicks(goat, chargeTicks - 1);
	}

	public static boolean canCharge(Goat goat, @Nullable Player rider) {
		return rider != null
			&& isSaddled(goat)
			&& !goat.isBaby()
			&& goat.onGround()
			&& getRider(goat) == rider
			&& isHoldingControl(rider)
			&& GoatTaming.isTamed(goat)
			&& isOwner(goat, rider)
			&& !rider.isSpectator();
	}

	public static void startCharge(ServerLevel level, Goat goat, int jumpScale) {
		GoatRidingData data = data(goat);
		Player rider = getRider(goat);

		if (!canCharge(goat, rider)) {
			return;
		}

		if (getChargeCooldownTicks(goat) > 0 || getChargeTicks(goat) > 0) {
			return;
		}

		data.setChargeRammed(false);
		setChargeTicks(goat, JustGoatThingsConfig.rideChargeDurationTicks());
		setChargeCooldownTicks(goat, JustGoatThingsConfig.rideChargeCooldownTicks());
		damageControlItem(rider);
		level.playSound(null, goat, SoundEvents.GOAT_RAM_IMPACT, SoundSource.NEUTRAL, 0.6F, 0.8F);
		log("CHARGE goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(rider)
			+ " scale=" + jumpScale
			+ " duration=" + getChargeTicks(goat)
			+ " cooldown=" + getChargeCooldownTicks(goat));
	}

	private static void damageControlItem(Player player) {
		InteractionHand hand = player.getMainHandItem().is(ModItems.SALT_ON_A_STICK)
			? InteractionHand.MAIN_HAND
			: InteractionHand.OFF_HAND;
		ItemStack stack = player.getItemInHand(hand);

		if (stack.is(ModItems.SALT_ON_A_STICK)) {
			stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
		}
	}

	private static boolean tryRam(ServerLevel level, Goat goat, Player rider) {
		double radius = JustGoatThingsConfig.rideRamRadius();
		Vec3 look = goat.getLookAngle().multiply(1.0, 0.0, 1.0);

		if (look.lengthSqr() < 1.0E-4) {
			look = Vec3.directionFromRotation(0.0F, goat.getYRot()).multiply(1.0, 0.0, 1.0);
		}

		if (look.lengthSqr() < 1.0E-4) {
			return false;
		}

		look = look.normalize();
		Vec3 forward = look;
		AABB search = goat.getBoundingBox().inflate(radius, Math.max(1.0, radius * 0.5), radius);
		List<LivingEntity> candidates = level.getEntitiesOfClass(
			LivingEntity.class,
			search,
			target -> isValidRamTarget(goat, rider, target)
		);

		LivingEntity target = candidates.stream()
			.filter(candidate -> isInFrontOf(goat, candidate, forward, radius))
			.min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(goat)))
			.orElse(null);

		if (target == null) {
			return false;
		}

		float damage = (float)(goat.getAttributeValue(Attributes.ATTACK_DAMAGE)
			* JustGoatThingsConfig.rideRamDamageMultiplier());
		DamageSource hurtSource = level.damageSources().mobAttack(goat);
		boolean hurt = target.hurtServer(level, hurtSource, damage);

		if (hurt) {
			EnchantmentHelper.doPostAttackEffects(level, target, hurtSource);
		}

		DamageSource knockbackSource = level.damageSources().mobAttack(goat);
		float blocked = target.applyItemBlocking(level, knockbackSource, damage);
		float factor = blocked > 0.0F ? 0.5F : 1.0F;
		Vec3 direction = goat.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);

		if (direction.lengthSqr() < 1.0E-4) {
			direction = goat.getLookAngle().multiply(1.0, 0.0, 1.0);
		}

		double knockback = 0.0;

		if (direction.lengthSqr() > 1.0E-4) {
			direction = direction.normalize();
			// The server does not simulate client-authoritative vehicle travel, so use the configured charge speed as
			// the speed factor instead of the possibly stale server-side getSpeed().
			float speedFactor = Mth.clamp(getRiddenSpeed(goat) * 1.65F, 0.2F, 3.0F);
			knockback = factor * speedFactor * JustGoatThingsConfig.rideRamKnockback();
			target.knockback(knockback, direction.x, direction.z, knockbackSource, damage);
		}

		level.playSound(
			null,
			goat,
			goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_RAM_IMPACT : SoundEvents.GOAT_RAM_IMPACT,
			SoundSource.NEUTRAL,
			1.0F,
			1.0F
		);
		log("RAM goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(rider)
			+ " target=" + (target instanceof Goat other ? GoatTaming.goatDesc(other) : target.getName().getString())
			+ " hurt=" + hurt
			+ " damage=" + GoatTaming.fmt(damage)
			+ " knockback=" + GoatTaming.fmt(knockback)
			+ " tick=" + level.getGameTime());
		return true;
	}

	private static boolean isValidRamTarget(Goat goat, Player rider, LivingEntity target) {
		if (target == goat || target == rider || !target.isAlive() || target.isRemoved()) {
			return false;
		}

		if (target.level() != goat.level() || target.isSpectator() || target.isPassengerOfSameVehicle(goat)) {
			return false;
		}

		if (target instanceof Player player && player.isCreative()) {
			return false;
		}

		return !(target instanceof Goat other
			&& GoatTaming.isTamed(other)
			&& rider.getUUID().equals(GoatTaming.data(other).getOwner()));
	}

	private static boolean isInFrontOf(Goat goat, LivingEntity target, Vec3 forward, double radius) {
		Vec3 delta = target.position().subtract(goat.position()).multiply(1.0, 0.0, 1.0);

		if (delta.lengthSqr() > radius * radius) {
			return false;
		}

		if (delta.lengthSqr() < 1.0E-4) {
			return true;
		}

		return delta.normalize().dot(forward) >= 0.0;
	}

	public static int getChargeTicks(Goat goat) {
		return ((GoatRidingAccess)(Object)goat).jgt$getRideChargeTicks();
	}

	public static void setChargeTicks(Goat goat, int ticks) {
		((GoatRidingAccess)(Object)goat).jgt$setRideChargeTicks(Math.max(0, ticks));
	}

	public static int getChargeCooldownTicks(Goat goat) {
		return ((GoatRidingAccess)(Object)goat).jgt$getRideChargeCooldownTicks();
	}

	public static void setChargeCooldownTicks(Goat goat, int ticks) {
		((GoatRidingAccess)(Object)goat).jgt$setRideChargeCooldownTicks(Math.max(0, ticks));
	}

	public static void save(Goat goat, ValueOutput output) {
		output.putBoolean(SADDLED_TAG, isSaddled(goat));
	}

	public static void load(Goat goat, ValueInput input) {
		boolean saddled = input.getBooleanOr(SADDLED_TAG, false) && GoatTaming.isTamed(goat) && !goat.isBaby();
		setSaddled(goat, saddled);
		data(goat).resetTransient();
		setChargeTicks(goat, 0);
		setChargeCooldownTicks(goat, 0);
	}

	public static void dropSaddleOnDeath(Goat goat) {
		if (!(goat.level() instanceof ServerLevel level) || !isSaddled(goat)) {
			return;
		}

		setSaddled(goat, false);
		goat.spawnAtLocation(level, new ItemStack(ModItems.GOAT_SADDLE));
		log("DEATH saddle dropped goat=" + GoatTaming.goatDesc(goat));
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[ride] {}", message);
	}
}
