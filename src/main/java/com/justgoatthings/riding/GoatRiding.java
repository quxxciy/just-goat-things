package com.justgoatthings.riding;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.advancement.GoatActions;
import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageData;
import com.justgoatthings.horn.GoatHornCaps;
import com.justgoatthings.horn.GoatHorns;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingData;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.inventory.AbstractContainerMenu;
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
 * <p>Riding uses salt on a stick in either hand. Jumping uses the vanilla rideable-vehicle charge and runs on the
 * client (vehicle movement is client-authoritative in this version); the max height is derived from the configured
 * maximum. A ram is triggered by right-clicking with salt on a stick in the main hand, uses the main-hand item's
 * vanilla {@code ItemCooldown}, and is resolved as a directional collision on the server.</p>
 */
public final class GoatRiding {
	/** Empty activity used while a rider is in control, so no vanilla goat brain behavior runs. */
	public static final Activity ACTIVITY = new Activity("justgoatthings:riding");
	private static final String SADDLED_TAG = "Saddled";
	private static final String SADDLE_ITEM_TAG = "SaddleItem";
	private static final float MIN_JUMP_POWER = 0.42F;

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

	public static ItemStack getSaddleStack(Goat goat) {
		return data(goat).getSaddle();
	}

	/**
	 * Replaces the saddle item and keeps the synced saddle flag in step. Removing the saddle while a player is
	 * riding ends the ride and the current ram, so the goat cannot stay controllable without a saddle.
	 */
	public static void setSaddleStack(Goat goat, ItemStack stack) {
		ItemStack normalized = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		boolean wasSaddled = isSaddled(goat);
		data(goat).setSaddle(normalized);
		setSaddled(goat, !normalized.isEmpty());

		if (wasSaddled && normalized.isEmpty()) {
			if (goat.level() instanceof ServerLevel level) {
				setRamTicks(goat, 0);
				setHeadLowered(level, goat, false);
			}

			data(goat).resetTransient();

			if (!goat.getPassengers().isEmpty()) {
				goat.ejectPassengers();
			}
		}
	}

	public static GoatSaddleContainer saddleInventory(Goat goat) {
		return new GoatSaddleContainer(goat);
	}

	public static boolean canOpenInventory(Goat goat, Player player) {
		if (goat.isBaby() || player.isSpectator()) {
			return false;
		}

		if (goat.level() instanceof ServerLevel) {
			return GoatTaming.isTamed(goat) && isOwner(goat, player);
		}

		// The owner and tamed state are server-side NBT; let the client predict success and let the server decide.
		return true;
	}

