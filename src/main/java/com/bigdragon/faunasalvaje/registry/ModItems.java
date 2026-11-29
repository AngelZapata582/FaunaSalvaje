package com.bigdragon.faunasalvaje.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.item.BugNetItem;
import com.bigdragon.faunasalvaje.item.CaughtButterflyItem;
import com.bigdragon.faunasalvaje.item.LanternbugJarItem;
import com.bigdragon.faunasalvaje.item.OreCompassItem;

public final class ModItems {
	private static final List<Item> TAB_ORDER = new ArrayList<>();

	private static final TagKey<Item> REPAIRS_CAIMAN_ARMOR = TagKey.create(Registries.ITEM, FaunaSalvaje.id("repairs_caiman_armor"));
	private static final TagKey<Item> REPAIRS_BEAR_PELT_ARMOR = TagKey.create(Registries.ITEM, FaunaSalvaje.id("repairs_bear_pelt_armor"));
	/** Escamas de caimán: como las de tortuga, pero solo hay botas. */
	public static final ArmorMaterial CAIMAN_ARMOR = new ArmorMaterial(20, Map.of(ArmorType.BOOTS, 2, ArmorType.LEGGINGS, 4,
			ArmorType.CHESTPLATE, 5, ArmorType.HELMET, 2, ArmorType.BODY, 4), 10, SoundEvents.ARMOR_EQUIP_TURTLE, 0f, 0f,
			REPAIRS_CAIMAN_ARMOR, asset("caiman"));
	/**
	 * Piel de oso: "cuero mejorado". Entre el cuero y el hierro (total 13 frente a 7 y 15), algo de dureza, y como es
	 * piel deja caminar sobre nieve polvo (tag {@code freeze_immune_wearables}).
	 */
	public static final ArmorMaterial BEAR_PELT_ARMOR = new ArmorMaterial(18, Map.of(ArmorType.BOOTS, 2, ArmorType.LEGGINGS, 4,
			ArmorType.CHESTPLATE, 5, ArmorType.HELMET, 2, ArmorType.BODY, 6), 12, SoundEvents.ARMOR_EQUIP_LEATHER, 1f, 0.05f,
			REPAIRS_BEAR_PELT_ARMOR, asset("bear_pelt"));

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static ResourceKey<EquipmentAsset> asset(String name) {
		return ResourceKey.create((ResourceKey) EquipmentAssets.ROOT_ID, FaunaSalvaje.id(name));
	}

	// ---- Fase 1 ----
	public static final Item RAW_VENISON = register("raw_venison", Item::new, food(3, 0.3f));
	public static final Item COOKED_VENISON = register("cooked_venison", Item::new, food(8, 0.9f));
	public static final Item RAW_BEAR_MEAT = register("raw_bear_meat", Item::new, food(3, 0.3f));
	public static final Item COOKED_BEAR_MEAT = register("cooked_bear_meat", Item::new, food(9, 0.8f));
	public static final Item BEAR_PELT = register("bear_pelt", Item::new, new Item.Properties());
	public static final Item ANTLER = register("antler", Item::new, new Item.Properties());
	/** Icono de la pestaña; en la fase 3 lo suelta el grifo. */
	public static final Item GRIFFIN_FEATHER = register("griffin_feather", Item::new, new Item.Properties());

	// ---- Fase 2 ----
	public static final Item ACORN = register("acorn", Item::new, food(1, 0.1f));
	public static final Item BOAR_TUSK = register("boar_tusk", Item::new, new Item.Properties());
	/** Lanza de colmillo: lanza de 26.3 (alcance extra y carga) con valores de la de hierro. */
	public static final Item TUSK_SPEAR = register("tusk_spear", Item::new, new Item.Properties()
			.spear(ToolMaterial.IRON, 0.95f, 0.95f, 0.6f, 2.5f, 11.0f, 6.75f, 5.1f, 11.25f, 4.6f));
	public static final Item OWL_FEATHER = register("owl_feather", Item::new, new Item.Properties());
	public static final Item CAIMAN_SCALE = register("caiman_scale", Item::new, new Item.Properties());
	/** Botas de caimán: +50 % de eficiencia al moverse en el agua (nadar más rápido). */
	public static final Item CAIMAN_BOOTS = register("caiman_boots", Item::new, new Item.Properties()
			.humanoidArmor(CAIMAN_ARMOR, ArmorType.BOOTS)
			.attributes(CAIMAN_ARMOR.createAttributes(ArmorType.BOOTS).withModifierAdded(Attributes.WATER_MOVEMENT_EFFICIENCY,
					new AttributeModifier(FaunaSalvaje.id("caiman_boots_swim"), 0.5, AttributeModifier.Operation.ADD_VALUE),
					EquipmentSlotGroup.FEET)));
	public static final Item BUG_NET = register("bug_net", BugNetItem::new, new Item.Properties().durability(64));
	public static final Item CAUGHT_BUTTERFLY = register("caught_butterfly", CaughtButterflyItem::new, new Item.Properties().stacksTo(16)
			.component(ModComponents.BUTTERFLY_VARIANT, 0));
	public static final Item LANTERNBUG_JAR = register("lanternbug_jar", p -> new LanternbugJarItem(ModBlocks.LANTERNBUG_JAR, p),
			new Item.Properties().useBlockDescriptionPrefix().stacksTo(16));
	public static final Item CRYSTAL_SHARD = register("crystal_shard", Item::new, new Item.Properties());
	public static final Item CRYSTAL_LAMP = blockItem(ModBlocks.CRYSTAL_LAMP);
	public static final Item ORE_COMPASS = register("ore_compass", OreCompassItem::new, new Item.Properties().stacksTo(1));
	public static final Item SERPENT_SKIN = register("serpent_skin", Item::new, new Item.Properties());
	public static final Item VENOM_FANG = register("venom_fang", Item::new, new Item.Properties());

