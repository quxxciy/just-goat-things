package com.justgoatthings.compat.jade.client;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.compat.jade.GoatHornJadeData;
import com.justgoatthings.horn.GoatHorns;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * Adds one sharpness line per present horn. The percentage formatting comes from GoatHorns, the same helper the goat
 * inventory screen uses.
 */
public enum GoatHornClientProvider implements IEntityComponentProvider {
	INSTANCE;

	@Override
	public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
		CompoundTag data = accessor.getServerData();

		if (data.getBooleanOr(GoatHornJadeData.HAS_LEFT_HORN, false)) {
			tooltip.add(GoatHorns.sideTooltip(
				true,
				data.getIntOr(GoatHornJadeData.LEFT_SHARPNESS, GoatHorns.maxSharpnessRaw())
			));
		}

		if (data.getBooleanOr(GoatHornJadeData.HAS_RIGHT_HORN, false)) {
			tooltip.add(GoatHorns.sideTooltip(
				false,
				data.getIntOr(GoatHornJadeData.RIGHT_SHARPNESS, GoatHorns.maxSharpnessRaw())
			));
		}

		if (data.getBooleanOr(GoatHornJadeData.HORN_CAPPED, false)) {
			tooltip.add(GoatHorns.capsTooltip());
		}
	}

	@Override
	public Identifier getUid() {
		return JustGoatThings.id("goat_horns");
	}
}
