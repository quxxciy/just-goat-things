package com.justgoatthings.mixin.client;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * Exposes the private child map of {@link ModelPart} for safe recursive part lookup. Resource packs loaded through EMF
 * prefix imported part names with {@code EMF_}, so a direct {@code hasChild("coat")} is not sufficient for them.
 */
@Mixin(ModelPart.class)
public interface ModelPartAccessor {
	@Accessor("children")
	Map<String, ModelPart> jgt$getChildren();
}
