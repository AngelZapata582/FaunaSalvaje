package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import com.bigdragon.faunasalvaje.ecosystem.EcosystemConfig;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Con hambre ({@code < 40}) elige la presa más cercana de sus tags en {@code HUNT_RADIUS} y la pone de objetivo;
 * el {@code MeleeAttackGoal} la persigue y la ataca. Al matarla come ({@link WildAnimal#killedEntity}) y empieza el
 * cooldown. Sin presas cerca no hace nada: el hambre solo lo hace deambular.
 */
public class HuntPreyGoal extends Goal {
	private final WildAnimal hunter;
	private LivingEntity prey;

	public HuntPreyGoal(WildAnimal hunter) {
		this.hunter = hunter;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		if (hunter.isBaby() || hunter.isResting() || !hunter.isHungry() || hunter.getTarget() != null
				|| hunter.getRandom().nextInt(reducedTickDelay(10)) != 0 || !(hunter.level() instanceof ServerLevel level)) {
			return false;
		}
		double r = EcosystemConfig.HUNT_RADIUS;
		LivingEntity nearest = null;
		for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, hunter.getBoundingBox().inflate(r, 6, r),
				e -> e != hunter && e.isAlive() && e.getType() != hunter.getType() && hunter.getDiet().isPrey(e)
						&& hunter.getSensing().hasLineOfSight(e))) {
			if (nearest == null || candidate.distanceToSqr(hunter) < nearest.distanceToSqr(hunter)) {
				nearest = candidate;
			}
		}
		prey = nearest;
		return prey != null;
	}

	@Override
	public void start() {
		hunter.setTarget(prey);
	}

	@Override
	public boolean canContinueToUse() {
		return prey != null && prey.isAlive() && hunter.getTarget() == prey && !hunter.isSated()
				&& prey.distanceToSqr(hunter) < 32 * 32;
	}

	@Override
	public void stop() {
		if (hunter.getTarget() == prey) {
			hunter.setTarget(null);
		}
		prey = null;
	}
}
