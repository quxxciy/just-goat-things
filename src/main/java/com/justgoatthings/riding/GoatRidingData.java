package com.justgoatthings.riding;

import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side riding bookkeeping. The saddle flag and charge countdown are synced through
 * {@code SynchedEntityData} by {@link com.justgoatthings.mixin.GoatMixin} and are not saved in NBT.
 * The cooldown and the previous charge position are server-only transient state.
 */
public final class GoatRidingData {
	private boolean chargeRammed;
	private int chargeCooldownTicks;
	private boolean lastJumpHeld;
	private @Nullable Vec3 lastChargePosition;

	public boolean isChargeRammed() {
		return this.chargeRammed;
	}

	public void setChargeRammed(boolean chargeRammed) {
		this.chargeRammed = chargeRammed;
	}

	public int getChargeCooldownTicks() {
		return this.chargeCooldownTicks;
	}

	public void setChargeCooldownTicks(int chargeCooldownTicks) {
		this.chargeCooldownTicks = Math.max(0, chargeCooldownTicks);
	}

	public boolean isLastJumpHeld() {
		return this.lastJumpHeld;
	}

	public void setLastJumpHeld(boolean lastJumpHeld) {
		this.lastJumpHeld = lastJumpHeld;
	}

	public @Nullable Vec3 getLastChargePosition() {
		return this.lastChargePosition;
	}

	public void setLastChargePosition(@Nullable Vec3 lastChargePosition) {
		this.lastChargePosition = lastChargePosition;
	}

	public void resetTransient() {
		this.chargeRammed = false;
		this.chargeCooldownTicks = 0;
		this.lastJumpHeld = false;
		this.lastChargePosition = null;
	}
}
