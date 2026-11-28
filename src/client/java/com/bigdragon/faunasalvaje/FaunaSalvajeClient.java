package com.bigdragon.faunasalvaje;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import com.bigdragon.faunasalvaje.client.model.BrownBearModel;
import com.bigdragon.faunasalvaje.client.model.DeerModel;
import com.bigdragon.faunasalvaje.client.model.FieldMouseModel;
import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderState;
import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderer;
import com.bigdragon.faunasalvaje.entity.Deer;
import com.bigdragon.faunasalvaje.registry.ModEntities;

/** Solo dibujo: model layers y renderers. Toda la lógica está en el servidor. */
public class FaunaSalvajeClient implements ClientModInitializer {
	public static final ModelLayerLocation DEER = layer("deer", "main");
	public static final ModelLayerLocation DEER_BABY = layer("deer", "baby");
	public static final ModelLayerLocation BROWN_BEAR = layer("brown_bear", "main");
	public static final ModelLayerLocation BROWN_BEAR_BABY = layer("brown_bear", "baby");
	public static final ModelLayerLocation FIELD_MOUSE = layer("field_mouse", "main");
	public static final ModelLayerLocation FIELD_MOUSE_BABY = layer("field_mouse", "baby");

	private static ModelLayerLocation layer(String entity, String name) {
		return new ModelLayerLocation(FaunaSalvaje.id(entity), name);
	}

	private static Identifier texture(String entity, String file, WildAnimalRenderState state) {
		return FaunaSalvaje.id("textures/entity/" + entity + "/" + file + (state.resting ? "_sleeping" : "") + ".png");
	}

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(DEER, DeerModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(DEER_BABY, () -> DeerModel.createBodyLayer().apply(DeerModel.BABY_TRANSFORMER));
		ModelLayerRegistry.registerModelLayer(BROWN_BEAR, BrownBearModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(BROWN_BEAR_BABY, () -> BrownBearModel.createBodyLayer().apply(BrownBearModel.BABY_TRANSFORMER));
		ModelLayerRegistry.registerModelLayer(FIELD_MOUSE, FieldMouseModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(FIELD_MOUSE_BABY, () -> FieldMouseModel.createBodyLayer().apply(FieldMouseModel.BABY_TRANSFORMER));

		EntityRenderers.register(ModEntities.DEER, ctx -> new WildAnimalRenderer<>(ctx,
				new DeerModel(ctx.bakeLayer(DEER)), new DeerModel(ctx.bakeLayer(DEER_BABY)), 0.6f,
				state -> texture("deer", state.isBaby ? "deer_fawn" : state.variant == Deer.MALE ? "deer_male" : "deer_female", state)));
		EntityRenderers.register(ModEntities.BROWN_BEAR, ctx -> new WildAnimalRenderer<>(ctx,
				new BrownBearModel(ctx.bakeLayer(BROWN_BEAR)), new BrownBearModel(ctx.bakeLayer(BROWN_BEAR_BABY)), 0.9f,
				state -> texture("brown_bear", "brown_bear", state)));
		EntityRenderers.register(ModEntities.FIELD_MOUSE, ctx -> new WildAnimalRenderer<>(ctx,
				new FieldMouseModel(ctx.bakeLayer(FIELD_MOUSE)), new FieldMouseModel(ctx.bakeLayer(FIELD_MOUSE_BABY)), 0.2f,
				state -> texture("field_mouse", "field_mouse", state)));
	}
}
