package com.bigdragon.faunasalvaje.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/** Búho: fuera de su horario vuela a posarse encima de hojas o troncos; luego {@code SleepGoal} lo duerme ahí. */
public class PerchGoal extends SeekBlockGoal {
	public PerchGoal(WildAnimal animal, double speed) {
		super(animal, speed, 12, 6);
	}

	@Override
	protected boolean wants(ServerLevel level) {
		if (animal.getActivity().isActive(level) || animal.isOrderedToSit() || animal.isPassenger()) {
			return false;
		}
		BlockState below = level.getBlockState(animal.blockPosition().below());
		return !(animal.onGround() && isPerch(below));
	}

	private static boolean isPerch(BlockState state) {
		return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS);
	}

	@Override
	protected boolean isTarget(ServerLevel level, BlockPos pos, BlockState state) {
		return state.isAir() && level.isEmptyBlock(pos.above()) && isPerch(level.getBlockState(pos.below()));
	}

	@Override
	protected double reachSqr() {
		return 1.0;
	}

	@Override
	protected int act(ServerLevel level, BlockPos pos, BlockState state) {
		animal.getNavigation().stop();
		animal.setDeltaMovement(animal.getDeltaMovement().multiply(0, 1, 0));
		return 600;
	}
}
