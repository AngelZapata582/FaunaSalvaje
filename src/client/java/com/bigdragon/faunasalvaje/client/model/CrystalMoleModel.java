package com.bigdragon.faunasalvaje.client.model;

import java.util.Set;

import net.minecraft.client.model.BabyModelTransform;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderState;

/**
 * Topo de cristal: cuerpo de frijol, garras delanteras grandes en forma de pala, hocico rosado, y cristales en la
 * espalda por etapas (1, 3 y 5 cristales). Render translúcido (los cristales lo son en la textura) y brillo con
 * {@code GlowLayer}. Textura 64×32.
 */
public class CrystalMoleModel extends EntityModel<WildAnimalRenderState> {
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 8.3f, 1.7f, Set.of("head"));

	private final ModelPart head;
	private final ModelPart[] stages = new ModelPart[3];
	private final ModelPart rightClaw;
	private final ModelPart leftClaw;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;

	public CrystalMoleModel(ModelPart root) {
		super(root, RenderTypes::entityTranslucent);
		head = root.getChild("head");
		ModelPart body = root.getChild("body");
		for (int i = 0; i < 3; i++) {
			stages[i] = body.getChild("crystals_" + (i + 1));
		}
		rightClaw = root.getChild("right_claw");
		leftClaw = root.getChild("left_claw");
		rightHindLeg = root.getChild("right_hind_leg");
		leftHindLeg = root.getChild("left_hind_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -3.5f, -5f, 7, 7, 10),
				PartPose.offset(0f, 20f, 0f));
		// Etapa 1: un cristal en el centro del lomo.
		body.addOrReplaceChild("crystals_1", CubeListBuilder.create().texOffs(0, 18).addBox(-1f, -3f, -1f, 2, 3, 2),
				PartPose.offsetAndRotation(0f, -3.5f, 0f, 0.1f, 0f, 0.1f));
		// Etapa 2: dos más a los lados.
		body.addOrReplaceChild("crystals_2", CubeListBuilder.create()
						.texOffs(0, 18).addBox(-3f, -3f, -3f, 2, 3, 2)
						.texOffs(0, 18).addBox(1.5f, -3f, 1.5f, 2, 3, 2),
				PartPose.offsetAndRotation(0f, -3.5f, 0f, 0f, 0f, 0f));
		// Etapa 3: uno grande y otro detrás.
		body.addOrReplaceChild("crystals_3", CubeListBuilder.create()
						.texOffs(8, 18).addBox(-1.5f, -4f, -4.5f, 3, 4, 3)
						.texOffs(20, 18).addBox(-1f, -5f, 2.5f, 2, 5, 2),
				PartPose.offset(0f, -3.5f, 0f));
		root.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(34, 0).addBox(-2.5f, -2f, -3f, 5, 4, 3)
						.texOffs(50, 0).addBox(-1f, -0.5f, -5f, 2, 2, 2),
				PartPose.offset(0f, 21f, -5f));
		root.addOrReplaceChild("right_claw", CubeListBuilder.create().texOffs(34, 8).addBox(-2f, 0f, -3f, 4, 1, 4),
				PartPose.offsetAndRotation(-3.5f, 22.5f, -3.5f, 0f, 0.3f, 0.2f));
		root.addOrReplaceChild("left_claw", CubeListBuilder.create().texOffs(34, 8).mirror().addBox(-2f, 0f, -3f, 4, 1, 4),
				PartPose.offsetAndRotation(3.5f, 22.5f, -3.5f, 0f, -0.3f, -0.2f));
		root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create().texOffs(50, 8).addBox(-1f, 0f, -1f, 2, 2, 2),
				PartPose.offset(-2.5f, 22f, 3.5f));
		root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().texOffs(50, 8).mirror().addBox(-1f, 0f, -1f, 2, 2, 2),
				PartPose.offset(2.5f, 22f, 3.5f));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		for (int i = 0; i < 3; i++) {
			stages[i].visible = state.crystalStage > i;
		}
		float pos = state.walkAnimationPos;
		float speed = state.walkAnimationSpeed;
		// Rema con las garras.
		rightClaw.xRot = Mth.cos(pos * 1.2f) * 0.8f * speed;
		leftClaw.xRot = -rightClaw.xRot;
		rightHindLeg.xRot = -rightClaw.xRot;
		leftHindLeg.xRot = rightClaw.xRot;
		// Ciego: olisquea moviendo el hocico.
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.5f + Mth.sin(state.ageInTicks * 0.3f) * 0.1f;
		head.xRot = Mth.sin(state.ageInTicks * 0.5f) * 0.05f;
	}
}
