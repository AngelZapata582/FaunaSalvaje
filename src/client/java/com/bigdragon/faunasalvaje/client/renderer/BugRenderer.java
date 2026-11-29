package com.bigdragon.faunasalvaje.client.renderer;

import java.util.function.Function;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

import com.bigdragon.faunasalvaje.entity.Lanternbug;
import com.bigdragon.faunasalvaje.entity.base.AmbientBug;

/** Mariposa y farolillo (bichos ambientales, sin crías). */
public class BugRenderer<T extends AmbientBug> extends MobRenderer<T, WildAnimalRenderState, EntityModel<WildAnimalRenderState>> {
	private final Function<WildAnimalRenderState, Identifier> texture;

	public BugRenderer(EntityRendererProvider.Context context, EntityModel<WildAnimalRenderState> model, float shadow,
			Function<WildAnimalRenderState, Identifier> texture) {
		super(context, model, shadow);
		this.texture = texture;
	}

	public BugRenderer<T> withLayer(Function<BugRenderer<T>, RenderLayer<WildAnimalRenderState, EntityModel<WildAnimalRenderState>>> layer) {
		addLayer(layer.apply(this));
		return this;
	}

	@Override
	public WildAnimalRenderState createRenderState() {
		return new WildAnimalRenderState();
	}

	@Override
	public void extractRenderState(T entity, WildAnimalRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.variant = entity.getVariant();
		state.resting = entity.isResting();
		state.flying = !entity.isResting();
		if (entity instanceof Lanternbug) {
			state.glow = Lanternbug.glow(entity.level().getGameTime(), partialTick);
		}
	}

	@Override
	public Identifier getTextureLocation(WildAnimalRenderState state) {
		return texture.apply(state);
	}
}
