package com.bigdragon.faunasalvaje.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.bigdragon.faunasalvaje.entity.Griffin;
import com.bigdragon.faunasalvaje.registry.ModEntities;

/**
 * Huevo de grifo: se incuba junto al fuego. Cada {@link #STEP_TICKS} ticks, si hay fuego, fuego de almas, lava o una
 * fogata encendida a 2 bloques, sube un punto de calor ({@code warmth}); con {@link #MAX_WARMTH} (10 minutos de
 * juego) eclosiona una cría ya domesticada por el jugador más cercano. Sin fuego no avanza (en el nido no eclosiona).
 */
public class GriffinEggBlock extends Block {
	public static final int MAX_WARMTH = 30;
	public static final int STEP_TICKS = 10 * 60 * 20 / MAX_WARMTH;
	public static final IntegerProperty WARMTH = IntegerProperty.create("warmth", 0, MAX_WARMTH);
	private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 11, 12);

	public GriffinEggBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(WARMTH, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(WARMTH);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			level.scheduleTick(pos, this, STEP_TICKS);
		}
	}

	public static boolean isWarm(Level level, BlockPos pos) {
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
			BlockState state = level.getBlockState(near);
			if (state.is(BlockTags.FIRE) || state.is(Blocks.LAVA)
					|| (state.is(BlockTags.CAMPFIRES) && state.getValue(CampfireBlock.LIT))) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		level.scheduleTick(pos, this, STEP_TICKS);
		if (!isWarm(level, pos)) {
			return;
		}
		int warmth = state.getValue(WARMTH) + 1;
		if (warmth < MAX_WARMTH) {
			level.setBlock(pos, state.setValue(WARMTH, warmth), Block.UPDATE_CLIENTS);
			level.sendParticles(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0);
			if (warmth > MAX_WARMTH * 2 / 3) {
				level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.7f, 0.7f);
			}
			return;
		}
		hatch(level, pos);
	}

	public static void hatch(ServerLevel level, BlockPos pos) {
		level.removeBlock(pos, false);
		level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1f, 0.6f);
		Griffin baby = ModEntities.CLIFF_GRIFFIN.create(level, EntitySpawnReason.BREEDING);
		if (baby == null) {
			return;
		}
		baby.setAge(-Griffin.GROW_TICKS);
		baby.setHunger(80f);
		baby.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0f);
		// Dueño: el jugador (no espectador) más cercano a 16 bloques, normalmente quien lo incubó.
		Player owner = null;
		for (Player player : level.players()) {
			if (!player.isSpectator() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < 16 * 16
					&& (owner == null || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < owner.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)))) {
				owner = player;
			}
		}
		if (owner != null) {
			baby.tame(owner);
		}
		baby.setPersistenceRequired();
		level.addFreshEntity(baby);
	}
}
