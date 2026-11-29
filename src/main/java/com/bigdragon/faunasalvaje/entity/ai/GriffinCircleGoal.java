package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.entity.Griffin;

/**
 * Grifo salvaje de día: vuela en círculos alto sobre su nido (o donde esté) buscando presas. Desde ahí la caza
 * ({@code HuntPreyGoal} + {@code MeleeAttackGoal}) es una picada.
 */
public class GriffinCircleGoal extends Goal {
	private static final double RADIUS = 12.0;
	private static final double HEIGHT = 14.0;

	private final Griffin griffin;
	private Vec3 center;
	private float angle;
	private int timer;

	public GriffinCircleGoal(Griffin griffin) {
		this.griffin = griffin;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return !griffin.isTame() && !griffin.isBaby() && !griffin.isResting() && griffin.getTarget() == null && griffin.getNestPos() != null
				&& griffin.level().isBrightOutside() && griffin.getRandom().nextInt(reducedTickDelay(60)) == 0;
	}

	@Override
	public void start() {
		BlockPos nest = griffin.getNestPos();
		Vec3 base = nest != null ? Vec3.atBottomCenterOf(nest) : griffin.position();
		center = base.add(0, HEIGHT, 0);
		angle = (float) Math.atan2(griffin.getZ() - center.z, griffin.getX() - center.x);
		timer = 400 + griffin.getRandom().nextInt(400);
	}

	@Override
	public boolean canContinueToUse() {
		return --timer > 0 && griffin.getTarget() == null && griffin.level().isBrightOutside();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		angle += 0.025f;
		double x = center.x + Mth.cos(angle) * RADIUS;
		double z = center.z + Mth.sin(angle) * RADIUS;
		double y = center.y + Mth.sin(angle * 0.5f) * 2.0;
		griffin.getMoveControl().setWantedPosition(x, y, z, 1.0);
	}
}
