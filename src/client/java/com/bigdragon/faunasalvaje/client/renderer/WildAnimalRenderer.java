package com.bigdragon.faunasalvaje.client.renderer;

import java.util.function.Function;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import com.bigdragon.faunasalvaje.entity.base.WildAnimal;

/**
 * Renderer común: modelo adulto y de cría (el mismo, escalado con cabeza más grande), textura elegida por el
 * render state (variante, cría, dormido) y, con {@code /fauna debug}, la etiqueta de depuración sobre la criatura.
 * Separado de la entidad: un modelo de Blockbench puede sustituir al generado sin tocar la lógica.
 */
public class WildAnimalRenderer<T extends WildAnimal> extends AgeableMobRenderer<T, WildAnimalRenderState, EntityModel<WildAnimalRenderState>> {
	private final Function<WildAnimalRenderState, Identifier> texture;

	public WildAnimalRenderer(EntityRendererProvider.Context context, EntityModel<WildAnimalRenderState> adult,
			EntityModel<WildAnimalRenderState> baby, float shadow, Function<WildAnimalRenderState, Identifier> texture) {
		super(context, adult, baby, shadow);
		this.texture = texture;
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
		state.eatAnimation = entity.getEatAnimation(partialTick);
		state.attackAnimation = entity.getSwingAnimation(partialTick);
	}

	@Override
	public Identifier getTextureLocation(WildAnimalRenderState state) {
		return texture.apply(state);
	}

	@Override
	protected boolean shouldShowName(T entity, double distanceSq) {
		return !entity.getDebugText().isEmpty() || super.shouldShowName(entity, distanceSq);
	}

	@Override
	protected Component getNameTag(T entity) {
		String debug = entity.getDebugText();
		return debug.isEmpty() ? super.getNameTag(entity) : Component.literal(debug);
	}
}
