package com.justgoatthings.horn;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.advancement.GoatActions;
import com.justgoatthings.advancement.GoatAdvancements;
import com.justgoatthings.registry.ModItems;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Horn caps: one real item stack on the goat. Tamed goats expose it through the inventory slot; wild goats keep the
 * same stack in an internal slot that has no GUI. When a wild goat is tamed, the item is already in the slot that the
 * inventory now displays, so no explicit transfer is needed.
 */
public final class GoatHornCaps {
	private static final String CAPS_ITEM_TAG = "HornCapsItem";

	private GoatHornCaps() {
	}

	public static GoatHornCapsData data(Goat goat) {
		return ((GoatHornCapsAccess)(Object)goat).jgt$getHornCapsData();
	}

	public static ItemStack getCaps(Goat goat) {
		return data(goat).getCaps();
	}

	/**
	 * Server code reads the stack; the client only needs the synced flag for rendering.
	 */
	public static boolean isCapped(Goat goat) {
		return goat.level().isClientSide()
			? ((GoatHornCapsAccess)(Object)goat).jgt$isHornCapped()
			: !data(goat).getCaps().isEmpty();
	}

	public static boolean canHoldCaps(Goat goat) {
		return !goat.isBaby() && GoatTaming.hornCount(goat) > 0;
	}

	public static boolean canUseSlot(Goat goat) {
		return GoatTaming.isTamed(goat) && canHoldCaps(goat);
	}

	public static GoatHornCapsContainer inventory(Goat goat) {
		return new GoatHornCapsContainer(goat);
	}

	/** Replaces the stored stack and mirrors its presence to clients for the render layer. */
	public static void setCaps(Goat goat, ItemStack stack) {
		ItemStack normalized = stack == null || stack.isEmpty() || !stack.is(ModItems.GOAT_HORN_CAPS.get())
			? ItemStack.EMPTY
			: stack.copyWithCount(1);
		data(goat).setCaps(normalized);
		((GoatHornCapsAccess)(Object)goat).jgt$setHornCapped(!normalized.isEmpty());
	}

	/**
	 * Right-click processing for the caps item. A wild adult horned goat is capped with a normal right-click. A tamed
	 * goat is capped with Shift+right-click; a plain right-click stays free for the saddle/horn/item interactions and
	 * the inventory screen. This direct item use intentionally works on any adult horned goat, including another
	 * player's tamed goat, because it does not open or modify that goat's inventory. Only wild goats get the offended
	 * reaction after being capped.
	 */
	public static InteractionResult equipOnGoat(
		ServerLevel level,
		Goat goat,
		Player player,
		ItemStack stack
	) {
		boolean wild = !GoatTaming.isTamed(goat);

		if (!wild && !player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}

		if (!canHoldCaps(goat) || isCapped(goat)) {
			return InteractionResult.CONSUME;
		}

		ItemStack placed = stack.copyWithCount(1);
		stack.consume(1, player);
		setCaps(goat, placed);
		logOn(goat, player, wild);
		GoatAdvancements.award(player, GoatActions.EQUIP_HORN_CAPS);

		if (wild) {
			GoatTaming.startHitReaction(level, goat, player, level.getGameTime(), false, "horn_caps");
		}

		return InteractionResult.SUCCESS_SERVER;
	}

	/**
	 * Called from the shared ram hit path. Only a wild goat can lose caps this way; on a tamed goat the caps stay
	 * until the owner removes them from the slot.
	 */
	public static void dropFromRam(ServerLevel level, Goat goat) {
		if (GoatTaming.isTamed(goat)) {
			return;
		}

		ItemStack caps = getCaps(goat);

		if (caps.isEmpty()) {
			return;
		}

		setCaps(goat, ItemStack.EMPTY);
		goat.spawnAtLocation(level, caps.copy());
		log("CAPS DROP goat=" + goat.getUUID() + " reason=ram");
	}

	/**
	 * Called by {@code Goat.dropHorn()} when the goat still wears horn caps. The caps turn the horns soft, so a snap
	 * against {@code #snaps_goat_horn} does not remove a horn; a slime particle burst shows the soft, bounced hit.
	 */
	public static void blockHornSnap(ServerLevel level, Goat goat) {
		Vec3 center = goat.getBoundingBox().getCenter();
		level.sendParticles(
			ParticleTypes.ITEM_SLIME,
			center.x,
			center.y + 0.35,
			center.z,
			10,
			0.25,
			0.2,
			0.25,
			0.02
		);
		log("HORN SNAP BLOCKED goat=" + goat.getUUID() + " caps=true");
	}

	/**
	 * Keeps the physical item when the goat dies, following the saddle and boots behavior. This is not a voluntary
	 * removal, so it does not emit a CAPS OFF line.
	 */
	public static void dropOnDeath(Goat goat) {
		if (!(goat.level() instanceof ServerLevel level)) {
			return;
		}

		ItemStack caps = getCaps(goat);

		if (caps.isEmpty()) {
			return;
		}

		setCaps(goat, ItemStack.EMPTY);
		goat.spawnAtLocation(level, caps.copy());
	}

	public static void logOn(Goat goat, Player player, boolean wild) {
		log("CAPS ON goat=" + goat.getUUID()
			+ " player=" + player.getName().getString()
			+ " wild=" + wild);
	}

	public static void logOff(Goat goat, Player player) {
		log("CAPS OFF goat=" + goat.getUUID() + " player=" + player.getName().getString());
	}

	public static void save(Goat goat, ValueOutput output) {
		ItemStack caps = getCaps(goat);

		if (!caps.isEmpty()) {
			output.store(CAPS_ITEM_TAG, ItemStack.CODEC, caps);
		}
	}

	public static void load(Goat goat, ValueInput input) {
		ItemStack caps = input.read(CAPS_ITEM_TAG, ItemStack.CODEC).orElse(ItemStack.EMPTY);

		// Keep a real saved item even if the goat currently has no horn: placement is restricted, but loaded equipment
		// must not silently disappear. A foreign item in this field is ignored.
		if (!caps.is(ModItems.GOAT_HORN_CAPS.get())) {
			caps = ItemStack.EMPTY;
		}

		setCaps(goat, caps);
	}

	private static void log(String message) {
		JustGoatThings.logInfo("[horn] {}", message);
	}
}
