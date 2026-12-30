package com.justgoatthings.fur;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Goat fur: the sheared flag, shearing drops and regrowth on successful salt/calcite licks.
 *
 * <p>The flag is synced to clients and saved in the goat NBT. The fur itself is an optional client render layer
 * (base goat model is unchanged).</p>
 */
public final class GoatShearing {
	private static final String SHEARED_TAG = "Sheared";

	private GoatShearing() {
	}

	public static boolean isSheared(Goat goat) {
		return ((GoatShearingAccess)(Object)goat).jgt$isSheared();
	}

	public static void setSheared(Goat goat, boolean sheared) {
		((GoatShearingAccess)(Object)goat).jgt$setSheared(sheared);
	}

	public static boolean readyForShearing(Goat goat) {
		// Like sheep: only adults can be sheared.
		return !goat.isBaby() && !isSheared(goat);
	}

	public static void shear(ServerLevel level, Goat goat, Player player, ItemStack tool) {
		level.playSound(null, goat, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
		int count = 1 + level.getRandom().nextInt(3);

		for (int i = 0; i < count; i++) {
			goat.spawnAtLocation(level, new ItemStack(ModItems.GOAT_FUR), 1.0F);
		}

		setSheared(goat, true);
		JustGoatThings.LOGGER.info("[fur] SHEAR goat={} player={} drops={}",
			GoatTaming.goatDesc(goat),
			GoatTaming.playerDesc(player),
			count
		);

		if (!GoatTaming.isTamed(goat)) {
			// Shearing a wild goat is an offence: reuse the same "ram and flee" reaction as a direct hit.
			GoatTaming.startHitReaction(level, goat, player, level.getGameTime());
		}
	}

	/**
	 * Called for every successful lick of salt or mountain calcite (the goat does not distinguish them).
	 */
	public static void onLick(ServerLevel level, Goat goat) {
		if (!isSheared(goat)) {
			return;
		}

		if (level.getRandom().nextDouble() >= JustGoatThingsConfig.furRegrowLickChance()) {
			return;
		}

		setSheared(goat, false);
		JustGoatThings.LOGGER.info("[fur] REGROW goat={} chance={}",
			GoatTaming.goatDesc(goat),
			GoatTaming.fmt(JustGoatThingsConfig.furRegrowLickChance())
		);
	}

	public static void save(Goat goat, ValueOutput output) {
		output.putBoolean(SHEARED_TAG, isSheared(goat));
	}

	public static void load(Goat goat, ValueInput input) {
		setSheared(goat, input.getBooleanOr(SHEARED_TAG, false));
	}
}
