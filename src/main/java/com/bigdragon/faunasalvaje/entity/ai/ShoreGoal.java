package com.bigdragon.faunasalvaje.entity.ai;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Caimán: va a un sitio y se queda quieto. {@link #bask} = tierra junto al agua (tomar el sol de día);
 * {@link #ambushSpot} = agua poco profunda (1 bloque, con aire encima) para emboscar.
 */
public class ShoreGoal extends SeekBlockGoal {
	private final boolean water;
	private final Predicate<WildAnimal> when;

	private ShoreGoal(WildAnimal animal, double speed, boolean water, Predicate<WildAnimal> when) {
		super(animal, speed, 10, 3);
		this.water = water;
		this.when = when;
	}

	public static ShoreGoal bask(WildAnimal animal, double speed, Predicate<WildAnimal> when) {
		return new ShoreGoal(animal, speed, false, when);
	}

	public static ShoreGoal ambushSpot(WildAnimal animal, double speed, Predicate<WildAnimal> when) {
		return new ShoreGoal(animal, speed, true, when);
	}

	@Override
	protected boolean wants(ServerLevel level) {
		if (!when.test(animal)) {
			return false;
		}
		// Ya está en un sitio así: no se mueve.
		return !isTarget(level, animal.blockPosition(), level.getBlockState(animal.blockPosition()));
	}

	@Override
	protected boolean isTarget(ServerLevel level, BlockPos pos, BlockState state) {
		if (water) {
			return state.getFluidState().is(FluidTags.WATER) && level.getBlockState(pos.above()).isAir()
					&& level.getBlockState(pos.below()).isSolid();
		}
		if (!state.isAir() || !level.getBlockState(pos.below()).isSolid() || !level.getBlockState(pos.above()).isAir()) {
			return false;
		}
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			if (level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected double reachSqr() {
		return 1.2 * 1.2;
	}

	@Override
	protected int act(ServerLevel level, BlockPos pos, BlockState state) {
		return 400 + animal.getRandom().nextInt(400);
	}
}
