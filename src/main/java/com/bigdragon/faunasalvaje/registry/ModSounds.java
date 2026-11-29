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
	public static final SoundEvent BOAR_AMBIENT = register("entity.boar.ambient");
	public static final SoundEvent BOAR_HURT = register("entity.boar.hurt");
	public static final SoundEvent BOAR_DEATH = register("entity.boar.death");
	public static final SoundEvent OWL_AMBIENT = register("entity.owl.ambient");
	public static final SoundEvent OWL_HOOT = register("entity.owl.hoot");
	public static final SoundEvent OWL_HURT = register("entity.owl.hurt");
	public static final SoundEvent OWL_DEATH = register("entity.owl.death");
	public static final SoundEvent CAIMAN_AMBIENT = register("entity.caiman.ambient");
	public static final SoundEvent CAIMAN_HISS = register("entity.caiman.hiss");
	public static final SoundEvent CAIMAN_BITE = register("entity.caiman.bite");
	public static final SoundEvent CAIMAN_HURT = register("entity.caiman.hurt");
	public static final SoundEvent CAIMAN_DEATH = register("entity.caiman.death");
	public static final SoundEvent ALPACA_AMBIENT = register("entity.alpaca.ambient");
	public static final SoundEvent ALPACA_HURT = register("entity.alpaca.hurt");
	public static final SoundEvent ALPACA_DEATH = register("entity.alpaca.death");
	public static final SoundEvent MOLE_AMBIENT = register("entity.crystal_mole.ambient");
	public static final SoundEvent MOLE_HURT = register("entity.crystal_mole.hurt");
	public static final SoundEvent MOLE_DEATH = register("entity.crystal_mole.death");
	public static final SoundEvent SERPENT_HISS = register("entity.dune_serpent.hiss");
	public static final SoundEvent SERPENT_HURT = register("entity.dune_serpent.hurt");
	public static final SoundEvent SERPENT_DEATH = register("entity.dune_serpent.death");
	public static final SoundEvent GRIFFIN_AMBIENT = register("entity.cliff_griffin.ambient");
	public static final SoundEvent GRIFFIN_SCREECH = register("entity.cliff_griffin.screech");
	public static final SoundEvent GRIFFIN_HURT = register("entity.cliff_griffin.hurt");
	public static final SoundEvent GRIFFIN_DEATH = register("entity.cliff_griffin.death");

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
