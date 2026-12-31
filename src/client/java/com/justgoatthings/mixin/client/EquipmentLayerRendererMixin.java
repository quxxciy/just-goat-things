package com.justgoatthings.mixin.client;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.boots.GoatFurBootsItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Switches the armor layer of dipped goat fur boots to the frosted equipment asset. The base asset is the one declared
 * by the item's {@code equippable} component; only the texture lookup is redirected, so vanilla trim and dye handling
 * stay intact.
 */
@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
	private static final ResourceKey<EquipmentAsset> DIPPED_ASSET = ResourceKey.create(
		EquipmentAssets.ROOT_ID,
		JustGoatThings.id("goat_fur_boots_dipped")
	);

	@Inject(
		method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
		at = @At("HEAD"),
		cancellable = true
	)
	@SuppressWarnings({"rawtypes", "unchecked"})
	private void jgt$useDippedBootsTexture(
		EquipmentClientInfo.LayerType layerType,
		ResourceKey<EquipmentAsset> assetId,
		Model<?> model,
		Object state,
		ItemStack stack,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		Identifier playerTextureOverride,
		int outlineColor,
		int order,
		CallbackInfo ci
	) {
		if (layerType != EquipmentClientInfo.LayerType.HUMANOID
			|| assetId.equals(DIPPED_ASSET)
			|| !GoatFurBootsItem.isDipped(stack)) {
			return;
		}

		((EquipmentLayerRenderer)(Object)this).renderLayers(
			layerType,
			DIPPED_ASSET,
			(Model)model,
			state,
			stack,
			poseStack,
			submitNodeCollector,
			lightCoords,
			playerTextureOverride,
			outlineColor,
			order
		);
		ci.cancel();
	}
}
