package com.bigdragon.faunasalvaje;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;

import net.fabricmc.api.ModInitializer;

import com.bigdragon.faunasalvaje.command.FaunaCommands;
import com.bigdragon.faunasalvaje.config.FaunaConfig;
import com.bigdragon.faunasalvaje.registry.ModBlocks;
import com.bigdragon.faunasalvaje.registry.ModComponents;
import com.bigdragon.faunasalvaje.registry.ModEntities;
import com.bigdragon.faunasalvaje.registry.ModEvents;
import com.bigdragon.faunasalvaje.registry.ModItems;
import com.bigdragon.faunasalvaje.registry.ModLoot;
import com.bigdragon.faunasalvaje.registry.ModSounds;
import com.bigdragon.faunasalvaje.registry.ModSpawns;

public class FaunaSalvaje implements ModInitializer {
	public static final String MOD_ID = "faunasalvaje";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		FaunaConfig.load();
		ModSounds.init();
		ModComponents.init();
		ModBlocks.init();
		ModEntities.init();
		ModItems.init();
		ModSpawns.init();
		ModLoot.init();
		ModEvents.init();
		com.bigdragon.faunasalvaje.ecosystem.VanillaHunters.init();
		FaunaCommands.init();
	}
}
