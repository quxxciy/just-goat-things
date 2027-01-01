package com.justgoatthings.horn;

import com.justgoatthings.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Cosmetic goat horns for the player's head slot. The item itself carries no behaviour beyond being equippable; the
 * patience modifier reads the head slot and the render layer reads the same slot from the player render state.
 */
public final class PlayerGoatHornsItem extends Item {
	public PlayerGoatHornsItem(Properties properties) {
		super(properties);
	}

	public static boolean isWearing(ItemStack stack) {
		return !stack.isEmpty() && stack.is(ModItems.GOAT_HORNS.get());
	}

	public static boolean isWearing(Player player) {
		return isWearing(player.getItemBySlot(EquipmentSlot.HEAD));
	}

	@Override
	public void appendHoverText(
		ItemStack stack,
		TooltipContext context,
		TooltipDisplay display,
		Consumer<Component> tooltip,
		TooltipFlag flag
	) {
		tooltip.accept(Component.translatable("tooltip.justgoatthings.goat_horns"));
	}
}
