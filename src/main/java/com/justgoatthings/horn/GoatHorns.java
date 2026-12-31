package com.justgoatthings.horn;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Per-horn sharpness, horn items (vanilla {@code minecraft:goat_horn} with mod data), shearing and sharpening.
 *
 * <p>Sharpness is stored both on the goat (synced ints for the GUI/Jade) and in the horn item's custom data. A horn
 * item without the tag starts at the default sharpness, like a newly spawned goat, so old worlds and vanilla goat
 * horns keep working without becoming stronger than the default.</p>
 */
public final class GoatHorns {
	private static final String SHARPNESS_TAG = "HornSharpness";
	private static final String SIDE_TAG = "HornSide";
	private static final String GOAT_TAG = "HornGoat";
	private static final String ITEM_UUID_TAG = "HornItemUuid";
	private static final String SHARPNESS_FORMAT_TAG = "HornSharpnessFormat";
	private static final int SHARPNESS_FORMAT_RAW = 2;
	private static final String SIDE_LEFT = "left";
	private static final String SIDE_RIGHT = "right";

	/**
	 * Sharpness is stored in hundredths of a sharpness point so that a 6-10% sharpening step can represent values
	 * between the old whole points. A point is still 1/12 of the maximum by default; one successful ram still dulls
	 * one whole point, as before.
	 */
	private static final int SHARP_SCALE = 100;
	private static final int SHARP_POINT = SHARP_SCALE;

	private GoatHorns() {
	}

	public static int maxSharpness() {
		return JustGoatThingsConfig.hornMaxSharpness();
	}

	/** Maximum sharpness in stored units (hundredths of a point). */
	public static int maxSharpnessRaw() {
		return maxSharpness() * SHARP_SCALE;
	}

	/**
	 * Sharpness that gives the vanilla goat ram damage. Horns the goat spawns with use this value; wild natural horns
	 * stay at it and never dull, while a horn installed by a player can be sharper and then dulls normally.
	 */
	public static int defaultSharpness() {
		return JustGoatThingsConfig.hornDefaultSharpness();
	}

	/** Default sharpness in stored units (hundredths of a point). */
	public static int defaultSharpnessRaw() {
		return defaultSharpness() * SHARP_SCALE;
	}

	public static int sharpness(Goat goat, boolean left) {
		int value = left ? access(goat).jgt$getLeftHornSharpness() : access(goat).jgt$getRightHornSharpness();
		return clampSharpnessRaw(value);
	}

	public static void setSharpness(Goat goat, boolean left, int sharpness) {
		int value = clampSharpnessRaw(sharpness);
		if (left) {
			access(goat).jgt$setLeftHornSharpness(value);
		} else {
			access(goat).jgt$setRightHornSharpness(value);
		}
	}

	public static void setHornPresent(Goat goat, boolean left, boolean present) {
		if (left) {
			access(goat).jgt$setLeftHorn(present);
		} else {
			access(goat).jgt$setRightHorn(present);
		}
	}

	public static boolean isHornInstalled(Goat goat, boolean left) {
		return left ? access(goat).jgt$isLeftHornInstalled() : access(goat).jgt$isRightHornInstalled();
	}

	public static void setHornInstalled(Goat goat, boolean left, boolean installed) {
		if (left) {
			access(goat).jgt$setLeftHornInstalled(installed);
		} else {
			access(goat).jgt$setRightHornInstalled(installed);
		}
	}

	/**
	 * A tamed goat's horns always wear down. A wild goat's natural horns are fixed at the default sharpness; only a
	 * horn that a player installed on it can dull.
	 */
	public static boolean canHornDull(Goat goat, boolean left) {
		return GoatTaming.isTamed(goat) || isHornInstalled(goat, left);
	}

	public static int strongestSharpness(Goat goat) {
		boolean left = goat.hasLeftHorn();
		boolean right = goat.hasRightHorn();

		if (!left && !right) {
			return 0;
		}

		if (!left) {
			return sharpness(goat, false);
		}

		if (!right) {
			return sharpness(goat, true);
		}

		return Math.max(sharpness(goat, true), sharpness(goat, false));
	}

