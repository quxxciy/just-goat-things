package com.justgoatthings.herd;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.climb.GoatClimb;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Temporary wild-goat herds and the natural-spawn "mother with kids" group.
 *
 * <p>Membership is stored on each goat as a shared group UUID; membership lists are rebuilt by scanning loaded goats
 * with the same UUID. This keeps the group working without a global registry while old worlds load normally.</p>
 */
public final class GoatHerd {
	public static final Activity HERD_ACTIVITY = new Activity("justgoatthings:herding");

	private static final double GROUP_SCAN_RADIUS = 64.0;
	private static final double DISBAND_SCAN_RADIUS = 64.0;

	private GoatHerd() {
	}

	public static GoatHerdData data(Goat goat) {
		return ((GoatHerdAccess)(Object)goat).jgt$getHerdData();
	}

	public static boolean isInHerd(Goat goat) {
		return data(goat).getGroupId() != null;
	}

	public static boolean isMother(Goat goat) {
		return data(goat).isMother();
	}

	public static boolean sameGroup(Goat first, Goat second) {
		UUID firstGroup = data(first).getGroupId();
		UUID secondGroup = data(second).getGroupId();
		return firstGroup != null && firstGroup.equals(secondGroup);
	}

	public static double randomFightChanceMultiplier(Goat goat) {
		return data(goat).isMother()
			? JustGoatThingsConfig.herdMotherOutsiderFightChanceMultiplier()
			: 1.0;
	}

	public static void tick(ServerLevel level, Goat goat) {
		GoatHerdData data = data(goat);
		long now = level.getGameTime();

		if (GoatStartle.isActive(goat)) {
			return;
		}

		if (GoatTaming.isTamed(goat)) {
			UUID groupId = data.getGroupId();

			if (groupId != null) {
				disbandGroup(level, groupId, "tamed", goat, now);
			}

			data.clearGroup();
			data.setMother(false);
			return;
		}

		UUID groupId = data.getGroupId();

		if (groupId == null) {
			if (goat.isBaby() || now < data.getReformCooldownUntil() || !isFreeForHerd(goat)) {
				return;
			}

			long interval = JustGoatThingsConfig.herdFormationCheckIntervalTicks();

			if (now < data.getNextHerdCheckTick()) {
				return;
			}

			data.setNextHerdCheckTick(now + interval + Math.floorMod(goat.getId(), interval));
			Goat joinMember = findJoinMember(level, goat);

			if (joinMember != null && level.getRandom().nextDouble() < JustGoatThingsConfig.herdJoinChance()) {
				joinGroup(level, goat, joinMember, now);
				return;
			}

			if (level.getRandom().nextDouble() < JustGoatThingsConfig.herdFormationChance()) {
				Goat partner = findFormationPartner(level, goat);

				if (partner != null) {
					formGroup(level, goat, partner, now);
				}
			}

			return;
		}

		if (data.getNextHerdCheckTick() == 0L) {
			startGroupTimers(goat, now);
		} else if (now >= data.getNextHerdCheckTick()) {
			long interval = JustGoatThingsConfig.herdFormationCheckIntervalTicks();
			data.setNextHerdCheckTick(now + interval + Math.floorMod(goat.getId(), interval));
			checkScattered(level, goat, groupId, now);

			if (data.getGroupId() == null) {
				return;
			}
		}

		if (data.getNextFightCheckTick() == 0L) {
			long interval = JustGoatThingsConfig.herdFightCheckIntervalTicks();
			data.setNextFightCheckTick(now + interval + Math.floorMod(goat.getId(), interval));
		} else if (now >= data.getNextFightCheckTick()) {
			long interval = JustGoatThingsConfig.herdFightCheckIntervalTicks();
			data.setNextFightCheckTick(now + interval + Math.floorMod(goat.getId(), interval));
			checkInternalFight(level, goat, groupId, now);
		}
	}

	public static void onGoatTamed(ServerLevel level, Goat goat) {
		GoatHerdData data = data(goat);
		UUID groupId = data.getGroupId();
		long now = level.getGameTime();

		if (groupId != null) {
			disbandGroup(level, groupId, "tamed", goat, now);
		}

		data.clearGroup();
		data.setMother(false);
	}

