package com.justgoatthings.mixin;

import com.justgoatthings.boots.GoatFurBootsItem;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dipped boots already lose durability through the custom fall-absorption formula. Preventing the vanilla fall-armor
 * wear for exactly those boots avoids charging the same fall twice. Undipped boots keep ordinary vanilla armor wear.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackBootsMixin {
	@Inject(method = "canBeHurtBy", at = @At("HEAD"), cancellable = true)
	private void jgt$skipVanillaFallWearForDippedBoots(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		ItemStack stack = (ItemStack)(Object)this;

		if (GoatFurBootsItem.isDipped(stack) && source.is(DamageTypeTags.IS_FALL)) {
			cir.setReturnValue(false);
		}
	}
}
