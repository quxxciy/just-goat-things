package com.justgoatthings.horn;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Horn caps item. It is ordinary, single-stack equipment and intentionally not damageable.
 */
public final class GoatHornCapsItem extends Item {
	public GoatHornCapsItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(
		ItemStack stack,
		TooltipContext context,
		TooltipDisplay display,
		Consumer<Component> tooltip,
		TooltipFlag flag
	) {
		tooltip.accept(Component.translatable("tooltip.justgoatthings.goat_horn_caps"));
	}
}
