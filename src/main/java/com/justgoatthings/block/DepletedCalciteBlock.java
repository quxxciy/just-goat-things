package com.justgoatthings.block;

import com.justgoatthings.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class DepletedCalciteBlock extends BaseEntityBlock {
	private static final MapCodec<DepletedCalciteBlock> CODEC = simpleCodec(DepletedCalciteBlock::new);

	public DepletedCalciteBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DepletedCalciteBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		Level level,
		BlockState state,
		BlockEntityType<T> type
	) {
		return level.isClientSide()
			? null
			: createTickerHelper(type, ModBlockEntities.DEPLETED_CALCITE.get(), DepletedCalciteBlockEntity::serverTick);
	}

	/**
	 * Depleted calcite from an old world may not have a block entity yet. A random tick asks the chunk for it, which
	 * creates and registers the block entity and starts its rain timer.
	 */
	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!(level.getBlockEntity(pos) instanceof DepletedCalciteBlockEntity)) {
			level.getBlockEntity(pos);
		}
	}
}
