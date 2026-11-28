package com.bigdragon.faunasalvaje.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

import com.bigdragon.faunasalvaje.config.FaunaConfig;
import com.bigdragon.faunasalvaje.ecosystem.EcosystemConfig;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Oso: le gustan las bayas dulces y la miel. Sin estar saciado va a un arbusto con bayas (se las come) o a una
 * colmena llena. Con {@code bearsBreakBeehives} y {@code mobGriefing} rompe la colmena; si no, solo se come la miel.
 */
public class SeekSweetsGoal extends SeekBlockGoal {
	public SeekSweetsGoal(WildAnimal animal, double speed) {
		super(animal, speed, 12, 4);
	}

	@Override
	protected boolean wants(ServerLevel level) {
		return !animal.isSated();
	}

	@Override
	protected boolean isTarget(ServerLevel level, BlockPos pos, BlockState state) {
		if (state.is(Blocks.SWEET_BERRY_BUSH)) {
			return state.getValue(SweetBerryBushBlock.AGE) >= 2;
		}
		return state.is(BlockTags.BEEHIVES) && state.getValue(BeehiveBlock.HONEY_LEVEL) >= BeehiveBlock.MAX_HONEY_LEVELS;
	}

	@Override
	protected double reachSqr() {
		return 2.5 * 2.5;
	}

	@Override
	protected int act(ServerLevel level, BlockPos pos, BlockState state) {
		animal.playEatAnimation();
		if (state.is(Blocks.SWEET_BERRY_BUSH)) {
			level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, 1), Block.UPDATE_CLIENTS);
			level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1f, 0.8f);
		} else if (FaunaConfig.get().bearsBreakBeehives && level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			// Al romperla salen las abejas, que se enfadan con el oso.
			level.destroyBlock(pos, true, animal);
		} else {
			level.setBlock(pos, state.setValue(BeehiveBlock.HONEY_LEVEL, 0), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.HONEY_DRINK.value(), SoundSource.NEUTRAL, 1f, 0.8f);
		}
		animal.eat(EcosystemConfig.SWEET_MEAL);
		return 600 + animal.getRandom().nextInt(600);
	}
}
