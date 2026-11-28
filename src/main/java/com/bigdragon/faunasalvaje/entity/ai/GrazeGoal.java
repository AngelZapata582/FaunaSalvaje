package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.entity.ai.goal.Goal;

import com.bigdragon.faunasalvaje.ecosystem.EcosystemConfig;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Herbívoros: con algo de hambre agachan la cabeza y comen el pasto que pisan (como la oveja: hierba baja → aire,
 * bloque de pasto → tierra). Sin {@code mobGriefing} comen igual, pero no cambian el bloque.
 */
public class GrazeGoal extends Goal {
	private final WildAnimal animal;
	private int timer;

	public GrazeGoal(WildAnimal animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (animal.isResting() || animal.isSated() || animal.getRandom().nextInt(animal.isBaby() ? 50 : 300) != 0) {
			return false;
		}
		BlockPos pos = animal.blockPosition();
		return isGrass(animal.level().getBlockState(pos)) || animal.level().getBlockState(pos.below()).is(Blocks.GRASS_BLOCK);
	}

	private static boolean isGrass(BlockState state) {
		return state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN);
	}

	@Override
	public void start() {
		timer = adjustedTickDelay(WildAnimal.EAT_ANIMATION_TICKS);
		animal.getNavigation().stop();
		animal.playEatAnimation();
	}

	@Override
	public boolean canContinueToUse() {
		return timer > 0 && !animal.isPanicking();
	}

	@Override
	public void tick() {
		timer = Math.max(0, timer - 1);
		if (timer != adjustedTickDelay(4) || !(animal.level() instanceof ServerLevel level)) {
			return;
		}
		boolean griefing = level.getGameRules().get(GameRules.MOB_GRIEFING);
		BlockPos pos = animal.blockPosition();
		BlockState here = level.getBlockState(pos);
		if (isGrass(here)) {
			if (griefing) {
				level.destroyBlock(pos, false);
			}
		} else if (level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
			if (griefing) {
				level.levelEvent(2001, pos.below(), Block.getId(Blocks.GRASS_BLOCK.defaultBlockState()));
				level.setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		} else {
			return;
		}
		animal.eat(EcosystemConfig.GRAZE_MEAL);
		animal.ate();
	}
}
