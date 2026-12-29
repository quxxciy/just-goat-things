package com.justgoatthings.climb;

import com.google.common.collect.ImmutableMap;
import com.justgoatthings.climb.GoatClimbData.RoutePurpose;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * Keeps the climb activity selected while a self-directed or follow climb route is active. The actual movement
 * (wall bursts, vaults, horizontal steps) is driven by {@link GoatClimb#tick}, so this behavior deliberately does
 * not set any walk target; it only prevents other activities (ram, long jump, idle) from interrupting the route.
 */
public class GoatClimbBehavior extends Behavior<Goat> {
	public GoatClimbBehavior() {
		super(ImmutableMap.of());
	}

	@Override
	protected boolean timedOut(long timestamp) {
		return false;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, Goat body) {
		return isActive(body);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, Goat body, long timestamp) {
		return isActive(body);
	}

	@Override
	protected void tick(ServerLevel level, Goat body, long timestamp) {
	}

	private static boolean isActive(Goat goat) {
		RoutePurpose purpose = GoatClimb.routePurpose(goat);
		return purpose != null && purpose != RoutePurpose.FORAGE;
	}
}
