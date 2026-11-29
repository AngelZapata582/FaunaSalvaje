package com.bigdragon.faunasalvaje.client.renderer;

import java.util.Locale;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;

import com.bigdragon.faunasalvaje.FaunaSalvaje;
import com.bigdragon.faunasalvaje.entity.Alpaca;

/**
 * Alpaca: cuerpo con la textura de su variante y, encima, la lana como modelo aparte (desaparece al trasquilar).
 * Sin teñir, la lana usa la textura de su color natural; teñida, una lana gris multiplicada por el color del tinte
 * (como la oveja vanilla).
 */
public class AlpacaRenderer extends AgeableMobRenderer<Alpaca, WildAnimalRenderState, EntityModel<WildAnimalRenderState>> {
	private static final Identifier DYEABLE_FLEECE = FaunaSalvaje.id("textures/entity/alpaca/fleece_dyeable.png");

	public AlpacaRenderer(EntityRendererProvider.Context context, EntityModel<WildAnimalRenderState> adult, EntityModel<WildAnimalRenderState> baby,
			EntityModel<WildAnimalRenderState> fleece, EntityModel<WildAnimalRenderState> babyFleece) {
		super(context, adult, baby, 0.7f);
		addLayer(new FleeceLayer(this, fleece, babyFleece));
	}

	private static String variantName(int variant) {
		return Alpaca.Variant.byId(variant).name().toLowerCase(Locale.ROOT);
	}

	@Override
	public WildAnimalRenderState createRenderState() {
		return new WildAnimalRenderState();
	}

	@Override
	public void extractRenderState(Alpaca entity, WildAnimalRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.variant = entity.getAlpacaVariant().ordinal();
		state.hasChest = entity.hasChest();
		state.sheared = entity.isSheared();
		DyeColor dye = entity.getDye();
		state.woolTint = dye == null ? -1 : dye.getTextureDiffuseColor();
		state.eatAnimation = entity.isEating() ? 1f : 0f;
	}

	@Override
	public Identifier getTextureLocation(WildAnimalRenderState state) {
		return FaunaSalvaje.id("textures/entity/alpaca/alpaca_" + variantName(state.variant) + ".png");
	}

	private static final class FleeceLayer extends RenderLayer<WildAnimalRenderState, EntityModel<WildAnimalRenderState>> {
		private final EntityModel<WildAnimalRenderState> adult;
		private final EntityModel<WildAnimalRenderState> baby;

		FleeceLayer(RenderLayerParent<WildAnimalRenderState, EntityModel<WildAnimalRenderState>> parent,
				EntityModel<WildAnimalRenderState> adult, EntityModel<WildAnimalRenderState> baby) {
			super(parent);
			this.adult = adult;
			this.baby = baby;
		}

		@Override
		public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, WildAnimalRenderState state, float yRot, float xRot) {
			if (state.sheared || state.isInvisible) {
				return;
			}
			Identifier texture = state.woolTint == -1
					? FaunaSalvaje.id("textures/entity/alpaca/fleece_" + variantName(state.variant) + ".png")
					: DYEABLE_FLEECE;
			int color = state.woolTint == -1 ? -1 : state.woolTint;
			coloredCutoutModelCopyLayerRender(state.isBaby ? baby : adult, texture, poseStack, collector, light, state, color, 1);
		}
	}
}
