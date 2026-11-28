package com.bigdragon.faunasalvaje.registry;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.ecosystem.PopulationTracker;
import com.bigdragon.faunasalvaje.entity.BrownBear;
import com.bigdragon.faunasalvaje.entity.Deer;
import com.bigdragon.faunasalvaje.entity.FieldMouse;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

public final class ModEntities {
	public static final EntityType<Deer> DEER = creature("deer", Deer::new, Deer::createAttributes, 0.9f, 1.5f);
	public static final EntityType<BrownBear> BROWN_BEAR = creature("brown_bear", BrownBear::new, BrownBear::createAttributes, 1.4f, 1.4f);
	public static final EntityType<FieldMouse> FIELD_MOUSE = creature("field_mouse", FieldMouse::new, FieldMouse::createAttributes, 0.3f, 0.25f);

	private ModEntities() {
	}

	/**
	 * 26.3: {@code SpawnPlacements.register} es privado; Fabric da {@code FabricEntityType.Builder.createMob} con
	 * {@code spawnPlacement} y {@code defaultAttributes} (antes {@code FabricDefaultAttributeRegistry}).
	 */
	private static <T extends WildAnimal> EntityType<T> creature(String name, EntityType.EntityFactory<T> factory,
			Supplier<AttributeSupplier.Builder> attributes, float width, float height) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, FaunaSalvaje.id(name));
		EntityType.Builder<T> builder = FabricEntityType.Builder.createMob(factory, MobCategory.CREATURE, mob -> mob
				.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ModEntities::checkWildSpawnRules)
				.defaultAttributes(attributes));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.sized(width, height).clientTrackingRange(10).build(key));
	}

	/** Reglas de los animales vanilla y, en spawns naturales, el límite de población de la especie. */
	public static <T extends WildAnimal> boolean checkWildSpawnRules(EntityType<T> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		if (!Animal.checkAnimalSpawnRules(type, level, reason, pos, random)) {
			return false;
		}
		if (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION) {
			return PopulationTracker.hasRoom(level, type, pos);
		}
		return true;
	}

	public static void init() {
		// Carga la clase: los campos estáticos registran los tipos.
	}
}