	/**
	 * Which horn is used for the next hit. When both horns are present the sharper one is used. On a tie a horn that
	 * can dull is preferred, so an installed horn on a wild goat keeps wearing down next to a frozen natural horn;
	 * otherwise the left horn wins, making two equal tamed horns wear down alternately.
	 */
	public static boolean usedHornIsLeft(Goat goat) {
		boolean left = goat.hasLeftHorn();
		boolean right = goat.hasRightHorn();

		if (!left && !right) {
			return true;
		}

		if (!left) {
			return false;
		}

		if (!right) {
			return true;
		}

		int leftSharpness = sharpness(goat, true);
		int rightSharpness = sharpness(goat, false);

		if (leftSharpness != rightSharpness) {
			return leftSharpness > rightSharpness;
		}

		boolean leftCanDull = canHornDull(goat, true);
		boolean rightCanDull = canHornDull(goat, false);

		if (leftCanDull != rightCanDull) {
			return leftCanDull;
		}

		return true;
	}

	/**
	 * Applies the horn damage formula. By default (mode a) it replaces the ram damage everywhere. When the config
	 * option is disabled, only the ridden ram uses horn sharpness and ordinary fights stay on their old base damage.
	 */
	public static float ramDamage(Goat goat, float baseDamage, boolean riding) {
		int sharpness = strongestSharpness(goat);
		int max = maxSharpnessRaw();
		float effective;

		if (JustGoatThingsConfig.hornSharpnessDamagesAllRams() || riding) {
			effective = max <= 0 ? 0.0F : (float)(JustGoatThingsConfig.hornFullSharpnessDamage()
				* (double)sharpness / (double)max);
		} else {
			effective = baseDamage;
		}

		if (effective < 0.0F) {
			effective = 0.0F;
		}

		// Horn caps are the final override: sharpness and all caller multipliers are already applied above. Knockback,
		// sound and the rest of the hit are handled by the callers and remain intact.
		boolean capped = GoatHornCaps.isCapped(goat);

		if (capped) {
			effective = 0.0F;
		}

		log("DAMAGE goat=" + goat.getUUID()
			+ " sharpness=" + percent(sharpness) + "%"
			+ " effectiveDamage=" + GoatTaming.fmt(effective)
			+ (capped ? " caps=true" : ""));
		return effective;
	}

	/**
	 * Called after a ram actually landed. It makes two independent rolls: the normal sharpness roll and, for a wild
	 * goat whose horns are capped, the horn-caps drop roll. The caps force damage to zero, so this method must not bail
	 * out on a zero-damage hit when the goat is capped; otherwise capped horns would stop dulling.
	 */
	public static void onSuccessfulRam(Goat goat, String ramType, float damage) {
		boolean capped = GoatHornCaps.isCapped(goat);
		boolean zeroDamageHit = damage <= 0.0F && !capped;

		if (!zeroDamageHit && goat.getRandom().nextDouble() < JustGoatThingsConfig.hornDullChance()) {
			boolean left = usedHornIsLeft(goat);

			// A wild goat's natural horn is frozen at the default sharpness.
			if (canHornDull(goat, left)) {
				int current = sharpness(goat, left);

				if (current > 0) {
					int next = Math.max(0, current - SHARP_POINT);
					setSharpness(goat, left, next);
					log("DULL goat=" + goat.getUUID()
						+ " horn=" + sideName(left)
						+ " sharpness=" + percent(current) + "%->" + percent(next) + "%"
						+ " ram=" + ramType);
				}
			}
		}

		if (capped
			&& !GoatTaming.isTamed(goat)
			&& goat.level() instanceof ServerLevel level
			&& goat.getRandom().nextDouble() < JustGoatThingsConfig.hornCapsDropChance()) {
			GoatHornCaps.dropFromRam(level, goat);
		}
	}

