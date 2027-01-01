package com.justgoatthings.boots;

import com.justgoatthings.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * One-slot, entity-backed container for the goat's boots. The slot only accepts dipped goat fur boots.
 */
public final class GoatBootsContainer implements Container {
	private final Goat goat;

	public GoatBootsContainer(Goat goat) {
		this.goat = goat;
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	@Override
	public boolean isEmpty() {
		return GoatBoots.getBoots(this.goat).isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return slot == 0 ? GoatBoots.getBoots(this.goat) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		if (slot != 0) {
			return ItemStack.EMPTY;
		}

		ItemStack current = this.getItem(0);

		if (current.isEmpty()) {
			return ItemStack.EMPTY;
		}

		int amount = Math.min(count, current.getCount());
		ItemStack removed = current.copyWithCount(amount);
		GoatBoots.setBoots(this.goat, current.copyWithCount(current.getCount() - amount), false);
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return this.removeItem(slot, this.getMaxStackSize());
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot != 0) {
			return;
		}

		GoatBoots.setBoots(this.goat, stack, true);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public void setChanged() {
		// setBoots already mirrors the item to the synced data.
	}

	@Override
	public boolean stillValid(Player player) {
		return this.goat.isAlive() && player.isWithinEntityInteractionRange(this.goat, 4.0);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot == 0 && stack.is(ModItems.GOAT_FUR_BOOTS.get()) && GoatFurBootsItem.isDipped(stack);
	}

	@Override
	public void clearContent() {
		GoatBoots.clearBoots(this.goat);
	}
}
