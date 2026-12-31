package com.justgoatthings.horn.client;

/**
 * Extra render state for the player horns overlay. The value is extracted directly from the head slot, because the
 * vanilla {@code headEquipment} state is only populated for items that have an equipment asset; the decorative horns
 * item deliberately has none.
 */
public interface PlayerGoatHornsRenderState {
	boolean jgt$wearingGoatHorns();

	void jgt$setWearingGoatHorns(boolean wearing);
}
