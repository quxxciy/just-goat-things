package com.justgoatthings.compat.jade.client;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.compat.jade.SaltVeinJadeData;
import com.justgoatthings.registry.ModBlocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * Formats the salt amount or restore progress sent by {@link com.justgoatthings.compat.jade.SaltVeinServerDataProvider}.
 */
public enum SaltVeinClientProvider implements IBlockComponentProvider {
	INSTANCE;

	private static final String SALT_KEY = "tooltip.justgoatthings.salt";
	private static final String REGEN_KEY = "tooltip.justgoatthings.regen";

	@Override
	public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
		CompoundTag data = accessor.getServerData();

		if (!data.contains(SaltVeinJadeData.SALT)) {
			return;
		}

		Block block = accessor.getBlock();
		int salt = data.getIntOr(SaltVeinJadeData.SALT, 0);
		int maxSalt = data.getIntOr(SaltVeinJadeData.MAX_SALT, 0);
		int regenPercent = data.getIntOr(SaltVeinJadeData.REGEN_PERCENT, 0);

		if (block == ModBlocks.DEPLETED_CALCITE.get()) {
			tooltip.add(Component.translatable(REGEN_KEY, regenPercent));
			return;
		}

		tooltip.add(Component.translatable(SALT_KEY, salt, maxSalt));

		if (block == ModBlocks.ROCK_SALT.get() && salt < maxSalt) {
			tooltip.add(Component.translatable(REGEN_KEY, regenPercent));
		}
	}

	@Override
	public Identifier getUid() {
		return JustGoatThings.id("salt_vein");
	}
}
