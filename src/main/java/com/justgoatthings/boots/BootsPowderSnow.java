package com.justgoatthings.boots;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.config.JustGoatThingsConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.block.Blocks;

/**
 * Dipped boots let a goat walk on powder snow. The collision side lives in {@code PowderSnowBlock}; this class applies
 * the noticeable walking slowdown while the goat's supporting block is powder snow.
 */
public final class BootsPowderSnow {
	private static final Identifier SLOW_MODIFIER = JustGoatThings.id(
		"goat_fur_boots_powder_snow_slow"
	);

	private BootsPowderSnow() {
	}

	public static void tick(Goat goat) {
		AttributeInstance speed = goat.getAttribute(Attributes.MOVEMENT_SPEED);

		if (speed == null) {
			return;
		}

		boolean slow = GoatBoots.hasBoots(goat)
			&& goat.onGround()
			&& goat.getBlockStateOn().is(Blocks.POWDER_SNOW);

		if (!slow) {
			speed.removeModifier(SLOW_MODIFIER);
			return;
		}

		double amount = JustGoatThingsConfig.goatFurBootsPowderSnowSpeedMultiplier() - 1.0;
		AttributeModifier current = speed.getModifier(SLOW_MODIFIER);

		if (current != null && Double.compare(current.amount(), amount) == 0) {
			return;
		}

		if (current != null) {
			speed.removeModifier(SLOW_MODIFIER);
		}

		speed.addTransientModifier(new AttributeModifier(
			SLOW_MODIFIER,
			amount,
			AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
		));
	}
}
