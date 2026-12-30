package com.justgoatthings.riding;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side riding bookkeeping. The saddle is a real item in the goat's single saddle slot; the corresponding
 * synced flag and ram countdown are synced through {@code SynchedEntityData} by
 * {@link com.justgoatthings.mixin.GoatMixin}. The previous ram position and head-lowering marker are server-only
 * transient state.
 */
public final class GoatRidingData {
	private boolean rammed;
	private @Nullable Vec3 lastRamPosition;
	private boolean headLowered;
	private ItemStack saddle = ItemStack.EMPTY;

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

	public boolean isHeadLowered() {
		return this.headLowered;
	}

	public void setHeadLowered(boolean headLowered) {
		this.headLowered = headLowered;
	}

	public ItemStack getSaddle() {
		return this.saddle;
	}

	public void setSaddle(ItemStack saddle) {
		this.saddle = saddle == null ? ItemStack.EMPTY : saddle;
	}

	public void resetTransient() {
		this.rammed = false;
		this.lastRamPosition = null;
		this.headLowered = false;
	}
}
