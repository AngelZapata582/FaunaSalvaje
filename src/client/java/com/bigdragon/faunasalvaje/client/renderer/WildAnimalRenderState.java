package com.bigdragon.faunasalvaje.client.renderer;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Lo que los modelos de Fauna Salvaje necesitan de la entidad (26.3: el modelo solo ve el render state;
 * getAttackAnim pasó a getSwingAnimation). Un solo tipo para todas las criaturas: cada una usa los campos que le tocan.
 */
public class WildAnimalRenderState extends LivingEntityRenderState {
	public int variant;
	public boolean resting;
	/** 0–1 mientras come (cabeza abajo). */
	public float eatAnimation;
	/** 0–1 durante un ataque (oso de pie, boca del caimán...). */
	public float attackAnimation;
	public boolean sitting;

	/** Búho, mariposa, farolillo. */
	public boolean flying;
	/** Jabalí. */
	public boolean charging;
	/** Caimán: quieto en el agua, solo asoman ojos y hocico. */
	public boolean lurking;
	/** Topo: etapa de cristales 0–3. */
	public int crystalStage;
	/** Farolillo: brillo del abdomen 0–1 (sincronizado por la hora del mundo). */
	public float glow;

	/** Alpaca. */
	public boolean hasChest;
	public boolean sheared;
	/** Alpaca: color ARGB de la lana, o -1 si es la natural de su variante. */
	public int woolTint = -1;

	/** Grifo: lleva silla. */
	public boolean saddled;
	/** Grifo: lleva jinete (el cuello baja para no tapar la vista). */
	public boolean ridden;

	/** Serpiente. */
	public boolean buried;
	/** Serpiente: posición (px de modelo) y giro de cada segmento, de la cabeza a la cola. */
	public final float[] segmentX = new float[8];
	public final float[] segmentY = new float[8];
	public final float[] segmentZ = new float[8];
	public final float[] segmentYaw = new float[8];
}
