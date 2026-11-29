package com.bigdragon.faunasalvaje.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import com.bigdragon.faunasalvaje.ecosystem.SpawnRules;

/**
 * Brújula de menas (fragmentos de cristal): al usarla dice en la barra de acción hacia dónde y a cuántos bloques está
 * la mena de hierro o mejor más cercana (radio 16), o que no hay ninguna. Las mismas menas que olfatea el topo.
 */
public class OreCompassItem extends Item {
	public static final int RADIUS = 16;

	public OreCompassItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server) {
			BlockPos origin = player.blockPosition();
			BlockPos best = null;
			for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-RADIUS, -RADIUS, -RADIUS), origin.offset(RADIUS, RADIUS, RADIUS))) {
				if (server.getBlockState(pos).is(SpawnRules.MOLE_SNIFFS) && (best == null || pos.distSqr(origin) < best.distSqr(origin))) {
					best = pos.immutable();
				}
			}
			Component message;
			if (best == null) {
				message = Component.translatable("item.faunasalvaje.ore_compass.none", RADIUS);
			} else {
				int dx = best.getX() - origin.getX();
				int dy = best.getY() - origin.getY();
				int dz = best.getZ() - origin.getZ();
				Direction horizontal = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
				String vertical = dy > 1 ? "up" : dy < -1 ? "down" : "level";
				message = Component.translatable("item.faunasalvaje.ore_compass.found", Math.round(Math.sqrt(best.distSqr(origin))),
						Component.translatable("item.faunasalvaje.ore_compass.dir." + horizontal.getSerializedName()),
						Component.translatable("item.faunasalvaje.ore_compass." + vertical));
			}
			player.sendOverlayMessage(message);
			player.getCooldowns().addCooldown(player.getItemInHand(hand), 40);
			server.playSound(null, player, SoundEvents.AMETHYST_BLOCK_RESONATE, player.getSoundSource(), 0.8f, 1.2f);
		}
		return InteractionResult.SUCCESS;
	}
}
