package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.boots.GoatFurBootsItem;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.curse.CursedGoatHornItem;
import com.justgoatthings.horn.GoatHornCapsItem;
import com.justgoatthings.horn.PlayerGoatHornsItem;
import com.justgoatthings.item.SaltOnAStickItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.Map;

public final class ModItems {
	/** Vanilla leather boots durability; the boots armor material uses 5 x 13, which is exactly this value. */
	public static final int GOAT_FUR_BOOTS_DURABILITY = 65;
	private static final ArmorMaterial GOAT_FUR_BOOTS_MATERIAL = new ArmorMaterial(
		5,
		Map.of(ArmorType.BOOTS, 1),
		15,
		SoundEvents.ARMOR_EQUIP_LEATHER,
		0.0F,
		0.0F,
		ItemTags.REPAIRS_LEATHER_ARMOR,
		ResourceKey.create(EquipmentAssets.ROOT_ID, JustGoatThings.id("goat_fur_boots"))
	);
	public static final Item SALT_DUST = register(
		"salt_dust",
		new Item(new Item.Properties().setId(itemKey("salt_dust")))
	);
	public static final Item SALTED_WHEAT = register(
		"salted_wheat",
		new Item(new Item.Properties().setId(itemKey("salted_wheat")))
	);
	public static final Item SALTED_BREAD = register(
		"salted_bread",
		new Item(new Item.Properties()
			.setId(itemKey("salted_bread"))
			.food(
				new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build(),
				Consumables.defaultFood()
					.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 0)))
					.build()
			))
	);
	public static final Item ROCK_SALT = register(
		"rock_salt",
		new BlockItem(
			ModBlocks.ROCK_SALT,
			new Item.Properties().setId(itemKey("rock_salt")).useBlockDescriptionPrefix()
		)
	);
	public static final Item MOUNTAIN_CALCITE = register(
		"mountain_calcite",
		new BlockItem(
			ModBlocks.MOUNTAIN_CALCITE,
			new Item.Properties().setId(itemKey("mountain_calcite")).useBlockDescriptionPrefix()
		)
	);
	public static final Item DEPLETED_CALCITE = register(
		"depleted_calcite",
		new BlockItem(
			ModBlocks.DEPLETED_CALCITE,
			new Item.Properties().setId(itemKey("depleted_calcite")).useBlockDescriptionPrefix()
		)
	);
	public static final Item GOAT_FUR = register(
		"goat_fur",
		new Item(new Item.Properties().setId(itemKey("goat_fur")))
	);
	public static final Item SALT_ON_A_STICK = register(
		"salt_on_a_stick",
		new SaltOnAStickItem(new Item.Properties().setId(itemKey("salt_on_a_stick")).durability(25))
	);
	public static final Item HORN_SHEARS = register(
		"horn_shears",
		new Item(new Item.Properties()
			.setId(itemKey("horn_shears"))
			.durability(JustGoatThingsConfig.hornShearsDurability()))
	);
	public static final Item GOAT_WHETSTONE = register(
		"goat_whetstone",
		new BlockItem(
			ModBlocks.GOAT_WHETSTONE,
			new Item.Properties().setId(itemKey("goat_whetstone")).useBlockDescriptionPrefix()
		)
	);
	public static final Item GOAT_SADDLE = register(
		"goat_saddle",
		new Item(new Item.Properties().setId(itemKey("goat_saddle")).stacksTo(1))
	);
	public static final Item GOAT_HORN_CAPS = register(
		"goat_horn_caps",
		new GoatHornCapsItem(new Item.Properties().setId(itemKey("goat_horn_caps")).stacksTo(1))
	);
	public static final Item GOAT_HORNS = register(
		"goat_horns",
		new PlayerGoatHornsItem(new Item.Properties()
			.setId(itemKey("goat_horns"))
			.stacksTo(1)
			// A decorative head item: no equipment asset, so the vanilla armor layer never draws a helmet.
			.equippable(EquipmentSlot.HEAD))
	);
	public static final Item GOAT_FUR_BOOTS = register(
		"goat_fur_boots",
		new GoatFurBootsItem(new Item.Properties()
			.setId(itemKey("goat_fur_boots"))
			.humanoidArmor(GOAT_FUR_BOOTS_MATERIAL, ArmorType.BOOTS)
			// Keep the leather-boots durability as an explicit, non-config value even if the material above changes.
			.durability(GOAT_FUR_BOOTS_DURABILITY))
	);
	// Deliberately not added to the mod creative tab: this horn is only obtainable by killing a goat.
	public static final Item CURSED_GOAT_HORN = register(
		"cursed_goat_horn",
		new CursedGoatHornItem(new Item.Properties().setId(itemKey("cursed_goat_horn")).stacksTo(1))
	);

	private ModItems() {
	}

	private static Item register(String path, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, itemKey(path), item);
	}

	private static ResourceKey<Item> itemKey(String path) {
		return ResourceKey.create(Registries.ITEM, JustGoatThings.id(path));
	}

	public static void register() {
		// Static initialisation registers the items.
	}
}
