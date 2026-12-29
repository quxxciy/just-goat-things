package com.justgoatthings;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * Small healing helper shared by licking and salted wheat feeding.
 */
public final class GoatHealing {
	private GoatHealing() {
	}

	/**
	 * A successful lick has a configurable chance (default 50%) to heal the goat by half a heart.
	 */
	public static void tryHealFromLick(ServerLevel level, Goat goat) {
		if (level.getRandom().nextDouble() < JustGoatThingsConfig.lickHealChance()) {
			heal(level, goat, "lick");
		}
	}

	/**
	 * Heals deterministically. Salted wheat uses this for tamed goats (always half a heart by default).
	 */
	public static void heal(ServerLevel level, Goat goat, String source) {
		float before = goat.getHealth();

		if (before >= goat.getMaxHealth()) {
			return;
		}

		goat.heal((float)JustGoatThingsConfig.healAmount());
		float after = goat.getHealth();

		if (after > before) {
			JustGoatThings.LOGGER.info(
				"[heal] goat={} source={} health={}->{}",
				GoatTaming.goatDesc(goat),
				source,
				GoatTaming.fmt(before),
				GoatTaming.fmt(after)
			);
		}
	}
}
