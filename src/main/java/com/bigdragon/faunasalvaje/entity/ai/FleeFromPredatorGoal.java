package com.bigdragon.faunasalvaje.entity.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.player.Player;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModTags;

/**
 * Huye de todo lo que esté en {@code scares_prey}. El jugador asusta según cómo se mueva: corriendo a 8 bloques,
 * caminando a 4, agachado nunca. En creativo o espectador no asusta. Al empezar a huir, avisa a la manada.
 */
public class FleeFromPredatorGoal extends AvoidEntityGoal<LivingEntity> {
	public static final float SPRINT_RADIUS = 8f;
	public static final float WALK_RADIUS = 4f;

	private final WildAnimal animal;

	public FleeFromPredatorGoal(WildAnimal animal, double walkSpeed, double sprintSpeed) {
		super(animal, LivingEntity.class, SPRINT_RADIUS, walkSpeed, sprintSpeed, other -> scares(animal, other));
		this.animal = animal;
	}

	public static boolean scares(WildAnimal self, LivingEntity other) {
		if (other == self || other.getType() == self.getType() || !other.isAlive()) {
			return false;
		}
		if (other instanceof Player player) {
			if (player.isCreative() || player.isSpectator() || player.isCrouching()) {
				return false;
			}
			float radius = player.isSprinting() ? SPRINT_RADIUS : WALK_RADIUS;
			return player.distanceToSqr(self) <= radius * radius;
		}
		return ModTags.is(other, ModTags.SCARES_PREY);
	}

	@Override
	public void start() {
		super.start();
		animal.setResting(false);
		if (toAvoid != null) {
			animal.alertHerd(toAvoid.position());
		}
	}
}
