package com.bigdragon.faunasalvaje.client.renderer;

import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.client.model.DuneSerpentModel;
import com.bigdragon.faunasalvaje.entity.DuneSerpent;

/**
 * Coloca los segmentos de la serpiente sobre el rastro de la cabeza. Cada segmento va a {@code SEGMENT_SPACING}
 * bloques (medidos a lo largo del rastro) del anterior; si el rastro aún es corto, siguen en línea recta detrás.
 * <p>
 * Paso de mundo a modelo: el renderer gira el modelo {@code 180 - bodyRot} grados en Y y lo escala por (-1, -1, 1);
 * así que un desplazamiento {@code w} del mundo es, en el modelo, {@code S · R(-(180 - bodyRot)) · w}, en px (×16).
 */
public final class SerpentSegments {
	private SerpentSegments() {
	}

	public static void extract(DuneSerpent serpent, WildAnimalRenderState state, float partialTick) {
		state.buried = serpent.isBuried();
		Vec3 head = serpent.getPosition(partialTick);
		List<Vec3> trail = serpent.getTrail();
		double angle = Math.toRadians(180.0 - state.bodyRot);
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		// Hacia atrás en el mundo (por si el rastro no llega): opuesto a hacia donde mira el cuerpo.
		double yaw = Math.toRadians(state.bodyRot);
		Vec3 backward = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));

		int index = 0;
		double travelled = 0;
		Vec3 last = head;
		float prevX = 0;
		float prevZ = 0;
		for (int i = 0; i < DuneSerpent.SEGMENTS; i++) {
			double wanted = 0.16 + DuneSerpent.SEGMENT_SPACING * i;
			// Avanza por el rastro hasta cubrir la distancia.
			Vec3 point = null;
			while (index < trail.size()) {
				Vec3 next = trail.get(index);
				double step = last.distanceTo(next);
				if (travelled + step >= wanted && step > 1e-6) {
					point = last.lerp(next, (wanted - travelled) / step);
					break;
				}
				travelled += step;
				last = next;
				index++;
			}
			if (point == null) {
				point = last.add(backward.scale(wanted - travelled));
			}
			Vec3 w = point.subtract(head);
			// Modelo = S · R(-angle) · w.
			double rx = w.x * cos - w.z * sin;
			double rz = w.x * sin + w.z * cos;
			float mx = (float) (-rx * 16.0);
			float mz = (float) (rz * 16.0);
			float my = (float) (DuneSerpentModel.HEAD_Y + 0.5 - w.y * 16.0);
			// Ondulación al moverse.
			float wave = Mth.sin(state.walkAnimationPos * 0.8f - i * 0.9f) * 0.6f * Math.min(1f, state.walkAnimationSpeed * 2f);
			state.segmentX[i] = mx + wave;
			state.segmentY[i] = my;
			state.segmentZ[i] = mz;
			// Cada segmento mira hacia el anterior (la cabeza está en el origen).
			float dx = prevX - mx;
			float dz = prevZ - mz;
			state.segmentYaw[i] = (float) Math.atan2(-dx, -dz);
			prevX = mx;
			prevZ = mz;
		}
	}
}
