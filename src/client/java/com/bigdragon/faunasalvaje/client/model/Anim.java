package com.bigdragon.faunasalvaje.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Ayudas de animación compartidas por los modelos generados. */
final class Anim {
	static final float HALF_PI = (float) (Math.PI / 2);

	private Anim() {
	}

	/** Caminar en 4 patas: diagonales opuestas en fase (como la vaca). */
	static void walk(ModelPart rightHind, ModelPart leftHind, ModelPart rightFront, ModelPart leftFront,
			float pos, float speed, float amplitude) {
		float swing = Mth.cos(pos * 0.6662f) * amplitude * speed;
		rightHind.xRot = swing;
		leftFront.xRot = swing;
		leftHind.xRot = -swing;
		rightFront.xRot = -swing;
	}
}
