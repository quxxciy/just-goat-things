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
	private static final String SIDE_LEFT = "left";
	private static final String SIDE_RIGHT = "right";

	private GoatHorns() {
	}

	public static int maxSharpness() {
		return JustGoatThingsConfig.hornMaxSharpness();
	}

	/**
	 * Sharpness that gives the vanilla goat ram damage. Horns the goat spawns with use this value; wild natural horns
	 * stay at it and never dull, while a horn installed by a player can be sharper and then dulls normally.
	 */
	public static int defaultSharpness() {
		return JustGoatThingsConfig.hornDefaultSharpness();
	}

	public static int sharpness(Goat goat, boolean left) {
		int value = left ? access(goat).jgt$getLeftHornSharpness() : access(goat).jgt$getRightHornSharpness();
		return clampSharpness(value);
	}

	public static void setSharpness(Goat goat, boolean left, int sharpness) {
		int value = clampSharpness(sharpness);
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
		int max = maxSharpness();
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

		log("DAMAGE goat=" + goat.getUUID()
			+ " sharpness=" + sharpness
			+ " effectiveDamage=" + GoatTaming.fmt(effective));
		return effective;
	}

	/**
	 * Called only after a ram actually damaged its target. A sharpness roll can dull the sharper horn by one.
	 */
	public static void onSuccessfulRam(Goat goat, String ramType, float damage) {
		if (damage <= 0.0F || goat.getRandom().nextDouble() >= JustGoatThingsConfig.hornDullChance()) {
			return;
		}

		boolean left = usedHornIsLeft(goat);

		if (!canHornDull(goat, left)) {
			// A wild goat's natural horn is frozen at the default sharpness.
			return;
		}

		int current = sharpness(goat, left);

		if (current <= 0) {
			return;
		}

		int next = current - 1;
		setSharpness(goat, left, next);
		log("DULL goat=" + goat.getUUID()
			+ " horn=" + sideName(left)
			+ " sharpness=" + current + "->" + next
			+ " ram=" + ramType);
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
		int sharpness = maxSharpness();
		setItemSharpness(stack, sharpness);
		String itemUuid = itemUuid(stack);
		String side = itemSide(stack);
		String sourceGoat = itemSourceGoat(stack);

		log("SHARPEN source=whetstone"
			+ " itemUuid=" + itemUuid
			+ " goat=" + (sourceGoat == null ? "null" : sourceGoat)
			+ " horn=" + side
			+ " sharpness=" + sharpness);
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
		return clampSharpness(customTag(stack).getIntOr(SHARPNESS_TAG, defaultSharpness()));
	}

	public static void setItemSharpness(ItemStack stack, int sharpness) {
		int value = clampSharpness(sharpness);
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(SHARPNESS_TAG, value));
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
		int value = clampSharpness(sharpness);
		String side = sideName(left);
		String itemUuid = UUID.randomUUID().toString();
		String sourceUuid = source == null ? null : source.getUUID().toString();
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			tag.putInt(SHARPNESS_TAG, value);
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
		int defaultLeft = goat.hasLeftHorn() ? defaultSharpness() : 0;
		int defaultRight = goat.hasRightHorn() ? defaultSharpness() : 0;
		int left = input.getInt("LeftHornSharpness").orElse(defaultLeft);
		int right = input.getInt("RightHornSharpness").orElse(defaultRight);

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
		int max = maxSharpness();
		return max <= 0 ? 0 : (int)Math.round(100.0 * clampSharpness(sharpness) / max);
	}

	public static Component sideTooltip(boolean left, int sharpness) {
		return Component.translatable(
			left ? "tooltip.justgoatthings.horn.left" : "tooltip.justgoatthings.horn.right",
			percent(sharpness)
		);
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

	private static int clampSharpness(int sharpness) {
		return Math.max(0, Math.min(maxSharpness(), sharpness));
	}

	private static CompoundTag customTag(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	public static void log(String message) {
		JustGoatThings.LOGGER.info("[horn] {}", message);
	}
}
