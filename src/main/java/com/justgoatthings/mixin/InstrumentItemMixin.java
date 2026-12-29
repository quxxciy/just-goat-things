package com.justgoatthings.mixin;

import com.justgoatthings.taming.GoatTaming;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Using a goat horn calls the nearest tamed goat owned by the player.
 * The actual horn sound, durability and cooldown remain vanilla.
 */
@Mixin(InstrumentItem.class)
public abstract class InstrumentItemMixin {
	@Inject(method = "use", at = @At("HEAD"))
	private void jgt$callTamedGoat(
		Level level,
		Player player,
		InteractionHand hand,
		CallbackInfoReturnable<InteractionResult> cir
	) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}

		ItemStack stack = player.getItemInHand(hand);

		if (stack.is(Items.GOAT_HORN) && stack.get(DataComponents.INSTRUMENT) != null) {
			GoatTaming.callGoats(serverLevel, player);
		}
	}
}
