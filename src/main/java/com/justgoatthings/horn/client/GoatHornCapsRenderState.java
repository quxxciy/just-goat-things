package com.justgoatthings.horn.client;

/**
 * Extra render state for the horn-caps overlay. The value comes from the goat's synced {@code HornCapped} flag.
 */
public interface GoatHornCapsRenderState {
	boolean jgt$hasHornCaps();

	void jgt$setHornCaps(boolean capped);
}
