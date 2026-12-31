package com.justgoatthings.boots.client;

/**
 * Extra render state used by the boot-cuff overlay. The value is derived from the goat's synced boot item, not from a
 * separate synced boolean.
 */
public interface GoatBootsRenderState {
	boolean jgt$hasGoatBoots();

	void jgt$setHasGoatBoots(boolean hasBoots);
}
