package com.bigdragon.faunasalvaje.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.bigdragon.faunasalvaje.entity.Caiman;
import com.bigdragon.faunasalvaje.registry.ModEntities;

/**
 * Huevos de caimán (1–2). Eclosionan a los 5 minutos de juego exactos con un tick programado (se guarda con el
 * mundo), no con ticks aleatorios como la tortuga.
 */
public class CaimanEggBlock extends Block {
	public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 1, 2);
	public static final int HATCH_TICKS = 5 * 60 * 20;
	private static final VoxelShape ONE = Block.box(4, 0, 4, 12, 6, 12);
	private static final VoxelShape TWO = Block.box(2, 0, 2, 14, 6, 14);

	public CaimanEggBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(EGGS, 1));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(EGGS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(EGGS) > 1 ? TWO : ONE;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			level.scheduleTick(pos, this, HATCH_TICKS);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.7f, 0.8f + random.nextFloat() * 0.2f);
		level.removeBlock(pos, false);
		for (int i = 0; i < state.getValue(EGGS); i++) {
			Caiman baby = ModEntities.CAIMAN.create(level, EntitySpawnReason.BREEDING);
			if (baby != null) {
				baby.setAge(-24000);
				baby.snapTo(pos.getX() + 0.3 + i * 0.4, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360f, 0f);
				level.addFreshEntity(baby);
			}
		}
	}
}
