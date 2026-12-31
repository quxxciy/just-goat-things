package com.justgoatthings.boots;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Fall mitigation for dipped goat fur boots.
 *
 * <p>The hook runs after the vanilla fall-damage calculation. For goats that means after the existing -10 reduction,
 * exactly as required; for players the full fall damage enters the boot formula. Durability loss is based on the
 * absorbed part, and a pair with insufficient durability absorbs only what its remaining durability can pay for
 * before breaking and letting the rest of the damage through.</p>
 */
public final class BootsFalls {
	private BootsFalls() {
	}

	public static void handleFallDamage(LivingEntity entity, DamageSource source, float afterBase) {
		if (!(entity.level() instanceof ServerLevel)) {
			entity.hurt(source, afterBase);
			return;
		}

		ItemStack boots;
		String target;
		float rawDamage;

		if (entity instanceof Goat goat) {
			boots = GoatBoots.getBoots(goat);
			target = "goat";
			// Goat.calculateFallDamage is super.calculateFallDamage(...) - 10. The redirected call only happens for
			// positive results, so the value before that vanilla reduction is the observed value plus 10.
			rawDamage = afterBase + 10.0F;
		} else if (entity instanceof Player player) {
			boots = player.getItemBySlot(EquipmentSlot.FEET);
			target = "player";
			rawDamage = afterBase;
		} else {
			entity.hurt(source, afterBase);
			return;
		}

		if (!GoatFurBootsItem.isDipped(boots) || afterBase <= 0.0F) {
			entity.hurt(source, afterBase);
			return;
		}

		// A goat's vanilla -10 has already been applied above. With dipped boots the goat must negate the whole
		// remaining fall damage, not merely the player-configured fraction. The configured fraction still governs
		// players, where there is no vanilla -10 reduction.
		double percent = entity instanceof Goat ? 1.0 : JustGoatThingsConfig.goatFurBootsAbsorbPercent();

		if (percent <= 0.0) {
			entity.hurt(source, afterBase);
			return;
		}

		double perDamage = JustGoatThingsConfig.goatFurBootsDurabilityPerDamage();
		double absorbed = afterBase * percent;
		int remaining = Math.max(0, boots.getMaxDamage() - boots.getDamageValue());
		int loss = roundLoss(absorbed, perDamage);

		if (loss > remaining) {
			if (perDamage > 0.0) {
				absorbed = Math.min(absorbed, remaining / perDamage);
				loss = remaining;
			} else {
				// A zero durability cost is explicitly allowed by config; it cannot be limited by durability.
				loss = 0;
			}
		}

		// An item already at zero durability must still break here instead of absorbing for free.
		if (remaining <= 0 && loss == 0 && perDamage > 0.0) {
			loss = 1;
			absorbed = 0.0;
		}

		float finalDamage = (float)Math.max(0.0, afterBase - absorbed);
		boolean wasBoots = !boots.isEmpty();
		boots.hurtAndBreak(loss, entity, EquipmentSlot.FEET);

		if (entity instanceof Goat goat) {
			GoatBoots.sync(goat);
		}

		int durabilityLeft = boots.isEmpty() ? 0 : Math.max(0, boots.getMaxDamage() - boots.getDamageValue());
		JustGoatThings.LOGGER.info(
			"[boots] ABSORB target={} id={} rawDamage={} afterBase={} absorbed={} final={} durabilityLeft={}",
			target,
			entity.getUUID(),
			GoatTaming.fmt(rawDamage),
			GoatTaming.fmt(afterBase),
			GoatTaming.fmt(absorbed),
			GoatTaming.fmt(finalDamage),
			durabilityLeft
		);

		if (wasBoots && boots.isEmpty()) {
			JustGoatThings.LOGGER.info("[boots] BREAK target={} id={}", target, entity.getUUID());
		}

		if (finalDamage > 0.0F) {
			entity.hurt(source, finalDamage);
		}
	}

	private static int roundLoss(double absorbed, double perDamage) {
		return (int)Math.round(absorbed * perDamage);
	}
}
