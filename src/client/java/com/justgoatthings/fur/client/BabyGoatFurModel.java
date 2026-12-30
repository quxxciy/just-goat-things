package com.justgoatthings.fur.client;

import net.minecraft.client.model.animal.goat.BabyGoatModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * Baby fur model. Vanilla's baby sheep wool layer uses the baby body geometry without extra inflation, so the baby
 * goat follows the same rule and only gets the separate fur texture. Adult goats (the only ones that can be sheared
 * here) use the inflated {@link GoatFurModel}.
 */
public class BabyGoatFurModel extends BabyGoatModel {
	public BabyGoatFurModel(ModelPart root) {
		super(root);
	}

	public static LayerDefinition createFurLayer() {
		return BabyGoatModel.createBodyLayer();
	}
}
