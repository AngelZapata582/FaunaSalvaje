package com.bigdragon.faunasalvaje.ecosystem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.config.FaunaConfig;

/**
 * Control de densidad: antes de una reproducción natural o un spawn natural se cuentan las de esa especie en
 * {@code populationRadius} bloques y no se sigue si llegan al límite de su especie en el config.
 * Así los ratones no llenan el mundo, y sin presas los depredadores solo pasan hambre y deambulan más lejos.
 */
public final class PopulationTracker {
	private PopulationTracker() {
	}

	public static int count(EntityGetter level, EntityType<?> type, BlockPos center) {
		int radius = FaunaConfig.get().populationRadius;
		AABB box = new AABB(center).inflate(radius);
		return level.getEntitiesOfClass(Entity.class, box, e -> e.getType() == type && e.isAlive()).size();
	}

	/** Id de la especie para el config: el path del tipo si es de este mod, o el id completo si no. */
	public static String speciesId(EntityType<?> type) {
		var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
		return key.getNamespace().equals(FaunaSalvaje.MOD_ID) ? key.getPath() : key.toString();
	}

	public static int cap(EntityType<?> type) {
		return FaunaConfig.get().capFor(speciesId(type));
	}

	public static boolean hasRoom(EntityGetter level, EntityType<?> type, BlockPos center) {
		return count(level, type, center) < cap(type);
	}
}
