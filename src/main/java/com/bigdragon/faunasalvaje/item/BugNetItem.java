package com.bigdragon.faunasalvaje.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.bigdragon.faunasalvaje.entity.Butterfly;
import com.bigdragon.faunasalvaje.entity.Lanternbug;
import com.bigdragon.faunasalvaje.registry.ModItems;

/** Red para insectos: atrapa mariposas (ítem con su variante) y farolillos (frasco). Se gasta un poco con cada uso. */
public class BugNetItem extends Item {
	public BugNetItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		ItemStack caught;
		if (target instanceof Butterfly butterfly) {
			caught = CaughtButterflyItem.create(butterfly.getVariant());
		} else if (target instanceof Lanternbug) {
			caught = new ItemStack(ModItems.LANTERNBUG_JAR);
		} else {
			return InteractionResult.PASS;
		}
		if (!player.level().isClientSide() && target.isAlive()) {
			target.playSound(SoundEvents.BUNDLE_INSERT, 1f, 1.4f);
			target.discard();
			if (!player.getInventory().add(caught)) {
				player.spawnAtLocation((net.minecraft.server.level.ServerLevel) player.level(), caught);
			}
			stack.hurtAndBreak(1, player, hand);
		}
		return InteractionResult.SUCCESS;
	}
}
