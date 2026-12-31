package com.justgoatthings.boots;

import net.minecraft.world.item.ItemStack;

public interface GoatBootsAccess {
	GoatBootsData jgt$getBootsData();

	ItemStack jgt$getSyncedBoots();

	void jgt$setSyncedBoots(ItemStack stack);
}
