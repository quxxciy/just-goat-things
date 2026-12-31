package com.justgoatthings.boots;

import com.justgoatthings.config.JustGoatThingsConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Slow frostbite from wearing dipped boots. Only players are affected; goats use the same boots solely for fall
 * mitigation.
 *
 * <p>The vanilla counter gains +1 per tick in powder snow and loses 2 per tick outside it. Simply adding the configured
 * 0.5 to the counter would be erased by that thaw, so the boots keep their own fractional progress and prevent the
 * vanilla thaw from removing it. While the player is actually in powder snow the vanilla +1 and the boot gain are
 * added together. Vanilla remains responsible for the damage and particles when the counter reaches its threshold.</p>
 */
public final class BootsFreezing {
	private static final Map<UUID, Progress> PROGRESS = new HashMap<>();

	private BootsFreezing() {
	}

	public static void tick(MinecraftServer server) {
		Set<UUID> online = new HashSet<>();
		double perTick = JustGoatThingsConfig.frostbittenBootsFreezeTicksPerTick();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID id = player.getUUID();
			online.add(id);

			if (perTick <= 0.0
				|| !GoatBoots.isPlayerWearingDipped(player)
				|| player.isSpectator()
				|| !player.canFreeze()) {
				PROGRESS.remove(id);
				continue;
			}

			Progress progress = PROGRESS.get(id);
			int current = player.getTicksFrozen();
			int required = player.getTicksRequiredToFreeze();
			boolean inSnow = player.isInPowderSnow;

			if (progress == null) {
				// The vanilla tick has already run. Its current value is the base; only the boot gain is added here.
				progress = new Progress(current, current);
				progress.effective = Math.min(required, current + perTick);
			} else {
				int expected = inSnow
					? Math.min(required, progress.lastApplied + 1)
					: Math.max(0, progress.lastApplied - 2);

				if (current < expected) {
					// Something other than the ordinary vanilla thaw cleared or reduced the counter. Do not resurrect
					// the old progress.
					progress.effective = current;
					progress.effective = Math.min(required, progress.effective + perTick);
				} else {
					// Additional freezing from another source is adopted, but the vanilla increment of this tick is
					// removed first so it is not counted twice when the gain is added below.
					double extra = current - expected;
					progress.effective += Math.max(0.0, extra);
					progress.effective = Math.min(
						required,
						progress.effective + perTick + (inSnow ? 1.0 : 0.0)
					);
				}
			}

			int target = Math.min(required, Math.max(current, (int)Math.floor(progress.effective)));

			if (target != current) {
				player.setTicksFrozen(target);
			}

			progress.lastApplied = target;
			PROGRESS.put(id, progress);
		}

		PROGRESS.keySet().removeIf(id -> !online.contains(id));
	}

	public static void clear() {
		PROGRESS.clear();
	}

	private static final class Progress {
		private double effective;
		private int lastApplied;

		private Progress(double effective, int lastApplied) {
			this.effective = effective;
			this.lastApplied = lastApplied;
		}
	}
}
