package com.bigdragon.faunasalvaje;

import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import com.bigdragon.faunasalvaje.client.model.AlpacaModel;
import com.bigdragon.faunasalvaje.client.model.BoarModel;
import com.bigdragon.faunasalvaje.client.model.BrownBearModel;
import com.bigdragon.faunasalvaje.client.model.ButterflyModel;
import com.bigdragon.faunasalvaje.client.model.CaimanModel;
import com.bigdragon.faunasalvaje.client.model.CrystalMoleModel;
import com.bigdragon.faunasalvaje.client.model.DeerModel;
import com.bigdragon.faunasalvaje.client.model.DuneSerpentModel;
import com.bigdragon.faunasalvaje.client.model.FieldMouseModel;
import com.bigdragon.faunasalvaje.client.model.GriffinModel;
import com.bigdragon.faunasalvaje.client.GriffinStaminaHud;
import com.bigdragon.faunasalvaje.client.model.LanternbugModel;
import com.bigdragon.faunasalvaje.client.model.OwlModel;
import com.bigdragon.faunasalvaje.client.renderer.AlpacaRenderer;
import com.bigdragon.faunasalvaje.client.renderer.BugRenderer;
import com.bigdragon.faunasalvaje.client.renderer.GlowLayer;
import com.bigdragon.faunasalvaje.client.renderer.SerpentSegments;
import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderState;
import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderer;
import com.bigdragon.faunasalvaje.entity.Boar;
import com.bigdragon.faunasalvaje.entity.Caiman;
import com.bigdragon.faunasalvaje.entity.CrystalMole;
import com.bigdragon.faunasalvaje.entity.Deer;
import com.bigdragon.faunasalvaje.entity.Griffin;
import com.bigdragon.faunasalvaje.entity.Owl;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModEntities;

/** Solo dibujo: model layers y renderers. Toda la lógica está en el servidor. */
public class FaunaSalvajeClient implements ClientModInitializer {
	private static final String[] BUTTERFLY_VARIANTS = { "monarch", "blue", "yellow", "white", "purple" };

	private static ModelLayerLocation layer(String entity, String name) {
		return new ModelLayerLocation(FaunaSalvaje.id(entity), name);
	}

	private static Identifier texture(String entity, String file, WildAnimalRenderState state) {
		return FaunaSalvaje.id("textures/entity/" + entity + "/" + file + (state.resting ? "_sleeping" : "") + ".png");
	}

	/** Registra la capa adulta y la de cría (misma malla con el transformador de cría). */
	private static ModelLayerLocation[] layers(String entity, Supplier<LayerDefinition> mesh, MeshTransformer baby) {
		ModelLayerLocation adult = layer(entity, "main");
		ModelLayerLocation young = layer(entity, "baby");
		ModelLayerRegistry.registerModelLayer(adult, mesh::get);
		ModelLayerRegistry.registerModelLayer(young, () -> mesh.get().apply(baby));
		return new ModelLayerLocation[] { adult, young };
	}

	private static <T extends WildAnimal> void wild(net.minecraft.world.entity.EntityType<T> type, String entity, Supplier<LayerDefinition> mesh,
			MeshTransformer baby, Function<ModelPart, EntityModel<WildAnimalRenderState>> model, float shadow,
			Function<WildAnimalRenderState, Identifier> texture, WildAnimalRenderer.Extra<T> extra,
			Function<WildAnimalRenderer<T>, net.minecraft.client.renderer.entity.layers.RenderLayer<WildAnimalRenderState, EntityModel<WildAnimalRenderState>>> layer) {
		ModelLayerLocation[] locations = layers(entity, mesh, baby);
		EntityRenderers.register(type, (EntityRendererProvider.Context ctx) -> {
			WildAnimalRenderer<T> renderer = new WildAnimalRenderer<>(ctx, model.apply(ctx.bakeLayer(locations[0])),
					model.apply(ctx.bakeLayer(locations[1])), shadow, texture, extra);
			return layer == null ? renderer : renderer.withLayer(layer);
		});
	}

