package com.justgoatthings.riding;

import com.justgoatthings.boots.GoatBoots;
import com.justgoatthings.boots.GoatFurBootsItem;
import com.justgoatthings.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Saddle and boots slots plus the player's inventory. The goat is rendered by the client screen, so the menu also
 * carries the goat reference; the server passes an entity id to the client through an extended menu type.
 */
public final class GoatInventoryMenu extends AbstractContainerMenu {
	private static final int SADDLE_SLOT = 0;
	private static final int BOOTS_SLOT = 1;
	private static final int MAIN_START = 2;
	private static final int MAIN_END = 29;
	private static final int HOTBAR_START = 29;
	private static final int HOTBAR_END = 38;
	private final @Nullable Goat goat;

	public GoatInventoryMenu(int containerId, Inventory playerInventory, Goat goat) {
		super(com.justgoatthings.registry.ModMenus.GOAT_INVENTORY, containerId);
		this.goat = goat;
		Container saddleContainer;
		Container bootsContainer;

		if (goat != null && !playerInventory.player.level().isClientSide()) {
			saddleContainer = GoatRiding.saddleInventory(goat);
			bootsContainer = GoatBoots.bootsInventory(goat);
		} else {
			// The client sees the slot contents through normal container synchronization; it must not write the
			// items into the client-side goat data.
			saddleContainer = new SimpleContainer(1);
			bootsContainer = new SimpleContainer(1);
		}

		this.addSlot(new Slot(saddleContainer, 0, 8, 18) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(ModItems.GOAT_SADDLE);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		this.addSlot(new Slot(bootsContainer, 0, 8, 36) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return GoatFurBootsItem.isDipped(stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		this.addStandardInventorySlots(playerInventory, 8, 84);
	}

	public GoatInventoryMenu(int containerId, Inventory playerInventory, int goatId) {
		this(containerId, playerInventory, findGoat(playerInventory, goatId));
	}

	private static @Nullable Goat findGoat(Inventory inventory, int goatId) {
		Entity entity = inventory.player.level().getEntity(goatId);
		return entity instanceof Goat goat ? goat : null;
	}

	public @Nullable Goat getGoat() {
		return this.goat;
	}

	@Override
	public boolean stillValid(Player player) {
		if (this.goat == null || !this.goat.isAlive() || this.goat.level() != player.level()) {
			return false;
		}

		if (!player.isWithinEntityInteractionRange(this.goat, 4.0)) {
			return false;
		}

		// Tamed and owner are server-side NBT; the client must keep the screen open while the server validates it.
		return !(this.goat.level() instanceof net.minecraft.server.level.ServerLevel)
			|| (GoatRiding.canOpenInventory(this.goat, player) && GoatRiding.isOwner(this.goat, player));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);

		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack result = stack.copy();

		if (slotIndex == SADDLE_SLOT || slotIndex == BOOTS_SLOT) {
			if (!this.moveItemStackTo(stack, MAIN_START, HOTBAR_END, true)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.is(ModItems.GOAT_SADDLE) && !this.slots.get(SADDLE_SLOT).hasItem()) {
			if (!this.moveItemStackTo(stack, SADDLE_SLOT, SADDLE_SLOT + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (GoatFurBootsItem.isDipped(stack) && !this.slots.get(BOOTS_SLOT).hasItem()) {
			if (!this.moveItemStackTo(stack, BOOTS_SLOT, BOOTS_SLOT + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (slotIndex < HOTBAR_START) {
			if (!this.moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
				return ItemStack.EMPTY;
			}
		} else if (!this.moveItemStackTo(stack, MAIN_START, MAIN_END, false)) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		return result;
	}
}
