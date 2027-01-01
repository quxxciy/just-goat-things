package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.riding.GoatInventoryMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
	private static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(
		BuiltInRegistries.MENU,
		JustGoatThings.MOD_ID
	);
	public static final DeferredHolder<MenuType<?>, MenuType<GoatInventoryMenu>> GOAT_INVENTORY =
		MENU_TYPES.register("goat_inventory", () -> IMenuTypeExtension.create(
			(containerId, inventory, data) -> new GoatInventoryMenu(containerId, inventory, data.readVarInt())
		));

	private ModMenus() {
	}

	public static void register(IEventBus modEventBus) {
		MENU_TYPES.register(modEventBus);
	}
}
