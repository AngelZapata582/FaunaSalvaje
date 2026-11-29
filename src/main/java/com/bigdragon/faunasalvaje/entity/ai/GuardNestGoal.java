package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import com.bigdragon.faunasalvaje.entity.Griffin;

/** Grifo salvaje: territorial. Ataca al jugador que se acerque a menos de {@link #RADIUS} bloques de su nido. */
public class GuardNestGoal extends Goal {
	public static final double RADIUS = 10.0;

	private final Griffin griffin;
	private Player intruder;

	public GuardNestGoal(Griffin griffin) {
		this.griffin = griffin;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		BlockPos nest = griffin.getNestPos();
		if (griffin.isTame() || griffin.isBaby() || nest == null || griffin.getTarget() != null || griffin.getRandom().nextInt(reducedTickDelay(5)) != 0
				|| !(griffin.level() instanceof ServerLevel level)) {
			return false;
		}
		intruder = null;
		for (Player player : level.getEntitiesOfClass(Player.class, new AABB(nest).inflate(RADIUS))) {
			if (AmbushGoal.vulnerablePlayer(player) && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(nest)) < RADIUS * RADIUS) {
				intruder = player;
				break;
			}
		}
		return intruder != null;
	}

	@Override
	public void start() {
		griffin.setResting(false);
		griffin.setTarget(intruder);
		griffin.playSound(com.bigdragon.faunasalvaje.registry.ModSounds.GRIFFIN_SCREECH, 3f, 1f);
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}
}
