package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Status effects added by the mod. The mountain outcast effect is only a visible marker: the actual curse comes from
 * the cursed goat horn item, not from the effect itself.
 */
public final class ModEffects {
	public static final Holder<MobEffect> MOUNTAIN_OUTCAST = Registry.registerForHolder(
		BuiltInRegistries.MOB_EFFECT,
		JustGoatThings.id("mountain_outcast"),
		new MountainOutcastEffect()
	);

	private ModEffects() {
	}

	public static void register() {
		// Static initialisation registers the effect.
	}

	private static final class MountainOutcastEffect extends MobEffect {
		private MountainOutcastEffect() {
			super(MobEffectCategory.NEUTRAL, 0x6B5A8E);
		}
	}
}
