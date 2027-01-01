package com.justgoatthings.boots;

import com.justgoatthings.registry.ModDataComponents;
import com.justgoatthings.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * The single goat fur boots item. Both the regular and the snow-dipped state are the same registered item; the dipped
 * state is stored as the presence of the {@code justgoatthings:dipped} data component.
 */
public final class GoatFurBootsItem extends Item {
	public GoatFurBootsItem(Properties properties) {
		super(properties);
	}

	public static boolean isBoots(ItemStack stack) {
		return !stack.isEmpty() && stack.is(ModItems.GOAT_FUR_BOOTS.get());
	}

	public static boolean isDipped(ItemStack stack) {
		return isBoots(stack) && Boolean.TRUE.equals(stack.get(ModDataComponents.DIPPED.get()));
	}

	/**
	 * Creates a representative dipped stack for recipe viewers and tests. It has no item UUID because it is not a real
	 * dipped pair, only the component combination that selects the dipped model and behaviour.
	 */
	public static ItemStack createDippedStack() {
		ItemStack stack = new ItemStack(ModItems.GOAT_FUR_BOOTS.get());
		stack.set(ModDataComponents.DIPPED.get(), true);
		return stack;
	}

	/**
	 * Marks one stack as dipped. Returns the newly assigned item UUID, or {@code null} when the stack is not a regular
	 * pair of goat fur boots or is already dipped. The caller owns logging.
	 */
	public static @Nullable UUID dip(ItemStack stack) {
		if (!stack.is(ModItems.GOAT_FUR_BOOTS.get()) || isDipped(stack)) {
			return null;
		}

		UUID id = UUID.randomUUID();
		stack.set(ModDataComponents.DIPPED.get(), true);
		stack.set(ModDataComponents.BOOTS_ID.get(), id);
		return id;
	}
}
