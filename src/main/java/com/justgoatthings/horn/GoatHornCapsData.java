package com.justgoatthings.horn;

import net.minecraft.world.item.ItemStack;

/**
 * Server-side contents of the goat's horn-caps slot. Tamed goats expose this stack through the inventory screen.
 * Wild goats use the same stack as an internal, non-visible slot; it does not need a separate field because taming
 * only changes how the goat is accessed, not where the caps are stored.
 */
public final class GoatHornCapsData {
	private ItemStack caps = ItemStack.EMPTY;

	public ItemStack getCaps() {
		return this.caps;
	}

	public void setCaps(ItemStack caps) {
		this.caps = caps == null ? ItemStack.EMPTY : caps;
	}
}
