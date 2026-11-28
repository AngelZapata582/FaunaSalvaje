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

/** Ratón de campo: bola alargada, orejas redondas grandes y cola larga de 1 px. Textura 32×32. */
public class FieldMouseModel extends EntityModel<WildAnimalRenderState> {
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 9f, 1.2f, Set.of("head"));

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;

	public FieldMouseModel(ModelPart root) {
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
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2f, -1.5f, -3.5f, 4, 3, 7),
				PartPose.offset(0f, 21.5f, 0f));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(0, 10).addBox(-1.5f, -1.5f, -3f, 3, 3, 3)
						.texOffs(18, 10).addBox(-0.5f, 0f, -4f, 1, 1, 1),
				PartPose.offset(0f, 21f, -3f));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(12, 10).addBox(-2f, -2f, 0f, 2, 2, 1),
				PartPose.offset(-0.5f, -1.5f, -1.5f));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(12, 10).mirror().addBox(0f, -2f, 0f, 2, 2, 1),
				PartPose.offset(0.5f, -1.5f, -1.5f));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 16).addBox(-0.5f, -0.5f, 0f, 1, 1, 6),
				PartPose.offsetAndRotation(0f, 21.5f, 3.5f, -0.25f, 0f, 0f));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(14, 16).addBox(-0.5f, 0f, -0.5f, 1, 1, 1);
		root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-1.3f, 23f, 2.2f));
		root.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(1.3f, 23f, 2.2f));
		root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-1.3f, 23f, -2.2f));
		root.addOrReplaceChild("left_front_leg", leg, PartPose.offset(1.3f, 23f, -2.2f));
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		if (state.resting) {
			// Hecho una bola: se agacha y la cola se enrosca a un lado.
			body.y += 1f;
			head.y += 1.5f;
			head.xRot = 0.3f;
			tail.y += 1f;
			tail.yRot = 1.2f;
			tail.xRot = 0f;
			return;
		}
		Anim.walk(rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg, state.walkAnimationPos * 1.5f, state.walkAnimationSpeed, 1.4f);
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD + state.eatAnimation * 0.7f;
		// Olfatea: el hocico tiembla y la cola ondula.
		head.y += Mth.sin(state.ageInTicks * 1.3f) * 0.08f;
		tail.yRot = Mth.sin(state.ageInTicks * 0.2f + state.walkAnimationPos) * 0.35f;
		tail.xRot = -0.25f + Mth.cos(state.ageInTicks * 0.15f) * 0.1f;
	}
}
