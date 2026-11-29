package com.bigdragon.faunasalvaje.registry;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.block.CaimanEggBlock;
import com.bigdragon.faunasalvaje.block.LanternbugJarBlock;

public final class ModBlocks {
	public static final Block CAIMAN_EGG = register("caiman_egg", CaimanEggBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND).strength(0.5f).sound(SoundType.METAL).noOcclusion());
	/** Frasco de farolillo: luz decorativa de nivel 12. */
	public static final Block LANTERNBUG_JAR = register("lanternbug_jar", LanternbugJarBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_LIGHT_GREEN).strength(0.3f).sound(SoundType.GLASS).noOcclusion().lightLevel(state -> 12));
	/** Huevo de grifo: se incuba junto al fuego (ver GriffinEggBlock). */
	public static final Block GRIFFIN_EGG = register("griffin_egg", com.bigdragon.faunasalvaje.block.GriffinEggBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.TERRACOTTA_WHITE).strength(0.6f).sound(SoundType.DECORATED_POT).noOcclusion());
	public static final Block BEAR_RUG = register("bear_rug", com.bigdragon.faunasalvaje.block.BearRugBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BROWN).strength(0.1f).sound(SoundType.WOOL).noOcclusion());
	public static final Block ANTLER_TROPHY = register("antler_trophy", com.bigdragon.faunasalvaje.block.AntlerTrophyBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(1f).sound(SoundType.WOOD).noOcclusion().noCollision());
	/** Lámpara de cristal (fragmentos del topo): luz 15. */
	public static final Block CRYSTAL_LAMP = register("crystal_lamp", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_PURPLE).strength(0.8f).sound(SoundType.AMETHYST).lightLevel(state -> 15));

	private ModBlocks() {
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, FaunaSalvaje.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
	}
}
