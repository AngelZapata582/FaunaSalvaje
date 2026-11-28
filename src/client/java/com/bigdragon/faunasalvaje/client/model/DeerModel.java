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
import com.bigdragon.faunasalvaje.entity.Deer;

/**
 * Venado: cuerpo alargado, cuello inclinado hacia adelante, patas largas y delgadas, cola corta y astas (dos ramas
 * de 3 cubos, solo el macho). Textura 64×64: los {@code texOffs} deben coincidir con {@code tools/generate_textures.py}.
 */
public class DeerModel extends EntityModel<WildAnimalRenderState> {
	/** La cría: cuerpo a la mitad, cabeza (con el cuello) a 0,75. */
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 13.3f, 2f, Set.of("neck"));
	private static final float NECK_TILT = 0.55f;

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart antlers;
	private final ModelPart tail;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;

	public DeerModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = root.getChild("neck");
		head = neck.getChild("head");
		antlers = head.getChild("antlers");
		tail = root.getChild("tail");
		rightHindLeg = root.getChild("right_hind_leg");
		leftHindLeg = root.getChild("left_hind_leg");
		rightFrontLeg = root.getChild("right_front_leg");
		leftFrontLeg = root.getChild("left_front_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -3.5f, -7f, 7, 7, 14),
				PartPose.offset(0f, 9.5f, 0f));
		PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(44, 0).addBox(-1.5f, -7f, -2f, 3, 8, 4),
				PartPose.offsetAndRotation(0f, 8f, -5.5f, NECK_TILT, 0f, 0f));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(10, 22).addBox(-2.5f, -3f, -4.5f, 5, 5, 6)
						.texOffs(34, 22).addBox(-1.5f, -1f, -7.5f, 3, 3, 3),
				PartPose.offsetAndRotation(0f, -6.5f, 0f, -NECK_TILT, 0f, 0f));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(48, 22).addBox(-1f, -2f, 0f, 1, 2, 1),
				PartPose.offsetAndRotation(-2f, -2.5f, 0f, 0f, 0f, -0.6f));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(48, 22).mirror().addBox(0f, -2f, 0f, 1, 2, 1),
				PartPose.offsetAndRotation(2f, -2.5f, 0f, 0f, 0f, 0.6f));
		head.addOrReplaceChild("antlers", CubeListBuilder.create()
						// Rama derecha: tronco, brazo hacia fuera y punta.
						.texOffs(0, 40).addBox(-2f, -7f, -1f, 1, 4, 1)
						.texOffs(6, 40).addBox(-4f, -7f, -1f, 2, 1, 1)
						.texOffs(14, 40).addBox(-4f, -9f, -1f, 1, 2, 1)
						// Rama izquierda (espejo).
						.texOffs(0, 40).mirror().addBox(1f, -7f, -1f, 1, 4, 1)
						.texOffs(6, 40).mirror().addBox(2f, -7f, -1f, 2, 1, 1)
						.texOffs(14, 40).mirror().addBox(3f, -9f, -1f, 1, 2, 1),
				PartPose.ZERO);
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(54, 22).addBox(-1f, 0f, 0f, 2, 3, 1),
				PartPose.offsetAndRotation(0f, 6.5f, 7f, 0.6f, 0f, 0f));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 22).addBox(-1f, 0f, -1f, 2, 11, 2);
		CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 22).mirror().addBox(-1f, 0f, -1f, 2, 11, 2);
		root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.2f, 13f, 5.5f));
		root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.2f, 13f, 5.5f));
		root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.2f, 13f, -5f));
		root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.2f, 13f, -5f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		antlers.visible = state.variant == Deer.MALE && !state.isBaby;
		if (state.resting) {
			// Echado: todo baja 9 px, las patas se doblan debajo del cuerpo y la cabeza descansa.
			for (ModelPart part : new ModelPart[] { body, neck, tail }) {
				part.y += 9f;
			}
			rightFrontLeg.y += 9f;
			leftFrontLeg.y += 9f;
			rightHindLeg.y += 9f;
			leftHindLeg.y += 9f;
			rightFrontLeg.xRot = Anim.HALF_PI;
			leftFrontLeg.xRot = Anim.HALF_PI;
			rightHindLeg.xRot = -Anim.HALF_PI;
			leftHindLeg.xRot = -Anim.HALF_PI;
			neck.xRot = NECK_TILT + 0.5f;
			head.xRot = -neck.xRot + 0.25f;
			return;
		}
		Anim.walk(rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg, state.walkAnimationPos, state.walkAnimationSpeed, 1.2f);
		neck.yRot = state.yRot * Mth.DEG_TO_RAD * 0.7f;
		head.xRot = -NECK_TILT + state.xRot * Mth.DEG_TO_RAD;
		// Comer pasto: el cuello baja hasta el suelo.
		neck.xRot = NECK_TILT + state.eatAnimation * 1.6f;
		tail.xRot = 0.6f + Mth.cos(state.ageInTicks * 0.15f) * 0.15f;
	}
}
