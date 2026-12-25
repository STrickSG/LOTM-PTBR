package de.jakob.lotm.entity.client.beyonder_npc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public class TradeIndicatorModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "trade_indicator"), "main");
	private final ModelPart root;

	public TradeIndicatorModel(ModelPart root) {
		this.root = root.getChild("purse");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition parts = mesh.getRoot();

		PartDefinition purse = parts.addOrReplaceChild("purse", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -0.5F, -2.5F, 5.0F, 4.0F, 5.0F, CubeDeformation.NONE)
				.texOffs(0, 10).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F, CubeDeformation.NONE)
				.texOffs(16, 10).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.2F))
				.texOffs(0, 15).addBox(-2.0F, -2.5F, -2.0F, 4.0F, 1.0F, 4.0F, CubeDeformation.NONE), PartPose.ZERO);

		purse.addOrReplaceChild("coin", CubeListBuilder.create()
				.texOffs(0, 21).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F, CubeDeformation.NONE),
				PartPose.offsetAndRotation(1.6F, 2.0F, -2.9F, -0.25F, -0.35F, 0.2F));

		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
		root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
	}
}