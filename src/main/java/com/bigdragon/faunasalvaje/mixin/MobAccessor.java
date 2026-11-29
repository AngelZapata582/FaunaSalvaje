package com.bigdragon.faunasalvaje.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;

/** 26.3: {@code Mob} solo expone {@code getGoalSelector()}; el de objetivos es protegido. */
@Mixin(Mob.class)
public interface MobAccessor {
	@Accessor("targetSelector")
	GoalSelector faunasalvaje$targetSelector();
}
