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
 * Búho: cuerpo de huevo, cabeza ancha con dos "cuernos" de plumas, ojos grandes, alas plegadas a los lados que se
 * abren al volar. La cabeza gira casi del todo. Textura 64×32.
 */
public class OwlModel extends EntityModel<WildAnimalRenderState> {
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 11.3f, 0f, Set.of("head"));

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightWing;
	private final ModelPart leftWing;
	private final ModelPart tail;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public OwlModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		rightWing = root.getChild("right_wing");
		leftWing = root.getChild("left_wing");
		tail = root.getChild("tail");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3f, -5f, -2.5f, 6, 8, 5),
				PartPose.offset(0f, 19f, 0f));
		root.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(22, 0).addBox(-3.5f, -5f, -3f, 7, 5, 6)
						// Cuernos de plumas.
						.texOffs(48, 0).addBox(-3.5f, -7f, -1f, 2, 2, 1)
						.texOffs(48, 0).mirror().addBox(1.5f, -7f, -1f, 2, 2, 1)
						// Pico.
						.texOffs(48, 4).addBox(-0.5f, -2f, -4f, 1, 2, 1),
				PartPose.offset(0f, 14f, 0f));
		root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 13).addBox(-1f, 0f, -2f, 1, 7, 4),
				PartPose.offset(-3f, 14.5f, 0f));
		root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 13).mirror().addBox(0f, 0f, -2f, 1, 7, 4),
				PartPose.offset(3f, 14.5f, 0f));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 13).addBox(-2f, 0f, 0f, 4, 1, 3),
				PartPose.offsetAndRotation(0f, 21f, 1.5f, 0.6f, 0f, 0f));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(12, 18).addBox(-0.5f, 0f, -0.5f, 1, 2, 1),
				PartPose.offset(-1.3f, 22f, 0f));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(12, 18).mirror().addBox(-0.5f, 0f, -0.5f, 1, 2, 1),
				PartPose.offset(1.3f, 22f, 0f));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		// 26.3 limita la cabeza a ±160° (getMaxHeadYRot del búho), aquí se aplica tal cual.
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD;
		if (state.flying) {
			// Aleteo: las alas se abren hacia los lados y baten; las patas se recogen.
			float flap = Mth.sin(state.ageInTicks * 1.1f);
			rightWing.zRot = 1.2f + flap * 0.9f;
			leftWing.zRot = -rightWing.zRot;
			rightWing.yRot = 0f;
			body.xRot = 0.5f;
			body.z += 1f;
			head.z -= 1f;
			tail.xRot = 0.9f;
			rightLeg.xRot = 0.9f;
			leftLeg.xRot = 0.9f;
			return;
		}
		if (state.resting) {
			// Dormido: hundido entre las plumas, cabeza un poco gacha.
			head.y += 1f;
			head.xRot = 0.25f;
		}
		// Pequeño "respirar" del cuerpo y alas pegadas.
		rightWing.zRot = 0.05f;
		leftWing.zRot = -0.05f;
		body.yScale = 1f + Mth.sin(state.ageInTicks * 0.1f) * 0.02f;
	}
}
