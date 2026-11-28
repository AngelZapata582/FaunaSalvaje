package com.bigdragon.faunasalvaje.entity.base;

import java.util.List;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import com.bigdragon.faunasalvaje.registry.ModTags;

/** Qué come una criatura: el tipo de dieta y los tags de presas que caza (vacío si no caza). */
public record Diet(Type type, List<TagKey<EntityType<?>>> prey) {
	public enum Type {
		HERBIVORE, CARNIVORE, OMNIVORE, INSECTIVORE
	}

	public static final Diet HERBIVORE = new Diet(Type.HERBIVORE, List.of());

	public static Diet of(Type type, List<TagKey<EntityType<?>>> prey) {
		return new Diet(type, List.copyOf(prey));
	}

	public boolean hunts() {
		return !prey.isEmpty();
	}

	public boolean isPrey(Entity entity) {
		for (TagKey<EntityType<?>> tag : prey) {
			if (ModTags.is(entity, tag)) {
				return true;
			}
		}
		return false;
	}

	/** Los que cazan pasan hambre más deprisa. */
	public boolean isPredator() {
		return type == Type.CARNIVORE || (type == Type.OMNIVORE && hunts());
	}
}
