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
 * Caimán: largo y plano, hocico largo con dientes (textura), mandíbula que se abre al atacar, cola gruesa del largo
 * del cuerpo en dos tramos, patas cortas a los lados. Al acechar en el agua se hunde: solo asoman ojos y hocico.
 */
public class CaimanModel extends EntityModel<WildAnimalRenderState> {
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 9.8f, 2.7f, Set.of("head"));

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;

	public CaimanModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		jaw = head.getChild("jaw");
		tail = root.getChild("tail");
		tailTip = tail.getChild("tail_tip");
		rightHindLeg = root.getChild("right_hind_leg");
		leftHindLeg = root.getChild("left_hind_leg");
		rightFrontLeg = root.getChild("right_front_leg");
		leftFrontLeg = root.getChild("left_front_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -2f, -8f, 8, 4, 16),
				PartPose.offset(0f, 20f, 0f));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(0, 20).addBox(-3f, -2f, -4f, 6, 3, 4)
						// Hocico (mandíbula de arriba).
						.texOffs(20, 20).addBox(-2f, -1f, -11f, 4, 2, 7)
						// Ojos saltones.
						.texOffs(44, 20).addBox(-3f, -3f, -3f, 2, 1, 2)
						.texOffs(44, 20).mirror().addBox(1f, -3f, -3f, 2, 1, 2),
				PartPose.offset(0f, 19.5f, -8f));
		head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 30).addBox(-2f, 0f, -7f, 4, 1, 7),
				PartPose.offset(0f, 1f, -4f));
		PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 40).addBox(-2.5f, -1.5f, 0f, 5, 3, 10),
				PartPose.offset(0f, 20f, 8f));
		tail.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(32, 40).addBox(-1.5f, -1f, 0f, 3, 2, 8),
				PartPose.offset(0f, 0.5f, 10f));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(44, 24).addBox(-1.5f, 0f, -1.5f, 3, 3, 3);
		CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(44, 24).mirror().addBox(-1.5f, 0f, -1.5f, 3, 3, 3);
		root.addOrReplaceChild("right_hind_leg", leg, PartPose.offsetAndRotation(-4.5f, 21f, 5f, 0f, 0f, 0.3f));
		root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offsetAndRotation(4.5f, 21f, 5f, 0f, 0f, -0.3f));
		root.addOrReplaceChild("right_front_leg", leg, PartPose.offsetAndRotation(-4.5f, 21f, -5f, 0f, 0f, 0.3f));
		root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offsetAndRotation(4.5f, 21f, -5f, 0f, 0f, -0.3f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		if (state.lurking) {
			// Hundido: solo los ojos y la punta del hocico por encima del agua.
			for (ModelPart part : new ModelPart[] { body, head, tail, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg }) {
				part.y += 3f;
			}
		}
		float pos = state.walkAnimationPos;
		float speed = state.walkAnimationSpeed;
		if (state.isInWater) {
			// Nadar: patas pegadas y la cola ondula.
			for (ModelPart leg : new ModelPart[] { rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg }) {
				leg.xRot = 1.2f;
			}
			tail.yRot = Mth.sin(state.ageInTicks * 0.25f) * (0.15f + speed * 0.5f);
		} else {
			// En tierra, a ras del suelo: patas que reman a los lados.
			float swing = Mth.cos(pos * 0.9f) * 0.8f * speed;
			rightHindLeg.yRot = swing;
			leftFrontLeg.yRot = swing;
			leftHindLeg.yRot = -swing;
			rightFrontLeg.yRot = -swing;
			tail.yRot = Mth.sin(pos * 0.9f) * 0.3f * speed;
			body.yRot = Mth.sin(pos * 0.9f) * 0.05f * speed;
		}
		tailTip.yRot = tail.yRot * 1.3f;
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6f;
		// Boca abierta al atacar.
		float bite = Mth.sin(state.attackAnimation * (float) Math.PI);
		jaw.xRot = bite * 0.7f;
		head.xRot = -bite * 0.25f;
	}
}
