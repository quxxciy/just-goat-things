package com.justgoatthings.riding;

import com.justgoatthings.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The goat's single saddle slot. It is backed by the goat's server-side riding data, so removing the saddle through
 * the inventory screen follows the same path as putting it on with the saddle item.
 */
public final class GoatSaddleContainer implements Container {
	private final Goat goat;

	public GoatSaddleContainer(Goat goat) {
		this.goat = goat;
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	@Override
	public boolean isEmpty() {
		return GoatRiding.getSaddleStack(this.goat).isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return slot == 0 ? GoatRiding.getSaddleStack(this.goat) : ItemStack.EMPTY;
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
		GoatRiding.setSaddleStack(this.goat, current.copyWithCount(current.getCount() - amount));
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

		if (stack == null || stack.isEmpty() || !stack.is(ModItems.GOAT_SADDLE.get())) {
			GoatRiding.setSaddleStack(this.goat, ItemStack.EMPTY);
		} else {
			GoatRiding.setSaddleStack(this.goat, stack.copyWithCount(1));
		}
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public void setChanged() {
		// setItem/setSaddleStack already update the synced saddle flag and the server-side item; there is nothing
		// else to mark dirty for this entity-backed container.
	}

	@Override
	public boolean stillValid(Player player) {
		return this.goat.isAlive() && player.isWithinEntityInteractionRange(this.goat, 4.0);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot == 0 && stack.is(ModItems.GOAT_SADDLE.get());
	}

	@Override
	public void clearContent() {
		GoatRiding.setSaddleStack(this.goat, ItemStack.EMPTY);
	}
}
