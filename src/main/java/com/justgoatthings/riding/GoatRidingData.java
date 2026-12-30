package com.justgoatthings.riding;

/**
 * Transient server-side riding bookkeeping. The saddle flag and charge timers are synced through
 * {@code SynchedEntityData} by {@link com.justgoatthings.mixin.GoatMixin} and are not saved in NBT.
 */
public final class GoatRidingData {
	private boolean chargeRammed;

	public boolean isChargeRammed() {
		return this.chargeRammed;
	}

	public void setChargeRammed(boolean chargeRammed) {
		this.chargeRammed = chargeRammed;
	}

	public void resetTransient() {
		this.chargeRammed = false;
	}
}
