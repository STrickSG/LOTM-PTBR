package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowHoundEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ShadowHoundModel<T extends ShadowHoundEntity> extends HierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "shadow_hound"), "main");

	private final ModelPart root;
	public final ModelPart body;
	public final ModelPart neck;
	public final ModelPart head;
	public final ModelPart ear_l;
	public final ModelPart ear_r;
	public final ModelPart jaw;
	public final ModelPart tail;
	public final ModelPart tail2;
	public final ModelPart tail3;
	public final ModelPart front_l;
	public final ModelPart front_l_low;
	public final ModelPart hind_l;
	public final ModelPart hind_l_low;
	public final ModelPart front_r;
	public final ModelPart front_r_low;
	public final ModelPart hind_r;
	public final ModelPart hind_r_low;

	public ShadowHoundModel(ModelPart root) {
		this.root = root;
		this.body = root.getChild("body");
		this.neck = root.getChild("body").getChild("neck");
		this.head = root.getChild("body").getChild("neck").getChild("head");
		this.ear_l = root.getChild("body").getChild("neck").getChild("head").getChild("ear_l");
		this.ear_r = root.getChild("body").getChild("neck").getChild("head").getChild("ear_r");
		this.jaw = root.getChild("body").getChild("neck").getChild("head").getChild("jaw");
		this.tail = root.getChild("body").getChild("tail");
		this.tail2 = root.getChild("body").getChild("tail").getChild("tail2");
		this.tail3 = root.getChild("body").getChild("tail").getChild("tail2").getChild("tail3");
		this.front_l = root.getChild("front_l");
		this.front_l_low = root.getChild("front_l").getChild("front_l_low");
		this.hind_l = root.getChild("hind_l");
		this.hind_l_low = root.getChild("hind_l").getChild("hind_l_low");
		this.front_r = root.getChild("front_r");
		this.front_r_low = root.getChild("front_r").getChild("front_r_low");
		this.hind_r = root.getChild("hind_r");
		this.hind_r_low = root.getChild("hind_r").getChild("hind_r_low");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.5F, -7F, 7F, 7F, 14F).texOffs(0, 21).addBox(-4F, -4.5F, -8.5F, 8F, 8F, 5F).texOffs(40, 34).addBox(-2.5F, 2.5F, -2F, 5F, 1.5F, 7F).texOffs(18, 44).addBox(3.25F, -2F, -5F, 0.3F, 0.6F, 7F).texOffs(34, 44).addBox(3.25F, -0.4F, -4.6F, 0.3F, 0.6F, 7F).texOffs(0, 53).addBox(3.25F, 1.2F, -4.2F, 0.3F, 0.6F, 7F).texOffs(16, 53).addBox(-3.55F, -2F, -5F, 0.3F, 0.6F, 7F).texOffs(32, 53).addBox(-3.55F, -0.4F, -4.6F, 0.3F, 0.6F, 7F).texOffs(48, 53).addBox(-3.55F, 1.2F, -4.2F, 0.3F, 0.6F, 7F), PartPose.offset(0F, 12F, 0F));
		PartDefinition spike_0 = body.addOrReplaceChild("spike_0", CubeListBuilder.create().texOffs(28, 69).addBox(-0.5F, -3.2F, -0.6F, 1F, 3.2F, 1.4F), PartPose.offsetAndRotation(0F, -3.5F, -6.5F, -0.55F, 0F, 0F));
		PartDefinition spike_1 = body.addOrReplaceChild("spike_1", CubeListBuilder.create().texOffs(28, 82).addBox(-0.5F, -2.9F, -0.6F, 1F, 2.9F, 1.4F), PartPose.offsetAndRotation(0F, -3.5F, -3.5F, -0.63F, 0F, 0F));
		PartDefinition spike_2 = body.addOrReplaceChild("spike_2", CubeListBuilder.create().texOffs(34, 82).addBox(-0.5F, -2.6F, -0.6F, 1F, 2.6F, 1.4F), PartPose.offsetAndRotation(0F, -3.5F, -0.5F, -0.71F, 0F, 0F));
		PartDefinition spike_3 = body.addOrReplaceChild("spike_3", CubeListBuilder.create().texOffs(40, 82).addBox(-0.5F, -2.3F, -0.6F, 1F, 2.3F, 1.4F), PartPose.offsetAndRotation(0F, -3.5F, 2.5F, -0.79F, 0F, 0F));
		PartDefinition spike_4 = body.addOrReplaceChild("spike_4", CubeListBuilder.create().texOffs(20, 88).addBox(-0.5F, -2F, -0.6F, 1F, 2F, 1.4F), PartPose.offsetAndRotation(0F, -3.5F, 5F, -0.87F, 0F, 0F));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 44).addBox(-2.5F, -2.5F, -3.5F, 5F, 5F, 4F), PartPose.offsetAndRotation(0F, -1.5F, -8F, -0.35F, 0F, 0F));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(26, 21).addBox(-3F, -3F, -5F, 6F, 5F, 6F).texOffs(0, 88).addBox(-3.3F, -3.8F, -5.3F, 6.6F, 1.4F, 2.4F).texOffs(0, 61).addBox(-2F, -1.6F, -10F, 4F, 2.6F, 5F).texOffs(12, 93).addBox(-1F, -2F, -10.4F, 2F, 1F, 1.2F).texOffs(34, 69).addBox(-1.8F, 1F, -9.8F, 3.6F, 0.6F, 4.6F), PartPose.offsetAndRotation(0F, -1F, -3.5F, 0.35F, 0F, 0F));
		PartDefinition ear_l = head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(18, 61).addBox(-0.7F, -4.5F, -0.6F, 1.4F, 4.5F, 1.8F), PartPose.offsetAndRotation(2.2F, -3F, -1F, -0.35F, 0F, 0.3F));
		PartDefinition ear_r = head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(26, 61).addBox(-0.7F, -4.5F, -0.6F, 1.4F, 4.5F, 1.8F), PartPose.offsetAndRotation(-2.2F, -3F, -1F, -0.35F, 0F, -0.3F));
		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(34, 61).addBox(-1.8F, 0F, -5F, 3.6F, 1.2F, 5F).texOffs(0, 76).addBox(-1.6F, -0.6F, -4.8F, 3.2F, 0.6F, 4.4F), PartPose.offset(0F, 1F, -5F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 69).addBox(-1F, -1F, 0F, 2F, 2F, 5F), PartPose.offsetAndRotation(0F, -2.5F, 7F, 0.75F, 0F, 0F));
		PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(14, 69).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 5F), PartPose.offsetAndRotation(0F, 0F, 5F, -0.25F, 0F, 0F));
		PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(18, 76).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 5F), PartPose.offsetAndRotation(0F, 0F, 5F, -0.2F, 0F, 0F));
		PartDefinition front_l = partdefinition.addOrReplaceChild("front_l", CubeListBuilder.create().texOffs(50, 21).addBox(-1.2F, -1F, -1.3F, 2.4F, 7F, 2.6F), PartPose.offset(2.2F, 14F, -5F));
		PartDefinition front_l_low = front_l.addOrReplaceChild("front_l_low", CubeListBuilder.create().texOffs(30, 76).addBox(-0.9F, 0F, -0.9F, 1.8F, 3.4F, 1.8F).texOffs(26, 88).addBox(-1.2F, 3.2F, -2.2F, 2.4F, 0.8F, 3F), PartPose.offset(0F, 6F, 0F));
		PartDefinition hind_l = partdefinition.addOrReplaceChild("hind_l", CubeListBuilder.create().texOffs(0, 34).addBox(-1.4F, -1F, -1.8F, 2.8F, 6F, 3.4F), PartPose.offset(2.2F, 13F, 5F));
		PartDefinition hind_l_low = hind_l.addOrReplaceChild("hind_l_low", CubeListBuilder.create().texOffs(38, 76).addBox(-0.9F, 0F, -0.9F, 1.8F, 4F, 1.8F), PartPose.offsetAndRotation(0F, 5F, 1F, 0.5F, 0F, 0F));
		PartDefinition hind_l_foot = hind_l_low.addOrReplaceChild("hind_l_foot", CubeListBuilder.create().texOffs(46, 76).addBox(-1.1F, 0F, -1.2F, 2.2F, 2.5F, 2.2F).texOffs(38, 88).addBox(-1.2F, 1.7F, -2.6F, 2.4F, 0.8F, 3F), PartPose.offsetAndRotation(0F, 4F, 0F, -0.5F, 0F, 0F));
		PartDefinition front_r = partdefinition.addOrReplaceChild("front_r", CubeListBuilder.create().texOffs(14, 34).addBox(-1.2F, -1F, -1.3F, 2.4F, 7F, 2.6F), PartPose.offset(-2.2F, 14F, -5F));
		PartDefinition front_r_low = front_r.addOrReplaceChild("front_r_low", CubeListBuilder.create().texOffs(0, 82).addBox(-0.9F, 0F, -0.9F, 1.8F, 3.4F, 1.8F).texOffs(50, 88).addBox(-1.2F, 3.2F, -2.2F, 2.4F, 0.8F, 3F), PartPose.offset(0F, 6F, 0F));
		PartDefinition hind_r = partdefinition.addOrReplaceChild("hind_r", CubeListBuilder.create().texOffs(26, 34).addBox(-1.4F, -1F, -1.8F, 2.8F, 6F, 3.4F), PartPose.offset(-2.2F, 13F, 5F));
		PartDefinition hind_r_low = hind_r.addOrReplaceChild("hind_r_low", CubeListBuilder.create().texOffs(8, 82).addBox(-0.9F, 0F, -0.9F, 1.8F, 4F, 1.8F), PartPose.offsetAndRotation(0F, 5F, 1F, 0.5F, 0F, 0F));
		PartDefinition hind_r_foot = hind_r_low.addOrReplaceChild("hind_r_foot", CubeListBuilder.create().texOffs(16, 82).addBox(-1.1F, 0F, -1.2F, 2.2F, 2.5F, 2.2F).texOffs(0, 93).addBox(-1.2F, 1.7F, -2.6F, 2.4F, 0.8F, 3F), PartPose.offsetAndRotation(0F, 4F, 0F, -0.5F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 64, 128);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		float walk = limbSwing * 0.9F;
		float amp = Math.min(1.0F, limbSwingAmount * 1.4F);
		front_l.xRot = Mth.cos(walk) * 0.9F * amp;
		front_r.xRot = Mth.cos(walk + Mth.PI) * 0.9F * amp;
		hind_l.xRot = Mth.cos(walk + Mth.PI) * 0.8F * amp;
		hind_r.xRot = Mth.cos(walk) * 0.8F * amp;
		front_l_low.xRot = Math.max(0, -Mth.sin(walk)) * 0.7F * amp;
		front_r_low.xRot = Math.max(0, Mth.sin(walk)) * 0.7F * amp;
		hind_l_low.xRot += Math.max(0, Mth.sin(walk)) * 0.5F * amp;
		hind_r_low.xRot += Math.max(0, -Mth.sin(walk)) * 0.5F * amp;
		body.y += Mth.sin(walk * 2) * 0.6F * amp + Mth.sin(age * 0.12F) * 0.25F;
		body.xRot = Mth.sin(walk * 2) * 0.04F * amp;
		float breathe = Mth.sin(age * 0.12F);
		neck.xRot += breathe * 0.03F;
		head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
		head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;
		float snap = entity.getAttackAnim(age - entity.tickCount);
		jaw.xRot = 0.08F + breathe * 0.04F + Mth.sin(snap * Mth.PI) * 0.75F;
		neck.xRot -= Mth.sin(snap * Mth.PI) * 0.25F;
		ear_l.zRot += Mth.sin(age * 0.2F) * 0.05F;
		ear_r.zRot -= Mth.sin(age * 0.2F + 1.1F) * 0.05F;
		tail.yRot = Mth.sin(age * 0.15F) * 0.25F + Mth.cos(walk) * 0.2F * amp;
		tail2.yRot = Mth.sin(age * 0.15F - 0.8F) * 0.3F;
		tail3.yRot = Mth.sin(age * 0.15F - 1.6F) * 0.35F;
		tail2.xRot += Mth.sin(age * 0.1F) * 0.1F;
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
