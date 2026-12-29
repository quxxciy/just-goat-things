package com.justgoatthings.forage;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Shared, transient vein locks per server level.
 *
 * <p>Blocks eaten by any goat are counted in a spatial vein session. Once {@code blocksPerVein} blocks have been
 * eaten in the area, the whole area is locked for every goat for {@code cooldownTicks}. The state is in memory only
 * and is cleared on server start/stop.</p>
 */
public final class ForageVeinLocks {
	private static final long MIN_SESSION_TTL_TICKS = 200L;
	private static final Map<ResourceKey<Level>, LevelState> LEVELS = new HashMap<>();

	private ForageVeinLocks() {
	}

	public static boolean isLocked(ServerLevel level, BlockPos pos, long now, double radius) {
		LevelState state = LEVELS.get(level.dimension());

		if (state == null) {
			return false;
		}

		double radiusSqr = radius * radius;
		pruneCooldowns(state, now);

		for (Map.Entry<BlockPos, Long> entry : state.cooldowns.entrySet()) {
			if (entry.getKey().distSqr(pos) <= radiusSqr) {
				return true;
			}
		}

		return false;
	}

	/**
	 * Records one eaten block in the shared vein session and returns the lock center if this block started a lock.
	 */
	public static @Nullable BlockPos recordVisit(
		ServerLevel level,
		BlockPos pos,
		long now,
		double radius,
		int blocksPerVein,
		long cooldownTicks
	) {
		if (cooldownTicks <= 0) {
			return null;
		}

		LevelState state = LEVELS.computeIfAbsent(level.dimension(), key -> new LevelState());
		double radiusSqr = radius * radius;
		long sessionTtl = Math.max(MIN_SESSION_TTL_TICKS, cooldownTicks);
		pruneCooldowns(state, now);
		pruneSessions(state, now, sessionTtl);

		VeinSession session = null;
		double bestDistance = Double.MAX_VALUE;

		for (VeinSession candidate : state.sessions) {
			double distance = candidate.center.distSqr(pos);

			if (distance <= radiusSqr && distance < bestDistance) {
				bestDistance = distance;
				session = candidate;
			}
		}

		if (session == null) {
			if (state.sessions.size() >= 64) {
				state.sessions.removeFirst();
			}

			session = new VeinSession(pos.immutable(), now);
			state.sessions.add(session);
		}

		session.blocksEaten++;
		session.lastTick = now;

		if (session.blocksEaten < Math.max(1, blocksPerVein)) {
			return null;
		}

		BlockPos center = session.center;
		state.cooldowns.put(center, now + cooldownTicks);
		state.sessions.removeIf(other -> other.center.distSqr(center) <= radiusSqr);

		if (state.cooldowns.size() > 128) {
			Iterator<Map.Entry<BlockPos, Long>> iterator = state.cooldowns.entrySet().iterator();

			if (iterator.hasNext()) {
				iterator.next();
				iterator.remove();
			}
		}

		return center;
	}

	public static void clear() {
		LEVELS.clear();
	}

	private static void pruneCooldowns(LevelState state, long now) {
		state.cooldowns.entrySet().removeIf(entry -> now >= entry.getValue());
	}

	private static void pruneSessions(LevelState state, long now, long ttl) {
		state.sessions.removeIf(session -> now - session.lastTick > ttl);
	}

	private static final class LevelState {
		private final Map<BlockPos, Long> cooldowns = new HashMap<>();
		private final List<VeinSession> sessions = new ArrayList<>();
	}

	private static final class VeinSession {
		private final BlockPos center;
		private int blocksEaten;
		private long lastTick;

		private VeinSession(BlockPos center, long lastTick) {
			this.center = center;
			this.lastTick = lastTick;
		}
	}
}
