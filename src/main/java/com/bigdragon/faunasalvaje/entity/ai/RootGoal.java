package com.bigdragon.faunasalvaje.entity.ai;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import com.bigdragon.faunasalvaje.ecosystem.EcosystemConfig;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/** Jabalí: escarba la tierra buscando comida (animación); a veces desentierra una seta o una papa. No rompe bloques. */
public class RootGoal extends Goal {
	private final WildAnimal animal;
	private int timer;

	public RootGoal(WildAnimal animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return !animal.isResting() && !animal.isPanicking() && animal.getTarget() == null
				&& animal.getRandom().nextInt(animal.isSated() ? 600 : 200) == 0
				&& animal.level().getBlockState(animal.blockPosition().below()).is(BlockTags.DIRT);
	}

	@Override
	public void start() {
		timer = adjustedTickDelay(WildAnimal.EAT_ANIMATION_TICKS);
		animal.getNavigation().stop();
		animal.playEatAnimation();
	}

	@Override
	public boolean canContinueToUse() {
		return timer > 0 && animal.getTarget() == null;
	}

	@Override
	public void tick() {
		timer--;
		if (!(animal.level() instanceof ServerLevel level)) {
			return;
		}
		BlockPos below = animal.blockPosition().below();
		BlockState ground = level.getBlockState(below);
		if (timer % 6 == 0) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), animal.getX(), animal.getY() + 0.1, animal.getZ(),
					4, 0.25, 0.05, 0.25, 0.05);
		}
		if (timer == 0) {
			animal.eat(EcosystemConfig.GRAZE_MEAL);
			if (animal.getRandom().nextFloat() < 0.08f) {
				animal.spawnAtLocation(level, new ItemStack(animal.getRandom().nextBoolean() ? Items.BROWN_MUSHROOM : Items.POTATO));
			}
		}
	}
}
