package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Cuando un miembro de la manada entra en pánico avisa a los demás en 12 bloques ({@link WildAnimal#alertHerd});
 * este goal los hace correr lejos del origen del susto mientras dure.
 */
public class HerdPanicGoal extends Goal {
	private final WildAnimal animal;
	private final double speed;

	public HerdPanicGoal(WildAnimal animal, double speed) {
		this.animal = animal;
		this.speed = speed;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return animal.isPanicking();
	}

	@Override
	public boolean canContinueToUse() {
		return animal.isPanicking();
	}

	@Override
	public void start() {
		animal.setResting(false);
		runAway();
	}

	@Override
	public void tick() {
		if (animal.getNavigation().isDone()) {
			runAway();
		}
	}

	private void runAway() {
		Vec3 target = DefaultRandomPos.getPosAway(animal, 16, 7, animal.getPanicFrom());
		if (target != null) {
			animal.getNavigation().moveTo(target.x, target.y, target.z, speed);
		}
	}

	@Override
	public void stop() {
		animal.getNavigation().stop();
	}
}
