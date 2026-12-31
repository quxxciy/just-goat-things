package com.justgoatthings.compat.jade;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.horn.GoatHornCaps;
import com.justgoatthings.horn.GoatHorns;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.goat.Goat;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IServerDataProvider;

/**
 * Sends the synced horn presence and sharpness of the hovered goat to the Jade client tooltip.
 */
public enum GoatHornServerDataProvider implements IServerDataProvider<EntityAccessor> {
	INSTANCE;

	@Override
	public void appendServerData(CompoundTag data, EntityAccessor accessor) {
		if (!(accessor.getEntity() instanceof Goat goat)) {
			return;
		}

		// Horn caps are shown for wild and tamed goats; the existing sharpness lines remain tamed-only.
		if (GoatHornCaps.isCapped(goat)) {
			data.putBoolean(GoatHornJadeData.HORN_CAPPED, true);
		}

		if (!GoatTaming.isTamed(goat)) {
			return;
		}

		data.putBoolean(GoatHornJadeData.HAS_LEFT_HORN, goat.hasLeftHorn());
		data.putBoolean(GoatHornJadeData.HAS_RIGHT_HORN, goat.hasRightHorn());
		data.putInt(GoatHornJadeData.LEFT_SHARPNESS, GoatHorns.sharpness(goat, true));
		data.putInt(GoatHornJadeData.RIGHT_SHARPNESS, GoatHorns.sharpness(goat, false));
	}

	@Override
	public boolean shouldRequestData(EntityAccessor accessor) {
		// This runs on the client, where the server-side taming flag is not available. Always ask; the tamed check
		// happens in appendServerData so wild goats still send no horn keys and show no horn lines.
		return accessor.getEntity() instanceof Goat;
	}

	@Override
	public Identifier getUid() {
		return JustGoatThings.id("goat_horns");
	}
}
