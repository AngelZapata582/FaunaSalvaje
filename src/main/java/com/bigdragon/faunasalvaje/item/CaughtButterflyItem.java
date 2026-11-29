package com.bigdragon.faunasalvaje.item;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.context.UseOnContext;

import com.bigdragon.faunasalvaje.entity.Butterfly;
import com.bigdragon.faunasalvaje.registry.ModComponents;
import com.bigdragon.faunasalvaje.registry.ModEntities;
import com.bigdragon.faunasalvaje.registry.ModItems;

/**
 * Mariposa atrapada: guarda su variante ({@code faunasalvaje:butterfly_variant}); el color del icono va en
 * {@code custom_model_data} (el modelo del ítem lo usa como tinte). Usarla sobre un bloque la libera.
 */
public class CaughtButterflyItem extends Item {
	public CaughtButterflyItem(Properties properties) {
		super(properties);
	}

	public static ItemStack create(int variant) {
		ItemStack stack = new ItemStack(ModItems.CAUGHT_BUTTERFLY);
		stack.set(ModComponents.BUTTERFLY_VARIANT, variant);
		stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(),
				List.of(Butterfly.COLORS[Math.floorMod(variant, Butterfly.VARIANTS)])));
		return stack;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		Butterfly butterfly = ModEntities.BUTTERFLY.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
		if (butterfly == null) {
			return InteractionResult.FAIL;
		}
		ItemStack stack = context.getItemInHand();
		butterfly.setVariant(stack.getOrDefault(ModComponents.BUTTERFLY_VARIANT, 0));
		butterfly.snapTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0f);
		level.addFreshEntity(butterfly);
		if (context.getPlayer() != null) {
			stack.consume(1, context.getPlayer());
		}
		return InteractionResult.SUCCESS;
	}
}
