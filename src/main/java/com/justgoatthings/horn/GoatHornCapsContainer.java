package com.justgoatthings.horn;

import com.justgoatthings.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * One-slot, entity-backed container for horn caps. The slot only accepts the caps item on a tamed adult goat with at
 * least one horn. The screen itself is already restricted to the owner, like the saddle and boots slots.
 */
public final class GoatHornCapsContainer implements Container {
	private final Goat goat;

	public GoatHornCapsContainer(Goat goat) {
		this.goat = goat;
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	@Override
	public boolean isEmpty() {
		return GoatHornCaps.getCaps(this.goat).isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return slot == 0 ? GoatHornCaps.getCaps(this.goat) : ItemStack.EMPTY;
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
		GoatHornCaps.setCaps(this.goat, current.copyWithCount(current.getCount() - amount));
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

		if (!this.canPlaceItem(slot, stack)) {
			GoatHornCaps.setCaps(this.goat, ItemStack.EMPTY);
		} else {
			GoatHornCaps.setCaps(this.goat, stack.copyWithCount(1));
		}
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public void setChanged() {
		// setCaps already mirrors the item presence to the synced HornCapped flag.
	}

	@Override
	public boolean stillValid(Player player) {
		return this.goat.isAlive() && player.isWithinEntityInteractionRange(this.goat, 4.0);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot == 0 && stack.is(ModItems.GOAT_HORN_CAPS.get()) && GoatHornCaps.canUseSlot(this.goat);
	}

	@Override
	public void clearContent() {
		GoatHornCaps.setCaps(this.goat, ItemStack.EMPTY);
	}
}
