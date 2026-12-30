package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.riding.GoatInventoryMenu;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
	public static final MenuType<GoatInventoryMenu> GOAT_INVENTORY = Registry.register(
		BuiltInRegistries.MENU,
		JustGoatThings.id("goat_inventory"),
		new ExtendedMenuType<>(
			(containerId, inventory, goatId) -> new GoatInventoryMenu(containerId, inventory, goatId),
			ByteBufCodecs.VAR_INT
		)
	);

	private ModMenus() {
	}

	public static void register() {
		// Static initialisation registers the menu type.
	}
}
