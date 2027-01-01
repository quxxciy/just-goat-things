package com.justgoatthings.crowd;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.block.RockSaltBlock;
import com.justgoatthings.block.RockSaltBlockEntity;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.ForageVeinLocks;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.forage.GoatForageData;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.startle.GoatStartle;
import com.justgoatthings.taming.GoatTaming;
import com.justgoatthings.taming.WildGoatLeash;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Detects wild goats that keep rubbing hitboxes for too long and resolves the jam with a group brawl.
 *
 * <p>Contact is sampled periodically. Two or more wild goats that stay in contact for
 * {@code crowdContactTicks} (with a gap of at most {@code crowdContactGraceTicks}) start a directed brawl: every
 * participant targets another participant, so all of them ram at once. When the brawl is over, the nearest
 * salt/calcite block to the cluster is claimed by one eligible participant and becomes temporarily unavailable to
 * every other goat. All state is transient and cleared on server start/stop.</p>
 */
public final class GoatCrowdBrawl {
	private static final double CONTACT_INFLATE = 0.05;
	private static final Map<ResourceKey<Level>, LevelState> LEVELS = new HashMap<>();

	private GoatCrowdBrawl() {
	}

	public static void tick(ServerLevel level) {
		long now = level.getGameTime();
		LevelState state = LEVELS.computeIfAbsent(level.dimension(), key -> new LevelState());
		state.pruneClaims(now);
		updateBrawls(level, state, now);

		if (now < state.nextCheckTick) {
			return;
		}

		state.nextCheckTick = now + JustGoatThingsConfig.crowdCheckIntervalTicks();
		scan(level, state, now);
	}

	public static boolean isClaimedByOther(ServerLevel level, BlockPos pos, Goat goat, long now) {
		LevelState state = LEVELS.get(level.dimension());

		if (state == null) {
			return false;
		}

		Claim claim = state.claims.get(pos);

		if (claim == null) {
			return false;
		}

		if (now >= claim.until) {
			state.claims.remove(pos);
			return false;
		}

		return !claim.owner.equals(goat.getUUID());
	}

	public static void clear() {
		LEVELS.clear();
	}

	private static void scan(ServerLevel level, LevelState state, long now) {
		List<Goat> goats = new ArrayList<>();

		for (Entity entity : level.getAllEntities()) {
			if (entity instanceof Goat goat && isCandidate(goat)) {
				goats.add(goat);
			}
		}

		Map<UUID, List<Goat>> adjacency = new HashMap<>();

		for (int i = 0; i < goats.size(); i++) {
			Goat first = goats.get(i);

			for (int j = i + 1; j < goats.size(); j++) {
				Goat second = goats.get(j);

				if (!first.getBoundingBox().inflate(CONTACT_INFLATE).intersects(second.getBoundingBox())) {
					continue;
				}

				adjacency.computeIfAbsent(first.getUUID(), key -> new ArrayList<>()).add(second);
				adjacency.computeIfAbsent(second.getUUID(), key -> new ArrayList<>()).add(first);
			}
		}

		Set<UUID> touching = new HashSet<>();
		long graceTicks = JustGoatThingsConfig.crowdContactGraceTicks();

		for (Map.Entry<UUID, List<Goat>> entry : adjacency.entrySet()) {
			touching.add(entry.getKey());

			for (Goat other : entry.getValue()) {
				touching.add(other.getUUID());
			}
		}

		for (Goat goat : goats) {
			UUID id = goat.getUUID();

			if (!touching.contains(id)) {
				continue;
			}

			ContactState contact = state.contacts.get(id);

			if (contact == null || now - contact.lastContactTick > graceTicks) {
				state.contacts.put(id, new ContactState(now, now));
			} else {
				contact.lastContactTick = now;
			}
		}

		state.contacts.entrySet().removeIf(entry -> now - entry.getValue().lastContactTick > graceTicks);

		Set<UUID> visited = new HashSet<>();

		for (UUID start : adjacency.keySet()) {
			if (!visited.add(start)) {
				continue;
			}

			List<Goat> component = new ArrayList<>();
			ArrayDeque<UUID> queue = new ArrayDeque<>();
			queue.add(start);
			Map<UUID, Goat> byId = new HashMap<>();

			for (Goat goat : goats) {
				byId.put(goat.getUUID(), goat);
			}

			while (!queue.isEmpty()) {
				UUID id = queue.removeFirst();
				Goat goat = byId.get(id);

				if (goat == null) {
					continue;
				}

				component.add(goat);

				for (Goat neighbor : adjacency.getOrDefault(id, List.of())) {
					UUID neighborId = neighbor.getUUID();

					if (visited.add(neighborId)) {
						queue.add(neighborId);
					}
				}
			}

			if (component.size() >= JustGoatThingsConfig.crowdBrawlMinGoats()
				&& isReadyForBrawl(state, component, now)) {
				triggerBrawl(level, state, component, now);
			}
		}
	}

