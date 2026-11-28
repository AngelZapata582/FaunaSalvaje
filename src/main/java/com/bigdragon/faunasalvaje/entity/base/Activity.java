package com.bigdragon.faunasalvaje.entity.base;

import net.minecraft.world.level.Level;

/** Horario de actividad. Fuera de él la criatura duerme ({@code SleepGoal}). */
public enum Activity {
	DIURNAL, NOCTURNAL, CREPUSCULAR;

	public boolean isActive(Level level) {
		// 26.3: la hora sale del reloj del Overworld (world_clock), no de getDayTime().
		long time = Math.floorMod(level.getOverworldClockTime(), 24000L);
		return switch (this) {
			case DIURNAL -> level.isBrightOutside();
			case NOCTURNAL -> level.isDarkOutside();
			// Amanecer (22500–1500) y atardecer (11000–14000).
			case CREPUSCULAR -> time >= 22500 || time <= 1500 || (time >= 11000 && time <= 14000);
		};
	}
}
