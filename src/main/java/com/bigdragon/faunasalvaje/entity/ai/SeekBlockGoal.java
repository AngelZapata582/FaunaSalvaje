package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Busca el bloque más cercano que cumpla {@link #isTarget} en un radio, camina hasta él y llama a {@link #act}
 * al llegar. Base de {@link RaidCropsGoal} y {@link SeekSweetsGoal}.
 */
public abstract class SeekBlockGoal extends Goal {
	protected final WildAnimal animal;
	private final double speed;
	private final int radius;
	private final int verticalRadius;
	private BlockPos target;
	private int timeout;
	private int repath;
	protected int cooldown;

	protected SeekBlockGoal(WildAnimal animal, double speed, int radius, int verticalRadius) {
		this.animal = animal;
		this.speed = speed;
		this.radius = radius;
		this.verticalRadius = verticalRadius;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Condiciones aparte del bloque (hambre, config, mobGriefing). */
	protected abstract boolean wants(ServerLevel level);

	protected abstract boolean isTarget(ServerLevel level, BlockPos pos, BlockState state);

	/** Llegó al bloque. Devuelve el cooldown en ticks hasta volver a buscar. */
	protected abstract int act(ServerLevel level, BlockPos pos, BlockState state);

	/** Distancia (al cuadrado, desde el centro del bloque) a la que ya lo alcanza. */
	protected double reachSqr() {
		return 2.0 * 2.0;
	}

	@Override
	public boolean canUse() {
		if (cooldown > 0) {
			cooldown--;
			return false;
		}
		if (animal.isResting() || animal.isPanicking() || animal.getTarget() != null || animal.getRandom().nextInt(reducedTickDelay(40)) != 0
				|| !(animal.level() instanceof ServerLevel level) || !wants(level)) {
			return false;
		}
		target = findNearest(level);
		if (target == null) {
			cooldown = 200;
			return false;
		}
		return true;
	}

	private BlockPos findNearest(ServerLevel level) {
		BlockPos origin = animal.blockPosition();
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -verticalRadius, -radius), origin.offset(radius, verticalRadius, radius))) {
			double dist = pos.distSqr(origin);
			if (dist < bestDist && isTarget(level, pos, level.getBlockState(pos))) {
				best = pos.immutable();
				bestDist = dist;
			}
		}
		return best;
	}

	@Override
	public void start() {
		timeout = adjustedTickDelay(400);
		repath = 0;
	}

	@Override
	public boolean canContinueToUse() {
		return target != null && timeout > 0 && !animal.isPanicking() && animal.getTarget() == null
				&& animal.level() instanceof ServerLevel level && isTarget(level, target, level.getBlockState(target));
	}

	@Override
	public void tick() {
		timeout--;
		ServerLevel level = (ServerLevel) animal.level();
		animal.getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
		if (animal.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(target)) <= reachSqr()) {
			animal.getNavigation().stop();
			cooldown = act(level, target, level.getBlockState(target));
			target = null;
			return;
		}
		if (--repath <= 0) {
			repath = adjustedTickDelay(20);
			animal.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, speed);
		}
	}

	@Override
	public void stop() {
		if (target != null) {
			// No llegó: que espere un poco antes de volver a intentarlo.
			cooldown = Math.max(cooldown, 100);
		}
		target = null;
		animal.getNavigation().stop();
	}
}
