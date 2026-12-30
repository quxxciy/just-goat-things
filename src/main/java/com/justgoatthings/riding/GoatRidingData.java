package com.justgoatthings.riding;

import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side riding bookkeeping. The saddle flag and ram countdown are synced through
 * {@code SynchedEntityData} by {@link com.justgoatthings.mixin.GoatMixin} and are not saved in NBT.
 * The previous ram position is server-only transient state used for the swept collision check.
 */
public final class GoatRidingData {
	private boolean rammed;
	private @Nullable Vec3 lastRamPosition;

	public boolean isRammed() {
		return this.rammed;
	}

	public void setRammed(boolean rammed) {
		this.rammed = rammed;
	}

	public @Nullable Vec3 getLastRamPosition() {
		return this.lastRamPosition;
	}

	public void setLastRamPosition(@Nullable Vec3 lastRamPosition) {
		this.lastRamPosition = lastRamPosition;
	}

	public void resetTransient() {
		this.rammed = false;
		this.lastRamPosition = null;
	}
}
