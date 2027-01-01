package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.UUID;

/**
 * Item data components introduced by the mod.
 *
 * <p>{@link #DIPPED} is deliberately absent on normal boots: the absence is the "not dipped" state, so its mere
 * presence identifies a dipped stack and keeps dipped and regular boots from stacking. {@link #BOOTS_ID} is a
 * diagnostic identifier written only when a pair is dipped; it is not used by gameplay logic.</p>
 */
public final class ModDataComponents {
	private static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES = DeferredRegister.create(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		JustGoatThings.MOD_ID
	);
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> DIPPED =
		DATA_COMPONENT_TYPES.register("dipped", () -> DataComponentType.<Boolean>builder()
			.persistent(Codec.BOOL)
			.networkSynchronized(ByteBufCodecs.BOOL)
			.build());
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> BOOTS_ID =
		DATA_COMPONENT_TYPES.register("boots_id", () -> DataComponentType.<UUID>builder()
			.persistent(UUIDUtil.CODEC)
			.networkSynchronized(UUIDUtil.STREAM_CODEC)
			.build());

	private ModDataComponents() {
	}

	public static void register(IEventBus modEventBus) {
		DATA_COMPONENT_TYPES.register(modEventBus);
	}
}
