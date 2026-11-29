package com.bigdragon.faunasalvaje.registry;

import java.util.function.Predicate;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

import com.bigdragon.faunasalvaje.config.FaunaConfig;

/**
 * Spawns naturales: bioma, peso y tamaño de grupo. El peso se multiplica por {@code spawnWeightMultiplier}.
 * Antes de cada spawn natural se comprueban además las reglas de {@code SpawnRules} (suelo, hora, límite de población).
 */
public final class ModSpawns {
	private ModSpawns() {
	}

	public static void init() {
		add(ModEntities.DEER, MobCategory.CREATURE, 10, 3, 5, Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.TAIGA, Biomes.MEADOW);
		add(ModEntities.BROWN_BEAR, MobCategory.CREATURE, 4, 1, 1, Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.FOREST);
		add(ModEntities.FIELD_MOUSE, MobCategory.CREATURE, 8, 2, 6, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW);

		add(ModEntities.BOAR, MobCategory.CREATURE, 8, 2, 4, Biomes.FOREST, Biomes.DARK_FOREST, Biomes.SAVANNA);
		add(ModEntities.OWL, MobCategory.CREATURE, 5, 1, 2, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.BIRCH_FOREST);
		add(ModEntities.CAIMAN, MobCategory.CREATURE, 6, 1, 2, Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE);
		add(ModEntities.BUTTERFLY, MobCategory.AMBIENT, 10, 3, 6, Biomes.FLOWER_FOREST, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW,
				Biomes.JUNGLE, Biomes.CHERRY_GROVE);
		add(ModEntities.ALPACA, MobCategory.CREATURE, 6, 3, 5, Biomes.MEADOW, Biomes.SNOWY_SLOPES, Biomes.SAVANNA_PLATEAU);
		add(ModEntities.LANTERNBUG, MobCategory.AMBIENT, 10, 4, 8, Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.DARK_FOREST);
		// Cuevas: biomas de cueva y debajo de Y=40 en cualquier bioma del Overworld (la altura la mira SpawnRules).
		add(ModEntities.CRYSTAL_MOLE, MobCategory.CREATURE, 4, 1, 2, BiomeSelectors.foundInOverworld());
		add(ModEntities.DUNE_SERPENT, MobCategory.CREATURE, 3, 1, 1, Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS,
				Biomes.WOODED_BADLANDS);
		// Raro: el límite de población (1 en 48 bloques) hace el resto.
		add(ModEntities.CLIFF_GRIFFIN, MobCategory.CREATURE, 1, 1, 1, Biomes.JAGGED_PEAKS, Biomes.STONY_PEAKS, Biomes.FROZEN_PEAKS, Biomes.SNOWY_SLOPES);
	}

	@SafeVarargs
	private static void add(EntityType<?> type, MobCategory category, int weight, int min, int max, ResourceKey<Biome>... biomes) {
		add(type, category, weight, min, max, BiomeSelectors.includeByKey(biomes));
	}

	private static void add(EntityType<?> type, MobCategory category, int weight, int min, int max, Predicate<BiomeSelectionContext> biomes) {
		int scaled = (int) Math.round(weight * FaunaConfig.get().spawnWeightMultiplier);
		if (scaled > 0) {
			BiomeModifications.addSpawn(biomes, category, type, scaled, min, max);
		}
	}
}
