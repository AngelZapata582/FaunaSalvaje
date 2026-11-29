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
 * Grifo: mitad águila (cuello y cabeza con pico ganchudo, patas delanteras de garra, alas de 3 segmentos que se
 * pliegan sobre el lomo) y mitad león (cuerpo, patas traseras, cola con mechón). Silla visible si la lleva.
 * Textura 128×64.
 */
public class GriffinModel extends EntityModel<WildAnimalRenderState> {
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 13.3f, 2.7f, Set.of("neck"));

	private final ModelPart body;
	private final ModelPart saddle;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart[] rightWing = new ModelPart[3];
	private final ModelPart[] leftWing = new ModelPart[3];
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;

	public GriffinModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		saddle = body.getChild("saddle");
		neck = root.getChild("neck");
		head = neck.getChild("head");
		tail = root.getChild("tail");
		rightWing[0] = root.getChild("right_wing");
		leftWing[0] = root.getChild("left_wing");
		for (int i = 1; i < 3; i++) {
			rightWing[i] = rightWing[i - 1].getChild("right_wing_" + i);
			leftWing[i] = leftWing[i - 1].getChild("left_wing_" + i);
		}
		rightHindLeg = root.getChild("right_hind_leg");
		leftHindLeg = root.getChild("left_hind_leg");
		rightFrontLeg = root.getChild("right_front_leg");
		leftFrontLeg = root.getChild("left_front_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-6f, -5f, -10f, 12, 10, 20),
				PartPose.offset(0f, 10f, 2f));
		body.addOrReplaceChild("saddle", CubeListBuilder.create().texOffs(92, 30).addBox(-5f, -1f, -4f, 10, 1, 8),
				PartPose.offset(0f, -5f, -2f));
		PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(64, 0).addBox(-3.5f, -7f, -3f, 7, 9, 6),
				PartPose.offsetAndRotation(0f, 7f, -7f, 0.35f, 0f, 0f));
		neck.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(64, 15).addBox(-4f, -6f, -6f, 8, 7, 8)
						// Pico ganchudo.
						.texOffs(96, 0).addBox(-1.5f, -4f, -10f, 3, 3, 4)
						.texOffs(110, 0).addBox(-1f, -1f, -10f, 2, 2, 1),
				PartPose.offsetAndRotation(0f, -7f, 0f, -0.35f, 0f, 0f));
		PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(46, 30).addBox(-1f, 0f, 0f, 2, 2, 12),
				PartPose.offsetAndRotation(0f, 7f, 11.5f, -0.5f, 0f, 0f));
		tail.addOrReplaceChild("tuft", CubeListBuilder.create().texOffs(74, 30).addBox(-2f, -1f, 0f, 4, 4, 4),
				PartPose.offset(0f, 0f, 11.5f));
		// Alas: tres segmentos encadenados (hombro, codo, punta).
		PartDefinition right = root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 48).addBox(-10f, -0.5f, 0f, 10, 1, 8),
				PartPose.offset(-5.5f, 5.5f, -6f));
		PartDefinition right1 = right.addOrReplaceChild("right_wing_1", CubeListBuilder.create().texOffs(36, 48).addBox(-10f, -0.5f, 0f, 10, 1, 7),
				PartPose.offset(-10f, 0f, 0.5f));
		right1.addOrReplaceChild("right_wing_2", CubeListBuilder.create().texOffs(70, 48).addBox(-8f, -0.5f, 0f, 8, 1, 6),
				PartPose.offset(-10f, 0f, 0.5f));
		PartDefinition left = root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 48).mirror().addBox(0f, -0.5f, 0f, 10, 1, 8),
				PartPose.offset(5.5f, 5.5f, -6f));
		PartDefinition left1 = left.addOrReplaceChild("left_wing_1", CubeListBuilder.create().texOffs(36, 48).mirror().addBox(0f, -0.5f, 0f, 10, 1, 7),
				PartPose.offset(10f, 0f, 0.5f));
		left1.addOrReplaceChild("left_wing_2", CubeListBuilder.create().texOffs(70, 48).mirror().addBox(0f, -0.5f, 0f, 8, 1, 6),
				PartPose.offset(10f, 0f, 0.5f));
		// Patas delanteras de águila (con garras) y traseras de león.
		CubeListBuilder talon = CubeListBuilder.create().texOffs(0, 30).addBox(-1.5f, 0f, -1.5f, 3, 10, 3)
				.texOffs(12, 30).addBox(-2f, 9f, -3f, 4, 1, 4);
		root.addOrReplaceChild("right_front_leg", talon, PartPose.offset(-3.5f, 14f, -6f));
		root.addOrReplaceChild("left_front_leg", talon, PartPose.offset(3.5f, 14f, -6f));
		CubeListBuilder paw = CubeListBuilder.create().texOffs(28, 30).addBox(-2f, 0f, -2.5f, 4, 10, 5);
		root.addOrReplaceChild("right_hind_leg", paw, PartPose.offset(-4f, 14f, 8f));
		root.addOrReplaceChild("left_hind_leg", paw, PartPose.offset(4f, 14f, 8f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		saddle.visible = state.saddled;
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.5f;
		neck.yRot = state.yRot * Mth.DEG_TO_RAD * 0.5f;
		head.xRot = -0.35f + state.xRot * Mth.DEG_TO_RAD;
		tail.yRot = Mth.sin(state.ageInTicks * 0.1f) * 0.2f;
		if (state.ridden) {
			// Con jinete, cuello y cabeza más bajos: la cámara ve por encima.
			neck.xRot += 1.25f;
			neck.y += 3f;
			head.xRot -= 0.9f;
		}
		if (state.flying) {
			// Alas abiertas y batiendo; patas recogidas hacia atrás.
			float flap = Mth.sin(state.ageInTicks * 0.35f);
			rightWing[0].zRot = flap * 0.7f;
			leftWing[0].zRot = -rightWing[0].zRot;
			rightWing[1].zRot = flap * 0.35f;
			leftWing[1].zRot = -rightWing[1].zRot;
			rightWing[2].zRot = flap * 0.2f;
			leftWing[2].zRot = -rightWing[2].zRot;
			for (ModelPart leg : new ModelPart[] { rightFrontLeg, leftFrontLeg }) {
				leg.xRot = 0.9f;
			}
			for (ModelPart leg : new ModelPart[] { rightHindLeg, leftHindLeg }) {
				leg.xRot = 1.1f;
			}
			tail.xRot = -0.2f;
			// Picada: el cuerpo se inclina al atacar.
			float dive = Mth.sin(state.attackAnimation * (float) Math.PI);
			rightFrontLeg.xRot -= dive * 1.6f;
			leftFrontLeg.xRot -= dive * 1.6f;
			return;
		}
		// Plegadas sobre el lomo: el hombro apunta hacia atrás y los otros dos segmentos se doblan encima.
		rightWing[0].yRot = Anim.HALF_PI - 0.1f;
		rightWing[0].zRot = -0.35f;
		rightWing[1].yRot = -2.9f;
		rightWing[2].yRot = 2.8f;
		leftWing[0].yRot = -rightWing[0].yRot;
		leftWing[0].zRot = -rightWing[0].zRot;
		leftWing[1].yRot = -rightWing[1].yRot;
		leftWing[2].yRot = -rightWing[2].yRot;
		if (state.resting || state.sitting) {
			// Echado.
			for (ModelPart part : new ModelPart[] { body, neck, tail, rightWing[0], leftWing[0] }) {
				part.y += 8f;
			}
			for (ModelPart leg : new ModelPart[] { rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg }) {
				leg.y = 21.5f;
			}
			rightFrontLeg.xRot = -Anim.HALF_PI;
			leftFrontLeg.xRot = -Anim.HALF_PI;
			rightHindLeg.xRot = Anim.HALF_PI;
			leftHindLeg.xRot = Anim.HALF_PI;
			if (state.resting) {
				neck.xRot = 1.1f;
			}
			return;
		}
		Anim.walk(rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg, state.walkAnimationPos, state.walkAnimationSpeed, 1.0f);
	}
}
