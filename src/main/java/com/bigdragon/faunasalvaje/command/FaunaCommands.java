package com.bigdragon.faunasalvaje.command;

import java.util.Map;
import java.util.TreeMap;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.config.FaunaConfig;
import com.bigdragon.faunasalvaje.ecosystem.PopulationTracker;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * {@code /fauna debug <criaturas>}: activa o quita, sobre cada criatura, una etiqueta con hambre, objetivo, líder de
 * manada y si duerme (la calcula el servidor y llega por dato sincronizado). {@code /fauna population}: cuántas hay
 * de cada especie del mod en el radio configurado, con su límite.
 */
public final class FaunaCommands {
	private FaunaCommands() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("fauna")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.literal("debug")
								.then(Commands.argument("criaturas", EntityArgument.entities())
										.executes(ctx -> {
											int count = 0;
											boolean anyOn = false;
											for (Entity entity : EntityArgument.getEntities(ctx, "criaturas")) {
												if (entity instanceof WildAnimal wild) {
													wild.setDebugShown(!wild.isDebugShown());
													anyOn |= wild.isDebugShown();
													count++;
												}
											}
											int done = count;
											boolean on = anyOn;
											ctx.getSource().sendSuccess(() -> Component.translatable(
													on ? "commands.faunasalvaje.debug.on" : "commands.faunasalvaje.debug.off", done), false);
											return count;
										})))
						.then(Commands.literal("population")
								.executes(ctx -> population(ctx.getSource())))));
	}

	private static int population(CommandSourceStack source) {
		int radius = FaunaConfig.get().populationRadius;
		AABB box = AABB.ofSize(source.getPosition(), radius * 2, radius * 2, radius * 2);
		Map<String, Integer> counts = new TreeMap<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(FaunaSalvaje.MOD_ID)) {
				counts.put(PopulationTracker.speciesId(type), 0);
			}
		}
		for (Entity entity : source.getLevel().getEntitiesOfClass(WildAnimal.class, box, Entity::isAlive)) {
			counts.merge(PopulationTracker.speciesId(entity.getType()), 1, Integer::sum);
		}
		source.sendSuccess(() -> Component.translatable("commands.faunasalvaje.population.header", radius), false);
		counts.forEach((species, n) -> source.sendSuccess(() -> Component.literal(
				" " + species + ": " + n + " / " + FaunaConfig.get().capFor(species)), false));
		return counts.values().stream().mapToInt(Integer::intValue).sum();
	}
}
