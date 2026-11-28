package com.bigdragon.faunasalvaje.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

import com.bigdragon.faunasalvaje.config.FaunaConfig;
import com.bigdragon.faunasalvaje.ecosystem.EcosystemConfig;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Ratón: busca un cultivo maduro en 12 bloques y de vez en cuando se come uno (lo regresa a la etapa 0).
 * Respeta {@code miceEatCrops} del config y la gamerule {@code mobGriefing}.
 */
public class RaidCropsGoal extends SeekBlockGoal {
	public RaidCropsGoal(WildAnimal animal, double speed) {
		super(animal, speed, 12, 3);
		cooldown = 200;
	}

	@Override
	protected boolean wants(ServerLevel level) {
		return FaunaConfig.get().miceEatCrops && level.getGameRules().get(GameRules.MOB_GRIEFING) && !animal.isBaby();
	}

	@Override
	protected boolean isTarget(ServerLevel level, BlockPos pos, BlockState state) {
		return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
	}

	@Override
	protected double reachSqr() {
		// La navegación se para en la casilla de al lado del cultivo (no pisa la tierra de cultivo): se come desde ahí.
		return 1.9 * 1.9;
	}

	@Override
	protected int act(ServerLevel level, BlockPos pos, BlockState state) {
		CropBlock crop = (CropBlock) state.getBlock();
		level.levelEvent(2001, pos, Block.getId(state));
		level.setBlock(pos, crop.getStateForAge(0), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.5f, 1.6f);
		animal.playEatAnimation();
		animal.eat(EcosystemConfig.GRAZE_MEAL);
		// "De vez en cuando": entre 1 y 2 minutos hasta el siguiente.
		return 1200 + animal.getRandom().nextInt(1200);
	}
}
