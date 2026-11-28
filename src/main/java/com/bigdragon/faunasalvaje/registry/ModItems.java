package com.bigdragon.faunasalvaje.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import com.bigdragon.faunasalvaje.FaunaSalvaje;

public final class ModItems {
	private static final List<Item> TAB_ORDER = new ArrayList<>();

	public static final Item RAW_VENISON = register("raw_venison", Item::new,
			new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3f).build()));
	public static final Item COOKED_VENISON = register("cooked_venison", Item::new,
			new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.9f).build()));
	public static final Item RAW_BEAR_MEAT = register("raw_bear_meat", Item::new,
			new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3f).build()));
	public static final Item COOKED_BEAR_MEAT = register("cooked_bear_meat", Item::new,
			new Item.Properties().food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8f).build()));
	public static final Item BEAR_PELT = register("bear_pelt", Item::new, new Item.Properties());
	public static final Item ANTLER = register("antler", Item::new, new Item.Properties());
	/** Icono de la pestaña; en la fase 3 lo suelta el grifo. */
	public static final Item GRIFFIN_FEATHER = register("griffin_feather", Item::new, new Item.Properties());

	public static final Item DEER_SPAWN_EGG = spawnEgg("deer", ModEntities.DEER);
	public static final Item BROWN_BEAR_SPAWN_EGG = spawnEgg("brown_bear", ModEntities.BROWN_BEAR);
	public static final Item FIELD_MOUSE_SPAWN_EGG = spawnEgg("field_mouse", ModEntities.FIELD_MOUSE);

	public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, FaunaSalvaje.id("fauna"),
			FabricCreativeModeTab.builder()
					.title(Component.translatable("itemGroup.faunasalvaje.fauna"))
					.icon(() -> new ItemStack(GRIFFIN_FEATHER))
					.displayItems((params, output) -> TAB_ORDER.forEach(output::accept))
					.build());

	private ModItems() {
	}

	/** 26.3: el huevo lleva su tipo en las propiedades ({@code spawnEgg}) y tiene textura propia, sin tintes. */
	private static Item spawnEgg(String entity, EntityType<?> type) {
		return register(entity + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(type));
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
