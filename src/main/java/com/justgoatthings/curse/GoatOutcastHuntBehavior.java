package com.justgoatthings.curse;

import com.google.common.collect.ImmutableMap;
import com.justgoatthings.JustGoatThings;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.forage.GoatForage;
import com.justgoatthings.patience.GoatPatience;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;

/**
 * Movement half of the outcast hunt. It chases the cursed player and, once close enough, starts the ordinary
 * fight/run-up system. The fight activity then takes over until the ram attempt finishes; if the player is still in
 * the same biome and cursed, the hunt resumes.
 */
public class GoatOutcastHuntBehavior extends Behavior<Goat> {
	public GoatOutcastHuntBehavior() {
		super(ImmutableMap.of());
	}

	@Override
	protected boolean timedOut(long timestamp) {
		return false;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, Goat body) {
		return GoatOutcastHunt.isHunting(body);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		return GoatOutcastHunt.isHunting(body);
	}

	@Override
	protected void tick(ServerLevel level, Goat goat, long timestamp) {
		if (GoatForage.isFighting(goat)) {
			return;
		}

		Player target = GoatOutcastHunt.getTarget(level, goat);

		if (target == null) {
			return;
		}

		double strikeRadius = JustGoatThingsConfig.cursedRamRadius();

		if (strikeRadius > 0.0 && goat.distanceToSqr(target) <= strikeRadius * strikeRadius) {
			if (GoatForage.startPlayerStrike(
				level,
				goat,
				target,
				timestamp,
				JustGoatThingsConfig.fightDurationTicks()
			)) {
				GoatPatience.data(goat).reset();
				JustGoatThings.LOGGER.info("[curse] HUNT strike goat={} player={}",
					GoatTaming.goatDesc(goat),
					GoatTaming.playerDesc(target)
				);
			}

			return;
		}

		Brain<?> brain = goat.getBrain();
		brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));
		brain.setMemory(
			MemoryModuleType.WALK_TARGET,
			new WalkTarget(
				new EntityTracker(target, false),
				(float)JustGoatThingsConfig.cursedHuntSpeed(),
				1
			)
		);
	}

	@Override
	protected void stop(ServerLevel level, Goat body, long timestamp) {
		Brain<?> brain = body.getBrain();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
	}
}