	public static void openInventory(Goat goat, Player player) {
		if (!(player instanceof ServerPlayer serverPlayer) || !canOpenInventory(goat, player)) {
			return;
		}

		serverPlayer.openMenu(new ExtendedMenuProvider<Integer>() {
			@Override
			public Integer getScreenOpeningData(ServerPlayer player) {
				return goat.getId();
			}

			@Override
			public Component getDisplayName() {
				return goat.getDisplayName();
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
				return new GoatInventoryMenu(containerId, inventory, goat);
			}
		});
		log("INVENTORY open goat=" + GoatTaming.goatDesc(goat) + " player=" + GoatTaming.playerDesc(player));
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

	public static boolean isHoldingControlInMainHand(Player player) {
		return player.getMainHandItem().is(ModItems.SALT_ON_A_STICK);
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
		ItemStack placed = saddleStack.copyWithCount(1);
		saddleStack.consume(1, player);
		setSaddleStack(goat, placed);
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
		GoatAdvancements.award(player, GoatActions.MOUNT_SADDLED_GOAT);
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
		brain.setActiveActivityToFirstValid(List.of(ACTIVITY));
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
		boolean ramming = getRamTicks(goat) > 0;

		if (!isSaddled(goat) || (!isHoldingControl(controller) && !ramming)) {
			return Vec3.ZERO;
		}

		float forward = controller.zza;

		if (ramming) {
			// The ram keeps a short forward lunge even if W is not held. It also keeps going if the salt on a stick
			// broke on the very use that started the ram. The lunge input eases in and out with the speed boost.
			forward = Math.max(forward, ramEaseFactor(goat));
		}

		return new Vec3(controller.xxa * 0.5F, 0.0, forward);
	}

	public static float getRiddenSpeed(Goat goat) {
		double multiplier = JustGoatThingsConfig.rideSpeedMultiplier();

		if (getRamTicks(goat) > 0) {
			double ramMultiplier = JustGoatThingsConfig.rideRamSpeedMultiplier();
			multiplier *= 1.0 + (ramMultiplier - 1.0) * ramEaseFactor(goat);
		}

		return (float)(goat.getAttributeValue(Attributes.MOVEMENT_SPEED) * multiplier);
	}

	/**
	 * Smoothstep factor for the ram speed/input. It is 0 at the first tick, reaches 1 in the middle and falls back
	 * to 0 at the last tick of {@code rideRamDurationTicks}; values are clamped so the configured duration always
	 * has a stable plateau when ease ticks are small enough.
	 */
	private static float ramEaseFactor(Goat goat) {
		int remaining = getRamTicks(goat);
		int duration = JustGoatThingsConfig.rideRamDurationTicks();

		if (remaining <= 0 || duration <= 0) {
			return 1.0F;
		}

		int easeTicks = Math.min(JustGoatThingsConfig.rideRamEaseTicks(), duration / 2);

		if (easeTicks <= 0) {
			return 1.0F;
		}

		int elapsed = duration - remaining;
		float easeIn = Mth.clamp(elapsed / (float)easeTicks, 0.0F, 1.0F);
		float easeOut = Mth.clamp((remaining - 1) / (float)easeTicks, 0.0F, 1.0F);
		float t = Math.min(easeIn, easeOut);
		return t * t * (3.0F - 2.0F * t);
	}

	public static void tickRidden(Goat goat, Player controller) {
		// Vanilla LivingEntity.tickRidden is empty; a rideable animal has to turn to the rider itself. The camera
		// yaw is the movement direction, but the head must not copy the camera pitch/yaw rigidly: keep the body
		// aligned with the rider, keep the head level, and use the goat's own clamped head yaw relative to the body.
		goat.setYRot(controller.getYRot());
		goat.setXRot(0.0F);
		goat.yRotO = goat.yBodyRot = goat.getYRot();
		goat.setYHeadRot(goat.getYRot());
		goat.yHeadRotO = goat.yHeadRot;
	}

	/**
	 * Vanilla rideable-vehicle callback. It runs on the client while releasing Space. The charge length is already
	 * encoded in {@code amount}; the max jump height is the configured value (capped to 10 blocks by validation).
	 */
	public static void onPlayerJump(Goat goat, int amount) {
		if (!isSaddled(goat) || !isRidden(goat) || !goat.onGround()) {
			return;
		}

		Player rider = getRider(goat);

		if (rider == null || !isHoldingControl(rider)) {
			return;
		}

		float scale = jumpScale(amount);
		float normalized = Mth.clamp((scale - 0.4F) / 0.6F, 0.0F, 1.0F);
		float maxPower = Math.max(MIN_JUMP_POWER, jumpPowerForHeight(JustGoatThingsConfig.rideJumpMaxHeight()));
		float power = Mth.lerp(normalized, MIN_JUMP_POWER, maxPower);
		Vec3 motion = goat.getDeltaMovement();
		goat.setDeltaMovement(motion.x, Math.max(motion.y, power), motion.z);
	}

	private static float jumpScale(int amount) {
		return amount >= 90 ? 1.0F : 0.4F + 0.4F * amount / 90.0F;
	}

	/**
	 * Inverts the discrete air movement (gravity 0.08, vertical drag 0.98) so the configured maximum height is
	 * respected regardless of the goat's jump-strength attribute or temporary jump boosts.
	 */
	private static float jumpPowerForHeight(double targetHeight) {
		double low = 0.0;
		double high = 4.0;

		for (int iteration = 0; iteration < 32; iteration++) {
			double mid = (low + high) / 2.0;

			if (simulateJumpHeight(mid) < targetHeight) {
				low = mid;
			} else {
				high = mid;
			}
		}

		return (float)((low + high) / 2.0);
	}

	private static double simulateJumpHeight(double power) {
		double velocity = power;
		double height = 0.0;
		double maxHeight = 0.0;

		for (int tick = 0; tick < 200; tick++) {
			height += velocity;
			maxHeight = Math.max(maxHeight, height);
			velocity = (velocity - 0.08) * 0.98;

			if (velocity <= 0.0 && height <= 0.0) {
				break;
			}
		}

		return maxHeight;
	}

	/**
	 * Server-side tick for the active ram. It runs for ridden goats even though they are client-authoritative:
	 * {@code isEffectiveAi} is forced true for them so {@code customServerAiStep} still reaches this method.
	 */
	public static void tick(ServerLevel level, Goat goat) {
		GoatRidingData data = data(goat);

		if (!isRidden(goat)) {
			if (getRamTicks(goat) != 0) {
				setRamTicks(goat, 0);
			}

			setHeadLowered(level, goat, false);
			data.setRammed(false);
			data.setLastRamPosition(null);
			return;
		}

		int ramTicks = getRamTicks(goat);

		if (ramTicks <= 0) {
			setHeadLowered(level, goat, false);
			data.setRammed(false);
			data.setLastRamPosition(null);
			return;
		}

		Player rider = getRider(goat);

		if (rider != null && !data.isRammed() && tryRam(level, goat, rider)) {
			data.setRammed(true);
		}

		data.setLastRamPosition(goat.position());

		if (getRamTicks(goat) > 0) {
			setRamTicks(goat, getRamTicks(goat) - 1);
		}

		if (getRamTicks(goat) <= 0) {
			setHeadLowered(level, goat, false);
		}
	}

	/**
	 * Stops any active ram and resets the vanilla head-lowering animation. Called when another reaction takes over
	 * (for example startle) or when the saddle is removed.
	 */
	public static void cancel(ServerLevel level, Goat goat) {
		setRamTicks(goat, 0);
		setHeadLowered(level, goat, false);
		data(goat).resetTransient();
	}

	private static void setHeadLowered(ServerLevel level, Goat goat, boolean lowered) {
		GoatRidingData data = data(goat);

		if (data.isHeadLowered() == lowered) {
			return;
		}

		data.setHeadLowered(lowered);
		level.broadcastEntityEvent(goat, (byte)(lowered ? 58 : 59));
	}

	public static boolean canRam(Goat goat, @Nullable Player rider) {
		return rider != null
			&& isSaddled(goat)
			&& !goat.isBaby()
			&& goat.onGround()
			&& getRider(goat) == rider
			&& isHoldingControlInMainHand(rider)
			&& GoatTaming.isTamed(goat)
			&& GoatTaming.hornCount(goat) > 0
			&& isOwner(goat, rider)
			&& !rider.isSpectator();
	}

	/**
	 * Starts a ram from a main-hand item use. The caller is the salt-on-a-stick item; the item cooldown is on that
	 * stack, so the cooldown overlay is rendered by vanilla on the rod slot.
	 */
	public static boolean startRam(ServerLevel level, Goat goat, Player player, ItemStack stack) {
		GoatRidingData data = data(goat);

		if (!canRam(goat, player)) {
			return false;
		}

		if (getRamTicks(goat) > 0 || player.getCooldowns().isOnCooldown(stack)) {
			return false;
		}

		data.setRammed(false);
		data.setLastRamPosition(goat.position());
		setRamTicks(goat, JustGoatThingsConfig.rideRamDurationTicks());
		setHeadLowered(level, goat, true);
		player.getCooldowns().addCooldown(stack, JustGoatThingsConfig.rideRamCooldownTicks());
		damageRamItem(level, player, stack);
		level.playSound(null, goat, SoundEvents.GOAT_PREPARE_RAM, SoundSource.NEUTRAL, 0.7F, 0.9F);
		log("RAM start goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player)
			+ " duration=" + getRamTicks(goat)
			+ " cooldown=" + JustGoatThingsConfig.rideRamCooldownTicks());
		return true;
	}

	private static void damageRamItem(ServerLevel level, Player player, ItemStack stack) {
		if (player.hasInfiniteMaterials()) {
			// Creative normally does not damage items, but a ram must always consume one point of the rod.
			stack.hurtAndBreak(
				1,
				level,
				null,
				broken -> player.onEquippedItemBroken(broken, EquipmentSlot.MAINHAND)
			);
		} else {
			stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
		}
	}

	private static boolean tryRam(ServerLevel level, Goat goat, Player rider) {
		Vec3 forward = horizontalForward(goat);

		if (forward == null) {
			return false;
		}

		GoatRidingData data = data(goat);
		Vec3 last = data.getLastRamPosition();
		Vec3 movement = last == null ? Vec3.ZERO : goat.position().subtract(last);
		Vec3 movementDirection = movement.multiply(1.0, 0.0, 1.0);
		Vec3 ramDirection = movementDirection.lengthSqr() > 1.0E-4
			? movementDirection.normalize()
			: forward;

		// The player picks the target by riding into it. The swept box only catches fast movement and network lag,
		// it does not search a radius or choose an entity the goat did not physically reach.
		AABB sweep = goat.getBoundingBox().expandTowards(movement).inflate(0.15);
		List<LivingEntity> candidates = level.getEntitiesOfClass(
			LivingEntity.class,
			sweep,
			target -> isValidRamTarget(goat, rider, target)
		);

		LivingEntity target = candidates.stream()
			.filter(candidate -> isInFrontOf(goat, candidate, ramDirection))
			.min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(goat)))
			.orElse(null);

