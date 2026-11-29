package com.bigdragon.faunasalvaje.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderState;

/** Mariposa: cuerpo de 1×1×4 px y dos pares de alas planas que aletean; posada, las junta hacia arriba. 32×32. */
public class ButterflyModel extends EntityModel<WildAnimalRenderState> {
	private final ModelPart rightWings;
	private final ModelPart leftWings;
	private final ModelPart body;

	public ButterflyModel(ModelPart root) {
		super(root, RenderTypes::entityCutout);
		body = root.getChild("body");
		rightWings = root.getChild("right_wings");
		leftWings = root.getChild("left_wings");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -0.5f, -2f, 1, 1, 4)
						// Antenas.
						.texOffs(12, 0).addBox(-1f, -2.5f, -3f, 0, 2, 1)
						.texOffs(12, 0).addBox(1f, -2.5f, -3f, 0, 2, 1),
				PartPose.offset(0f, 21f, 0f));
		// Alas de grosor 0: ala de delante (5×3) y de atrás (4×3).
		root.addOrReplaceChild("right_wings", CubeListBuilder.create()
						.texOffs(0, 6).addBox(-5f, 0f, -3f, 5, 0, 3)
						.texOffs(0, 10).addBox(-4f, 0f, 0f, 4, 0, 3),
				PartPose.offset(-0.5f, 20.5f, 0f));
		root.addOrReplaceChild("left_wings", CubeListBuilder.create()
						.texOffs(0, 6).mirror().addBox(0f, 0f, -3f, 5, 0, 3)
						.texOffs(0, 10).mirror().addBox(0f, 0f, 0f, 4, 0, 3),
				PartPose.offset(0.5f, 20.5f, 0f));
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		if (state.flying) {
			float flap = Mth.sin(state.ageInTicks * 1.8f) * 1.1f;
			rightWings.zRot = -0.3f + flap;
			leftWings.zRot = 0.3f - flap;
			body.y += Mth.sin(state.ageInTicks * 0.3f) * 0.5f;
		} else {
			// Posada: alas juntas hacia arriba, con un leve abrir y cerrar.
			float rest = 1.35f + Mth.sin(state.ageInTicks * 0.08f) * 0.12f;
			rightWings.zRot = rest;
			leftWings.zRot = -rest;
			rightWings.y = 20.5f;
		}
	}
}
