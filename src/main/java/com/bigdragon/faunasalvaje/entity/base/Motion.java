package com.bigdragon.faunasalvaje.entity.base;

import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Cambiar la velocidad de otra entidad desde el servidor. A los jugadores hay que mandársela: su movimiento lo
 * decide el cliente (26.3 ya no tiene {@code hurtMarked} público).
 */
public final class Motion {
	private Motion() {
	}

	public static void set(Entity entity, Vec3 motion) {
		entity.setDeltaMovement(motion);
		if (entity instanceof ServerPlayer player) {
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
		}
	}
}
