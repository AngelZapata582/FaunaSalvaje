package com.bigdragon.faunasalvaje.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.entity.Griffin;

/**
 * Barra de energía de vuelo del grifo que montas, en el sitio de la barra de salto del caballo (encima de la de
 * experiencia). Dorada con energía; roja parpadeando cuando se acaba. El valor llega sincronizado del servidor.
 */
public final class GriffinStaminaHud {
	private static final int WIDTH = 182;
	private static final int HEIGHT = 5;

	private GriffinStaminaHud() {
	}

	public static void init() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.INFO_BAR, FaunaSalvaje.id("griffin_stamina"), GriffinStaminaHud::extract);
	}

	private static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || !(minecraft.player.getVehicle() instanceof Griffin griffin)) {
			return;
		}
		float fraction = griffin.getStamina() / (float) Griffin.maxStamina();
		int x = graphics.guiWidth() / 2 - WIDTH / 2;
		int y = graphics.guiHeight() - 29;
		graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, 0xC0101010);
		boolean low = fraction < 0.2f;
		int color = low ? ((minecraft.player.tickCount / 4) % 2 == 0 ? 0xFFE04030 : 0xFF902018) : 0xFFE8B030;
		graphics.fill(x, y, x + Math.round(WIDTH * fraction), y + HEIGHT, color);
		graphics.fill(x, y, x + Math.round(WIDTH * fraction), y + 1, low ? 0xFFFF8070 : 0xFFFFE08A);
	}
}
