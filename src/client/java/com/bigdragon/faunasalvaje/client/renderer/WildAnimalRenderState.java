package com.bigdragon.faunasalvaje.client.renderer;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Lo que los modelos de Fauna Salvaje necesitan de la entidad (26.3: el modelo solo ve el render state). */
public class WildAnimalRenderState extends LivingEntityRenderState {
	public int variant;
	public boolean resting;
	/** 0–1 mientras come (cabeza abajo). */
	public float eatAnimation;
	/** 0–1 durante un ataque (oso de pie, embestida...). */
	public float attackAnimation;
}
