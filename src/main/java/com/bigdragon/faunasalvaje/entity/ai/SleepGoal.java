package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Fuera de su horario de actividad se queda quieto y duerme (dato sincronizado para la animación). Lo despiertan
 * un golpe, el pánico de la manada, un objetivo o que empiece su horario. No deambula mientras duerme.
 */
public class SleepGoal extends Goal {
	private final WildAnimal animal;

	public SleepGoal(WildAnimal animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return !animal.getActivity().isActive(animal.level()) && animal.canFallAsleep() && animal.onGround()
				&& !animal.isInLove() && animal.getRandom().nextInt(reducedTickDelay(40)) == 0;
	}

	@Override
	public boolean canContinueToUse() {
		return !animal.getActivity().isActive(animal.level()) && animal.canFallAsleep() && !animal.isInLove();
	}

	@Override
	public void start() {
		animal.getNavigation().stop();
		animal.setResting(true);
	}

	@Override
	public void tick() {
		animal.getNavigation().stop();
	}

	@Override
	public void stop() {
		animal.setResting(false);
	}
}
