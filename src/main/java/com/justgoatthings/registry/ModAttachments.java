package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.horn.GoatHorns;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Synced per-goat state that used to be added to vanilla {@code SynchedEntityData}. NeoForge rejects mods adding
 * synced data accessors to foreign entity classes, so the same values are kept in syncable data attachments instead.
 * Persistence still goes through the mod's own NBT fields in {@code GoatShearing}, {@code GoatRiding},
 * {@code GoatBoots}, {@code GoatHorns} and {@code GoatHornCaps}; these attachments are sync-only.
 */
public final class ModAttachments {
	private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(
		NeoForgeRegistries.ATTACHMENT_TYPES,
		JustGoatThings.MOD_ID
	);
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> SHEARED = ATTACHMENT_TYPES.register(
		"sheared",
		() -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build()
	);
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> SADDLED = ATTACHMENT_TYPES.register(
		"saddled",
		() -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build()
	);
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> RIDE_RAM_TICKS = ATTACHMENT_TYPES.register(
		"ride_ram_ticks",
		() -> AttachmentType.builder(() -> 0).sync(ByteBufCodecs.VAR_INT).build()
	);
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<ItemStack>> BOOTS = ATTACHMENT_TYPES.register(
		"boots",
		() -> AttachmentType.builder(() -> ItemStack.EMPTY).sync(ItemStack.OPTIONAL_STREAM_CODEC).build()
	);
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> LEFT_HORN_SHARPNESS =
		ATTACHMENT_TYPES.register(
			"left_horn_sharpness",
			() -> AttachmentType.builder(GoatHorns::defaultSharpnessRaw).sync(ByteBufCodecs.VAR_INT).build()
		);
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> RIGHT_HORN_SHARPNESS =
		ATTACHMENT_TYPES.register(
			"right_horn_sharpness",
			() -> AttachmentType.builder(GoatHorns::defaultSharpnessRaw).sync(ByteBufCodecs.VAR_INT).build()
		);
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> HORN_CAPPED = ATTACHMENT_TYPES.register(
		"horn_capped",
		() -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build()
	);

	private ModAttachments() {
	}

	public static void register(IEventBus modEventBus) {
		ATTACHMENT_TYPES.register(modEventBus);
	}
}
