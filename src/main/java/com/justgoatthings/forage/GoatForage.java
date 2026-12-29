package com.justgoatthings.forage;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.block.RockSaltBlock;
import com.justgoatthings.block.RockSaltBlockEntity;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.schedule.Activity;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Stage 3: wild and wandering tamed goats seek salt-bearing blocks, lick them and sometimes fight over them.
 *
 * <p>Ordinary licking consumes rock salt stages (calcite stays untouched), but never touches taming state or
 * {@code taming_used}. Taming still happens only through the taming activity. A separate fight activity uses a custom
 * ram implementation with vanilla numbers so the vanilla goat ram target conditions (which exclude goats) stay untouched.</p>
 */
public final class GoatForage {
	public static final Activity FORAGE_ACTIVITY = new Activity("justgoatthings:foraging");
	public static final Activity FIGHT_ACTIVITY = new Activity("justgoatthings:fighting");

	private GoatForage() {
	}

	public static GoatForageData data(Goat goat) {
		return ((GoatForageAccess)(Object)goat).jgt$getForageData();
	}

	public static boolean hasForageTarget(Goat goat) {
		return data(goat).getForageBlock() != null;
	}

	public static boolean isFighting(Goat goat) {
		return data(goat).isFighting();
	}

	/**
	 * Wild and wandering tamed goats spend most of their time actively seeking salt/calcite.
	 * A short relax window lets vanilla wandering/long jumps happen occasionally.
	 */
	public static boolean isSeeking(Goat goat, long now) {
		int seek = JustGoatThingsConfig.forageSeekDurationTicks();
		int relax = JustGoatThingsConfig.forageRelaxDurationTicks();

		if (relax <= 0) {
			return true;
		}

		long cycle = (long)seek + relax;
		long offset = Math.floorMod((long)goat.getId() * 137L, cycle);
		return Math.floorMod(now + offset, cycle) < seek;
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatForageData data = data(goat);
		long now = level.getGameTime();

		if (GoatTaming.isTamingActive(goat)) {
			if (data.isFighting()) {
				finishFight(level, goat, "taming started", now);
			}

			data.clearForage();
			return;
		}

		if (data.isFighting()) {
			tickFight(level, goat, data, now);
			return;
		}

		if (!canForage(goat, data, now)) {
			data.clearForage();
			return;
		}

		BlockPos target = data.getForageBlock();

		if (target != null && !isValidTarget(level, goat, data, target, now)) {
			data.clearForage();
			target = null;
		}

		if (target == null && now >= data.getNextForageSearchTick()) {
			int interval = JustGoatThingsConfig.forageSearchIntervalTicks();
			data.setNextForageSearchTick(now + interval + Math.floorMod(goat.getId(), interval));
			BlockPos found = findNearestTarget(level, goat, data, now);

			if (found != null) {
				data.startForage(found);
				target = found;
				log("FORAGE target goat=" + GoatTaming.goatDesc(goat)
					+ " block=" + found.toShortString()
					+ " dist=" + GoatTaming.fmt(Math.sqrt(goat.distanceToSqr(Vec3.atCenterOf(found)))));
			}
		}

		if (target != null) {
			tickContestedFight(level, goat, data, target, now);
		} else {
			tickRandomFight(level, goat, data, now);
		}
	}

	private static boolean canForage(Goat goat, GoatForageData data, long now) {
		if (goat.isPassenger()) {
			return false;
		}

		if (goat.getLeashHolder() instanceof LeashFenceKnotEntity) {
			return false;
		}

		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			return false;
		}

		if (now < GoatTaming.data(goat).getOffendedUntil()) {
			return false;
		}

		if (GoatTaming.isTamed(goat)) {
			int tamedState = GoatTaming.data(goat).getTamedState();
			return tamedState == GoatTamingData.TAMED_STATE_WANDER
				|| tamedState == GoatTamingData.TAMED_STATE_CLIMB_WANDER;
		}

