package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTab {
	public static final ResourceKey<CreativeModeTab> KEY = ResourceKey.create(
		Registries.CREATIVE_MODE_TAB,
		JustGoatThings.id("justgoatthings")
	);
	public static final CreativeModeTab TAB = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		KEY,
		FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.justgoatthings"))
			.icon(() -> new ItemStack(ModItems.SALT_DUST))
			.displayItems((parameters, output) -> {
				output.accept(ModItems.SALT_DUST);
				output.accept(ModItems.SALTED_WHEAT);
				output.accept(ModItems.SALTED_BREAD);
				output.accept(ModItems.ROCK_SALT);
				output.accept(ModItems.MOUNTAIN_CALCITE);
				output.accept(ModItems.GOAT_FUR);
				output.accept(ModItems.GOAT_SADDLE);
				output.accept(ModItems.GOAT_HORN_CAPS);
				output.accept(ModItems.GOAT_HORNS);
				output.accept(ModItems.GOAT_FUR_BOOTS);
				output.accept(ModItems.SALT_ON_A_STICK);
				output.accept(ModItems.HORN_SHEARS);
				output.accept(ModItems.GOAT_WHETSTONE);
			})
			.build()
	);

	private ModCreativeTab() {
	}

	public static void register() {
		// Static initialisation registers the creative tab.
	}
}
