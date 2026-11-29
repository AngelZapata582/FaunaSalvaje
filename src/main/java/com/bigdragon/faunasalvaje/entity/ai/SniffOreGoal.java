package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;

import com.bigdragon.faunasalvaje.ecosystem.SpawnRules;
import com.bigdragon.faunasalvaje.entity.CrystalMole;

/**
 * Topo domesticado: olfatea menas de hierro o mejores (tag {@code mole_sniffs}) a menos de 8 bloques. Si encuentra una,
 * hace un sonido y cava hacia ella hasta quedarse al lado (sin romper la mena), y vuelve a sonar al llegar.
 */
public class SniffOreGoal extends Goal {
	public static final int RADIUS = 8;

	private final CrystalMole mole;
	private BlockPos ore;
	private int cooldown = 100;
	private int steps;
	private int timer;
	private net.minecraft.world.phys.Vec3 step;

	public SniffOreGoal(CrystalMole mole) {
		this.mole = mole;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (!mole.isTame() || mole.isOrderedToSit() || --cooldown > 0 || !(mole.level() instanceof ServerLevel level)) {
			return false;
		}
		cooldown = 100;
		ore = findOre(level, mole.blockPosition());
		if (ore != null) {
			level.playSound(null, mole, SoundEvents.SNIFFER_SNIFFING, SoundSource.NEUTRAL, 1f, 1.4f);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mole.getX(), mole.getY() + 0.6, mole.getZ(), 5, 0.3, 0.2, 0.3, 0);
		}
		return ore != null;
	}

	public static BlockPos findOre(ServerLevel level, BlockPos origin) {
		BlockPos best = null;
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-RADIUS, -RADIUS, -RADIUS), origin.offset(RADIUS, RADIUS, RADIUS))) {
			if (level.getBlockState(pos).is(SpawnRules.MOLE_SNIFFS) && (best == null || pos.distSqr(origin) < best.distSqr(origin))) {
				best = pos.immutable();
			}
		}
		return best;
	}

	@Override
	public void start() {
		steps = 16;
		timer = 0;
	}

	@Override
	public boolean canContinueToUse() {
		return ore != null && steps > 0 && mole.isTame() && !mole.isOrderedToSit()
				&& mole.level().getBlockState(ore).is(SpawnRules.MOLE_SNIFFS);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ServerLevel level = (ServerLevel) mole.level();
		mole.getLookControl().setLookAt(ore.getX() + 0.5, ore.getY() + 0.5, ore.getZ() + 0.5);
		// El control de movimiento hay que renovarlo cada tick (si no, se para al siguiente).
		if (step != null && mole.position().distanceToSqr(step) > 0.15 * 0.15) {
			mole.getMoveControl().setWantedPosition(step.x, step.y, step.z, 1.0);
		}
		if (++timer < 20) {
			return;
		}
		timer = 0;
		steps--;
		BlockPos here = mole.blockPosition();
		if (here.distManhattan(ore) <= 1 || mole.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(ore)) < 2.3 * 2.3) {
			level.playSound(null, mole, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 1f, 1.2f);
			level.sendParticles(ParticleTypes.WAX_ON, ore.getX() + 0.5, ore.getY() + 0.5, ore.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.1);
			ore = null;
			cooldown = 400;
			return;
		}
		// Un paso por el eje con más distancia; cava si hace falta (nunca la mena).
		int dx = Integer.signum(ore.getX() - here.getX());
		int dy = Integer.signum(ore.getY() - here.getY());
		int dz = Integer.signum(ore.getZ() - here.getZ());
		int ax = Math.abs(ore.getX() - here.getX());
		int ay = Math.abs(ore.getY() - here.getY());
		int az = Math.abs(ore.getZ() - here.getZ());
		BlockPos next = ax >= az && ax >= ay ? here.offset(dx, 0, 0) : az >= ay ? here.offset(0, 0, dz) : here.offset(0, dy, 0);
		if (next.equals(ore)) {
			return;
		}
		DigTunnelGoal.digInto(level, mole, next);
		if (dy > 0 && next.getY() > here.getY()) {
			// Para subir, también el de encima de la cabeza.
			DigTunnelGoal.digInto(level, mole, next.above());
		}
		// Un solo bloque: moveTo (precisión 1) lo daría por llegado; se va directo con el control de movimiento.
		step = net.minecraft.world.phys.Vec3.atBottomCenterOf(next);
	}

	@Override
	public void stop() {
		ore = null;
		step = null;
	}
}
