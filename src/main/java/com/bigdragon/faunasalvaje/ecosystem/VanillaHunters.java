package com.bigdragon.faunasalvaje.ecosystem;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.wolf.Wolf;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.entity.FieldMouse;
import com.bigdragon.faunasalvaje.mixin.MobAccessor;
import com.bigdragon.faunasalvaje.registry.ModTags;

/**
 * Integración con la fauna vanilla: lobos salvajes y zorros cazan las presas pequeñas del mod ({@code prey_small} de
 * Fauna Salvaje); los gatos, también los domesticados, cazan ratones de campo (protegen las granjas). Se añade un goal
 * de objetivo al cargar cada entidad: no se toca el comportamiento vanilla.
 */
public final class VanillaHunters {
	private VanillaHunters() {
	}

	private static boolean modPrey(LivingEntity entity) {
		return ModTags.is(entity, ModTags.PREY_SMALL)
				&& entity.getType().builtInRegistryHolder().key().identifier().getNamespace().equals(FaunaSalvaje.MOD_ID);
	}

	public static void init() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Wolf wolf) {
				((MobAccessor) wolf).faunasalvaje$targetSelector().addGoal(5,
						new NonTameRandomTargetGoal<>(wolf, LivingEntity.class, false, (target, l) -> modPrey(target)));
			} else if (entity instanceof Fox fox) {
				((MobAccessor) fox).faunasalvaje$targetSelector().addGoal(4,
						new NearestAttackableTargetGoal<>(fox, LivingEntity.class, 10, false, false, (target, l) -> modPrey(target)));
			} else if (entity instanceof Cat cat) {
				((MobAccessor) cat).faunasalvaje$targetSelector().addGoal(1,
						new NearestAttackableTargetGoal<>(cat, FieldMouse.class, 10, true, false, (target, l) -> !cat.isOrderedToSit()));
			}
		});
	}
}
