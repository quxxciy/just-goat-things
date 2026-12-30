package com.justgoatthings.block;

import com.justgoatthings.horn.GoatHorns;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A standalone whetstone for removed goat horns. It has no vanilla grindstone UI, repairs or enchantment removal:
 * right-clicking it with a horn item only restores the horn's sharpness to the configured maximum.
 */
public class GoatWhetstoneBlock extends Block {
	/**
	 * Matches the element boxes of the block model, so the whetstone is a proper non-full block: players can walk
	 * through the empty part, and light/culling do not treat it as a solid cube.
	 */
	private static final VoxelShape SHAPE = Shapes.or(
		Block.box(1.0, 0.0, 4.0, 15.0, 3.0, 12.0),
		Block.box(2.0, 3.0, 5.0, 4.0, 10.0, 11.0),
		Block.box(12.0, 3.0, 5.0, 14.0, 10.0, 11.0),
		Block.box(4.0, 4.0, 3.0, 12.0, 10.0, 13.0),
		Block.box(12.0, 6.0, 6.0, 15.0, 8.0, 10.0),
		Block.box(2.0, 10.0, 4.0, 14.0, 12.0, 12.0)
	);

	public GoatWhetstoneBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(
		BlockState state,
		BlockGetter level,
		BlockPos pos,
		CollisionContext context
	) {
		return SHAPE;
	}

	@Override
	protected VoxelShape getCollisionShape(
		BlockState state,
		BlockGetter level,
		BlockPos pos,
		CollisionContext context
	) {
		return SHAPE;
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
