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
import net.minecraft.util.Mth;

import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderState;

/** Jabalí: cuerpo robusto, cabeza grande y baja con dos colmillos curvos, cresta de pelo en el lomo. Textura 64×64. */
public class BoarModel extends EntityModel<WildAnimalRenderState> {
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 12.7f, 2.3f, Set.of("head"));

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;

	public BoarModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		tail = root.getChild("tail");
		rightHindLeg = root.getChild("right_hind_leg");
		leftHindLeg = root.getChild("left_hind_leg");
		rightFrontLeg = root.getChild("right_front_leg");
		leftFrontLeg = root.getChild("left_front_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create()
						.texOffs(0, 0).addBox(-4f, -4f, -7f, 8, 8, 14)
						// Cresta de pelo.
						.texOffs(0, 48).addBox(-1f, -6f, -6f, 2, 2, 11),
				PartPose.offset(0f, 13f, 0f));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(0, 22).addBox(-3.5f, -3f, -6f, 7, 7, 6)
						.texOffs(28, 22).addBox(-2f, 1f, -9f, 4, 3, 3)
						// Colmillos curvos hacia arriba.
						.texOffs(44, 22).addBox(-3f, -1f, -8.5f, 1, 2, 1)
						.texOffs(44, 22).mirror().addBox(2f, -1f, -8.5f, 1, 2, 1),
				PartPose.offset(0f, 12f, -7f));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(50, 22).addBox(-1f, -2f, 0f, 2, 2, 1),
				PartPose.offsetAndRotation(-2.5f, -3f, -2f, 0f, 0f, -0.4f));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(50, 22).mirror().addBox(-1f, -2f, 0f, 2, 2, 1),
				PartPose.offsetAndRotation(2.5f, -3f, -2f, 0f, 0f, 0.4f));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(14, 36).addBox(-0.5f, 0f, 0f, 1, 4, 1),
				PartPose.offsetAndRotation(0f, 10f, 7f, 0.3f, 0f, 0f));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 36).addBox(-1.5f, 0f, -1.5f, 3, 7, 3);
		CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 36).mirror().addBox(-1.5f, 0f, -1.5f, 3, 7, 3);
		root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.5f, 17f, 5f));
		root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.5f, 17f, 5f));
		root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.5f, 17f, -5f));
		root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.5f, 17f, -5f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		if (state.resting) {
			for (ModelPart part : new ModelPart[] { body, head, tail }) {
				part.y += 6f;
			}
			for (ModelPart leg : new ModelPart[] { rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg }) {
				leg.y = 22f;
			}
			rightFrontLeg.xRot = -Anim.HALF_PI;
			leftFrontLeg.xRot = -Anim.HALF_PI;
			rightHindLeg.xRot = Anim.HALF_PI;
			leftHindLeg.xRot = Anim.HALF_PI;
			head.xRot = 0.15f;
			return;
		}
		float speed = state.charging ? Math.max(state.walkAnimationSpeed, 0.6f) : state.walkAnimationSpeed;
		Anim.walk(rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg, state.walkAnimationPos * (state.charging ? 1.6f : 1f), speed, 1.2f);
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD + state.eatAnimation * 0.7f;
		if (state.eatAnimation > 0) {
			// Escarbar: la cabeza tiembla de lado a lado.
			head.yRot += Mth.sin(state.ageInTicks * 1.4f) * 0.25f * state.eatAnimation;
		}
		if (state.charging) {
			// Embestida: cabeza baja, colmillos al frente.
			head.xRot = 0.45f;
			head.y += 1.5f;
		}
		tail.zRot = Mth.sin(state.ageInTicks * 0.4f) * 0.3f;
	}
}