	private static boolean isReadyForBrawl(LevelState state, List<Goat> component, long now) {
		long contactTicks = JustGoatThingsConfig.crowdContactTicks();

		for (Goat goat : component) {
			ContactState contact = state.contacts.get(goat.getUUID());

			if (contact == null || now - contact.startTick < contactTicks) {
				return false;
			}

			if (!GoatForage.canStartFight(goat, now)) {
				return false;
			}
		}

		return true;
	}

	private static void triggerBrawl(ServerLevel level, LevelState state, List<Goat> component, long now) {
		double x = 0.0;
		double y = 0.0;
		double z = 0.0;

		for (Goat goat : component) {
			x += goat.getX();
			y += goat.getY();
			z += goat.getZ();
		}

		int size = component.size();
		BlockPos center = BlockPos.containing(x / size, y / size, z / size);
		List<UUID> participants = new ArrayList<>();
		int cooldown = JustGoatThingsConfig.crowdBrawlCooldownTicks();

		for (int i = 0; i < size; i++) {
			Goat goat = component.get(i);
			Goat rival = component.get((i + 1) % size);

			if (GoatForage.startCrowdBrawlFight(level, goat, rival, now, cooldown)) {
				participants.add(goat.getUUID());
			}
		}

		state.contacts.keySet().removeAll(participants);

		if (participants.size() >= 2) {
			state.brawls.add(new Brawl(participants, center, now));
			log("BRAWL center=" + center.toShortString()
				+ " goats=" + participants
				+ " tick=" + now);
		}
	}

	private static void updateBrawls(ServerLevel level, LevelState state, long now) {
		if (state.brawls.isEmpty()) {
			return;
		}

		Iterator<Brawl> iterator = state.brawls.iterator();
		long maxDuration = JustGoatThingsConfig.fightDurationTicks() * 2L + 100L;

		while (iterator.hasNext()) {
			Brawl brawl = iterator.next();
			boolean anyFighting = false;

			for (UUID id : brawl.participants) {
				if (level.getEntity(id) instanceof Goat goat
					&& goat.isAlive()
					&& !goat.isRemoved()
					&& GoatForage.isFighting(goat)) {
					anyFighting = true;
					break;
				}
			}

			boolean timedOut = now - brawl.startedTick > maxDuration;

			if (!anyFighting || timedOut) {
				assignNearestBlock(level, state, brawl, now);
				iterator.remove();
			}
		}
	}

	private static void assignNearestBlock(ServerLevel level, LevelState state, Brawl brawl, long now) {
		List<Goat> participants = new ArrayList<>();

		for (UUID id : brawl.participants) {
			if (level.getEntity(id) instanceof Goat goat && goat.isAlive() && !goat.isRemoved()) {
				participants.add(goat);
			}
		}

		if (participants.isEmpty()) {
			return;
		}

		double radius = JustGoatThingsConfig.crowdBlockClaimRadius();
		int horizontal = Mth.ceil(radius);
		int vertical = JustGoatThingsConfig.forageSearchVerticalRadius();
		BlockPos center = brawl.center;
		BlockPos min = center.offset(-horizontal, -vertical, -horizontal);
		BlockPos max = center.offset(horizontal, vertical, horizontal);
		BlockPos block = null;
		double bestDistance = Double.MAX_VALUE;

		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			if (!level.hasChunkAt(pos)) {
				continue;
			}

			double distance = center.distSqr(pos);

			if (distance > radius * radius || distance >= bestDistance) {
				continue;
			}

			if (!isCrowdBlockCandidate(level, pos, now)) {
				continue;
			}

			bestDistance = distance;
			block = pos.immutable();
		}

