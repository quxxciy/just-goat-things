package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTab {
	public static final ResourceKey<CreativeModeTab> KEY = ResourceKey.create(
		Registries.CREATIVE_MODE_TAB,
		JustGoatThings.id("justgoatthings")
	);
	private static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		JustGoatThings.MOD_ID
	);
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_MODE_TABS.register(
		"justgoatthings",
		() -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.justgoatthings"))
			.icon(() -> new ItemStack(ModItems.SALT_DUST.get()))
			.displayItems((parameters, output) -> {
				output.accept(ModItems.SALT_DUST.get());
				output.accept(ModItems.SALTED_WHEAT.get());
				output.accept(ModItems.SALTED_BREAD.get());
				output.accept(ModItems.ROCK_SALT.get());
				output.accept(ModItems.MOUNTAIN_CALCITE.get());
				output.accept(ModItems.GOAT_FUR.get());
				output.accept(ModItems.GOAT_SADDLE.get());
				output.accept(ModItems.GOAT_HORN_CAPS.get());
				output.accept(ModItems.GOAT_HORNS.get());
				output.accept(ModItems.GOAT_FUR_BOOTS.get());
				output.accept(ModItems.SALT_ON_A_STICK.get());
				output.accept(ModItems.HORN_SHEARS.get());
				output.accept(ModItems.GOAT_WHETSTONE.get());
			})
			.build()
	);

	private ModCreativeTab() {
	}

	public static void register(IEventBus modEventBus) {
		CREATIVE_MODE_TABS.register(modEventBus);
	}
}
