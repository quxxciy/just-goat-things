package com.justgoatthings.block;

import com.justgoatthings.registry.ModBlockEntities;
import com.justgoatthings.taming.GoatTaming;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

public class RockSaltBlock extends BaseEntityBlock {
	private static final MapCodec<RockSaltBlock> CODEC = simpleCodec(RockSaltBlock::new);
	public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 4);
	public static final BooleanProperty TAMING_USED = BooleanProperty.create("taming_used");

	public RockSaltBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, 4).setValue(TAMING_USED, false));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STAGE, TAMING_USED);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RockSaltBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		Level level,
		BlockState state,
		BlockEntityType<T> type
	) {
		return level.isClientSide()
			? null
			: createTickerHelper(type, ModBlockEntities.ROCK_SALT.get(), RockSaltBlockEntity::serverTick);
	}

	@Override
	public void setPlacedBy(
		Level level,
		BlockPos pos,
		BlockState state,
		@Nullable LivingEntity placer,
		ItemStack stack
	) {
		super.setPlacedBy(level, pos, state, placer, stack);

		if (level instanceof ServerLevel serverLevel && placer instanceof Player player) {
			GoatTaming.onSaltBlockPlaced(serverLevel, player, pos, state);
		}
	}
}
