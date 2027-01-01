package com.justgoatthings.block;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.horn.GoatHorns;
import com.justgoatthings.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Stores the whetstone's remaining durability. The three visual damage stages live in the block state ({@code wear}),
 * so clients see them without syncing this block entity; only the exact remaining durability is server-side data.
 */
public class GoatWhetstoneBlockEntity extends BlockEntity {
	private static final String DURABILITY_TAG = "Durability";

	private int durability = -1;

	public GoatWhetstoneBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.WHETSTONE.get(), pos, state);
	}

	public static int totalDurability() {
		return Math.max(1, JustGoatThingsConfig.whetstoneDurability());
	}

	/**
	 * Remaining durability. A whetstone from an old world has no block entity data yet and starts full; a value above
	 * the configured total (the config was lowered) is clamped to the total.
	 */
	public int durability() {
		int total = totalDurability();
		return this.durability < 0 ? total : Math.min(this.durability, total);
	}

	public int wearStage() {
		return wearStage(durability(), totalDurability());
	}

	/**
	 * Splits the configured durability into three equal visual stages: wear 0 (whole), 1 (chipped), 2 (heavily chipped).
	 * At 24 durability that is 24-17, 16-9 and 8-1 remaining.
	 */
	public static int wearStage(int remaining, int total) {
		int safeTotal = Math.max(1, total);
		int spent = safeTotal - Math.max(0, Math.min(remaining, safeTotal));

		if (spent <= 0) {
			return 0;
		}

		return Math.min(2, (int)((long)spent * 3L / safeTotal));
	}

	/**
	 * Called after a successful sharpening. With the configured chance one durability point is spent; the last point
	 * breaks the whetstone like an anvil and drops nothing.
	 */
	public void wearAfterSharpening(Level level, BlockPos pos, BlockState state) {
		if (level.isClientSide()) {
			return;
		}

		if (level.getRandom().nextDouble() >= JustGoatThingsConfig.whetstoneWearChance()) {
			return;
		}

		int total = totalDurability();
		int current = durability();

		if (current <= 1) {
			GoatHorns.log("WHETSTONE BREAK pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ());
			level.destroyBlock(pos, false);
			return;
		}

		int next = current - 1;
		int stage = wearStage(next, total);
		this.durability = next;

		if (state.getValue(GoatWhetstoneBlock.WEAR) != stage) {
			level.setBlock(pos, state.setValue(GoatWhetstoneBlock.WEAR, stage), 3);
		}

		this.setChanged();
		GoatHorns.log("WHETSTONE wear durability=" + next + "/" + total + " stage=" + stage);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(DURABILITY_TAG, durability());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.durability = input.getIntOr(DURABILITY_TAG, -1);
	}
}
