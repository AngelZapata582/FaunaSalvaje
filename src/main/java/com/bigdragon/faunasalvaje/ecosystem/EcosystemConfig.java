package com.bigdragon.faunasalvaje.ecosystem;

/** Números fijos del ecosistema (los que el jugador ajusta van en {@code FaunaConfig}). */
public final class EcosystemConfig {
	public static final float MAX_HUNGER = 100f;
	/** Por debajo, el depredador sale a cazar. */
	public static final float HUNGRY = 40f;
	/** Por encima, está saciado y puede reproducirse en estado salvaje. */
	public static final float SATED = 70f;
	/** Ticks por punto de hambre perdido: depredadores y el resto. */
	public static final int PREDATOR_HUNGER_TICKS = 200;
	public static final int HERBIVORE_HUNGER_TICKS = 400;
	/** Lo que da comerse una presa, pastar o comer dulces. */
	public static final float PREY_MEAL = 60f;
	public static final float GRAZE_MEAL = 15f;
	public static final float SWEET_MEAL = 25f;
	/** Tras comerse una presa, cuánto espera para volver a cazar. */
	public static final int HUNT_COOLDOWN_TICKS = 1200;
	/** Distancia para buscar presa. */
	public static final double HUNT_RADIUS = 16.0;
	/** Distancia para encontrar pareja en la reproducción natural. */
	public static final double MATE_RADIUS = 8.0;

	private EcosystemConfig() {
	}
}
