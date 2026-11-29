package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Emboscada (caimán y serpiente): mientras está escondido ({@code hidden}) no hace nada; si algo que le interesa entra
 * en el radio, lo pone de objetivo y salta hacia él. Qué le interesa lo decide {@code trigger}: así la serpiente
 * solo "siente" a quien corre o salta, y el caimán a quien se acerca al agua.
 */
public class AmbushGoal extends Goal {
	private final WildAnimal hunter;
	private final double radius;
	private final Predicate<WildAnimal> hidden;
	private final Predicate<LivingEntity> trigger;
	private final double lunge;
	private LivingEntity victim;

	public AmbushGoal(WildAnimal hunter, double radius, Predicate<WildAnimal> hidden, Predicate<LivingEntity> trigger, double lunge) {
		this.hunter = hunter;
		this.radius = radius;
		this.hidden = hidden;
		this.trigger = trigger;
		this.lunge = lunge;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	/** Jugadores en supervivencia/aventura. */
	public static boolean vulnerablePlayer(LivingEntity entity) {
		return entity instanceof Player player && !player.isCreative() && !player.isSpectator();
	}

	@Override
	public boolean canUse() {
		if (hunter.isBaby() || hunter.getTarget() != null || !hidden.test(hunter) || !(hunter.level() instanceof ServerLevel level)) {
			return false;
		}
		LivingEntity nearest = null;
		for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, hunter.getBoundingBox().inflate(radius, 3, radius),
				e -> e != hunter && e.isAlive() && e.getType() != hunter.getType() && e.distanceToSqr(hunter) < radius * radius && trigger.test(e))) {
			if (nearest == null || candidate.distanceToSqr(hunter) < nearest.distanceToSqr(hunter)) {
				nearest = candidate;
			}
		}
		victim = nearest;
		return victim != null;
	}

	@Override
	public void start() {
		hunter.setResting(false);
		hunter.setTarget(victim);
		var dir = victim.position().subtract(hunter.position()).normalize();
		hunter.setDeltaMovement(dir.x * lunge, 0.3, dir.z * lunge);
		hunter.getLookControl().setLookAt(victim);
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}
}
