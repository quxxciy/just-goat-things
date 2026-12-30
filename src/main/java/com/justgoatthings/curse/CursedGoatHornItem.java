package com.justgoatthings.curse;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * The horn of a killed goat. It has no use: while it is carried or lying on the ground it marks its current owner as a
 * mountain outcast. The owner UUID lives inside the stack itself, so picking the horn up transfers the curse.
 */
public class CursedGoatHornItem extends Item {
	public CursedGoatHornItem(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
		if (owner instanceof Player player) {
			GoatCurse.onInventoryTick(stack, player);
		}
	}

	@Override
	public void appendHoverText(
		ItemStack stack,
		TooltipContext context,
		TooltipDisplay display,
		Consumer<Component> tooltip,
		TooltipFlag flag
	) {
		tooltip.accept(Component.translatable("item.justgoatthings.cursed_goat_horn.tooltip"));
	}
}
