package com.justgoatthings.boots;

import net.minecraft.world.item.ItemStack;

/**
 * Server-side boot slot contents. The item is mirrored to the client through a synced {@code ItemStack} accessor; no
 * separate boolean flag is needed because the renderer derives the visual state from the item itself.
 */
public final class GoatBootsData {
	private ItemStack boots = ItemStack.EMPTY;

	public ItemStack getBoots() {
		return this.boots;
	}

	public void setBoots(ItemStack boots) {
		this.boots = boots == null ? ItemStack.EMPTY : boots;
	}
}
