package com.bigdragon.faunasalvaje.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Flecha silenciosa (pluma de búho): una flecha normal sin sonido y marcada con la etiqueta {@link #TAG}. Al herir a
 * un mob, {@code ModEvents} le borra quién le pegó: no se gira contra el tirador ni avisa a su grupo.
 */
public class SilentArrowItem extends ArrowItem {
	public static final String TAG = "faunasalvaje_silent";

	public SilentArrowItem(Properties properties) {
		super(properties);
	}

	@Override
	public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, ItemStack weapon) {
		AbstractArrow arrow = super.createArrow(level, ammo, shooter, weapon);
		arrow.setSilent(true);
		arrow.addTag(TAG);
		return arrow;
	}
}