	/**
	 * Right-click processing for horn shears. Only the owner's tamed adult goat with a horn is sheared. A wild goat or
	 * another player's tamed goat is denied and gets the existing "ram and flee" reaction.
	 */
	public static InteractionResult useHornShears(
		ServerLevel level,
		Goat goat,
		Player player,
		ItemStack tool,
		InteractionHand hand
	) {
		if (goat.isBaby() || GoatTaming.hornCount(goat) == 0) {
			return InteractionResult.CONSUME;
		}

		if (!GoatTaming.isTamed(goat) || !isOwner(goat, player)) {
			String reason = GoatTaming.isTamed(goat) ? "not_owner" : "wild";
			log("SHEAR DENIED goat=" + goat.getUUID()
				+ " player=" + player.getName().getString()
				+ " reason=" + reason);
			// The same reaction as shearing/hitting a wild goat, but this path also works for a non-owner tamed goat.
			GoatTaming.startHitReaction(level, goat, player, level.getGameTime(), true);
			return InteractionResult.SUCCESS_SERVER;
		}

		boolean left = shearSide(goat);
		int current = sharpness(goat, left);
		setHornPresent(goat, left, false);
		setSharpness(goat, left, 0);
		setHornInstalled(goat, left, false);

		ItemStack horn = goat.createHorn();
		tagHornItem(horn, left, current, goat);
		giveOrDrop(player, horn);
		tool.hurtAndBreak(1, player, hand.asEquipmentSlot());
		level.playSound(null, goat, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
		log("SHEAR goat=" + goat.getUUID()
			+ " horn=" + sideName(left)
			+ " player=" + player.getName().getString());
		return InteractionResult.SUCCESS_SERVER;
	}

	private static boolean shearSide(Goat goat) {
		boolean left = goat.hasLeftHorn();
		boolean right = goat.hasRightHorn();

		if (left && right) {
			// Cut the duller horn; on a tie the left one.
			return sharpness(goat, true) <= sharpness(goat, false);
		}

		return left;
	}

	public static void sharpen(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
		int max = maxSharpnessRaw();
		int current = itemSharpness(stack);
		int percentGain = rollSharpenPercent(level.getRandom());
		int increase = Math.max(1, (int)Math.round((double)max * percentGain / 100.0));
		int sharpness = Math.min(max, current + increase);
		setItemSharpness(stack, sharpness);
		String itemUuid = itemUuid(stack);
		String side = itemSide(stack);
		String sourceGoat = itemSourceGoat(stack);

		log("SHARPEN source=whetstone"
			+ " itemUuid=" + itemUuid
			+ " goat=" + (sourceGoat == null ? "null" : sourceGoat)
			+ " horn=" + side
			+ " gainPercent=" + percentGain
			+ " sharpness=" + percent(sharpness) + "%");
		level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.sendParticles(
			ParticleTypes.CRIT,
			pos.getX() + 0.5,
			pos.getY() + 0.9,
			pos.getZ() + 0.5,
			6,
			0.2,
			0.2,
			0.2,
			0.05
		);
	}

	public static int itemSharpness(ItemStack stack) {
		// A plain vanilla horn starts at the default (vanilla-equivalent) sharpness; the whetstone raises it.
		CompoundTag tag = customTag(stack);

		if (!tag.contains(SHARPNESS_TAG)) {
			return clampSharpnessRaw(defaultSharpnessRaw());
		}

		int stored = tag.getIntOr(SHARPNESS_TAG, defaultSharpnessRaw());

		// Old horns store whole points; convert them once. New writes always carry the format marker.
		if (tag.getIntOr(SHARPNESS_FORMAT_TAG, 1) < SHARPNESS_FORMAT_RAW) {
			stored *= SHARP_SCALE;
		}

		return clampSharpnessRaw(stored);
	}

	public static void setItemSharpness(ItemStack stack, int sharpness) {
		int value = clampSharpnessRaw(sharpness);
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			tag.putInt(SHARPNESS_TAG, value);
			tag.putInt(SHARPNESS_FORMAT_TAG, SHARPNESS_FORMAT_RAW);
		});
	}

	public static boolean hasSharpnessData(ItemStack stack) {
		return customTag(stack).contains(SHARPNESS_TAG);
	}

	public static String itemSide(ItemStack stack) {
		String side = customTag(stack).getString(SIDE_TAG).orElse(SIDE_LEFT);
		return SIDE_RIGHT.equals(side) ? SIDE_RIGHT : SIDE_LEFT;
	}

	public static @Nullable String itemSourceGoat(ItemStack stack) {
		return customTag(stack).getString(GOAT_TAG).orElse(null);
	}

	public static String itemUuid(ItemStack stack) {
		String existing = customTag(stack).getString(ITEM_UUID_TAG).orElse(null);

		if (existing != null) {
			return existing;
		}

		String generated = UUID.randomUUID().toString();
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(ITEM_UUID_TAG, generated));
		return generated;
	}

	/**
	 * Attaches the current sharpness and origin to a horn item that was removed from a goat. The item stays a vanilla
	 * {@code minecraft:goat_horn} so the existing "right-click a goat to put a horn back" path keeps working.
	 */
	public static void tagHornItem(ItemStack stack, boolean left, int sharpness, @Nullable Goat source) {
		int value = clampSharpnessRaw(sharpness);
		String side = sideName(left);
		String itemUuid = UUID.randomUUID().toString();
		String sourceUuid = source == null ? null : source.getUUID().toString();
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			tag.putInt(SHARPNESS_TAG, value);
			tag.putInt(SHARPNESS_FORMAT_TAG, SHARPNESS_FORMAT_RAW);
			tag.putString(SIDE_TAG, side);
			tag.putString(ITEM_UUID_TAG, itemUuid);

			if (sourceUuid != null) {
				tag.putString(GOAT_TAG, sourceUuid);
			} else {
				tag.remove(GOAT_TAG);
			}
		});
	}

	public static void save(Goat goat, ValueOutput output) {
		output.putInt("HornSharpnessFormat", SHARPNESS_FORMAT_RAW);
		output.putInt("LeftHornSharpness", sharpness(goat, true));
		output.putInt("RightHornSharpness", sharpness(goat, false));
		output.putBoolean("LeftHornInstalled", isHornInstalled(goat, true));
		output.putBoolean("RightHornInstalled", isHornInstalled(goat, false));
	}

	/**
	 * Old goats have no sharpness fields. Existing horns start at the vanilla-equivalent default instead of at zero;
	 * an absent horn starts at zero because its sharpness has no meaning until a horn is installed. A wild goat's
	 * natural horns are brought back to that default; a horn installed by a player keeps its saved sharpness.
	 */
	public static void load(Goat goat, ValueInput input) {
		boolean leftInstalled = input.getBooleanOr("LeftHornInstalled", false);
		boolean rightInstalled = input.getBooleanOr("RightHornInstalled", false);
		int defaultLeft = goat.hasLeftHorn() ? defaultSharpnessRaw() : 0;
		int defaultRight = goat.hasRightHorn() ? defaultSharpnessRaw() : 0;
		boolean rawFormat = input.getInt("HornSharpnessFormat").orElse(1) >= SHARPNESS_FORMAT_RAW;
		java.util.Optional<Integer> leftStored = input.getInt("LeftHornSharpness");
		java.util.Optional<Integer> rightStored = input.getInt("RightHornSharpness");
		int left = leftStored.orElse(defaultLeft);
		int right = rightStored.orElse(defaultRight);

		if (!rawFormat) {
			// Old goats store whole points. An absent field already falls back to a raw default.
			left = leftStored.isPresent() ? left * SHARP_SCALE : left;
			right = rightStored.isPresent() ? right * SHARP_SCALE : right;
		}

		if (!GoatTaming.isTamed(goat)) {
			if (!leftInstalled) {
				left = defaultLeft;
			}

			if (!rightInstalled) {
				right = defaultRight;
			}
		}

		setSharpness(goat, true, left);
		setSharpness(goat, false, right);
		setHornInstalled(goat, true, leftInstalled);
		setHornInstalled(goat, false, rightInstalled);
	}

	public static int percent(int sharpness) {
		int max = maxSharpnessRaw();
		return max <= 0 ? 0 : (int)Math.round(100.0 * clampSharpnessRaw(sharpness) / max);
	}

	public static Component sideTooltip(boolean left, int sharpness) {
		return Component.translatable(
			left ? "tooltip.justgoatthings.horn.left" : "tooltip.justgoatthings.horn.right",
			percent(sharpness)
		);
	}

	public static Component capsTooltip() {
		return Component.translatable("tooltip.justgoatthings.horn.capped");
	}

	public static Component itemTooltip(ItemStack stack) {
		return Component.translatable("tooltip.justgoatthings.horn.sharpness", percent(itemSharpness(stack)));
	}

	public static String sideName(boolean left) {
		return left ? SIDE_LEFT : SIDE_RIGHT;
	}

	private static boolean isOwner(Goat goat, Player player) {
		UUID owner = GoatTaming.data(goat).getOwner();
		return owner != null && owner.equals(player.getUUID());
	}

	private static void giveOrDrop(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, Prediction.PREDICTED);
		}
	}

	private static GoatHornAccess access(Goat goat) {
		return (GoatHornAccess)(Object)goat;
	}

	private static int clampSharpnessRaw(int sharpness) {
		return Math.max(0, Math.min(maxSharpnessRaw(), sharpness));
	}

	private static int rollSharpenPercent(RandomSource random) {
		int min = Math.max(1, Math.min(100, JustGoatThingsConfig.hornSharpenPercentMin()));
		int max = Math.max(1, Math.min(100, JustGoatThingsConfig.hornSharpenPercentMax()));

		if (min > max) {
			int swap = min;
			min = max;
			max = swap;
		}

		return random.nextIntBetweenInclusive(min, max);
	}

	private static CompoundTag customTag(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[horn] {}", message);
	}
}
