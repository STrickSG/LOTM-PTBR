package de.jakob.lotm.entity.client.fire_raven;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.FireRavenEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FireRavenModel<T extends FireRavenEntity> extends HierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "fire_raven"), "main");

	private final ModelPart root;
	public final ModelPart body;
	public final ModelPart head;
	public final ModelPart wing_l;
	public final ModelPart wing_l_tip;
	public final ModelPart wing_r;
	public final ModelPart wing_r_tip;
	public final ModelPart tail;

	public FireRavenModel(ModelPart root) {
		this.root = root;
		this.body = root.getChild("body");
		this.head = root.getChild("body").getChild("head");
		this.wing_l = root.getChild("body").getChild("wing_l");
		this.wing_l_tip = root.getChild("body").getChild("wing_l").getChild("wing_l_tip");
		this.wing_r = root.getChild("body").getChild("wing_r");
		this.wing_r_tip = root.getChild("body").getChild("wing_r").getChild("wing_r_tip");
		this.tail = root.getChild("body").getChild("tail");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3F, -3F, -5F, 6F, 6F, 10F).texOffs(0, 36).addBox(-3.5F, -2F, -6F, 7F, 5F, 4F).texOffs(36, 54).addBox(-2F, 2.5F, -2F, 4F, 1F, 5F), PartPose.offsetAndRotation(0F, 17F, 0F, -0.12F, 0F, 0F));
		PartDefinition legs = body.addOrReplaceChild("legs", CubeListBuilder.create().texOffs(28, 62).addBox(-1.5F, 0F, -1F, 1F, 3F, 1F).texOffs(18, 68).addBox(-2F, 2.5F, -2F, 2F, 1F, 2F).texOffs(32, 62).addBox(0.5F, 0F, -1F, 1F, 3F, 1F).texOffs(26, 68).addBox(0F, 2.5F, -2F, 2F, 1F, 2F), PartPose.offset(0F, 3F, 0F));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(32, 0).addBox(-2.5F, -4F, -5F, 5F, 5F, 5F).texOffs(12, 62).addBox(-3F, -4.5F, -2F, 6F, 3F, 2F).texOffs(0, 62).addBox(-1F, -2.5F, -9F, 2F, 2F, 4F).texOffs(36, 62).addBox(-0.5F, -0.5F, -8F, 1F, 1F, 3F), PartPose.offsetAndRotation(0F, -2F, -6F, 0.12F, 0F, 0F));
		PartDefinition crest = head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(28, 54).addBox(-0.5F, -4F, 0F, 1F, 4F, 3F), PartPose.offsetAndRotation(0F, -4.5F, -1F, 0.5F, 0F, 0F));
		PartDefinition wing_l = body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(22, 36).addBox(0F, -0.5F, -1F, 8F, 1F, 8F).texOffs(44, 62).addBox(0F, -1F, -1F, 6F, 1F, 3F), PartPose.offset(3F, -2F, -2F));
		PartDefinition wing_l_tip = wing_l.addOrReplaceChild("wing_l_tip", CubeListBuilder.create().texOffs(32, 45).addBox(0F, -0.5F, -1F, 7F, 1F, 7F), PartPose.offset(8F, 0F, 0F));
		PartDefinition wing_l_p0 = wing_l_tip.addOrReplaceChild("wing_l_p0", CubeListBuilder.create().texOffs(34, 68).addBox(0F, -0.5F, -1F, 7F, 1F, 2F), PartPose.offsetAndRotation(6F, 0F, 1F, 0F, -0.25F, 0F));
		PartDefinition wing_l_p1 = wing_l_tip.addOrReplaceChild("wing_l_p1", CubeListBuilder.create().texOffs(0, 72).addBox(0F, -0.5F, -1F, 7F, 1F, 2F), PartPose.offsetAndRotation(6F, 0F, 3F, 0F, 0.05F, 0F));
		PartDefinition wing_l_p2 = wing_l_tip.addOrReplaceChild("wing_l_p2", CubeListBuilder.create().texOffs(18, 72).addBox(0F, -0.5F, -1F, 7F, 1F, 2F), PartPose.offsetAndRotation(6F, 0F, 5F, 0F, 0.35F, 0F));
		PartDefinition wing_r = body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(0, 45).addBox(-8F, -0.5F, -1F, 8F, 1F, 8F).texOffs(0, 68).addBox(-6F, -1F, -1F, 6F, 1F, 3F), PartPose.offset(-3F, -2F, -2F));
		PartDefinition wing_r_tip = wing_r.addOrReplaceChild("wing_r_tip", CubeListBuilder.create().texOffs(0, 54).addBox(-7F, -0.5F, -1F, 7F, 1F, 7F), PartPose.offset(-8F, 0F, 0F));
		PartDefinition wing_r_p0 = wing_r_tip.addOrReplaceChild("wing_r_p0", CubeListBuilder.create().texOffs(36, 72).addBox(-7F, -0.5F, -1F, 7F, 1F, 2F), PartPose.offsetAndRotation(-6F, 0F, 1F, 0F, 0.25F, 0F));
		PartDefinition wing_r_p1 = wing_r_tip.addOrReplaceChild("wing_r_p1", CubeListBuilder.create().texOffs(0, 75).addBox(-7F, -0.5F, -1F, 7F, 1F, 2F), PartPose.offsetAndRotation(-6F, 0F, 3F, 0F, -0.05F, 0F));
		PartDefinition wing_r_p2 = wing_r_tip.addOrReplaceChild("wing_r_p2", CubeListBuilder.create().texOffs(18, 75).addBox(-7F, -0.5F, -1F, 7F, 1F, 2F), PartPose.offsetAndRotation(-6F, 0F, 5F, 0F, -0.35F, 0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, -1F, 5F, -0.3F, 0F, 0F));
		PartDefinition tail_0 = tail.addOrReplaceChild("tail_0", CubeListBuilder.create().texOffs(0, 16).addBox(-1F, -0.5F, 0F, 2F, 1F, 9F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.38F, 0F));
		PartDefinition tail_1 = tail.addOrReplaceChild("tail_1", CubeListBuilder.create().texOffs(22, 16).addBox(-1F, -0.5F, 0F, 2F, 1F, 9F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.13F, 0F));
		PartDefinition tail_2 = tail.addOrReplaceChild("tail_2", CubeListBuilder.create().texOffs(0, 26).addBox(-1F, -0.5F, 0F, 2F, 1F, 9F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.13F, 0F));
		PartDefinition tail_3 = tail.addOrReplaceChild("tail_3", CubeListBuilder.create().texOffs(22, 26).addBox(-1F, -0.5F, 0F, 2F, 1F, 9F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.38F, 0F));

		return LayerDefinition.create(meshdefinition, 64, 128);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		boolean flying = entity.isFlying() || !entity.onGround();
		float beat = age * 0.75F + entity.getId();
		if (flying) {
			float down = Mth.sin(beat);
			float lag = Mth.sin(beat - 0.9F);
			wing_l.zRot = -0.15F - 0.85F * down;
			wing_r.zRot = 0.15F + 0.85F * down;
			wing_l_tip.zRot = -0.45F * lag;
			wing_r_tip.zRot = 0.45F * lag;
			wing_l.yRot = 0.1F * Mth.cos(beat);
			wing_r.yRot = -0.1F * Mth.cos(beat);
			body.y += Mth.sin(beat + 1.4F) * 0.9F;
			body.xRot = 0.1F;
			tail.xRot += 0.12F * Mth.sin(beat - 1.6F);
		} else {
			wing_l.zRot = 1.2F;
			wing_r.zRot = -1.2F;
			wing_l.yRot = -0.6F;
			wing_r.yRot = 0.6F;
			wing_l_tip.yRot = -1.2F;
			wing_r_tip.yRot = 1.2F;
			head.xRot += 0.08F * Mth.sin(age * 0.1F);
		}
		head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
