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

/**
 * Oso pardo: masivo, joroba en los hombros, cabeza redonda con orejas pequeñas y patas gruesas. Al atacar se
 * levanta sobre las patas traseras (solo animación: la hitbox no cambia). Textura 128×64.
 */
public class BrownBearModel extends EntityModel<WildAnimalRenderState> {
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 13f, 3.3f, Set.of("head"));

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;

	public BrownBearModel(ModelPart root) {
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
						.texOffs(0, 0).addBox(-6f, -5.5f, -10f, 12, 11, 20)
						// Joroba sobre los hombros.
						.texOffs(64, 0).addBox(-5f, -8.5f, -9f, 10, 3, 8),
				PartPose.offset(0f, 10f, 0f));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(64, 12).addBox(-4.5f, -4f, -7f, 9, 8, 7)
						.texOffs(98, 12).addBox(-2.5f, 0f, -10f, 5, 4, 3),
				PartPose.offset(0f, 9f, -9.5f));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(116, 12).addBox(-1f, -2f, 0f, 2, 2, 1),
				PartPose.offset(-3.5f, -4f, -3f));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(116, 12).mirror().addBox(-1f, -2f, 0f, 2, 2, 1),
				PartPose.offset(3.5f, -4f, -3f));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(22, 32).addBox(-1.5f, 0f, 0f, 3, 3, 2),
				PartPose.offsetAndRotation(0f, 6.5f, 9.5f, 0.4f, 0f, 0f));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 32).addBox(-2.5f, 0f, -2.5f, 5, 9, 5);
		CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 32).mirror().addBox(-2.5f, 0f, -2.5f, 5, 9, 5);
		root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-3.6f, 15f, 6.5f));
		root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(3.6f, 15f, 6.5f));
		root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-3.6f, 15f, -6.5f));
		root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(3.6f, 15f, -6.5f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		if (state.resting) {
			// Tumbado con las patas delanteras estiradas y la cabeza apoyada en ellas.
			body.y += 8f;
			head.y += 10f;
			tail.y += 8f;
			for (ModelPart leg : new ModelPart[] { rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg }) {
				leg.y = 21.5f;
			}
			rightFrontLeg.xRot = -Anim.HALF_PI;
			leftFrontLeg.xRot = -Anim.HALF_PI;
			rightHindLeg.xRot = Anim.HALF_PI;
			leftHindLeg.xRot = Anim.HALF_PI;
			head.xRot = 0.1f;
			return;
		}
		Anim.walk(rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg, state.walkAnimationPos, state.walkAnimationSpeed, 1.0f);
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD + state.eatAnimation * 0.9f;
		tail.xRot = 0.4f + Mth.cos(state.ageInTicks * 0.1f) * 0.1f;
		// De pie para atacar: el cuerpo se inclina hacia arriba y suben las patas delanteras.
		float rear = Mth.sin(state.attackAnimation * (float) Math.PI);
		if (rear > 0f) {
			body.xRot = -rear * 0.6f;
			body.y -= rear * 4f;
			head.y -= rear * 9f;
			head.z += rear * 3f;
			rightFrontLeg.y -= rear * 8f;
			leftFrontLeg.y -= rear * 8f;
			rightFrontLeg.z += rear * 2f;
			leftFrontLeg.z += rear * 2f;
			rightFrontLeg.xRot = -rear * 1.1f;
			leftFrontLeg.xRot = -rear * 1.1f;
		}
	}
}
