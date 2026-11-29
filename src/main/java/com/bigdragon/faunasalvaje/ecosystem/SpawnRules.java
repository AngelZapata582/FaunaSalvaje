package com.bigdragon.faunasalvaje.ecosystem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;

import com.bigdragon.faunasalvaje.FaunaSalvaje;

/**
 * Reglas de spawn natural. Todas añaden el límite de población de la especie ({@link PopulationTracker}) en los spawns
 * naturales y de generación de chunks; los huevos y comandos no lo miran.
 */
public final class SpawnRules {
	public static final TagKey<Block> ALPACA_SPAWNABLE_ON = blockTag("alpaca_spawnable_on");
	public static final TagKey<Block> CAIMAN_SPAWNABLE_ON = blockTag("caiman_spawnable_on");
	public static final TagKey<Block> DUNE_SERPENT_SPAWNABLE_ON = blockTag("dune_serpent_spawnable_on");
	/** Bloques que el topo puede excavar y comer. */
	public static final TagKey<Block> MOLE_DIGGABLE = blockTag("mole_diggable");
	/** Menas que el topo domesticado olfatea (hierro o mejor). */
	public static final TagKey<Block> MOLE_SNIFFS = blockTag("mole_sniffs");

	private SpawnRules() {
	}

	private static TagKey<Block> blockTag(String name) {
		return TagKey.create(Registries.BLOCK, FaunaSalvaje.id(name));
	}

	private static boolean natural(EntitySpawnReason reason) {
		return reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
	}

	private static boolean room(EntityType<?> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
		return !natural(reason) || PopulationTracker.hasRoom(level, type, pos);
	}

	/** Animales de pasto (como los vanilla). */
	public static <T extends Animal> boolean animal(EntityType<T> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return Animal.checkAnimalSpawnRules(type, level, reason, pos, random) && room(type, level, reason, pos);
	}

	/** Sobre un bloque del tag y con luz (sin exigir pasto). */
	public static boolean onBlocks(TagKey<Block> ground, EntityType<?> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
		return level.getBlockState(pos.below()).is(ground) && level.getRawBrightness(pos, 0) > 8 && room(type, level, reason, pos);
	}

	/** Serpiente: arena o terracota, a cualquier hora. */
	public static <T extends Mob> boolean duneSerpent(EntityType<T> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return level.getBlockState(pos.below()).is(DUNE_SERPENT_SPAWNABLE_ON) && room(type, level, reason, pos);
	}

	/** Mariposa: de día, en sitio iluminado sobre pasto o tierra. */
	public static <T extends Mob> boolean butterfly(EntityType<T> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (!natural(reason)) {
			return true;
		}
		return level.getLevel().isBrightOutside() && level.getBlockState(pos.below()).is(BlockTags.DIRT)
				&& level.getBrightness(LightLayer.SKY, pos) > 8 && room(type, level, reason, pos);
	}

	/** Farolillo: solo de noche, al aire libre. */
	public static <T extends Mob> boolean lanternbug(EntityType<T> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (!natural(reason)) {
			return true;
		}
		return level.getLevel().isDarkOutside() && level.getBrightness(LightLayer.SKY, pos) > 8
				&& level.getBrightness(LightLayer.BLOCK, pos) < 6 && room(type, level, reason, pos);
	}

	/** Topo: en cuevas (biomas de cueva o bajo Y=40), sobre piedra y sin cielo. */
	public static <T extends Mob> boolean crystalMole(EntityType<T> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (!natural(reason)) {
			return true;
		}
		var biome = level.getBiome(pos);
		boolean cave = biome.is(Biomes.DRIPSTONE_CAVES) || biome.is(Biomes.LUSH_CAVES) || pos.getY() < 40;
		return cave && !level.canSeeSky(pos) && level.getBlockState(pos.below()).is(MOLE_DIGGABLE)
				&& SpawnPlacements.isSpawnPositionOk(type, level, pos) && room(type, level, reason, pos);
	}
}
