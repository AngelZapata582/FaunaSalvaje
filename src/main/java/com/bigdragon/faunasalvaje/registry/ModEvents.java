package com.bigdragon.faunasalvaje.registry;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import com.bigdragon.faunasalvaje.entity.Griffin;
import com.bigdragon.faunasalvaje.item.SilentArrowItem;

/** Eventos del servidor: robar el huevo de un nido enfada al grifo; las flechas silenciosas no delatan al tirador. */
public final class ModEvents {
	private ModEvents() {
	}

	public static void init() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (!state.is(ModBlocks.GRIFFIN_EGG) || !(level instanceof ServerLevel server) || player.isCreative()) {
				return;
			}
			for (Griffin griffin : server.getEntitiesOfClass(Griffin.class, new AABB(pos).inflate(48),
					g -> !g.isTame() && g.getNestPos() != null && g.getNestPos().closerThan(pos, 3))) {
				griffin.setResting(false);
				griffin.setTarget(player);
				griffin.playSound(ModSounds.GRIFFIN_SCREECH, 3f, 0.9f);
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (source.getDirectEntity() != null && source.getDirectEntity().entityTags().contains(SilentArrowItem.TAG)
					&& entity instanceof Mob mob) {
				mob.setLastHurtByMob(null);
				if (mob.getTarget() == source.getEntity()) {
					mob.setTarget(null);
				}
			}
		});
	}
}
