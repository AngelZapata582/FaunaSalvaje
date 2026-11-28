package com.bigdragon.faunasalvaje.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

import com.bigdragon.faunasalvaje.FaunaSalvaje;

/**
 * {@code config/faunasalvaje.json}. Se lee al arrancar; si falta, se escribe con los valores por defecto.
 * Los campos que falten en un archivo viejo toman su valor por defecto y se vuelven a guardar.
 * Todo lo que rompe bloques respeta además la gamerule {@code mobGriefing}.
 */
public final class FaunaConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static FaunaConfig instance = new FaunaConfig();

	public double spawnWeightMultiplier = 1.0;
	public boolean enableNaturalBreeding = true;
	public int naturalBreedingIntervalMinutes = 20;
	public int populationRadius = 48;
	public Map<String, Integer> populationCaps = defaultCaps();
	public boolean bearsBreakBeehives = true;
	public boolean molesDigBlocks = true;
	public boolean miceEatCrops = true;
	public boolean duneSerpentHostileAtNight = true;
	public int griffinFlightStamina = 200;

	private static Map<String, Integer> defaultCaps() {
		Map<String, Integer> caps = new LinkedHashMap<>();
		caps.put("deer", 10);
		caps.put("boar", 6);
		caps.put("brown_bear", 2);
		caps.put("field_mouse", 12);
		caps.put("owl", 3);
		caps.put("caiman", 3);
		caps.put("butterfly", 10);
		caps.put("alpaca", 8);
		caps.put("lanternbug", 12);
		caps.put("crystal_mole", 3);
		caps.put("cliff_griffin", 1);
		caps.put("dune_serpent", 2);
		return caps;
	}

	public static FaunaConfig get() {
		return instance;
	}

	/** Límite de población de una especie (por su id sin namespace); sin entrada, 8. */
	public int capFor(String species) {
		return populationCaps.getOrDefault(species, 8);
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FaunaSalvaje.MOD_ID + ".json");
		FaunaConfig loaded = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				loaded = GSON.fromJson(reader, FaunaConfig.class);
			} catch (IOException | JsonParseException e) {
				FaunaSalvaje.LOGGER.error("No se pudo leer {}; se usan los valores por defecto", path, e);
			}
		}
		if (loaded == null) {
			loaded = new FaunaConfig();
		}
		// Especies nuevas que no estaban en un archivo viejo.
		Map<String, Integer> caps = defaultCaps();
		if (loaded.populationCaps != null) {
			caps.putAll(loaded.populationCaps);
		}
		loaded.populationCaps = caps;
		instance = loaded;
		try (Writer writer = Files.newBufferedWriter(path)) {
			GSON.toJson(loaded, writer);
		} catch (IOException e) {
			FaunaSalvaje.LOGGER.warn("No se pudo guardar {}", path, e);
		}
	}
}