	// ---- Fase 3 ----
	public static final Item GRIFFIN_SADDLE = register("griffin_saddle", Item::new, new Item.Properties().stacksTo(1));
	public static final Item GRIFFIN_EGG = register("griffin_egg", p -> new BlockItem(ModBlocks.GRIFFIN_EGG, p),
			new Item.Properties().useBlockDescriptionPrefix().stacksTo(1));
	/** Elytra de grifo: planea como la vanilla, algo más resistente; se repara con plumas de grifo. */
	public static final Item GRIFFIN_ELYTRA = register("griffin_elytra", Item::new, new Item.Properties()
			.durability(540)
			.component(net.minecraft.core.component.DataComponents.GLIDER, net.minecraft.util.Unit.INSTANCE)
			.component(net.minecraft.core.component.DataComponents.EQUIPPABLE,
					net.minecraft.world.item.equipment.Equippable.builder(net.minecraft.world.entity.EquipmentSlot.CHEST)
							.setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA).setAsset(asset("griffin_wings")).setDamageOnHurt(false).build())
			.repairable(GRIFFIN_FEATHER));
	public static final Item SILENT_ARROW = register("silent_arrow", com.bigdragon.faunasalvaje.item.SilentArrowItem::new, new Item.Properties());
	public static final Item BEAR_PELT_HELMET = register("bear_pelt_helmet", Item::new, new Item.Properties().humanoidArmor(BEAR_PELT_ARMOR, ArmorType.HELMET));
	public static final Item BEAR_PELT_CHESTPLATE = register("bear_pelt_chestplate", Item::new,
			new Item.Properties().humanoidArmor(BEAR_PELT_ARMOR, ArmorType.CHESTPLATE));
	public static final Item BEAR_PELT_LEGGINGS = register("bear_pelt_leggings", Item::new,
			new Item.Properties().humanoidArmor(BEAR_PELT_ARMOR, ArmorType.LEGGINGS));
	public static final Item BEAR_PELT_BOOTS = register("bear_pelt_boots", Item::new, new Item.Properties().humanoidArmor(BEAR_PELT_ARMOR, ArmorType.BOOTS));
	public static final Item BEAR_RUG = blockItem(ModBlocks.BEAR_RUG);
	public static final Item ANTLER_TROPHY = blockItem(ModBlocks.ANTLER_TROPHY);

	// ---- Huevos ----
	public static final Item DEER_SPAWN_EGG = spawnEgg("deer", ModEntities.DEER);
	public static final Item BROWN_BEAR_SPAWN_EGG = spawnEgg("brown_bear", ModEntities.BROWN_BEAR);
	public static final Item FIELD_MOUSE_SPAWN_EGG = spawnEgg("field_mouse", ModEntities.FIELD_MOUSE);
	public static final Item BOAR_SPAWN_EGG = spawnEgg("boar", ModEntities.BOAR);
	public static final Item OWL_SPAWN_EGG = spawnEgg("owl", ModEntities.OWL);
	public static final Item CAIMAN_SPAWN_EGG = spawnEgg("caiman", ModEntities.CAIMAN);
	public static final Item BUTTERFLY_SPAWN_EGG = spawnEgg("butterfly", ModEntities.BUTTERFLY);
	public static final Item ALPACA_SPAWN_EGG = spawnEgg("alpaca", ModEntities.ALPACA);
	public static final Item LANTERNBUG_SPAWN_EGG = spawnEgg("lanternbug", ModEntities.LANTERNBUG);
	public static final Item CRYSTAL_MOLE_SPAWN_EGG = spawnEgg("crystal_mole", ModEntities.CRYSTAL_MOLE);
	public static final Item DUNE_SERPENT_SPAWN_EGG = spawnEgg("dune_serpent", ModEntities.DUNE_SERPENT);
	public static final Item CLIFF_GRIFFIN_SPAWN_EGG = spawnEgg("cliff_griffin", ModEntities.CLIFF_GRIFFIN);

	public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, FaunaSalvaje.id("fauna"),
			FabricCreativeModeTab.builder()
					.title(Component.translatable("itemGroup.faunasalvaje.fauna"))
					.icon(() -> new ItemStack(GRIFFIN_FEATHER))
					.displayItems((params, output) -> {
						for (Item item : TAB_ORDER) {
							if (item == CAUGHT_BUTTERFLY) {
								for (int variant = 0; variant < com.bigdragon.faunasalvaje.entity.Butterfly.VARIANTS; variant++) {
									output.accept(CaughtButterflyItem.create(variant));
								}
							} else {
								output.accept(item);
							}
						}
					})
					.build());

	private ModItems() {
	}

	private static Item.Properties food(int nutrition, float saturation) {
		return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build());
	}

	/** 26.3: el huevo lleva su tipo en las propiedades ({@code spawnEgg}) y tiene textura propia, sin tintes. */
	private static Item spawnEgg(String entity, EntityType<?> type) {
		return register(entity + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(type));
	}

	private static Item blockItem(Block block) {
		String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
		return register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, FaunaSalvaje.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
		TAB_ORDER.add(item);
		return item;
	}

	public static void init() {
	}
}
