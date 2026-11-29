package com.bigdragon.faunasalvaje.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import com.bigdragon.faunasalvaje.client.renderer.WildAnimalRenderState;
import com.bigdragon.faunasalvaje.entity.DuneSerpent;

/**
 * Serpiente de dunas: cabeza y 8 segmentos que se van estrechando. Cada segmento se coloca en la posición que le da
 * el renderer ({@code segmentX/Y/Z/Yaw}, en px de modelo), sacada del rastro de la cabeza: el cuerpo sigue el camino.
 * No son entidades: es solo el dibujo. Enterrada no se dibuja. Textura 64×32.
 */
public class DuneSerpentModel extends EntityModel<WildAnimalRenderState> {
	public static final float HEAD_Y = 21.5f;

	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart[] segments = new ModelPart[DuneSerpent.SEGMENTS];

	public DuneSerpentModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		jaw = head.getChild("jaw");
		for (int i = 0; i < segments.length; i++) {
			segments[i] = root.getChild("segment_" + i);
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -2f, -5f, 5, 3, 5),
				PartPose.offset(0f, HEAD_Y, 0f));
		head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(20, 0).addBox(-2f, 0f, -4.5f, 4, 1, 4),
				PartPose.offset(0f, 1f, 0f));
		for (int i = 0; i < DuneSerpent.SEGMENTS; i++) {
			CubeListBuilder cube;
			if (i < 5) {
				cube = CubeListBuilder.create().texOffs(0, 10).addBox(-2f, -1.5f, -2.5f, 4, 3, 5);
			} else if (i < 7) {
				cube = CubeListBuilder.create().texOffs(18, 10).addBox(-1.5f, -1f, -2.5f, 3, 2, 5);
			} else {
				cube = CubeListBuilder.create().texOffs(34, 10).addBox(-1f, -0.5f, -2.5f, 2, 1, 5);
			}
			root.addOrReplaceChild("segment_" + i, cube, PartPose.offset(0f, HEAD_Y + 0.5f, 4f * (i + 1)));
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(WildAnimalRenderState state) {
		super.setupAnim(state);
		root().visible = !state.buried;
		if (state.buried) {
			return;
		}
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.5f;
		head.xRot = state.xRot * Mth.DEG_TO_RAD;
		float bite = Mth.sin(state.attackAnimation * (float) Math.PI);
		jaw.xRot = bite * 0.8f;
		head.xRot -= bite * 0.3f;
		for (int i = 0; i < segments.length; i++) {
			ModelPart segment = segments[i];
			segment.x = state.segmentX[i];
			segment.y = state.segmentY[i];
			segment.z = state.segmentZ[i];
			segment.yRot = state.segmentYaw[i];
		}
	}
}
