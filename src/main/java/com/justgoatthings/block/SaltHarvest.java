package com.justgoatthings.block;

import com.justgoatthings.advancement.GoatActions;
import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.item.PickaxeMatcher;
import com.justgoatthings.registry.ModBlocks;
import com.justgoatthings.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Right-clicking mountain calcite or rock salt with any pickaxe yields salt dust. Ordinary calcite is not salted.
 */
public final class SaltHarvest {
	private SaltHarvest() {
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
		// BlockEvents.USE_ITEM_ON uses FIRST_NON_NULL in Fabric API 0.170.0: returning PASS would be treated as a
		// final result and cancel vanilla block interaction. Return null to let the vanilla path continue.
		if (!PickaxeMatcher.isPickaxe(stack) || player.isSpectator()) {
			return null;
		}

		if (state.getBlock() == ModBlocks.MOUNTAIN_CALCITE) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return InteractionResult.SUCCESS;
			}

			serverLevel.setBlock(pos, ModBlocks.DEPLETED_CALCITE.defaultBlockState(), 3);
			giveOrDrop(player, new ItemStack(ModItems.SALT_DUST));
			GoatAdvancements.award(player, GoatActions.SALT_HARVEST);
			serverLevel.playSound(null, pos, SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
			return InteractionResult.SUCCESS;
		}

		if (state.getBlock() == ModBlocks.ROCK_SALT) {
			int stage = state.getValue(RockSaltBlock.STAGE);
			if (stage <= 0) {
				return null;
			}

			if (!(level instanceof ServerLevel serverLevel)) {
				return InteractionResult.SUCCESS;
			}

			BlockState nextState = state.setValue(RockSaltBlock.STAGE, stage - 1);
			serverLevel.setBlock(pos, nextState, 3);

			if (nextState.getValue(RockSaltBlock.STAGE) == 0
				&& serverLevel.getBlockEntity(pos) instanceof RockSaltBlockEntity rockSalt) {
				rockSalt.startStoneTimer(serverLevel.getGameTime());
			}

			giveOrDrop(player, new ItemStack(ModItems.SALT_DUST));
			serverLevel.playSound(null, pos, SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
			return InteractionResult.SUCCESS;
		}

		return null;
	}

	private static void giveOrDrop(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, Prediction.PREDICTED);
		}
	}
}