		if (target == null) {
			return trySnapHorn(level, goat, ramDirection);
		}

		float baseDamage = (float)(goat.getAttributeValue(Attributes.ATTACK_DAMAGE)
			* JustGoatThingsConfig.rideRamDamageMultiplier());
		float damage = GoatHorns.ramDamage(goat, baseDamage, true);
		// The goat is the physical attacker (direct entity), but the rider is the responsible entity. Mobs therefore
		// retaliate against the player instead of the goat they were rammed by.
		DamageSource ramSource = level.damageSources().source(DamageTypes.MOB_ATTACK, goat, rider);
		// Record the mark before damage: a lethal hit fires AFTER_DEATH from inside hurtServer.
		GoatAdvancements.onGoatRamHit(level, goat, target);
		boolean hurt = target.hurtServer(level, ramSource, damage);

		if (hurt) {
			EnchantmentHelper.doPostAttackEffects(level, target, ramSource);
		}

		// Capped goats deal zero damage, but the hit still counts for sharpness wear and the wild caps drop roll.
		if (hurt || GoatHornCaps.isCapped(goat)) {
			GoatHorns.onSuccessfulRam(goat, "ride", damage);
		}

		float blocked = target.applyItemBlocking(level, ramSource, damage);
		float factor = blocked > 0.0F ? 0.5F : 1.0F;
		Vec3 direction = goat.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);

		if (direction.lengthSqr() < 1.0E-4) {
			direction = ramDirection;
		}

		double knockback = 0.0;

		if (direction.lengthSqr() > 1.0E-4) {
			direction = direction.normalize();
			// The server does not simulate client-authoritative vehicle travel, so use the configured ram speed as
			// the speed factor instead of the possibly stale server-side getSpeed().
			float speedFactor = Mth.clamp(getRiddenSpeed(goat) * 1.65F, 0.2F, 3.0F);
			knockback = factor * speedFactor * JustGoatThingsConfig.rideRamKnockback();
			target.knockback(knockback, direction.x, direction.z, ramSource, damage);
		}

		level.playSound(
			null,
			goat,
			goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_RAM_IMPACT : SoundEvents.GOAT_RAM_IMPACT,
			SoundSource.NEUTRAL,
			1.0F,
			1.0F
		);
		setHeadLowered(level, goat, false);
		log("RAM hit goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(rider)
			+ " target=" + (target instanceof Goat other ? GoatTaming.goatDesc(other) : target.getName().getString())
			+ " hurt=" + hurt
			+ " damage=" + GoatTaming.fmt(damage)
			+ " knockback=" + GoatTaming.fmt(knockback)
			+ " tick=" + level.getGameTime());
		return true;
	}

	private static boolean trySnapHorn(ServerLevel level, Goat goat, Vec3 forward) {
		BlockPos facing = BlockPos.containing(goat.position().add(forward.scale(1.0)));

		if (!level.getBlockState(facing).is(BlockTags.SNAPS_GOAT_HORN)
			&& !level.getBlockState(facing.above()).is(BlockTags.SNAPS_GOAT_HORN)) {
			return false;
		}

		level.playSound(
			null,
			goat,
			goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_RAM_IMPACT : SoundEvents.GOAT_RAM_IMPACT,
			SoundSource.NEUTRAL,
			1.0F,
			1.0F
		);
		boolean dropped = goat.dropHorn();

		if (dropped) {
			level.playSound(null, goat, SoundEvents.GOAT_HORN_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
		}

		setRamTicks(goat, 0);
		setHeadLowered(level, goat, false);
		log("HORN SNAP goat=" + GoatTaming.goatDesc(goat)
			+ " block=" + facing.toShortString()
			+ " dropped=" + dropped);
		return true;
	}

	private static @Nullable Vec3 horizontalForward(Goat goat) {
		Vec3 forward = Vec3.directionFromRotation(0.0F, goat.getYRot()).multiply(1.0, 0.0, 1.0);
		return forward.lengthSqr() < 1.0E-4 ? null : forward.normalize();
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

	private static boolean isInFrontOf(Goat goat, LivingEntity target, Vec3 forward) {
		Vec3 delta = target.position().subtract(goat.position()).multiply(1.0, 0.0, 1.0);

		if (delta.lengthSqr() < 1.0E-4) {
			return true;
		}

		return delta.normalize().dot(forward) >= 0.0;
	}

	public static int getRamTicks(Goat goat) {
		return ((GoatRidingAccess)(Object)goat).jgt$getRideRamTicks();
	}

	public static void setRamTicks(Goat goat, int ticks) {
		((GoatRidingAccess)(Object)goat).jgt$setRideRamTicks(Math.max(0, ticks));
	}

	public static void save(Goat goat, ValueOutput output) {
		ItemStack saddle = data(goat).getSaddle();
		output.putBoolean(SADDLED_TAG, isSaddled(goat));

		if (!saddle.isEmpty()) {
			output.store(SADDLE_ITEM_TAG, ItemStack.CODEC, saddle);
		}
	}

	public static void load(Goat goat, ValueInput input) {
		ItemStack saddle = input.read(SADDLE_ITEM_TAG, ItemStack.CODEC).orElse(ItemStack.EMPTY);
		boolean oldSaddled = input.getBooleanOr(SADDLED_TAG, false);

		// Old saves only had the Saddled flag. Convert it to a real saddle item in the new slot.
		if (saddle.isEmpty() && oldSaddled) {
			saddle = new ItemStack(ModItems.GOAT_SADDLE);
		}

		if (!saddle.is(ModItems.GOAT_SADDLE)) {
			saddle = ItemStack.EMPTY;
		}

		if (!GoatTaming.isTamed(goat) || goat.isBaby()) {
			saddle = ItemStack.EMPTY;
		}

		data(goat).setSaddle(saddle);
		setSaddled(goat, !saddle.isEmpty());
		data(goat).resetTransient();
		setRamTicks(goat, 0);
	}

	public static void dropSaddleOnDeath(Goat goat) {
		if (!(goat.level() instanceof ServerLevel level)) {
			return;
		}

		ItemStack saddle = data(goat).getSaddle();
		boolean saddled = isSaddled(goat) || !saddle.isEmpty();

		if (!saddled) {
			return;
		}

		cancel(level, goat);
		data(goat).setSaddle(ItemStack.EMPTY);
		setSaddled(goat, false);
		ItemStack dropped = saddle.isEmpty() ? new ItemStack(ModItems.GOAT_SADDLE) : saddle;
		goat.spawnAtLocation(level, dropped);
		log("DEATH saddle dropped goat=" + GoatTaming.goatDesc(goat));
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[ride] {}", message);
	}
}
