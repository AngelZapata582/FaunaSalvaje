package com.bigdragon.faunasalvaje.client.renderer;

import java.util.function.Function;
import java.util.function.ToIntFunction;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Capa emisiva (fullbright, aditiva como los ojos de la araña): dibuja el mismo modelo con una textura que solo tiene
 * las partes que brillan (abdomen del farolillo, cristales del topo). {@code color} ARGB permite el parpadeo.
 * Usa un tipo de render vanilla ({@code eyes}), así Iris lo conoce.
 */
public class GlowLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
	private final Function<S, Identifier> texture;
	private final ToIntFunction<S> color;

	public GlowLayer(RenderLayerParent<S, M> parent, Function<S, Identifier> texture, ToIntFunction<S> color) {
		super(parent);
		this.texture = texture;
		this.color = color;
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		Identifier glow = texture.apply(state);
		if (glow == null || state.isInvisible) {
			return;
		}
		collector.order(1).submitModel(getParentModel(), state, poseStack, RenderTypes.eyes(glow), light, OverlayTexture.NO_OVERLAY,
				color.applyAsInt(state));
	}
}
