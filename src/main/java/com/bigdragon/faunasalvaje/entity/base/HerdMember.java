package com.bigdragon.faunasalvaje.entity.base;

import net.minecraft.world.phys.Vec3;

/**
 * Animal de manada. El líder es el adulto más viejo del grupo cercano; si muere o se aleja, se elige otro.
 * {@link WildAnimal} lo implementa, y solo actúa como manada si su tipo está en el tag {@code herd_animal}.
 */
public interface HerdMember {
	/** Radio en el que se busca al resto de la manada. */
	double HERD_RADIUS = 24.0;
	/** Radio del aviso de pánico. */
	double PANIC_RADIUS = 12.0;

	boolean isHerdAnimal();

	/** El líder actual (puede ser él mismo), o null si va solo. */
	WildAnimal getHerdLeader();

	/** Entra en pánico huyendo de {@code from} y avisa al resto de la manada en {@link #PANIC_RADIUS}. */
	void alertHerd(Vec3 from);
}
