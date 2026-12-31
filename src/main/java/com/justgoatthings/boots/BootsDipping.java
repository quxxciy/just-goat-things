package com.justgoatthings.boots;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.advancement.GoatActions;
import com.justgoatthings.advancement.GoatAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.UUID;

/**
 * Right-clicking powder snow with regular goat fur boots dips them in place. The powder snow block is only a medium:
 * it is never replaced, consumed or otherwise modified.
 */
public final class BootsDipping {
	private BootsDipping() {
	}

	public static InteractionResult useItemOn(
		ItemStack stack,
		BlockState state,
		Level level,
		BlockPos pos,
		Player player,
		InteractionHand hand,
		BlockHitResult hitResult
	) {
		if (player.isSpectator() || state.getBlock() != Blocks.POWDER_SNOW || !GoatFurBootsItem.isBoots(stack)) {
			return null;
		}

		// Already dipped: no component change, no new UUID and no log. Return success so the gesture is still consumed.
		if (GoatFurBootsItem.isDipped(stack)) {
			return InteractionResult.SUCCESS;
		}

		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}

		UUID id = GoatFurBootsItem.dip(stack);

		if (id == null) {
			return InteractionResult.SUCCESS;
		}

		serverLevel.playSound(
			null,
			pos,
			SoundEvents.POWDER_SNOW_STEP,
			SoundSource.BLOCKS,
			0.8F,
			1.0F
		);
		JustGoatThings.LOGGER.info("[boots] DIP item_uuid={} method=powder_snow_block", id);
		GoatAdvancements.award(player, GoatActions.DIP_BOOTS);
		return InteractionResult.SUCCESS;
	}
}
