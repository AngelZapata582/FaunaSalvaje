package com.bigdragon.faunasalvaje.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.entity.Lanternbug;
import com.bigdragon.faunasalvaje.registry.ModEntities;

/** Frasco de farolillo: clic sobre un bloque lo coloca (luz 12); agachado + clic al aire libera al bicho y te queda la botella. */
public class LanternbugJarItem extends BlockItem {
	public LanternbugJarItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.isShiftKeyDown()) {
			return super.use(level, player, hand);
		}
		ItemStack stack = player.getItemInHand(hand);
		if (level instanceof ServerLevel server) {
			Lanternbug bug = ModEntities.LANTERNBUG.create(server, EntitySpawnReason.SPAWN_ITEM_USE);
			if (bug != null) {
				Vec3 spot = player.getEyePosition().add(player.getLookAngle().scale(1.2));
				bug.snapTo(spot.x, spot.y, spot.z, player.getYRot(), 0f);
				server.addFreshEntity(bug);
				bug.playSound(SoundEvents.BOTTLE_EMPTY, 1f, 1.3f);
			}
			player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
		}
		return InteractionResult.SUCCESS;
	}
}