	@Override
	public void onInitializeClient() {
		// ---- Fase 1 ----
		wild(ModEntities.DEER, "deer", DeerModel::createBodyLayer, DeerModel.BABY_TRANSFORMER, DeerModel::new, 0.6f,
				s -> texture("deer", s.isBaby ? "deer_fawn" : s.variant == Deer.MALE ? "deer_male" : "deer_female", s), (e, s, p) -> { }, null);
		wild(ModEntities.BROWN_BEAR, "brown_bear", BrownBearModel::createBodyLayer, BrownBearModel.BABY_TRANSFORMER, BrownBearModel::new, 0.9f,
				s -> texture("brown_bear", "brown_bear", s), (e, s, p) -> { }, null);
		wild(ModEntities.FIELD_MOUSE, "field_mouse", FieldMouseModel::createBodyLayer, FieldMouseModel.BABY_TRANSFORMER, FieldMouseModel::new, 0.2f,
				s -> texture("field_mouse", "field_mouse", s), (e, s, p) -> { }, null);

		// ---- Fase 2 ----
		wild(ModEntities.BOAR, "boar", BoarModel::createBodyLayer, BoarModel.BABY_TRANSFORMER, BoarModel::new, 0.6f,
				s -> texture("boar", s.isBaby ? "boar_piglet" : "boar", s), (Boar e, WildAnimalRenderState s, float p) -> s.charging = e.isCharging(), null);
		wild(ModEntities.OWL, "owl", OwlModel::createBodyLayer, OwlModel.BABY_TRANSFORMER, OwlModel::new, 0.3f,
				s -> texture("owl", "owl", s), (Owl e, WildAnimalRenderState s, float p) -> s.flying = e.isFlying(), null);
		wild(ModEntities.CAIMAN, "caiman", CaimanModel::createBodyLayer, CaimanModel.BABY_TRANSFORMER, CaimanModel::new, 0.7f,
				s -> texture("caiman", "caiman", s), (Caiman e, WildAnimalRenderState s, float p) -> s.lurking = e.isLurking(), null);
		wild(ModEntities.CRYSTAL_MOLE, "crystal_mole", CrystalMoleModel::createBodyLayer, CrystalMoleModel.BABY_TRANSFORMER, CrystalMoleModel::new,
				0.4f, s -> texture("crystal_mole", "crystal_mole", s),
				(CrystalMole e, WildAnimalRenderState s, float p) -> s.crystalStage = e.getCrystalStage(),
				r -> new GlowLayer<>(r, s -> s.crystalStage > 0 ? FaunaSalvaje.id("textures/entity/crystal_mole/crystal_mole_glow.png") : null,
						s -> ARGB.colorFromFloat(1f, 0.55f, 0.55f, 0.55f)));
		wild(ModEntities.DUNE_SERPENT, "dune_serpent", DuneSerpentModel::createBodyLayer, MeshTransformer.IDENTITY, DuneSerpentModel::new, 0.4f,
				s -> texture("dune_serpent", "dune_serpent", s), SerpentSegments::extract, null);

		// ---- Fase 3 ----
		wild(ModEntities.CLIFF_GRIFFIN, "cliff_griffin", GriffinModel::createBodyLayer, GriffinModel.BABY_TRANSFORMER, GriffinModel::new, 1.0f,
				s -> texture("cliff_griffin", "cliff_griffin", s), (Griffin e, WildAnimalRenderState s, float p) -> {
					s.flying = e.isFlying();
					s.saddled = e.isSaddled();
					s.ridden = e.isVehicle();
				}, null);
		GriffinStaminaHud.init();

		ModelLayerLocation[] alpaca = layers("alpaca", AlpacaModel::createBodyLayer, AlpacaModel.BABY_TRANSFORMER);
		ModelLayerLocation[] fleece = layers("alpaca_fleece", AlpacaModel::createFleeceLayer, AlpacaModel.BABY_TRANSFORMER);
		EntityRenderers.register(ModEntities.ALPACA, ctx -> new AlpacaRenderer(ctx,
				new AlpacaModel(ctx.bakeLayer(alpaca[0])), new AlpacaModel(ctx.bakeLayer(alpaca[1])),
				new AlpacaModel(ctx.bakeLayer(fleece[0])), new AlpacaModel(ctx.bakeLayer(fleece[1]))));

		ModelLayerLocation butterfly = layer("butterfly", "main");
		ModelLayerRegistry.registerModelLayer(butterfly, ButterflyModel::createBodyLayer);
		EntityRenderers.register(ModEntities.BUTTERFLY, ctx -> new BugRenderer<>(ctx, new ButterflyModel(ctx.bakeLayer(butterfly)), 0.1f,
				s -> FaunaSalvaje.id("textures/entity/butterfly/butterfly_" + BUTTERFLY_VARIANTS[Math.floorMod(s.variant, BUTTERFLY_VARIANTS.length)] + ".png")));

		ModelLayerLocation lanternbug = layer("lanternbug", "main");
		ModelLayerRegistry.registerModelLayer(lanternbug, LanternbugModel::createBodyLayer);
		Identifier lanternbugGlow = FaunaSalvaje.id("textures/entity/lanternbug/lanternbug_glow.png");
		EntityRenderers.register(ModEntities.LANTERNBUG, ctx -> new BugRenderer<>(ctx, new LanternbugModel(ctx.bakeLayer(lanternbug)), 0.2f,
				s -> FaunaSalvaje.id("textures/entity/lanternbug/lanternbug.png"))
				.withLayer(r -> new GlowLayer<>(r, s -> lanternbugGlow, s -> ARGB.colorFromFloat(1f, s.glow, s.glow, s.glow))));
	}
}
