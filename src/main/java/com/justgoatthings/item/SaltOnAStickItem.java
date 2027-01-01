package com.justgoatthings.item;

import com.justgoatthings.registry.ModItems;
import com.justgoatthings.riding.GoatRiding;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Salt on a stick. While riding a saddled goat it is the steering item; right-clicking with the rod in the main
 * hand starts a ram. The ram cooldown is the vanilla per-player item cooldown, so vanilla renders it on the rod slot.
 */
public final class SaltOnAStickItem extends Item {
	public SaltOnAStickItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return tryRam(level, player, hand);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		return tryRam(context.getLevel(), context.getPlayer(), context.getHand());
	}

	@Override
	public InteractionResult interactLivingEntity(
		ItemStack stack,
		Player player,
		LivingEntity target,
		InteractionHand hand
	) {
		return tryRam(player.level(), player, hand);
	}

	private static InteractionResult tryRam(Level level, Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || !(player.getVehicle() instanceof Goat goat)) {
			return InteractionResult.PASS;
		}

		ItemStack stack = player.getMainHandItem();

		if (!stack.is(ModItems.SALT_ON_A_STICK.get()) || player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}

		if (level instanceof ServerLevel serverLevel) {
			return GoatRiding.startRam(serverLevel, goat, player, stack)
				? InteractionResult.SUCCESS_SERVER
				: InteractionResult.PASS;
		}

		return InteractionResult.SUCCESS;
	}
}
