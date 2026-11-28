package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/** El adulto que no es líder sigue al líder de su manada (el adulto más viejo). Si el líder muere, se elige otro. */
public class HerdFollowGoal extends Goal {
	private static final double START_DISTANCE = 8.0;
	private static final double STOP_DISTANCE = 3.5;

	private final WildAnimal animal;
	private final double speed;
	private WildAnimal leader;
	private int repath;

	public HerdFollowGoal(WildAnimal animal, double speed) {
		this.animal = animal;
		this.speed = speed;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (animal.isBaby() || !animal.isHerdAnimal() || animal.isResting()) {
			return false;
		}
		WildAnimal current = animal.getHerdLeader();
		if (current == null || current == animal || current.distanceToSqr(animal) < START_DISTANCE * START_DISTANCE) {
			return false;
		}
		leader = current;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return leader != null && leader.isAlive() && !animal.isResting() && animal.getHerdLeader() == leader
				&& leader.distanceToSqr(animal) > STOP_DISTANCE * STOP_DISTANCE;
	}

	@Override
	public void start() {
		repath = 0;
	}

	@Override
	public void tick() {
		if (--repath <= 0) {
			repath = adjustedTickDelay(10);
			animal.getNavigation().moveTo(leader, speed);
		}
	}

	@Override
	public void stop() {
		leader = null;
		animal.getNavigation().stop();
	}
}