		if (block == null) {
			log("NO BLOCK center=" + center.toShortString() + " radius=" + GoatTaming.fmt(radius));
			return;
		}

		BlockPos chosenBlock = block;
		participants.sort(Comparator.comparingDouble(
			goat -> goat.distanceToSqr(Vec3.atCenterOf(chosenBlock))
		));

		for (Goat goat : participants) {
			GoatForageData data = GoatForage.data(goat);

			if (!GoatForage.canForage(goat, data, now)
				|| !GoatForage.isValidTarget(level, goat, data, chosenBlock, now)) {
				continue;
			}

			if (!GoatForage.claimCrowdBlock(level, goat, chosenBlock, now)) {
				continue;
			}

			int claimTicks = JustGoatThingsConfig.crowdBlockClaimTicks();

			if (claimTicks > 0) {
				state.claims.put(chosenBlock, new Claim(goat.getUUID(), now + claimTicks));
			}

			log("WINNER goat=" + GoatTaming.goatDesc(goat)
				+ " block=" + chosenBlock.toShortString()
				+ " center=" + center.toShortString()
				+ " claim=" + claimTicks);
			return;
		}
	}

	private static boolean isCrowdBlockCandidate(ServerLevel level, BlockPos pos, long now) {
		BlockState state = level.getBlockState(pos);

		if (state.is(ModBlocks.MOUNTAIN_CALCITE.get())) {
			// Salted calcite is always a valid crowd prize when accessible.
		} else if (state.is(ModBlocks.ROCK_SALT.get())) {
			if (state.getValue(RockSaltBlock.STAGE) <= JustGoatThingsConfig.forageSaltMinStage()) {
				return false;
			}

			if (level.getBlockEntity(pos) instanceof RockSaltBlockEntity rockSalt
				&& rockSalt.getTamingSessionId() != null) {
				return false;
			}
		} else {
			return false;
		}

		if (ForageVeinLocks.isLocked(level, pos, now, JustGoatThingsConfig.forageVeinRadius())) {
			return false;
		}

		return GoatForage.isAccessible(level, pos);
	}

	private static boolean isCandidate(Goat goat) {
		return goat.isAlive()
			&& !goat.isRemoved()
			&& !goat.isBaby()
			&& !GoatTaming.isTamed(goat)
			&& !goat.isPassenger()
			&& !GoatStartle.isActive(goat)
			&& !WildGoatLeash.isActive(goat)
			&& !GoatForage.isFighting(goat);
	}

	private static void log(String message) {
		JustGoatThings.logInfo("[crowd] {}", message);
	}

	private static final class LevelState {
		private long nextCheckTick;
		private final Map<UUID, ContactState> contacts = new HashMap<>();
		private final Map<BlockPos, Claim> claims = new HashMap<>();
		private final List<Brawl> brawls = new ArrayList<>();

		private void pruneClaims(long now) {
			this.claims.entrySet().removeIf(entry -> now >= entry.getValue().until);
		}
	}

	private static final class ContactState {
		private final long startTick;
		private long lastContactTick;

		private ContactState(long startTick, long lastContactTick) {
			this.startTick = startTick;
			this.lastContactTick = lastContactTick;
		}
	}

	private static final class Claim {
		private final UUID owner;
		private final long until;

		private Claim(UUID owner, long until) {
			this.owner = owner;
			this.until = until;
		}
	}

	private static final class Brawl {
		private final List<UUID> participants;
		private final BlockPos center;
		private final long startedTick;

		private Brawl(List<UUID> participants, BlockPos center, long startedTick) {
			this.participants = participants;
			this.center = center;
			this.startedTick = startedTick;
		}
	}
}
