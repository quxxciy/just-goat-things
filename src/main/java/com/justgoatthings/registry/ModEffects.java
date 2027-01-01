package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Status effects added by the mod. The mountain outcast effect is only a visible marker: the actual curse comes from
 * the cursed goat horn item, not from the effect itself.
 */
public final class ModEffects {
	private static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(
		BuiltInRegistries.MOB_EFFECT,
		JustGoatThings.MOD_ID
	);
	private static final MobEffect MOUNTAIN_OUTCAST_EFFECT = new MountainOutcastEffect();
	public static final Holder<MobEffect> MOUNTAIN_OUTCAST = MOB_EFFECTS.register(
		"mountain_outcast",
		() -> MOUNTAIN_OUTCAST_EFFECT
	);

	private ModEffects() {
	}

	public static void register(IEventBus modEventBus) {
		MOB_EFFECTS.register(modEventBus);
	}

	private static final class MountainOutcastEffect extends MobEffect {
		private MountainOutcastEffect() {
			super(MobEffectCategory.NEUTRAL, 0x6B5A8E);
		}
	}
}
