package com.bigdragon.faunasalvaje.client.model;

import java.util.Set;

import net.minecraft.client.model.BabyModelTransform;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderState;

/**
 * Alpaca: cuello largo y recto, cabeza pequeña con orejas largas, cofres a los lados si lleva uno. La lana es otro
 * modelo con las mismas partes ({@link #createFleeceLayer}), un poco más grande, que dibuja la capa de lana teñible
 * y desaparece al trasquilar. Texturas 64×64.
 */
public class AlpacaModel extends EntityModel<WildAnimalRenderState> {
	public static final MeshTransformer BABY_TRANSFORMER = new BabyModelTransform(true, 12.7f, 1.3f, Set.of("neck"));

	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart rightChest;
	private final ModelPart leftChest;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;

	public AlpacaModel(ModelPart root) {
		super(root);
		neck = root.getChild("neck");
		head = neck.getChild("head");
		rightChest = root.getChild("right_chest");
		leftChest = root.getChild("left_chest");
		rightHindLeg = root.getChild("right_hind_leg");
		leftHindLeg = root.getChild("left_hind_leg");
		rightFrontLeg = root.getChild("right_front_leg");
		leftFrontLeg = root.getChild("left_front_leg");
	}

	public static LayerDefinition createBodyLayer() {
		return LayerDefinition.create(mesh(false), 64, 64);
	}

	/** Lana: mismas partes, cubos inflados; cabeza y cofres vacíos. */
	public static LayerDefinition createFleeceLayer() {
		return LayerDefinition.create(mesh(true), 64, 64);
	}

	private static MeshDefinition mesh(boolean fleece) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeDeformation fluff = new CubeDeformation(fleece ? 1.2f : 0f);
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -4f, -7f, 8, 8, 14, fluff),
				PartPose.offset(0f, 11f, 2f));
		PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(44, 0)
				.addBox(-2f, fleece ? -10f : -12f, -2f, 4, fleece ? 11 : 13, 4, new CubeDeformation(fleece ? 0.9f : 0f)),
				PartPose.offset(0f, 8f, -4f));
		CubeListBuilder headCubes = CubeListBuilder.create();
		if (!fleece) {
			headCubes.texOffs(0, 22).addBox(-2f, -4f, -4f, 4, 4, 5)
					.texOffs(18, 22).addBox(-1.5f, -2f, -6f, 3, 3, 2);
		} else {
			// Copete de lana en la frente.
			headCubes.texOffs(0, 22).addBox(-2f, -5f, -3f, 4, 2, 4, new CubeDeformation(0.4f));
		}
		PartDefinition head = neck.addOrReplaceChild("head", headCubes, PartPose.offset(0f, -12f, 0f));
		CubeListBuilder ear = fleece ? CubeListBuilder.create() : CubeListBuilder.create().texOffs(28, 22).addBox(-0.5f, -3f, -0.5f, 1, 3, 1);
		head.addOrReplaceChild("right_ear", ear, PartPose.offsetAndRotation(-1.5f, -4f, -0.5f, 0f, 0f, -0.15f));
		head.addOrReplaceChild("left_ear", ear, PartPose.offsetAndRotation(1.5f, -4f, -0.5f, 0f, 0f, 0.15f));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(14, 36).addBox(-1f, 0f, 0f, 2, 4, 2, fluff),
				PartPose.offsetAndRotation(0f, 8f, 9f, 0.4f, 0f, 0f));
		CubeListBuilder rightChest = fleece ? CubeListBuilder.create() : CubeListBuilder.create().texOffs(36, 36).addBox(-3f, -3f, -3f, 3, 6, 6);
		CubeListBuilder leftChest = fleece ? CubeListBuilder.create() : CubeListBuilder.create().texOffs(36, 36).mirror().addBox(0f, -3f, -3f, 3, 6, 6);
		root.addOrReplaceChild("right_chest", rightChest, PartPose.offset(-4f, 11f, 4f));
		root.addOrReplaceChild("left_chest", leftChest, PartPose.offset(4f, 11f, 4f));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 36).addBox(-1.5f, 0f, -1.5f, 3, fleece ? 5 : 9, 3,
				new CubeDeformation(fleece ? 0.6f : 0f));
		CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 36).mirror().addBox(-1.5f, 0f, -1.5f, 3, fleece ? 5 : 9, 3,
				new CubeDeformation(fleece ? 0.6f : 0f));
		root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.5f, 15f, 7f));
		root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.5f, 15f, 7f));
		root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.5f, 15f, -3f));
		root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.5f, 15f, -3f));
		return mesh;
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		rightChest.visible = state.hasChest;
		leftChest.visible = state.hasChest;
		Anim.walk(rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg, state.walkAnimationPos, state.walkAnimationSpeed, 1.2f);
		neck.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6f;
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.4f;
		head.xRot = state.xRot * Mth.DEG_TO_RAD;
		neck.xRot = state.eatAnimation * 1.9f;
	}
}
