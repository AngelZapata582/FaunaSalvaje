package com.bigdragon.faunasalvaje.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Frasco con un farolillo dentro: bloque de luz decorativo (12) que suelta alguna chispa verde. */
public class LanternbugJarBlock extends Block {
	private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 11, 12);

	public LanternbugJarBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(4) == 0) {
			level.addParticle(new DustParticleOptions(0xC8FF6B, 0.6f), pos.getX() + 0.3 + random.nextDouble() * 0.4,
					pos.getY() + 0.2 + random.nextDouble() * 0.5, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.01, 0);
		}
	}
}
