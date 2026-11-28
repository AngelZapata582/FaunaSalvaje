package com.bigdragon.faunasalvaje.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import com.bigdragon.faunasalvaje.FaunaSalvaje;

/**
 * Sonidos propios. En la v1 {@code assets/faunasalvaje/sounds.json} los apunta a eventos vanilla
 * ({@code "type": "event"}); para cambiarlos basta con poner .ogg y editar ese JSON, sin tocar código.
 */
public final class ModSounds {
	public static final SoundEvent DEER_AMBIENT = register("entity.deer.ambient");
	public static final SoundEvent DEER_HURT = register("entity.deer.hurt");
	public static final SoundEvent DEER_DEATH = register("entity.deer.death");
	public static final SoundEvent BEAR_AMBIENT = register("entity.brown_bear.ambient");
	public static final SoundEvent BEAR_HURT = register("entity.brown_bear.hurt");
	public static final SoundEvent BEAR_DEATH = register("entity.brown_bear.death");
	public static final SoundEvent BEAR_WARNING = register("entity.brown_bear.warning");
	public static final SoundEvent MOUSE_AMBIENT = register("entity.field_mouse.ambient");
	public static final SoundEvent MOUSE_HURT = register("entity.field_mouse.hurt");
	public static final SoundEvent MOUSE_DEATH = register("entity.field_mouse.death");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		Identifier id = FaunaSalvaje.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void init() {
		// Carga la clase.
	}
}
