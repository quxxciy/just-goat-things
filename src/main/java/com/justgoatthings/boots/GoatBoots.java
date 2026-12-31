package com.justgoatthings.boots;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Goat boot equipment, its persistence and the player equip log.
 *
 * <p>The slot only accepts dipped boots, is available only to tamed adult goats and is mirrored by the item itself
 * through a synced {@code ItemStack}. The renderer therefore needs no separate "has boots" boolean. Losing the item on
 * death drops the real stack, so the {@code Dipped} component and the remaining durability are preserved.</p>
 */
public final class GoatBoots {
	private static final String BOOTS_ITEM_TAG = "BootsItem";
	/** Last logged state per online player: absent key = no boots, value = dipped flag. */
	private static final Map<UUID, Boolean> LAST_PLAYER_BOOTS = new HashMap<>();

	private GoatBoots() {
	}

	public static GoatBootsData data(Goat goat) {
		return ((GoatBootsAccess)(Object)goat).jgt$getBootsData();
	}

	public static ItemStack getBoots(Goat goat) {
		return data(goat).getBoots();
	}

	public static ItemStack getSyncedBoots(Goat goat) {
		return ((GoatBootsAccess)(Object)goat).jgt$getSyncedBoots();
	}

	public static boolean hasBoots(Goat goat) {
		return GoatFurBootsItem.isDipped(getSyncedBoots(goat));
	}

	public static GoatBootsContainer bootsInventory(Goat goat) {
		return new GoatBootsContainer(goat);
	}

	/**
	 * Replaces the slot contents. Non-dipped boots, babies and untamed goats are rejected and clear the slot. Logging
	 * is opt-in because durability changes and NBT loads are not equip events.
	 */
	public static void setBoots(Goat goat, ItemStack stack, boolean logEquip) {
		ItemStack old = data(goat).getBoots();
		ItemStack normalized = normalize(goat, stack);
		data(goat).setBoots(normalized);
		sync(goat);

		if (logEquip && !normalized.isEmpty() && (old.isEmpty() || !ItemStack.matches(old, normalized))) {
			log("EQUIP target=goat id=" + goat.getUUID() + " dipped=" + GoatFurBootsItem.isDipped(normalized));
		}
	}

	public static void setBoots(Goat goat, ItemStack stack) {
		setBoots(goat, stack, true);
	}

	public static void clearBoots(Goat goat) {
		setBoots(goat, ItemStack.EMPTY, false);
	}

	private static ItemStack normalize(Goat goat, ItemStack stack) {
		if (stack == null || !GoatFurBootsItem.isDipped(stack)) {
			return ItemStack.EMPTY;
		}

		if (goat.isBaby() || !GoatTaming.isTamed(goat)) {
			return ItemStack.EMPTY;
		}

		return stack.copyWithCount(1);
	}

	/** Mirrors the server item to clients without creating an equip log entry. */
	public static void sync(Goat goat) {
		((GoatBootsAccess)(Object)goat).jgt$setSyncedBoots(data(goat).getBoots().copy());
	}

	public static boolean isPlayerWearingDipped(Player player) {
		return GoatFurBootsItem.isDipped(player.getItemBySlot(EquipmentSlot.FEET));
	}

	public static void save(Goat goat, ValueOutput output) {
		ItemStack boots = data(goat).getBoots();

		if (!boots.isEmpty()) {
			output.store(BOOTS_ITEM_TAG, ItemStack.CODEC, boots);
		}
	}

	public static void load(Goat goat, ValueInput input) {
		ItemStack boots = input.read(BOOTS_ITEM_TAG, ItemStack.CODEC).orElse(ItemStack.EMPTY);
		data(goat).setBoots(normalize(goat, boots));
		sync(goat);
	}

	public static void dropBootsOnDeath(Goat goat) {
		if (!(goat.level() instanceof ServerLevel level)) {
			return;
		}

		ItemStack boots = data(goat).getBoots();

		if (boots.isEmpty()) {
			return;
		}

		ItemStack dropped = boots.copy();
		clearBoots(goat);
		goat.spawnAtLocation(level, dropped);
	}

	/**
	 * Logs player equip events once per state change. Comparing only presence and the {@code Dipped} flag keeps
	 * durability losses from being reported as repeated equips.
	 */
	public static void tickPlayers(MinecraftServer server) {
		Set<UUID> online = new HashSet<>();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID id = player.getUUID();
			online.add(id);
			ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
			Boolean now = GoatFurBootsItem.isBoots(feet) ? GoatFurBootsItem.isDipped(feet) : null;
			Boolean previous = LAST_PLAYER_BOOTS.get(id);

			if (now != null && !now.equals(previous)) {
				log("EQUIP target=player id=" + id + " dipped=" + now);
			}

			if (now == null) {
				LAST_PLAYER_BOOTS.remove(id);
			} else {
				LAST_PLAYER_BOOTS.put(id, now);
			}
		}

		LAST_PLAYER_BOOTS.keySet().removeIf(id -> !online.contains(id));
	}

	public static void clearPlayerTracking() {
		LAST_PLAYER_BOOTS.clear();
	}

	private static void log(String message) {
		JustGoatThings.LOGGER.info("[boots] {}", message);
	}
}
