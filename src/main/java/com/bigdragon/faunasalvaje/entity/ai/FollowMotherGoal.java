package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/** Las crías siguen a su madre (no al líder). Si no tiene o no está cerca, al adulto más cercano de su especie. */
public class FollowMotherGoal extends Goal {
	private static final double START_DISTANCE = 4.0;
	private static final double SEARCH = 16.0;

	private final WildAnimal baby;
	private final double speed;
	private WildAnimal mother;
	private int repath;

	public FollowMotherGoal(WildAnimal baby, double speed) {
		this.baby = baby;
		this.speed = speed;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (!baby.isBaby() || baby.isResting() || !(baby.level() instanceof ServerLevel level)) {
			return false;
		}
		mother = findMother(level);
		return mother != null && mother.distanceToSqr(baby) > START_DISTANCE * START_DISTANCE;
	}

	private WildAnimal findMother(ServerLevel level) {
		if (baby.getMotherId() != null) {
			Entity entity = level.getEntity(baby.getMotherId());
			if (entity instanceof WildAnimal wild && wild.isAlive() && wild.distanceToSqr(baby) < SEARCH * SEARCH) {
				return wild;
			}
		}
		WildAnimal nearest = null;
		for (WildAnimal other : level.getEntitiesOfClass(WildAnimal.class, baby.getBoundingBox().inflate(SEARCH, 4, SEARCH),
				o -> o.getType() == baby.getType() && !o.isBaby())) {
			if (nearest == null || other.distanceToSqr(baby) < nearest.distanceToSqr(baby)) {
				nearest = other;
			}
		}
		return nearest;
	}

	@Override
	public boolean canContinueToUse() {
		return baby.isBaby() && mother != null && mother.isAlive() && mother.distanceToSqr(baby) > 2.5 * 2.5
				&& mother.distanceToSqr(baby) < SEARCH * SEARCH;
	}

	@Override
	public void start() {
		repath = 0;
	}

	@Override
	public void tick() {
		if (--repath <= 0) {
			repath = adjustedTickDelay(10);
			baby.getNavigation().moveTo(mother, speed);
		}
	}

	@Override
	public void stop() {
		mother = null;
	}
}
