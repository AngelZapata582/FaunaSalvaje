package com.bigdragon.faunasalvaje.registry;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

/** Cambios a loot tables vanilla: las hojas de roble oscuro sueltan bellotas (2 %), comida del jabalí. */
public final class ModLoot {
	private ModLoot() {
	}

	public static void init() {
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (source.isBuiltin() && Blocks.DARK_OAK_LEAVES.getLootTable().filter(key::equals).isPresent()) {
				builder.withPool(LootPool.lootPool()
						.add(LootItem.lootTableItem(ModItems.ACORN))
						.when(LootItemRandomChanceCondition.randomChance(0.02f)));
			}
		});
	}
}
