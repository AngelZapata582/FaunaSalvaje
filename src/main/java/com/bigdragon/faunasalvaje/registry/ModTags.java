package com.bigdragon.faunasalvaje.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import com.bigdragon.faunasalvaje.FaunaSalvaje;

/** Tags de entidad en {@code data/faunasalvaje/tags/entity_type/}: se pueden ampliar con otros mods editando JSON. */
public final class ModTags {
	public static final TagKey<EntityType<?>> PREY_SMALL = tag("prey_small");
	public static final TagKey<EntityType<?>> PREY_MEDIUM = tag("prey_medium");
	public static final TagKey<EntityType<?>> PREDATOR = tag("predator");
	public static final TagKey<EntityType<?>> HERD_ANIMAL = tag("herd_animal");
	public static final TagKey<EntityType<?>> SCARES_PREY = tag("scares_prey");

	private ModTags() {
	}

	private static TagKey<EntityType<?>> tag(String name) {
		return TagKey.create(Registries.ENTITY_TYPE, FaunaSalvaje.id(name));
	}

	/** 26.3: {@code EntityType} ya no tiene {@code is(TagKey)}; se pregunta a su holder. */
	public static boolean is(Entity entity, TagKey<EntityType<?>> tag) {
		return entity.getType().builtInRegistryHolder().is(tag);
	}
}
