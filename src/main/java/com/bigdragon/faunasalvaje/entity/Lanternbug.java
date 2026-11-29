package com.bigdragon.faunasalvaje.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

import com.bigdragon.faunasalvaje.entity.base.AmbientBug;
import com.bigdragon.faunasalvaje.registry.ModItems;

/**
 * Farolillo: luciérnaga gigante, del tamaño de una gallina. Emite luz real (nivel 10) con un bloque {@code light}
 * invisible que la sigue: se pone en su posición si está libre y se quita al moverse, al morir o al descargarse.
 * 26.3 no tiene luz dinámica de entidades, por eso el bloque. Parpadea sincronizado con todos (la fase sale de la
 * hora del mundo, en el cliente). Con una botella de vidrio se guarda en un frasco.
 */
public class Lanternbug extends AmbientBug {
	public static final int LIGHT_LEVEL = 10;

	private BlockPos lightPos;

	public Lanternbug(EntityType<? extends Lanternbug> type, Level level) {
		super(type, level);
	}

	@Override
	protected boolean wantsToRest() {
		return level().isBrightOutside();
	}

	@Override
	protected double flightSpeed() {
		return 0.05;
	}

	/** El abdomen brilla según la hora del mundo: todos los farolillos parpadean a la vez. 0–1. */
	public static float glow(long gameTime, float partialTick) {
		float t = (gameTime % 80 + partialTick) / 80f;
		return 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.cos(t * Math.PI * 2));
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			updateLight(level);
		}
	}

	private void updateLight(ServerLevel level) {
		BlockPos here = blockPosition();
		if (here.equals(lightPos) && isOurLight(level.getBlockState(here))) {
			return;
		}
		clearLight();
		if (isAlive() && level.getBlockState(here).isAir()) {
			level.setBlock(here, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LIGHT_LEVEL), Block.UPDATE_ALL);
			lightPos = here;
		}
	}

	private static boolean isOurLight(BlockState state) {
		return state.is(Blocks.LIGHT) && state.getValue(LightBlock.LEVEL) == LIGHT_LEVEL;
	}

	private void clearLight() {
		if (lightPos != null && level() instanceof ServerLevel level && level.isLoaded(lightPos) && isOurLight(level.getBlockState(lightPos))) {
			level.setBlock(lightPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		lightPos = null;
	}

	public BlockPos getLightPos() {
		return lightPos;
	}

	@Override
	public void remove(RemovalReason reason) {
		clearLight();
		super.remove(reason);
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(Items.GLASS_BOTTLE) && isAlive()) {
			if (!level().isClientSide()) {
				playSound(SoundEvents.BOTTLE_FILL, 1f, 1.3f);
				player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.LANTERNBUG_JAR)));
				discard();
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	@Override
	public SoundSource getSoundSource() {
		return SoundSource.AMBIENT;
	}
}