		return true;
	}

	private static BlockPos findNearestTarget(ServerLevel level, Goat goat, GoatForageData data, long now) {
		double radius = JustGoatThingsConfig.forageSearchRadius();
		int horizontal = Mth.ceil(radius);
		int vertical = JustGoatThingsConfig.forageSearchVerticalRadius();
		BlockPos center = goat.blockPosition();
		BlockPos min = center.offset(-horizontal, -vertical, -horizontal);
		BlockPos max = center.offset(horizontal, vertical, horizontal);
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;

		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			if (!level.hasChunkAt(pos)) {
				continue;
			}

			double distance = goat.distanceToSqr(Vec3.atCenterOf(pos));

			if (distance > radius * radius || distance >= bestDistance) {
				continue;
			}

			BlockState state = level.getBlockState(pos);

			if (!state.is(Blocks.CALCITE) && !state.is(ModBlocks.DEPLETED_CALCITE) && !state.is(ModBlocks.ROCK_SALT)) {
				continue;
			}

			if (!isValidTarget(level, goat, data, pos, now)) {
				continue;
			}

			best = pos.immutable();
			bestDistance = distance;
		}

		return best;
	}

	public static boolean isValidTarget(ServerLevel level, Goat goat, GoatForageData data, BlockPos pos, long now) {
		if (!level.isLoaded(pos)) {
			return false;
		}

		if (data.isBlockOnCooldown(pos, now)) {
			return false;
		}

		BlockState state = level.getBlockState(pos);

		if (state.is(Blocks.CALCITE) || state.is(ModBlocks.DEPLETED_CALCITE)) {
			return isAccessible(level, pos);
		}

		if (!state.is(ModBlocks.ROCK_SALT)) {
			return false;
		}

		if (state.getValue(RockSaltBlock.STAGE) <= 0) {
			return false;
		}

		if (level.getBlockEntity(pos) instanceof RockSaltBlockEntity rockSalt
			&& rockSalt.getTamingSessionId() != null) {
			// An active taming session belongs to a player-placed block; ordinary licking must not consume it.
			return false;
		}

		return isAccessible(level, pos);
	}

	/**
	 * A block is accessible when it is at the surface or covered only by snow/snow layers. Goats clear that snow
	 * themselves before licking; solid blocks above make the target unreachable for them.
	 */
	public static boolean isAccessible(ServerLevel level, BlockPos pos) {
		int maxSnowDepth = JustGoatThingsConfig.forageMaxSnowDepth();
		BlockPos above = pos.above();

		for (int depth = 0; depth < maxSnowDepth; depth++) {
			BlockState state = level.getBlockState(above);

			if (state.isAir()) {
				return true;
			}

			if (!isSnow(state)) {
				return false;
			}

			above = above.above();
		}

		return level.getBlockState(above).isAir();
	}

	public static boolean isSnow(BlockState state) {
		return state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK);
	}

	/**
	 * Finds a walkable cell from which the goat can lick the target. Targets under snow are approached from the top
	 * of the snow stack first; the snow is cleared when the goat gets close.
	 */
	public static @Nullable BlockPos findApproachPos(ServerLevel level, Goat goat, BlockPos target) {
		BlockPos snowTop = topSnow(level, target);

		if (snowTop != null) {
			BlockPos candidate = level.getBlockState(snowTop).is(Blocks.SNOW) ? snowTop : snowTop.above();

			if (isApproachCell(level, goat, candidate, target)) {
				return candidate;
			}
		}

		BlockPos above = target.above();

		if (isApproachCell(level, goat, above, target)) {
			return above;
		}

		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;

		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos candidate = target.relative(direction);

			if (!isApproachCell(level, goat, candidate, target)) {
				continue;
			}

			double distance = candidate.distSqr(goat.blockPosition());

			if (distance < bestDistance) {
				bestDistance = distance;
				best = candidate;
			}
		}

		return best;
	}

	private static boolean isApproachCell(ServerLevel level, Goat goat, BlockPos candidate, BlockPos target) {
		if (candidate.equals(target)) {
			return false;
		}

		if (candidate.equals(target.above()) && isSnow(level.getBlockState(candidate))) {
			return true;
		}

		return goat.getNavigation().isStableDestination(candidate);
	}

	public static @Nullable BlockPos topSnow(ServerLevel level, BlockPos target) {
		int maxSnowDepth = JustGoatThingsConfig.forageMaxSnowDepth();
		BlockPos cursor = target.above();
		BlockPos top = null;

		for (int depth = 0; depth < maxSnowDepth; depth++) {
			BlockState state = level.getBlockState(cursor);

			if (!isSnow(state)) {
				break;
			}

			top = cursor;
			cursor = cursor.above();
		}

		return top;
	}

	/**
	 * The cell where the goat must stand to dig the snow above the target from above. For a snow layer
	 * that is the layer cell itself; for a full snow block it is the cell on top of the block.
	 */
	public static @Nullable BlockPos snowStandingPos(ServerLevel level, BlockPos target) {
		BlockPos top = topSnow(level, target);

		if (top == null) {
			return null;
		}

		return level.getBlockState(top).is(Blocks.SNOW) ? top : top.above();
	}

	public static boolean hasSnowAbove(ServerLevel level, BlockPos pos) {
		return isSnow(level.getBlockState(pos.above()));
	}

	/**
	 * Removes exactly one snow block/layer. The caller must make sure the goat is standing on that snow,
	 * so digging happens under the goat rather than from a distance.
	 */
	public static boolean clearSnowBlock(ServerLevel level, Goat goat, BlockPos snowPos, long now) {
		if (!isSnow(level.getBlockState(snowPos))) {
			return false;
		}

		if (level.destroyBlock(snowPos, true, goat, 3)) {
			log("SNOW dig goat=" + GoatTaming.goatDesc(goat)
				+ " block=" + snowPos.toShortString()
				+ " tick=" + now);
			return true;
		}

		return false;
	}

	/**
	 * Performs one ordinary lick. Rock salt loses one stage; calcite/depleted calcite stay unchanged.
	 * Never modifies taming state or taming_used.
	 */
	public static boolean tryLick(ServerLevel level, Goat goat, BlockPos pos, long now) {
		GoatForageData data = data(goat);

		if (!isValidTarget(level, goat, data, pos, now)) {
			data.clearForage();
			return false;
		}

		if (hasSnowAbove(level, pos)) {
			return false;
		}

		if (now < data.getNextForageLickTick()) {
			return false;
		}

		BlockState state = level.getBlockState(pos);

		if (state.is(ModBlocks.ROCK_SALT)) {
			int stage = state.getValue(RockSaltBlock.STAGE);

			if (stage <= 0) {
				data.clearForage();
				return false;
			}

			int nextStage = stage - 1;
			level.setBlock(pos, state.setValue(RockSaltBlock.STAGE, nextStage), 3);

			if (nextStage == 0 && level.getBlockEntity(pos) instanceof RockSaltBlockEntity rockSalt) {
				rockSalt.startStoneTimer(now);
			}

			log("LICK rock_salt goat=" + GoatTaming.goatDesc(goat)
				+ " block=" + pos.toShortString()
				+ " stage=" + stage + "->" + nextStage);

			if (nextStage <= 0) {
				data.clearForage();
			}
		} else {
			log("LICK calcite goat=" + GoatTaming.goatDesc(goat)
				+ " block=" + pos.toShortString());
		}

		playLickSound(level, pos, goat);
		data.setNextForageLickTick(now + JustGoatThingsConfig.forageLickIntervalTicks());
		data.incrementForageLicksThisVisit();

		if (data.getForageLicksThisVisit() >= JustGoatThingsConfig.forageLicksPerVisit()) {
			data.cooldownBlock(pos, now + JustGoatThingsConfig.forageVisitCooldownTicks());
			data.clearForage();
		}

		return true;
	}

	private static void tickContestedFight(ServerLevel level, Goat goat, GoatForageData data, BlockPos target, long now) {
		if (now < data.getNextConflictCheckTick()) {
			return;
		}

		int interval = JustGoatThingsConfig.conflictCheckIntervalTicks();
		data.setNextConflictCheckTick(now + interval + Math.floorMod(goat.getId(), interval));

		BlockState targetState = level.getBlockState(target);
		double fightChance;
		String reason;

		if (targetState.is(ModBlocks.ROCK_SALT)) {
			fightChance = JustGoatThingsConfig.conflictFightChance();
			reason = "salt contest";
		} else if (targetState.is(Blocks.CALCITE) || targetState.is(ModBlocks.DEPLETED_CALCITE)) {
			fightChance = JustGoatThingsConfig.calciteConflictFightChance();
			reason = "calcite contest";
		} else {
			return;
		}

		if (GoatTaming.isTamed(goat) || goat.isBaby()) {
			return;
		}

		if (!canStartFight(goat, data, now)) {
			return;
		}

		if (level.getRandom().nextDouble() >= fightChance) {
			return;
		}

		Goat rival = findContestedRival(level, goat, data, target, now);

		if (rival == null) {
			return;
		}

		// Both goats run this check independently; only the lower entity id starts the pair.
		if (goat.getId() > rival.getId()) {
			return;
		}

		startFight(level, goat, rival, now, JustGoatThingsConfig.conflictFightCooldownTicks(), reason);
	}

	private static @Nullable Goat findContestedRival(
		ServerLevel level,
		Goat goat,
		GoatForageData data,
		BlockPos target,
		long now
	) {
		double radius = JustGoatThingsConfig.forageSearchRadius();
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			new AABB(target).inflate(radius),
			other -> {
				if (other == goat || other.isBaby() || GoatTaming.isTamed(other)) {
					return false;
				}

				GoatForageData otherData = data(other);

				if (!target.equals(otherData.getForageBlock())) {
					return false;
				}

				return canStartFight(other, otherData, now);
			}
		);

		Goat nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Goat other : goats) {
			double distance = other.distanceToSqr(goat);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = other;
			}
		}

		return nearest;
	}

	private static void tickRandomFight(ServerLevel level, Goat goat, GoatForageData data, long now) {
		if (now < data.getNextRandomFightCheckTick()) {
			return;
		}

		int interval = JustGoatThingsConfig.randomFightCheckIntervalTicks();
		data.setNextRandomFightCheckTick(now + interval + Math.floorMod(goat.getId(), interval));

		if (!canStartFight(goat, data, now)) {
			return;
		}

		if (level.getRandom().nextDouble() >= JustGoatThingsConfig.randomFightChance()) {
			return;
		}

		Goat rival = findRandomOpponent(level, goat, now);

		if (rival != null) {
			startFight(level, goat, rival, now, JustGoatThingsConfig.randomFightCooldownTicks(), "random");
		}
	}

	private static @Nullable Goat findRandomOpponent(ServerLevel level, Goat goat, long now) {
		double radius = JustGoatThingsConfig.randomFightRadius();
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			goat.getBoundingBox().inflate(radius),
			other -> {
				if (other == goat || other.distanceToSqr(goat) > radius * radius) {
					return false;
				}

				GoatForageData otherData = data(other);

				if (otherData.getForageBlock() != null) {
					return false;
				}

				if (!canStartFight(other, otherData, now)) {
					return false;
				}

				return !sameOwnerTamedPair(goat, other);
			}
		);

		Goat nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Goat other : goats) {
			double distance = other.distanceToSqr(goat);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = other;
			}
		}

		return nearest;
	}

	private static void startFight(
		ServerLevel level,
		Goat goat,
		Goat rival,
		long now,
		int cooldownTicks,
		String reason
	) {
		GoatForageData data = data(goat);
		GoatForageData otherData = data(rival);
		data.clearForage();
		otherData.clearForage();
		data.startFight(rival.getUUID(), now + JustGoatThingsConfig.fightDurationTicks(), now, cooldownTicks);
		otherData.startFight(goat.getUUID(), now + JustGoatThingsConfig.fightDurationTicks(), now, cooldownTicks);
		clearFightBrain(level, goat);
		clearFightBrain(level, rival);
		log("FIGHT start goat=" + GoatTaming.goatDesc(goat)
			+ " rival=" + GoatTaming.goatDesc(rival)
			+ " reason=\"" + reason + "\""
			+ " duration=" + JustGoatThingsConfig.fightDurationTicks()
			+ " cooldown=" + cooldownTicks);
	}

	private static void tickFight(ServerLevel level, Goat goat, GoatForageData data, long now) {
		UUID rivalId = data.getFightRival();

		if (rivalId == null) {
			return;
		}

		Entity entity = level.getEntity(rivalId);
		Goat rival = entity instanceof Goat other ? other : null;

		if (rival == null || !rival.isAlive() || rival.isRemoved()) {
			finishFight(level, goat, "rival gone", now);
			return;
		}

		GoatForageData otherData = data(rival);

		if (!goat.getUUID().equals(otherData.getFightRival())) {
			finishFight(level, goat, "rival state mismatch", now);
			return;
		}

		if (now >= data.getFightUntil()) {
			finishFight(level, goat, "timeout", now);
			return;
		}

		double breakDistance = JustGoatThingsConfig.fightBreakDistance();

		if (goat.distanceToSqr(rival) > breakDistance * breakDistance) {
			finishFight(level, goat, "too far", now);
			return;
		}

		if (!canContinueFight(goat, data, now) || !canContinueFight(rival, otherData, now)) {
			finishFight(level, goat, "conditions", now);
			return;
		}
	}

	public static void abortFight(ServerLevel level, Goat goat, long now, String reason) {
		finishFight(level, goat, reason, now);
	}

	private static void finishFight(ServerLevel level, Goat goat, String reason, long now) {
		GoatForageData data = data(goat);
		UUID rivalId = data.getFightRival();

		if (rivalId == null) {
			return;
		}

		int cooldownTicks = data.getFightCooldownTicks();
		data.clearFight();
		data.setFightCooldownUntil(Math.max(data.getFightCooldownUntil(), now + cooldownTicks));
		clearFightBrain(level, goat);

		if (level.getEntity(rivalId) instanceof Goat rival) {
			GoatForageData otherData = data(rival);

			if (goat.getUUID().equals(otherData.getFightRival())) {
				int otherCooldown = otherData.getFightCooldownTicks();
				otherData.clearFight();
				otherData.setFightCooldownUntil(Math.max(otherData.getFightCooldownUntil(), now + otherCooldown));
				clearFightBrain(level, rival);
			}
		}

		log("FIGHT end goat=" + GoatTaming.goatDesc(goat) + " reason=\"" + reason + "\"");
	}

	private static void clearFightBrain(ServerLevel level, Goat goat) {
		Brain<?> brain = goat.getBrain();
		brain.eraseMemory(MemoryModuleType.RAM_TARGET);
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		goat.getNavigation().stop();
		level.broadcastEntityEvent(goat, (byte)59);
	}

	private static boolean canStartFight(Goat goat, GoatForageData data, long now) {
		if (data.isFighting()) {
			return false;
		}

		if (now < data.getFightCooldownUntil()) {
			return false;
		}

		return canContinueFight(goat, data, now);
	}

	private static boolean canContinueFight(Goat goat, GoatForageData data, long now) {
		if (goat.isBaby() || !goat.isAlive() || goat.isRemoved() || goat.isPassenger()) {
			return false;
		}

		if (goat.getLeashHolder() instanceof LeashFenceKnotEntity) {
			return false;
		}

		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			return false;
		}

		if (GoatTaming.isTamingActive(goat)) {
			return false;
		}

		if (now < GoatTaming.data(goat).getOffendedUntil()) {
			return false;
		}

		if (GoatTaming.isTamed(goat)) {
			int tamedState = GoatTaming.data(goat).getTamedState();

			if (tamedState != GoatTamingData.TAMED_STATE_WANDER
				&& tamedState != GoatTamingData.TAMED_STATE_CLIMB_WANDER) {
				return false;
			}

			return GoatTaming.hornCount(goat) >= 2;
		}

		return true;
	}

	private static boolean sameOwnerTamedPair(Goat a, Goat b) {
		GoatTamingData first = GoatTaming.data(a);
		GoatTamingData second = GoatTaming.data(b);
		return first.isTamed()
			&& second.isTamed()
			&& first.getOwner() != null
			&& first.getOwner().equals(second.getOwner());
	}

	public static boolean canFight(Goat goat) {
		return !goat.isBaby()
			&& !GoatTaming.isTamingActive(goat)
			&& (!GoatTaming.isTamed(goat) || GoatTaming.hornCount(goat) >= 2);
	}

	/**
	 * Approximate vanilla ram hit (damage, blocking, knockback, effects, sound) for a fight between goats.
	 */
	public static void performFightRam(ServerLevel level, Goat goat, LivingEntity target, long now) {
		float damage = (float)goat.getAttributeValue(Attributes.ATTACK_DAMAGE);
		DamageSource hurtSource = level.damageSources().noAggroMobAttack(goat);
		boolean hurt = target.hurtServer(level, hurtSource, damage);

		if (hurt) {
			EnchantmentHelper.doPostAttackEffects(level, target, hurtSource);
		}

		int speedLevel = goat.hasEffect(MobEffects.SPEED) ? goat.getEffect(MobEffects.SPEED).getAmplifier() + 1 : 0;
		int slownessLevel = goat.hasEffect(MobEffects.SLOWNESS) ? goat.getEffect(MobEffects.SLOWNESS).getAmplifier() + 1 : 0;
		float speedBoost = 0.25F * (speedLevel - slownessLevel);
		float speedFactor = Mth.clamp(goat.getSpeed() * 1.65F, 0.2F, 3.0F) + speedBoost;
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
			double force = goat.isBaby() ? 1.0 : 2.5;
			knockback = factor * speedFactor * force;
			target.knockback(knockback, direction.x, direction.z, knockbackSource, damage);
		}

		SoundEvent sound = goat.isScreamingGoat()
			? SoundEvents.GOAT_SCREAMING_RAM_IMPACT
			: SoundEvents.GOAT_RAM_IMPACT;
		level.playSound(null, goat, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
		log("FIGHT ram goat=" + GoatTaming.goatDesc(goat)
			+ " target=" + (target instanceof Goat other ? GoatTaming.goatDesc(other) : target.getName().getString())
			+ " hurt=" + hurt
			+ " damage=" + GoatTaming.fmt(damage)
			+ " knockback=" + GoatTaming.fmt(knockback)
			+ " tick=" + now);
	}

	private static void playLickSound(ServerLevel level, BlockPos pos, Goat goat) {
		SoundEvent sound = goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_EAT : SoundEvents.GOAT_EAT;
		level.playSound(null, pos, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	public static void save(Goat goat, ValueOutput output) {
		output.putLong("FightCooldownUntil", data(goat).getFightCooldownUntil());
	}

	public static void load(Goat goat, ValueInput input) {
		GoatForageData data = data(goat);
		data.resetTransient();
		data.setFightCooldownUntil(input.getLongOr("FightCooldownUntil", 0L));
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[forage] {}", message);
	}
}
