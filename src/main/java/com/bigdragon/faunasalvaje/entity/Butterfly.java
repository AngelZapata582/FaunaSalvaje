package com.bigdragon.faunasalvaje.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;

import com.bigdragon.faunasalvaje.entity.base.AmbientBug;

/**
 * Mariposa: revolotea entre flores y, de vez en cuando, poliniza: da un tick de crecimiento a un cultivo o planta en
 * 3 bloques de la flor que visita (más suave que la abeja). Solo de día; de noche se posa. Se atrapa con la red.
 * Variantes: 0 monarca (naranja), 1 azul, 2 amarilla, 3 blanca, 4 morada.
 */
public class Butterfly extends AmbientBug {
	public static final int VARIANTS = 5;
	/** Color de cada variante (para el ítem atrapado). */
	public static final int[] COLORS = { 0xE8761E, 0x3D7FE0, 0xF2D43A, 0xF2EFE6, 0x9A5BD6 };

	private BlockPos flower;
	private int visitTicks;
	private int pollinateCooldown = 200;

	public Butterfly(EntityType<? extends Butterfly> type, Level level) {
		super(type, level);
	}

	@Override
	protected boolean wantsToRest() {
		return level().isDarkOutside() || level().isRaining();
	}

	@Override
	protected double flightSpeed() {
		return 0.06;
	}

	@Override
	protected BlockPos chooseFlightTarget() {
		if (random.nextInt(3) != 0) {
			BlockPos found = findFlower();
			if (found != null) {
				flower = found;
				return found.above();
			}
		}
		flower = null;
		return super.chooseFlightTarget();
	}

	private BlockPos findFlower() {
		BlockPos origin = blockPosition();
		for (int i = 0; i < 24; i++) {
			BlockPos pos = origin.offset(random.nextInt(13) - 6, random.nextInt(7) - 3, random.nextInt(13) - 6);
			if (level().getBlockState(pos).is(BlockTags.FLOWERS) && level().isEmptyBlock(pos.above())) {
				return pos;
			}
		}
		return null;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (pollinateCooldown > 0) {
			pollinateCooldown--;
		}
		if (!isResting() && flower != null && flower.above().closerToCenterThan(position(), 1.2)) {
			// Sobre la flor: se queda un momento y luego poliniza alrededor.
			setDeltaMovement(getDeltaMovement().scale(0.5));
			if (++visitTicks >= 40) {
				visitTicks = 0;
				if (pollinateCooldown <= 0) {
					pollinate(level, flower);
					pollinateCooldown = 400 + random.nextInt(400);
				}
				flower = null;
				flightTarget = null;
			}
			return;
		}
		super.customServerAiStep(level);
	}

	/**
	 * Un paso de crecimiento (como la abeja): un cultivo o un arbusto de bayas sube una etapa; un brote recibe un tick
	 * aleatorio. Busca en 3 bloques de la flor; devuelve si encontró algo que crecer.
	 */
	public boolean pollinate(ServerLevel level, BlockPos flowerPos) {
		for (int i = 0; i < 30; i++) {
			BlockPos pos = flowerPos.offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
			BlockState state = level.getBlockState(pos);
			boolean grew = false;
			if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)) {
				level.setBlock(pos, crop.getStateForAge(crop.getAge(state) + 1), Block.UPDATE_CLIENTS);
				grew = true;
			} else if (state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) < SweetBerryBushBlock.MAX_AGE) {
				level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, state.getValue(SweetBerryBushBlock.AGE) + 1), Block.UPDATE_CLIENTS);
				grew = true;
			} else if (state.is(BlockTags.SAPLINGS) && state.isRandomlyTicking()) {
				state.randomTick(level, pos, level.getRandom());
				grew = true;
			}
			if (grew) {
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0);
				return true;
			}
		}
		return false;
	}

	public BlockPos getFlower() {
		return flower;
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData groupData) {
		// Las del mismo grupo comparten color.
		if (groupData instanceof VariantGroup group) {
			setVariant(group.variant);
		} else {
			setVariant(pickVariant(random));
			groupData = new VariantGroup(getVariant());
		}
		return super.finalizeSpawn(level, difficulty, reason, groupData);
	}

	public static int pickVariant(RandomSource random) {
		return random.nextInt(VARIANTS);
	}

	private record VariantGroup(int variant) implements SpawnGroupData {
	}
}
