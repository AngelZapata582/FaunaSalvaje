package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

import com.bigdragon.faunasalvaje.config.FaunaConfig;
import com.bigdragon.faunasalvaje.ecosystem.SpawnRules;
import com.bigdragon.faunasalvaje.entity.CrystalMole;

/**
 * Topo salvaje: de vez en cuando excava un túnel corto (2–5 bloques) en línea recta, comiéndose la piedra (no suelta
 * nada). Comer piedra le hace crecer cristales. Respeta {@code molesDigBlocks} y {@code mobGriefing}.
 */
public class DigTunnelGoal extends Goal {
	private final CrystalMole mole;
	private Direction direction;
	private int remaining;
	private int timer;
	private int stuck;
	private net.minecraft.world.phys.Vec3 step;

	public DigTunnelGoal(CrystalMole mole) {
		this.mole = mole;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	public static boolean canDig(ServerLevel level) {
		return FaunaConfig.get().molesDigBlocks && level.getGameRules().get(GameRules.MOB_GRIEFING);
	}

	@Override
	public boolean canUse() {
		if (mole.isTame() || mole.isBaby() || mole.getRandom().nextInt(reducedTickDelay(200)) != 0
				|| !(mole.level() instanceof ServerLevel level) || !canDig(level)) {
			return false;
		}
		direction = Direction.Plane.HORIZONTAL.getRandomDirection(mole.getRandom());
		return isDiggable(level, mole.blockPosition().relative(direction));
	}

	public static boolean isDiggable(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).is(SpawnRules.MOLE_DIGGABLE);
	}

	@Override
	public void start() {
		remaining = 2 + mole.getRandom().nextInt(4);
		timer = 0;
		stuck = 0;
		step = null;
		mole.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return remaining > 0 || step != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ServerLevel level = (ServerLevel) mole.level();
		if (step != null) {
			// Entrando en el hueco recién cavado (el control de movimiento se renueva cada tick).
			if (mole.position().distanceToSqr(step) > 0.15 * 0.15 && ++stuck < 40) {
				mole.getMoveControl().setWantedPosition(step.x, step.y, step.z, 1.0);
				return;
			}
			step = null;
			stuck = 0;
			timer = 0;
		}
		BlockPos ahead = mole.blockPosition().relative(direction);
		mole.getLookControl().setLookAt(ahead.getX() + 0.5, ahead.getY() + 0.3, ahead.getZ() + 0.5);
		if (++timer < 25) {
			if (timer % 5 == 0) {
				BlockState state = level.getBlockState(ahead);
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), ahead.getX() + 0.5, ahead.getY() + 0.4,
						ahead.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.05);
			}
			return;
		}
		timer = 0;
		if (digInto(level, mole, ahead)) {
			step = net.minecraft.world.phys.Vec3.atBottomCenterOf(ahead);
			remaining--;
		} else {
			remaining = 0;
		}
	}

	/** Rompe (y se come) el bloque si es excavable. Se usa también al olfatear menas. */
	public static boolean digInto(ServerLevel level, CrystalMole mole, BlockPos pos) {
		if (!canDig(level) || !isDiggable(level, pos)) {
			return false;
		}
		level.destroyBlock(pos, false, mole);
		mole.ateStone();
		return true;
	}
}
