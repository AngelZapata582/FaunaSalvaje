package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/** El adulto ataca al jugador que se acerque a menos de {@code radius} bloques de una de sus crías. */
public class ProtectOffspringGoal extends Goal {
	private final WildAnimal parent;
	private final double radius;
	private final SoundEvent warning;
	private Player intruder;

	public ProtectOffspringGoal(WildAnimal parent, double radius, SoundEvent warning) {
		this.parent = parent;
		this.radius = radius;
		this.warning = warning;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		if (parent.isBaby() || parent.getTarget() != null || parent.getRandom().nextInt(reducedTickDelay(5)) != 0
				|| !(parent.level() instanceof ServerLevel level)) {
			return false;
		}
		for (WildAnimal baby : level.getEntitiesOfClass(WildAnimal.class, parent.getBoundingBox().inflate(16, 6, 16),
				b -> b.getType() == parent.getType() && b.isBaby()
						&& (b.getMotherId() == null || b.getMotherId().equals(parent.getUUID())))) {
			Player player = level.getNearestPlayer(baby, radius);
			if (player != null && !player.isCreative() && !player.isSpectator()) {
				intruder = player;
				return true;
			}
		}
		return false;
	}

	@Override
	public void start() {
		parent.setResting(false);
		parent.setTarget(intruder);
		if (warning != null) {
			parent.playSound(warning, 1f, 1f);
		}
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}
}
