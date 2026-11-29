package com.bigdragon.faunasalvaje.registry;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.levelgen.Heightmap;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.ecosystem.SpawnRules;
import com.bigdragon.faunasalvaje.entity.Alpaca;
import com.bigdragon.faunasalvaje.entity.Boar;
import com.bigdragon.faunasalvaje.entity.BrownBear;
import com.bigdragon.faunasalvaje.entity.Butterfly;
import com.bigdragon.faunasalvaje.entity.Caiman;
import com.bigdragon.faunasalvaje.entity.CrystalMole;
import com.bigdragon.faunasalvaje.entity.Deer;
import com.bigdragon.faunasalvaje.entity.DuneSerpent;
import com.bigdragon.faunasalvaje.entity.Griffin;
import com.bigdragon.faunasalvaje.entity.FieldMouse;
import com.bigdragon.faunasalvaje.entity.Lanternbug;
import com.bigdragon.faunasalvaje.entity.Owl;
import com.bigdragon.faunasalvaje.entity.base.AmbientBug;

public final class ModEntities {
	private static final SpawnPlacementType GROUND = SpawnPlacementTypes.ON_GROUND;
	private static final Heightmap.Types SURFACE = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;

	public static final EntityType<Deer> DEER = mob("deer", Deer::new, Deer::createAttributes, MobCategory.CREATURE, 0.9f, 1.5f,
			GROUND, SURFACE, SpawnRules::animal);
	public static final EntityType<BrownBear> BROWN_BEAR = mob("brown_bear", BrownBear::new, BrownBear::createAttributes, MobCategory.CREATURE,
			1.4f, 1.4f, GROUND, SURFACE, SpawnRules::animal);
	public static final EntityType<FieldMouse> FIELD_MOUSE = mob("field_mouse", FieldMouse::new, FieldMouse::createAttributes, MobCategory.CREATURE,
			0.3f, 0.25f, GROUND, SURFACE, SpawnRules::animal);

	public static final EntityType<Boar> BOAR = mob("boar", Boar::new, Boar::createAttributes, MobCategory.CREATURE, 0.9f, 0.9f,
			GROUND, SURFACE, SpawnRules::animal);
	public static final EntityType<Owl> OWL = mob("owl", Owl::new, Owl::createAttributes, MobCategory.CREATURE, 0.5f, 0.7f,
			GROUND, SURFACE, SpawnRules::animal);
	public static final EntityType<Caiman> CAIMAN = mob("caiman", Caiman::new, Caiman::createAttributes, MobCategory.CREATURE, 1.2f, 0.5f,
			GROUND, SURFACE, (type, level, reason, pos, random) -> SpawnRules.onBlocks(SpawnRules.CAIMAN_SPAWNABLE_ON, type, level, reason, pos));
	public static final EntityType<Butterfly> BUTTERFLY = mob("butterfly", Butterfly::new, () -> AmbientBug.createBugAttributes(2.0),
			MobCategory.AMBIENT, 0.3f, 0.3f, SpawnPlacementTypes.NO_RESTRICTIONS, SURFACE, SpawnRules::butterfly);
	public static final EntityType<Alpaca> ALPACA = mob("alpaca", Alpaca::new, Alpaca::createAttributes, MobCategory.CREATURE, 0.8f, 1.6f,
			GROUND, SURFACE, (type, level, reason, pos, random) -> SpawnRules.onBlocks(SpawnRules.ALPACA_SPAWNABLE_ON, type, level, reason, pos));
	public static final EntityType<Lanternbug> LANTERNBUG = mob("lanternbug", Lanternbug::new, () -> AmbientBug.createBugAttributes(4.0),
			MobCategory.AMBIENT, 0.4f, 0.4f, SpawnPlacementTypes.NO_RESTRICTIONS, SURFACE, SpawnRules::lanternbug);
	public static final EntityType<CrystalMole> CRYSTAL_MOLE = mob("crystal_mole", CrystalMole::new, CrystalMole::createAttributes,
			MobCategory.CREATURE, 0.7f, 0.5f, GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SpawnRules::crystalMole);
	public static final EntityType<DuneSerpent> DUNE_SERPENT = mob("dune_serpent", DuneSerpent::new, DuneSerpent::createAttributes,
			MobCategory.CREATURE, 0.6f, 0.4f, GROUND, SURFACE, SpawnRules::duneSerpent);
	public static final EntityType<Griffin> CLIFF_GRIFFIN = mob("cliff_griffin", Griffin::new, Griffin::createAttributes, MobCategory.CREATURE,
			1.6f, 1.6f, GROUND, SURFACE, (type, level, reason, pos, random) -> SpawnRules.onBlocks(SpawnRules.ALPACA_SPAWNABLE_ON, type, level, reason, pos));

	private ModEntities() {
	}

	/**
	 * 26.3: {@code SpawnPlacements.register} es privado; Fabric da {@code FabricEntityType.Builder.createMob} con
	 * {@code spawnPlacement} y {@code defaultAttributes} (antes {@code FabricDefaultAttributeRegistry}).
	 */
	private static <T extends Mob> EntityType<T> mob(String name, EntityType.EntityFactory<T> factory, Supplier<AttributeSupplier.Builder> attributes,
			MobCategory category, float width, float height, SpawnPlacementType placement, Heightmap.Types heightmap,
			SpawnPlacements.SpawnPredicate<T> predicate) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, FaunaSalvaje.id(name));
		EntityType.Builder<T> builder = FabricEntityType.Builder.createMob(factory, category, mob -> mob
				.spawnPlacement(placement, heightmap, predicate)
				.defaultAttributes(attributes));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.sized(width, height).clientTrackingRange(10).build(key));
	}

	public static void init() {
		// Carga la clase: los campos estáticos registran los tipos.
	}
}
