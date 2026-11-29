package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.entity.Boar;
import com.bigdragon.faunasalvaje.entity.base.Motion;

/**
 * Embestida del jabalí: retrocede unos 2 bloques, escarba un momento y carga en línea recta a gran velocidad. Si
 * choca con su objetivo le hace daño y lo empuja con fuerza; si falla, se para y vuelve a empezar.
 */
public class ChargeGoal extends Goal {
	private enum Phase { BACK, WINDUP, CHARGE }

	private static final int BACK_TICKS = 16;
	private static final int WINDUP_TICKS = 12;
	private static final int CHARGE_TICKS = 30;
	private static final double CHARGE_SPEED = 0.62;

	private final Boar boar;
	private Phase phase;
	private int timer;
	private int cooldown;
	private Vec3 direction = Vec3.ZERO;

	public ChargeGoal(Boar boar) {
		this.boar = boar;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (cooldown > 0) {
			cooldown--;
			return false;
		}
		LivingEntity target = boar.getTarget();
		return target != null && target.isAlive() && boar.distanceToSqr(target) < 20 * 20 && !boar.isBaby();
	}

	@Override
	public boolean canContinueToUse() {
		LivingEntity target = boar.getTarget();
		return target != null && target.isAlive() && phase != null;
	}

	@Override
	public void start() {
		boar.setResting(false);
		phase = Phase.BACK;
		timer = BACK_TICKS;
		LivingEntity target = boar.getTarget();
		Vec3 away = boar.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(2.5);
		Vec3 spot = boar.position().add(away);
		boar.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.3);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		LivingEntity target = boar.getTarget();
		if (target == null || phase == null) {
			return;
		}
		if (phase != Phase.CHARGE) {
			boar.getLookControl().setLookAt(target, 30f, 30f);
		}
		timer--;
		switch (phase) {
			case BACK -> {
				if (timer <= 0 || boar.getNavigation().isDone()) {
					boar.getNavigation().stop();
					phase = Phase.WINDUP;
					timer = WINDUP_TICKS;
					boar.setCharging(true);
				}
			}
			case WINDUP -> {
				if (timer <= 0) {
					direction = target.position().subtract(boar.position()).multiply(1, 0, 1).normalize();
					boar.setYRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
					boar.setYBodyRot(boar.getYRot());
					phase = Phase.CHARGE;
					timer = CHARGE_TICKS;
				}
			}
			case CHARGE -> {
				Vec3 motion = boar.getDeltaMovement();
				boar.setDeltaMovement(direction.x * CHARGE_SPEED, motion.y, direction.z * CHARGE_SPEED);
				boar.setYRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
				boar.setYBodyRot(boar.getYRot());
				boar.setYHeadRot(boar.getYRot());
				if (boar.getBoundingBox().inflate(0.4).intersects(target.getBoundingBox())) {
					if (boar.level() instanceof ServerLevel level && boar.doHurtTarget(level, target)) {
						Motion.set(target, target.getDeltaMovement().add(direction.x * 1.6, 0.45, direction.z * 1.6));
					}
					finish(30);
				} else if (timer <= 0 || boar.horizontalCollision) {
					finish(20);
				}
			}
		}
	}

	private void finish(int wait) {
		phase = null;
		cooldown = wait;
	}

	@Override
	public void stop() {
		phase = null;
		boar.setCharging(false);
		boar.getNavigation().stop();
	}
}
