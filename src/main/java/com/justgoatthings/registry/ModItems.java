package com.justgoatthings.registry;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.boots.GoatFurBootsItem;
import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.curse.CursedGoatHornItem;
import com.justgoatthings.horn.GoatHornCapsItem;
import com.justgoatthings.horn.PlayerGoatHornsItem;
import com.justgoatthings.item.SaltOnAStickItem;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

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
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(JustGoatThings.MOD_ID);
	public static final DeferredItem<Item> SALT_DUST = ITEMS.register(
		"salt_dust",
		() -> new Item(new Item.Properties().setId(itemKey("salt_dust")))
	);
	public static final DeferredItem<Item> SALTED_WHEAT = ITEMS.register(
		"salted_wheat",
		() -> new Item(new Item.Properties().setId(itemKey("salted_wheat")))
	);
	public static final DeferredItem<Item> SALTED_BREAD = ITEMS.register(
		"salted_bread",
		() -> new Item(new Item.Properties()
			.setId(itemKey("salted_bread"))
			.food(
				new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build(),
				Consumables.defaultFood()
					.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 0)))
					.build()
			))
	);
	public static final DeferredItem<BlockItem> ROCK_SALT = ITEMS.register(
		"rock_salt",
		() -> new BlockItem(
			ModBlocks.ROCK_SALT.get(),
			new Item.Properties().setId(itemKey("rock_salt")).useBlockDescriptionPrefix()
		)
	);
	public static final DeferredItem<BlockItem> MOUNTAIN_CALCITE = ITEMS.register(
		"mountain_calcite",
		() -> new BlockItem(
			ModBlocks.MOUNTAIN_CALCITE.get(),
			new Item.Properties().setId(itemKey("mountain_calcite")).useBlockDescriptionPrefix()
		)
	);
	public static final DeferredItem<BlockItem> DEPLETED_CALCITE = ITEMS.register(
		"depleted_calcite",
		() -> new BlockItem(
			ModBlocks.DEPLETED_CALCITE.get(),
			new Item.Properties().setId(itemKey("depleted_calcite")).useBlockDescriptionPrefix()
		)
	);
	public static final DeferredItem<Item> GOAT_FUR = ITEMS.register(
		"goat_fur",
		() -> new Item(new Item.Properties().setId(itemKey("goat_fur")))
	);
	public static final DeferredItem<Item> SALT_ON_A_STICK = ITEMS.register(
		"salt_on_a_stick",
		() -> new SaltOnAStickItem(new Item.Properties().setId(itemKey("salt_on_a_stick")).durability(25))
	);
	public static final DeferredItem<Item> HORN_SHEARS = ITEMS.register(
		"horn_shears",
		() -> new Item(new Item.Properties()
			.setId(itemKey("horn_shears"))
			.durability(JustGoatThingsConfig.hornShearsDurability()))
	);
	public static final DeferredItem<BlockItem> GOAT_WHETSTONE = ITEMS.register(
		"goat_whetstone",
		() -> new BlockItem(
			ModBlocks.GOAT_WHETSTONE.get(),
			new Item.Properties().setId(itemKey("goat_whetstone")).useBlockDescriptionPrefix()
		)
	);
	public static final DeferredItem<Item> GOAT_SADDLE = ITEMS.register(
		"goat_saddle",
		() -> new Item(new Item.Properties().setId(itemKey("goat_saddle")).stacksTo(1))
	);
	public static final DeferredItem<Item> GOAT_HORN_CAPS = ITEMS.register(
		"goat_horn_caps",
		() -> new GoatHornCapsItem(new Item.Properties().setId(itemKey("goat_horn_caps")).stacksTo(1))
	);
	public static final DeferredItem<Item> GOAT_HORNS = ITEMS.register(
		"goat_horns",
		() -> new PlayerGoatHornsItem(new Item.Properties()
			.setId(itemKey("goat_horns"))
			.stacksTo(1)
			// A decorative head item: no equipment asset, so the vanilla armor layer never draws a helmet.
			.equippable(EquipmentSlot.HEAD))
	);
	public static final DeferredItem<Item> GOAT_FUR_BOOTS = ITEMS.register(
		"goat_fur_boots",
		() -> new GoatFurBootsItem(new Item.Properties()
			.setId(itemKey("goat_fur_boots"))
			.humanoidArmor(GOAT_FUR_BOOTS_MATERIAL, ArmorType.BOOTS)
			// Keep the leather-boots durability as an explicit, non-config value even if the material above changes.
			.durability(GOAT_FUR_BOOTS_DURABILITY))
	);
	// Deliberately not added to the mod creative tab: this horn is only obtainable by killing a goat.
	public static final DeferredItem<Item> CURSED_GOAT_HORN = ITEMS.register(
		"cursed_goat_horn",
		() -> new CursedGoatHornItem(new Item.Properties().setId(itemKey("cursed_goat_horn")).stacksTo(1))
	);

	private ModItems() {
	}

	private static ResourceKey<Item> itemKey(String path) {
		return ResourceKey.create(Registries.ITEM, JustGoatThings.id(path));
	}

	public static void register(IEventBus modEventBus) {
		ITEMS.register(modEventBus);
	}
}
