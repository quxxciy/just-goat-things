package com.justgoatthings.forage;

import com.justgoatthings.GoatHealing;
import com.justgoatthings.JustGoatThings;
import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.block.RockSaltBlock;
import com.justgoatthings.block.RockSaltBlockEntity;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.crowd.GoatCrowdBrawl;
import com.justgoatthings.curse.GoatOutcastHunt;
import com.justgoatthings.fur.GoatShearing;
import com.justgoatthings.herd.GoatHerd;
import com.justgoatthings.horn.GoatHornCaps;
import com.justgoatthings.horn.GoatHorns;
import com.justgoatthings.patience.GoatPatience;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatLeash;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.GoatTamingData;
import com.justgoatthings.taming.WildGoatLeash;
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
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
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
 * <p>Ordinary licking consumes rock salt stages but leaves at least {@code forageSaltMinStage} stages, rolls a chance
 * to deplete calcite, and never touches taming state or {@code taming_used}. A vein area is put on a personal cooldown
 * after a few blocks so the goat moves on. Taming still happens only through the taming activity. A separate fight
 * activity uses a custom ram implementation with vanilla numbers so the vanilla goat ram target conditions (which
 * exclude goats) stay untouched.</p>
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

	public static boolean isSelfBuriedJumpActive(Goat goat, long now) {
		return data(goat).isSelfBuriedJumpActive(now);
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

		if (GoatStartle.isActive(goat)) {
			if (data.isFighting()) {
				finishFight(level, goat, "startle", now);
			}

			data.clearForage();
			return;
		}

		if (WildGoatLeash.isActive(goat)) {
			data.clearForage();
			return;
		}

		if (GoatOutcastHunt.isHunting(goat)) {
			// The hunt owns the goat's ordinary activities, but random/crowd goat-vs-goat fights must remain possible.
			if (data.isFighting()) {
				tickFight(level, goat, data, now);
			} else {
				data.clearForage();
				tickRandomFight(level, goat, data, now);
			}

			return;
		}

		if (goat.isBaby() && GoatHerd.isInHerd(goat)) {
			// Kids follow their mother until they grow up; they do not compete for salt/calcite or fights.
			data.clearForage();
			return;
		}

		if (GoatTaming.isTamingActive(goat) && !data.isOffendedStrike() && !data.isPatienceStrike()) {
			if (data.isFighting()) {
				finishFight(level, goat, "taming started", now);
			}

			data.clearForage();
			return;
		}

		// The goat is waiting for the vanilla long-jump activity to jump out of the snow hole it dug.
		if (data.isSelfBuriedJumpActive(now)) {
			data.clearForage();
			return;
		}

		if (data.isFighting()) {
			tickFight(level, goat, data, now);
			return;
		}

		if (tickTraderAggression(level, goat, data, now)) {
			return;
		}

		if (tickSprintSaltStrike(level, goat, data, now)) {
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
				int lickLimit = level.getBlockState(found).is(ModBlocks.ROCK_SALT.get())
					? Mth.nextInt(
						level.getRandom(),
						JustGoatThingsConfig.forageSaltLicksMin(),
						JustGoatThingsConfig.forageSaltLicksMax()
					)
					: JustGoatThingsConfig.forageLicksPerVisit();
				data.startForage(found, lickLimit);
				target = found;
				log("FORAGE target goat=" + GoatTaming.goatDesc(goat)
					+ " block=" + found.toShortString()
					+ " dist=" + GoatTaming.fmt(Math.sqrt(goat.distanceToSqr(Vec3.atCenterOf(found))))
					+ " visitLimit=" + lickLimit);
			}
		}

		if (target != null) {
			tickContestedFight(level, goat, data, target, now);
		} else {
			tickRandomFight(level, goat, data, now);
		}
	}

	public static boolean canForage(Goat goat, GoatForageData data, long now) {
		if (GoatStartle.isActive(goat)) {
			return false;
		}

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

			if (!state.is(ModBlocks.MOUNTAIN_CALCITE.get()) && !state.is(ModBlocks.ROCK_SALT.get())) {
				continue;
			}

			if (ForageVeinLocks.isLocked(level, pos, now, JustGoatThingsConfig.forageVeinRadius())) {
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

		if (GoatCrowdBrawl.isClaimedByOther(level, pos, goat, now)) {
			return false;
		}

		if (data.isBlockOnCooldown(pos, now)) {
			return false;
		}

		BlockState state = level.getBlockState(pos);

		if (ForageVeinLocks.isLocked(level, pos, now, JustGoatThingsConfig.forageVeinRadius())) {
			return false;
		}

		if (state.is(ModBlocks.MOUNTAIN_CALCITE.get())) {
			return isAccessible(level, pos);
		}

		if (!state.is(ModBlocks.ROCK_SALT.get())) {
			return false;
		}

		if (state.getValue(RockSaltBlock.STAGE) <= JustGoatThingsConfig.forageSaltMinStage()) {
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
	 * A block is accessible when it is exposed from above (air or snow only) or when the goat can lick it from a
	 * side: a standable or hangable cell next to it within lick distance. Solid blocks above no longer make a target
	 * unreachable when a side cell is available (for example salt embedded in a wall).
	 */
	public static boolean isAccessible(ServerLevel level, BlockPos pos) {
		if (hasTopAccess(level, pos)) {
			return true;
		}

		return hasSideLickSpot(level, pos);
	}

	private static boolean hasTopAccess(ServerLevel level, BlockPos pos) {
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

	private static boolean hasSideLickSpot(ServerLevel level, BlockPos pos) {
		double lickDistance = JustGoatThingsConfig.forageLickDistance();
		double lickDistanceSqr = lickDistance * lickDistance;
		Vec3 targetCenter = Vec3.atCenterOf(pos);

		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos candidate = pos.relative(direction);

			if (!GoatClimb.isStandable(level, candidate) && !GoatClimb.isHangable(level, candidate)) {
				continue;
			}

			Vec3 feet = new Vec3(candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5);

			if (feet.distanceToSqr(targetCenter) <= lickDistanceSqr) {
				return true;
			}
		}

		return false;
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
			data(goat).incrementSnowDugThisVisit();
			log("SNOW dig goat=" + GoatTaming.goatDesc(goat)
				+ " block=" + snowPos.toShortString()
				+ " tick=" + now);
			return true;
		}

		return false;
	}

	/**
	 * Performs one ordinary lick. Rock salt loses one stage but ordinary foraging never lowers it below
	 * {@code forageSaltMinStage} (default 1, leaving one stage for the player). Calcite has a configurable chance per
	 * lick to become depleted calcite. Never modifies taming state or taming_used.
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
		boolean visitEnded = false;

		if (state.is(ModBlocks.ROCK_SALT.get())) {
			int stage = state.getValue(RockSaltBlock.STAGE);
			int minStage = JustGoatThingsConfig.forageSaltMinStage();

			if (stage <= minStage) {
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

			if (nextStage <= minStage) {
				visitEnded = true;
			}
		} else if (state.is(ModBlocks.MOUNTAIN_CALCITE.get())) {
			boolean depleted = level.getRandom().nextDouble() < JustGoatThingsConfig.calciteDepleteChance();

			if (depleted) {
				level.setBlock(pos, ModBlocks.DEPLETED_CALCITE.get().defaultBlockState(), 3);
				log("LICK mountain_calcite goat=" + GoatTaming.goatDesc(goat)
					+ " block=" + pos.toShortString()
					+ " depleted=true");
				visitEnded = true;
			} else {
				log("LICK mountain_calcite goat=" + GoatTaming.goatDesc(goat)
					+ " block=" + pos.toShortString()
					+ " depleted=false");
			}
		} else {
			data.clearForage();
			return false;
		}

		playLickSound(level, pos, goat);
		data.setNextForageLickTick(now + JustGoatThingsConfig.forageLickIntervalTicks());
		data.incrementForageLicksThisVisit();
		GoatHealing.tryHealFromLick(level, goat);
		GoatShearing.onLick(level, goat);

		int lickLimit = data.getForageVisitLickLimit();

		if (lickLimit <= 0) {
			lickLimit = JustGoatThingsConfig.forageLicksPerVisit();
		}

		if (!visitEnded && data.getForageLicksThisVisit() >= lickLimit) {
			visitEnded = true;
		}

		if (visitEnded) {
			finishForageVisit(level, goat, data, pos, now);
		}

		return true;
	}

	private static void finishForageVisit(
		ServerLevel level,
		Goat goat,
		GoatForageData data,
		BlockPos pos,
		long now
	) {
		int snowDug = data.getSnowDugThisVisit();
		data.cooldownBlock(pos, now + JustGoatThingsConfig.forageVisitCooldownTicks());
		data.clearForage();

		if (snowDug >= JustGoatThingsConfig.forageSelfBuriedJumpMinDepth()
			&& level.getRandom().nextDouble() < JustGoatThingsConfig.forageSelfBuriedJumpChance()) {
			// The goat dug itself into a snow hole. Give the vanilla long-jump activity a window to jump out.
			data.setSelfBuriedJumpUntil(now + 200L);
			goat.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
			goat.getBrain().eraseMemory(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS);
			GoatForage.log("SELF_BURIED jump goat=" + GoatTaming.goatDesc(goat)
				+ " snowDug=" + snowDug
				+ " tick=" + now);
		}

		BlockPos lockedCenter = ForageVeinLocks.recordVisit(
			level,
			pos,
			now,
			JustGoatThingsConfig.forageVeinRadius(),
			JustGoatThingsConfig.forageVeinBlocks(),
			JustGoatThingsConfig.forageVeinCooldownTicks()
		);

		if (lockedCenter != null) {
			log("VEIN lock center=" + lockedCenter.toShortString()
				+ " radius=" + GoatTaming.fmt(JustGoatThingsConfig.forageVeinRadius())
				+ " blocks=" + JustGoatThingsConfig.forageVeinBlocks()
				+ " ticks=" + JustGoatThingsConfig.forageVeinCooldownTicks());
		}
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

		if (targetState.is(ModBlocks.ROCK_SALT.get())) {
			fightChance = JustGoatThingsConfig.conflictFightChance();
			reason = "salt contest";
		} else if (targetState.is(ModBlocks.MOUNTAIN_CALCITE.get())) {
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
		double veinRadius = JustGoatThingsConfig.forageVeinRadius();
		double veinRadiusSqr = veinRadius * veinRadius;
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			new AABB(target).inflate(Math.max(radius, veinRadius + 1.0)),
			other -> {
				if (other == goat || other.isBaby() || GoatTaming.isTamed(other)) {
					return false;
				}

				GoatForageData otherData = data(other);
				BlockPos otherTarget = otherData.getForageBlock();

				if (otherTarget == null || otherTarget.distSqr(target) > veinRadiusSqr) {
					return false;
				}

				if (!sameForageResource(level, target, otherTarget)) {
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

	private static boolean sameForageResource(ServerLevel level, BlockPos first, BlockPos second) {
		boolean firstIsSalt = level.getBlockState(first).is(ModBlocks.ROCK_SALT.get());
		boolean secondIsSalt = level.getBlockState(second).is(ModBlocks.ROCK_SALT.get());
		return firstIsSalt == secondIsSalt;
	}

	/**
	 * Tamed goats have an extra dislike for wandering traders and their trader llamas. Vanilla roaming can already ram
	 * them on the global ram cooldown; this check makes the goat seek them out much more often. It uses the existing
	 * fight system, so it still needs a horn, an allowed tamed state and passes the usual fight restrictions.
	 */
	private static boolean tickTraderAggression(ServerLevel level, Goat goat, GoatForageData data, long now) {
		if (!GoatTaming.isTamed(goat) || now < data.getNextTraderAggroCheckTick()) {
			return false;
		}

		int interval = JustGoatThingsConfig.traderAggroCheckIntervalTicks();
		data.setNextTraderAggroCheckTick(now + interval + Math.floorMod(goat.getId(), interval));

		if (!canStartFight(goat, data, now, true, false, false)) {
			return false;
		}

		if (level.getRandom().nextDouble() >= JustGoatThingsConfig.traderAggroChance()) {
			return false;
		}

		double radius = JustGoatThingsConfig.traderAggroRadius();
		double radiusSqr = radius * radius;
		List<LivingEntity> candidates = level.getEntitiesOfClass(
			LivingEntity.class,
			goat.getBoundingBox().inflate(radius),
			entity -> entity != goat
				&& entity.isAlive()
				&& !entity.isRemoved()
				&& entity.level() == level
				&& isTraderEntity(entity)
				&& goat.distanceToSqr(entity) <= radiusSqr
		);

		LivingEntity nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (LivingEntity candidate : candidates) {
			double distance = candidate.distanceToSqr(goat);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = candidate;
			}
		}

		if (nearest == null) {
			return false;
		}

		startTraderFight(level, goat, nearest, now);
		return true;
	}

	private static boolean isTraderEntity(Entity entity) {
		return entity instanceof WanderingTrader || entity instanceof TraderLlama;
	}

	private static void startTraderFight(ServerLevel level, Goat goat, LivingEntity rival, long now) {
		GoatForageData data = data(goat);
		data.clearForage();
		data.startFight(
			rival.getUUID(),
			now + JustGoatThingsConfig.fightDurationTicks(),
			now,
			JustGoatThingsConfig.traderAggroCooldownTicks()
		);
		data.setTraderStrike(true);
		clearFightBrain(level, goat);
		log("FIGHT start goat=" + GoatTaming.goatDesc(goat)
			+ " rival=" + rival.getName().getString()
			+ " reason=\"trader\""
			+ " duration=" + JustGoatThingsConfig.fightDurationTicks()
			+ " cooldown=" + JustGoatThingsConfig.traderAggroCooldownTicks());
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

		double chance = JustGoatThingsConfig.randomFightChance() * GoatHerd.randomFightChanceMultiplier(goat);

		if (level.getRandom().nextDouble() >= chance) {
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

				if (GoatHerd.sameGroup(goat, other)) {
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

	/**
	 * Starts one side of a crowd brawl. Unlike a normal fight this does not set the rival's fight state, so every goat
	 * in the cluster can fight a different neighbor at the same time (a non-mutual, directed brawl).
	 */
	public static boolean startCrowdBrawlFight(
		ServerLevel level,
		Goat goat,
		Goat rival,
		long now,
		int cooldownTicks
	) {
		GoatForageData data = data(goat);

		if (rival == goat || !canStartFight(goat, data, now)) {
			return false;
		}

		data.clearForage();
		data.startFight(
			rival.getUUID(),
			now + JustGoatThingsConfig.fightDurationTicks(),
			now,
			cooldownTicks
		);
		data.setBrawlFight(true);
		clearFightBrain(level, goat);
		log("FIGHT start goat=" + GoatTaming.goatDesc(goat)
			+ " rival=" + GoatTaming.goatDesc(rival)
			+ " reason=\"crowd brawl\""
			+ " duration=" + JustGoatThingsConfig.fightDurationTicks()
			+ " cooldown=" + cooldownTicks);
		return true;
	}

	/**
	 * Gives a crowd-brawl winner its block as the current forage target. The claim check in
	 * {@link #isValidTarget} prevents other goats from taking the same block while the claim is active.
	 */
	public static boolean claimCrowdBlock(ServerLevel level, Goat goat, BlockPos pos, long now) {
		GoatForageData data = data(goat);

		if (!canForage(goat, data, now) || !isValidTarget(level, goat, data, pos, now)) {
			return false;
		}

		int lickLimit = level.getBlockState(pos).is(ModBlocks.ROCK_SALT.get())
			? Mth.nextInt(
				level.getRandom(),
				JustGoatThingsConfig.forageSaltLicksMin(),
				JustGoatThingsConfig.forageSaltLicksMax()
			)
			: JustGoatThingsConfig.forageLicksPerVisit();
		data.clearForage();
		data.startForage(pos, lickLimit);
		log("CROWD claim goat=" + GoatTaming.goatDesc(goat)
			+ " block=" + pos.toShortString()
			+ " tick=" + now);
		return true;
	}

	private static void tickFight(ServerLevel level, Goat goat, GoatForageData data, long now) {
		UUID rivalId = data.getFightRival();

		if (rivalId == null) {
			return;
		}

		Entity entity = level.getEntity(rivalId);

		if (!(entity instanceof LivingEntity rival) || !rival.isAlive() || rival.isRemoved()) {
			finishFight(level, goat, "rival gone", now);
			return;
		}

		if (rival instanceof Goat other) {
			GoatForageData otherData = data(other);

			if (!data.isBrawlFight() && !goat.getUUID().equals(otherData.getFightRival())) {
				finishFight(level, goat, "rival state mismatch", now);
				return;
			}
		} else if (rival instanceof Player player) {
			if (player.isSpectator()) {
				finishFight(level, goat, "player spectator", now);
				return;
			}

			if (GoatTaming.isProtected(player) && !data.isIgnorePlayerProtection()) {
				finishFight(level, goat, "player protected", now);
				return;
			}
		} else if (!isTraderEntity(rival)) {
			finishFight(level, goat, "rival unsupported", now);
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

		if (!canContinueFight(goat, data, now)) {
			finishFight(level, goat, "conditions", now);
			return;
		}

		if (rival instanceof Goat other && !canContinueFight(other, data(other), now)) {
			finishFight(level, goat, "conditions", now);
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
		boolean brawl = data.isBrawlFight();
		data.clearFight();
		data.setFightCooldownUntil(Math.max(data.getFightCooldownUntil(), now + cooldownTicks));
		clearFightBrain(level, goat);

		if (!brawl && level.getEntity(rivalId) instanceof Goat rival) {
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
		goat.getMoveControl().setWait();
		level.broadcastEntityEvent(goat, (byte)59);
	}

	private static boolean tickSprintSaltStrike(ServerLevel level, Goat goat, GoatForageData data, long now) {
		if (GoatTaming.isTamed(goat)) {
			return false;
		}

		if (now < data.getNextSprintCheckTick()) {
			return false;
		}

		int interval = JustGoatThingsConfig.sprintSaltCheckIntervalTicks();
		data.setNextSprintCheckTick(now + interval + Math.floorMod(goat.getId(), interval));

		if (!canStartFight(goat, data, now, false, true, false)) {
			return false;
		}

		double radius = JustGoatThingsConfig.sprintSaltTriggerRadius();
		double radiusSqr = radius * radius;
		List<Player> players = level.getEntitiesOfClass(
			Player.class,
			goat.getBoundingBox().inflate(radius),
			player -> player.isAlive()
				&& !player.isRemoved()
				&& !player.isSpectator()
				&& player.level() == level
				&& player.isSprinting()
				&& GoatTaming.holdsSalt(player)
				&& player.distanceToSqr(goat) <= radiusSqr
		);

		if (players.isEmpty()) {
			return false;
		}

		Player nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Player player : players) {
			double distance = player.distanceToSqr(goat);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = player;
			}
		}

		return nearest != null && startSprintStrike(level, goat, nearest, now);
	}

	/**
	 * Sprinting at a wild goat with salt in hand provokes a guaranteed ram. This is a player-facing trigger, so it may
	 * bypass the shift+salt protection for the duration of this fight. A fence leash is dropped when the ram starts.
	 * Tamed goats are deliberately excluded.
	 */
	public static boolean startSprintStrike(ServerLevel level, Goat goat, Player player, long now) {
		GoatForageData data = data(goat);

		if (GoatTaming.isTamed(goat)) {
			return false;
		}

		if (!canStartFight(goat, data, now, false, true, false)) {
			return false;
		}

		if (player.level() != level || !player.isAlive() || player.isRemoved() || player.isSpectator()) {
			return false;
		}

		GoatLeash.breakLeash(level, goat, "sprint_strike");
		data.clearForage();
		data.startFight(
			player.getUUID(),
			now + JustGoatThingsConfig.fightDurationTicks(),
			now,
			JustGoatThingsConfig.sprintSaltCooldownTicks()
		);
		data.setSprintStrike(true);
		data.setIgnorePlayerProtection(true);
		clearFightBrain(level, goat);
		log("SPRINT strike start goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player));
		return true;
	}

	/**
	 * Chance-driven player ram for a tamed goat tied to a fence. It uses the same custom fight as other player
	 * strikes, respects shift+salt protection, and snaps the leash at the start.
	 */
	public static boolean startLeashedStrike(ServerLevel level, Goat goat, Player player, long now) {
		GoatForageData data = data(goat);

		if (!GoatLeash.isTamedTiedToFence(goat)) {
			return false;
		}

		if (!canStartFight(goat, data, now, false, true, true)) {
			return false;
		}

		if (player.level() != level
			|| !player.isAlive()
			|| player.isRemoved()
			|| player.isSpectator()
			|| GoatTaming.isProtected(player)) {
			return false;
		}

		GoatLeash.breakLeash(level, goat, "leashed_strike");
		data.clearForage();
		data.startFight(
			player.getUUID(),
			now + JustGoatThingsConfig.fightDurationTicks(),
			now,
			0
		);
		data.setLeashedStrike(true);
		clearFightBrain(level, goat);
		log("LEASHED strike start goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player));
		return true;
	}

	private static boolean canStartFight(Goat goat, GoatForageData data, long now) {
		return canStartFight(goat, data, now, false, false, false);
	}

	private static boolean canStartFight(
		Goat goat,
		GoatForageData data,
		long now,
		boolean allowFollowDistance,
		boolean allowFence,
		boolean allowAnyTamedState
	) {
		if (GoatStartle.isActive(goat)) {
			return false;
		}

		if (data.isFighting()) {
			return false;
		}

		if (GoatClimb.isDriving(goat)) {
			// A planned climb owns movement; fights wait until the goat is back on solid ground.
			return false;
		}

		if (now < data.getFightCooldownUntil()) {
			return false;
		}

		return canContinueFight(goat, data, now, allowFollowDistance, allowFence, allowAnyTamedState);
	}

	private static boolean canContinueFight(Goat goat, GoatForageData data, long now) {
		return canContinueFight(
			goat,
			data,
			now,
			data.isTraderStrike(),
			false,
			data.isLeashedStrike()
		);
	}

	private static boolean canContinueFight(
		Goat goat,
		GoatForageData data,
		long now,
		boolean allowFollowDistance,
		boolean allowFence,
		boolean allowAnyTamedState
	) {
		if (GoatStartle.isActive(goat)) {
			return false;
		}

		if (goat.isBaby() || !goat.isAlive() || goat.isRemoved() || goat.isPassenger()) {
			return false;
		}

		if (!allowFence
			&& !data.isPatienceStrike()
			&& goat.getLeashHolder() instanceof LeashFenceKnotEntity) {
			return false;
		}

		if (goat.isInLove() || goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
			return false;
		}

		if (GoatTaming.isTamingActive(goat) && !data.isOffendedStrike() && !data.isPatienceStrike()) {
			return false;
		}

		if (now < GoatTaming.data(goat).getOffendedUntil()
			&& !data.isOffendedStrike()
			&& !data.isPatienceStrike()) {
			return false;
		}

		if (GoatTaming.isTamed(goat)) {
			int tamedState = GoatTaming.data(goat).getTamedState();

			if (tamedState != GoatTamingData.TAMED_STATE_WANDER
				&& tamedState != GoatTamingData.TAMED_STATE_CLIMB_WANDER
				&& !(allowFollowDistance && tamedState == GoatTamingData.TAMED_STATE_FOLLOW_DISTANCE)
				&& !allowAnyTamedState) {
				return false;
			}

			return GoatTaming.hornCount(goat) >= 1;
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
			&& (!GoatTaming.isTamed(goat) || GoatTaming.hornCount(goat) >= 1);
	}

	public static boolean canStartFight(Goat goat, long now) {
		return canStartFight(goat, data(goat), now);
	}

	public static boolean startHerdFight(ServerLevel level, Goat goat, Goat rival, long now) {
		if (!canStartFight(goat, now) || !canStartFight(rival, now)) {
			return false;
		}

		startFight(level, goat, rival, now, JustGoatThingsConfig.randomFightCooldownTicks(), "herd internal");
		return true;
	}

	public static boolean startPlayerStrike(ServerLevel level, Goat goat, Player player, long now, int durationTicks) {
		GoatForageData data = data(goat);

		if (!canStartPatienceStrike(goat, data, now)) {
			return false;
		}

		if (player.level() != level || !player.isAlive() || player.isRemoved() || player.isSpectator()) {
			return false;
		}

		if (GoatTaming.isProtected(player)) {
			return false;
		}

		if (GoatClimb.isDriving(goat)) {
			GoatClimb.cancel(level, goat, "patience strike");
		}

		data.clearForage();
		data.startFight(player.getUUID(), now + durationTicks, now, 0);
		data.setPatienceStrike(true);
		clearFightBrain(level, goat);
		log("PATIENCE strike start goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player));
		return true;
	}

	/**
	 * Patience is the wild-goat "you stayed too close" trigger: it intentionally ignores the taming, offended,
	 * leash/fence and climbing state. A goat that is a passenger or in love still cannot start the fight until that
	 * state ends, but the patience timer keeps running.
	 */
	private static boolean canStartPatienceStrike(Goat goat, GoatForageData data, long now) {
		if (data.isFighting() || now < data.getFightCooldownUntil()) {
			return false;
		}

		if (goat.isBaby() || !goat.isAlive() || goat.isRemoved() || goat.isPassenger()) {
			return false;
		}

		return !goat.isInLove() && !goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET);
	}

	private static boolean startOffendedPlayerStrike(
		ServerLevel level,
		Goat goat,
		Player player,
		long now,
		int durationTicks
	) {
		GoatForageData data = data(goat);

		if (data.isFighting()) {
			return false;
		}

		if (player.level() != level || !player.isAlive() || player.isRemoved() || player.isSpectator()) {
			return false;
		}

		data.clearForage();
		data.startFight(player.getUUID(), now + durationTicks, now, 0);
		data.setPatienceStrike(false);
		data.setOffendedStrike(true);
		data.setIgnorePlayerProtection(true);
		clearFightBrain(level, goat);
		return true;
	}

	/**
	 * Starts the offended-butts-player ram after a direct player hit. The goat is already in the offended taming
	 * state, so the normal taming eligibility checks do not apply; the fight activity takes over until the hit.
	 */
	public static boolean startHitStrike(
		ServerLevel level,
		Goat goat,
		Player player,
		long now,
		int durationTicks
	) {
		return startHitStrike(level, goat, player, now, durationTicks, null);
	}

	/**
	 * Same strike, optionally tagged with the reason that triggered the offense (for example {@code horn_caps}).
	 */
	public static boolean startHitStrike(
		ServerLevel level,
		Goat goat,
		Player player,
		long now,
		int durationTicks,
		@Nullable String reason
	) {
		if (!startOffendedPlayerStrike(level, goat, player, now, durationTicks)) {
			return false;
		}

		log("HIT strike start goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player)
			+ (reason == null ? "" : " reason=" + reason));
		return true;
	}

	/**
	 * Starts the offended-butts-player ram after a failed taming attempt. The goat is already in the offended taming
	 * state, so the normal taming eligibility checks do not apply; the fight activity takes over until the hit.
	 */
	public static boolean startTamingFailureStrike(
		ServerLevel level,
		Goat goat,
		Player player,
		long now,
		int durationTicks
	) {
		if (!startOffendedPlayerStrike(level, goat, player, now, durationTicks)) {
			return false;
		}

		log("TAMING failure ram start goat=" + GoatTaming.goatDesc(goat)
			+ " player=" + GoatTaming.playerDesc(player));
		return true;
	}

	private static String ramType(Goat goat) {
		GoatForageData data = data(goat);

		if (data.isPatienceStrike()) {
			return "patience";
		}

		if (data.isSprintStrike()) {
			return "sprint";
		}

		if (data.isLeashedStrike()) {
			return "leashed";
		}

		if (data.isTraderStrike()) {
			return "trader";
		}

		if (data.isOffendedStrike()) {
			return "offended";
		}

		return "fight";
	}

	/**
	 * Approximate vanilla ram hit (damage, blocking, knockback, effects, sound) for a fight between goats.
	 */
	public static void performFightRam(ServerLevel level, Goat goat, LivingEntity target, long now) {
		performFightRam(level, goat, target, now, null);
	}

	/**
	 * @param ramTypeOverride optional name for the DULL log (for example {@code wild_leash}); when null the current
	 *                        fight flags choose the name
	 */
	public static void performFightRam(
		ServerLevel level,
		Goat goat,
		LivingEntity target,
		long now,
		@Nullable String ramTypeOverride
	) {
		if (target instanceof Player player
			&& GoatTaming.isProtected(player)
			&& !data(goat).isIgnorePlayerProtection()) {
			abortFight(level, goat, now, "player protected");
			return;
		}

		float baseDamage = (float)goat.getAttributeValue(Attributes.ATTACK_DAMAGE);
		float damage = GoatHorns.ramDamage(goat, baseDamage, false);
		DamageSource hurtSource = level.damageSources().noAggroMobAttack(goat);
		// Record the mark before damage: a lethal hit fires AFTER_DEATH from inside hurtServer.
		GoatAdvancements.onGoatRamHit(level, goat, target);
		boolean hurt = target.hurtServer(level, hurtSource, damage);

		if (hurt) {
			EnchantmentHelper.doPostAttackEffects(level, target, hurtSource);
		}

		// Capped goats deal zero damage, but the hit still counts for sharpness wear and the wild caps drop roll.
		if (hurt || GoatHornCaps.isCapped(goat)) {
			GoatHorns.onSuccessfulRam(goat, ramTypeOverride != null ? ramTypeOverride : ramType(goat), damage);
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
			target.knockback(knockback, direction.x, direction.z);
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

		if (target instanceof Player player) {
			GoatForageData data = data(goat);

			if (data.isPatienceStrike()) {
				GoatPatience.onStrikeHit(level, goat, player, now);
			} else if (data.isIgnorePlayerProtection() && !data.isSprintStrike()) {
				// The offended state starts when taming fails or the player hits the goat, but the ram can take
				// longer than the flee window. Restore/extend it from the actual hit so the goat still flees.
				GoatTamingData taming = GoatTaming.data(goat);
				taming.startOffended(Math.max(
					taming.getOffendedUntil(),
					now + JustGoatThingsConfig.offendedDurationTicks()
				));
			}

			abortFight(level, goat, now, "player strike");
		}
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
		JustGoatThings.logInfo("[forage] {}", message);
	}
}
