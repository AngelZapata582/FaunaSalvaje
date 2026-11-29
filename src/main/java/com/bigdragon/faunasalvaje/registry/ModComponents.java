package com.bigdragon.faunasalvaje.registry;

import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

import com.bigdragon.faunasalvaje.FaunaSalvaje;

/** Componentes de ítem propios. */
public final class ModComponents {
	/** Variante de la mariposa atrapada (0–4). */
	public static final DataComponentType<Integer> BUTTERFLY_VARIANT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			FaunaSalvaje.id("butterfly_variant"),
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	private ModComponents() {
	}

	public static void init() {
	}
}
