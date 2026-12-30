package com.justgoatthings.block;

import com.justgoatthings.horn.GoatHorns;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A standalone whetstone for removed goat horns. It has no vanilla grindstone UI, repairs or enchantment removal:
 * right-clicking it with a horn item only restores the horn's sharpness to the configured maximum.
 */
public class GoatWhetstoneBlock extends Block {
	public GoatWhetstoneBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useItemOn(
		ItemStack stack,
		BlockState state,
		Level level,
		BlockPos pos,
		Player player,
		InteractionHand hand,
		BlockHitResult hitResult
	) {
		if (!stack.is(Items.GOAT_HORN)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
		}

		if (level instanceof ServerLevel serverLevel) {
			GoatHorns.sharpen(serverLevel, pos, player, stack);
		}

		return InteractionResult.SUCCESS;
	}
}