	public static void onAfterDeath(LivingEntity entity, DamageSource source) {
		if (!(entity instanceof Goat goat) || !(goat.level() instanceof ServerLevel level)) {
			return;
		}

		GoatHerdData data = data(goat);
		UUID groupId = data.getGroupId();

		if (groupId != null) {
			disbandGroup(level, groupId, "death", goat, level.getGameTime());
		}
	}

	public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
		if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Goat goat)) {
			return;
		}

		// A goat read back from disk already had its one-time herd roll when it first spawned. NeoForge persists
		// the spawn reason on Mob, so a fresh entity still exposes NATURAL/CHUNK_GENERATION here.
		if (event.loadedFromDisk()) {
			return;
		}

		onEntityLoad(goat, level, goat.getSpawnType());
	}

	private static void onEntityLoad(Goat goat, ServerLevel level, EntitySpawnReason reason) {
		if (goat.isBaby() || GoatTaming.isTamed(goat)) {
			return;
		}

		if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) {
			return;
		}

		if (level.getRandom().nextDouble() >= JustGoatThingsConfig.herdMotherSpawnChance()) {
			return;
		}

		spawnMotherGroup(level, goat);
	}

	/**
	 * Finds the living mother of the goat's group, if one is loaded nearby. Kids use this to follow the mother
	 * directly instead of only using general herd cohesion.
	 */
	public static @Nullable Goat findMother(ServerLevel level, Goat goat) {
		UUID groupId = data(goat).getGroupId();

		if (groupId == null) {
			return null;
		}

		double radiusSqr = GROUP_SCAN_RADIUS * GROUP_SCAN_RADIUS;
		List<Goat> mothers = level.getEntitiesOfClass(
			Goat.class,
			goat.getBoundingBox().inflate(GROUP_SCAN_RADIUS),
			other -> other != goat
				&& other.isAlive()
				&& !other.isRemoved()
				&& groupId.equals(data(other).getGroupId())
				&& data(other).isMother()
				&& other.distanceToSqr(goat) <= radiusSqr
		);

		Goat nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Goat mother : mothers) {
			double distance = mother.distanceToSqr(goat);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = mother;
			}
		}

		return nearest;
	}

	public static @Nullable Goat findNearestMember(ServerLevel level, Goat goat) {
		Goat nearest = null;
		double bestDistance = Double.MAX_VALUE;

		for (Goat other : findGroupMembers(level, goat, JustGoatThingsConfig.herdDisbandDistance())) {
			double distance = goat.distanceToSqr(other);

			if (distance < bestDistance) {
				bestDistance = distance;
				nearest = other;
			}
		}

		return nearest;
	}

	private static List<Goat> findGroupMembers(ServerLevel level, Goat goat, double radius) {
		UUID groupId = data(goat).getGroupId();

		if (groupId == null) {
			return List.of();
		}

		double radiusSqr = radius * radius;
		return level.getEntitiesOfClass(
			Goat.class,
			goat.getBoundingBox().inflate(radius),
			other -> other != goat
				&& other.distanceToSqr(goat) <= radiusSqr
				&& groupId.equals(data(other).getGroupId())
		);
	}

	private static boolean isFreeForHerd(Goat goat) {
		if (data(goat).getGroupId() != null) {
			return false;
		}

		if (goat.isBaby() || GoatTaming.isTamed(goat) || goat.isPassenger() || goat.getLeashHolder() != null) {
			return false;
		}

		if (GoatTaming.isTamingActive(goat) || GoatForage.isFighting(goat) || GoatForage.hasForageTarget(goat)) {
			return false;
		}

		if (GoatClimb.isDriving(goat)) {
			return false;
		}

		return !goat.isInLove() && !goat.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET);
	}

	private static @Nullable Goat findJoinMember(ServerLevel level, Goat goat) {
		double radius = JustGoatThingsConfig.herdJoinRadius();
		double radiusSqr = radius * radius;
		List<Goat> candidates = level.getEntitiesOfClass(
			Goat.class,
			goat.getBoundingBox().inflate(radius),
			other -> other != goat
				&& other.distanceToSqr(goat) <= radiusSqr
				&& data(other).getGroupId() != null
				&& !GoatTaming.isTamed(other)
		);
		candidates.sort(Comparator.comparingDouble(other -> other.distanceToSqr(goat)));

		for (Goat candidate : candidates) {
			if (groupSize(level, candidate) < JustGoatThingsConfig.herdMaxSize()) {
				return candidate;
			}
		}

		return null;
	}

	private static int groupSize(ServerLevel level, Goat member) {
		return 1 + findGroupMembers(level, member, GROUP_SCAN_RADIUS).size();
	}

	private static @Nullable Goat findFormationPartner(ServerLevel level, Goat goat) {
		double radius = JustGoatThingsConfig.herdFormationSearchRadius();
		double radiusSqr = radius * radius;
		List<Goat> candidates = level.getEntitiesOfClass(
			Goat.class,
			goat.getBoundingBox().inflate(radius),
			other -> other != goat
				&& other.distanceToSqr(goat) <= radiusSqr
				&& isFreeForHerd(other)
		);
		candidates.sort(Comparator.comparingDouble(other -> other.distanceToSqr(goat)));
		return candidates.isEmpty() ? null : candidates.getFirst();
	}

	private static void formGroup(ServerLevel level, Goat first, Goat second, long now) {
		UUID groupId = UUID.randomUUID();
		GoatHerdData firstData = data(first);
		GoatHerdData secondData = data(second);
		firstData.setGroupId(groupId);
		firstData.setReformCooldownUntil(0L);
		secondData.setGroupId(groupId);
		secondData.setReformCooldownUntil(0L);
		startGroupTimers(first, now);
		startGroupTimers(second, now);
		log("FORM group=" + groupId
			+ " members=[" + first.getUUID() + ", " + second.getUUID() + "]");
	}

	private static void joinGroup(ServerLevel level, Goat joiner, Goat member, long now) {
		GoatHerdData memberData = data(member);
		UUID groupId = memberData.getGroupId();

		if (groupId == null) {
			return;
		}

		GoatHerdData joinerData = data(joiner);
		joinerData.setGroupId(groupId);
		joinerData.setReformCooldownUntil(0L);
		startGroupTimers(joiner, now);
		log("JOIN group=" + groupId + " member=" + joiner.getUUID());
	}

	private static void startGroupTimers(Goat goat, long now) {
		GoatHerdData data = data(goat);
		long formationInterval = JustGoatThingsConfig.herdFormationCheckIntervalTicks();
		long fightInterval = JustGoatThingsConfig.herdFightCheckIntervalTicks();
		data.setNextHerdCheckTick(now + formationInterval + Math.floorMod(goat.getId(), formationInterval));
		data.setNextFightCheckTick(now + fightInterval + Math.floorMod(goat.getId(), fightInterval));
	}

	private static void checkScattered(ServerLevel level, Goat goat, UUID groupId, long now) {
		if (findNearestMember(level, goat) == null) {
			disbandGroup(level, groupId, "scattered", goat, now);
		}
	}

	private static void checkInternalFight(ServerLevel level, Goat goat, UUID groupId, long now) {
		for (Goat other : findGroupMembers(level, goat, JustGoatThingsConfig.herdDisbandDistance())) {
			if (goat.getUUID().compareTo(other.getUUID()) >= 0) {
				continue;
			}

			if (!GoatForage.canStartFight(goat, now) || !GoatForage.canStartFight(other, now)) {
				continue;
			}

			if (level.getRandom().nextDouble() >= JustGoatThingsConfig.herdInternalFightChance()) {
				continue;
			}

			if (GoatForage.startHerdFight(level, goat, other, now)) {
				log("FIGHT group=" + groupId
					+ " a=" + goat.getUUID()
					+ " b=" + other.getUUID());
				disbandGroup(level, groupId, "internal_fight", goat, now);
				return;
			}
		}
	}

	private static void disbandGroup(ServerLevel level, UUID groupId, String reason, Goat origin, long now) {
		double radius = Math.max(DISBAND_SCAN_RADIUS, JustGoatThingsConfig.herdDisbandDistance() * 4.0);
		List<Goat> members = level.getEntitiesOfClass(
			Goat.class,
			origin.getBoundingBox().inflate(radius),
			other -> groupId.equals(data(other).getGroupId())
		);

		if (members.isEmpty() && groupId.equals(data(origin).getGroupId())) {
			members = List.of(origin);
		}

		for (Goat member : members) {
			GoatHerdData data = data(member);
			data.clearGroup();
			data.setNextHerdCheckTick(0L);
			data.setNextFightCheckTick(0L);
			data.setReformCooldownUntil(now + JustGoatThingsConfig.herdReformCooldownTicks());

			if (GoatTaming.isTamed(member)) {
				data.setMother(false);
			}
		}

		log("DISBAND group=" + groupId + " reason=" + reason);
	}

	private static void spawnMotherGroup(ServerLevel level, Goat mother) {
		UUID groupId = UUID.randomUUID();
		long now = level.getGameTime();
		GoatHerdData motherData = data(mother);
		motherData.setGroupId(groupId);
		motherData.setMother(true);
		motherData.setReformCooldownUntil(0L);
		startGroupTimers(mother, now);
		int min = JustGoatThingsConfig.herdMotherChildCountMin();
		int max = JustGoatThingsConfig.herdMotherChildCountMax();
		int count = min >= max ? min : Mth.nextInt(level.getRandom(), min, max);
		List<String> memberIds = new ArrayList<>();
		memberIds.add(mother.getUUID().toString());

		for (int i = 0; i < count; i++) {
			BlockPos childPos = findChildSpawnPosition(level, mother);

			if (childPos == null) {
				continue;
			}

			Goat child = EntityType.GOAT.spawn(level, childPos, EntitySpawnReason.MOB_SUMMONED);

			if (child == null) {
				continue;
			}

			child.setBaby(true);
			GoatHerdData childData = data(child);
			childData.setGroupId(groupId);
			childData.setMother(false);
			childData.setReformCooldownUntil(0L);
			startGroupTimers(child, now);
			memberIds.add(child.getUUID().toString());
		}

		log("FORM group=" + groupId + " members=[" + String.join(", ", memberIds) + "]");
	}

	private static @Nullable BlockPos findChildSpawnPosition(ServerLevel level, Goat mother) {
		BlockPos center = mother.blockPosition();
		double radius = JustGoatThingsConfig.herdMotherChildSpawnRadius();

		for (int attempt = 0; attempt < 16; attempt++) {
			double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
			double distance = Math.sqrt(level.getRandom().nextDouble()) * radius;
			int dx = Mth.floor(Math.cos(angle) * distance);
			int dz = Mth.floor(Math.sin(angle) * distance);

			for (int dy = 2; dy >= -2; dy--) {
				BlockPos pos = center.offset(dx, dy, dz);

				if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
					continue;
				}

				BlockState state = level.getBlockState(pos);

				if (!state.isAir() || !level.getBlockState(pos.above()).isAir()) {
					continue;
				}

				if (level.getBlockState(pos.below()).isSolid()) {
					return pos;
				}
			}
		}

		return null;
	}

	public static void save(Goat goat, ValueOutput section) {
		GoatHerdData data = data(goat);

		if (data.getGroupId() != null) {
			section.putString("HerdGroup", data.getGroupId().toString());
		}

		section.putBoolean("HerdMother", data.isMother());
		section.putLong("HerdReformCooldownUntil", data.getReformCooldownUntil());
	}

	public static void load(Goat goat, ValueInput section) {
		GoatHerdData data = data(goat);
		data.clearGroup();
		data.setMother(false);
		data.setReformCooldownUntil(0L);
		data.resetTransient();
		Optional<UUID> groupId = readUuid(section.getString("HerdGroup"));
		groupId.ifPresent(data::setGroupId);
		data.setMother(section.getBooleanOr("HerdMother", false));
		data.setReformCooldownUntil(section.getLongOr("HerdReformCooldownUntil", 0L));

		if (GoatTaming.isTamed(goat)) {
			data.clearGroup();
			data.setMother(false);
		}
	}

	private static Optional<UUID> readUuid(Optional<String> value) {
		return value.flatMap(text -> {
			try {
				return Optional.of(UUID.fromString(text));
			} catch (IllegalArgumentException e) {
				return Optional.empty();
			}
		});
	}

	public static void log(String message) {
		JustGoatThings.logInfo("[herd] {}", message);
	}
}
