package com.bigdragon.faunasalvaje.registry;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

import com.bigdragon.faunasalvaje.config.FaunaConfig;

/**
 * Spawns naturales: bioma, peso y tamaño de grupo. El peso se multiplica por {@code spawnWeightMultiplier}.
 * Antes de cada spawn natural se comprueba además el límite de población ({@code ModEntities.checkWildSpawnRules}).
 */
public final class ModSpawns {
	private ModSpawns() {
	}

	public static void init() {
		add(ModEntities.DEER, 10, 3, 5, Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.TAIGA, Biomes.MEADOW);
		add(ModEntities.BROWN_BEAR, 4, 1, 1, Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.FOREST);
		add(ModEntities.FIELD_MOUSE, 8, 2, 6, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW);
	}

	@SafeVarargs
	private static void add(EntityType<?> type, int weight, int min, int max, ResourceKey<Biome>... biomes) {
		int scaled = (int) Math.round(weight * FaunaConfig.get().spawnWeightMultiplier);
		if (scaled <= 0) {
			return;
		}
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(biomes), MobCategory.CREATURE, type, scaled, min, max);
	}
}
