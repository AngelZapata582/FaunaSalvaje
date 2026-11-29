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

/**
 * Farolillo: cuerpo segmentado (cabeza, tórax y abdomen grande que brilla con {@code GlowLayer}) y alitas
 * transparentes (render translúcido). Textura 32×32.
 */
public class LanternbugModel extends EntityModel<WildAnimalRenderState> {
	private final ModelPart body;
	private final ModelPart abdomen;
	private final ModelPart rightWing;
	private final ModelPart leftWing;

	public LanternbugModel(ModelPart root) {
		super(root, RenderTypes::entityTranslucent);
		body = root.getChild("body");
		abdomen = body.getChild("abdomen");
		rightWing = body.getChild("right_wing");
		leftWing = body.getChild("left_wing");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
						.texOffs(0, 0).addBox(-1.5f, -1.5f, -2f, 3, 3, 3)
						.texOffs(12, 0).addBox(-1f, -1f, -4f, 2, 2, 2)
						// Antenas.
						.texOffs(20, 0).addBox(-1f, -3f, -4.5f, 0, 2, 1)
						.texOffs(20, 0).addBox(1f, -3f, -4.5f, 0, 2, 1),
				PartPose.offset(0f, 19f, 0f));
		body.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 6).addBox(-2f, -2f, 0f, 4, 4, 5),
				PartPose.offsetAndRotation(0f, 0.5f, 1f, -0.2f, 0f, 0f));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 16).addBox(-4f, 0f, -1f, 4, 0, 4),
				PartPose.offset(-1f, -1.5f, -0.5f));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(0f, 0f, -1f, 4, 0, 4),
				PartPose.offset(1f, -1.5f, -0.5f));
		root.addOrReplaceChild("legs", CubeListBuilder.create().texOffs(20, 4).addBox(-1.5f, 0f, -1.5f, 3, 2, 2),
				PartPose.offset(0f, 20.5f, 0f));
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		if (state.flying) {
			float flap = Mth.sin(state.ageInTicks * 2.2f) * 0.7f;
			rightWing.zRot = -0.4f + flap;
			leftWing.zRot = 0.4f - flap;
			body.y += Mth.sin(state.ageInTicks * 0.2f) * 0.6f;
			abdomen.xRot = -0.2f + Mth.sin(state.ageInTicks * 0.15f) * 0.1f;
		} else {
			// Posado: alas plegadas sobre el lomo.
			rightWing.zRot = 0.2f;
			leftWing.zRot = -0.2f;
			rightWing.yRot = -0.5f;
			leftWing.yRot = 0.5f;
		}
	}
}
