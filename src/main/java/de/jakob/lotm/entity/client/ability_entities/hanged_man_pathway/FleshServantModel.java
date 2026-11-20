package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshServantEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FleshServantModel<T extends FleshServantEntity> extends HierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "flesh_servant"), "main");

	private final ModelPart root;
	public final ModelPart hips;
	public final ModelPart torso;
	public final ModelPart sac;
	public final ModelPart tumor_0;
	public final ModelPart tumor_1;
	public final ModelPart tumor_2;
	public final ModelPart tumor_3;
	public final ModelPart head;
	public final ModelPart jaw;
	public final ModelPart arm_r;
	public final ModelPart upper_r;
	public final ModelPart fore_r;
	public final ModelPart arm_l;
	public final ModelPart fore_l;
	public final ModelPart leg_l;
	public final ModelPart shin_l;
	public final ModelPart leg_r;
	public final ModelPart shin_r;

	public FleshServantModel(ModelPart root) {
		this.root = root;
		this.hips = root.getChild("hips");
		this.torso = root.getChild("hips").getChild("torso");
		this.sac = root.getChild("hips").getChild("torso").getChild("sac");
		this.tumor_0 = root.getChild("hips").getChild("torso").getChild("tumor_0");
		this.tumor_1 = root.getChild("hips").getChild("torso").getChild("tumor_1");
		this.tumor_2 = root.getChild("hips").getChild("torso").getChild("tumor_2");
		this.tumor_3 = root.getChild("hips").getChild("torso").getChild("tumor_3");
		this.head = root.getChild("hips").getChild("torso").getChild("head");
		this.jaw = root.getChild("hips").getChild("torso").getChild("head").getChild("jaw");
		this.arm_r = root.getChild("hips").getChild("torso").getChild("arm_r");
		this.upper_r = root.getChild("hips").getChild("torso").getChild("arm_r").getChild("upper_r");
		this.fore_r = root.getChild("hips").getChild("torso").getChild("arm_r").getChild("upper_r").getChild("fore_r");
		this.arm_l = root.getChild("hips").getChild("torso").getChild("arm_l");
		this.fore_l = root.getChild("hips").getChild("torso").getChild("arm_l").getChild("fore_l");
		this.leg_l = root.getChild("leg_l");
		this.shin_l = root.getChild("leg_l").getChild("shin_l");
		this.leg_r = root.getChild("leg_r");
		this.shin_r = root.getChild("leg_r").getChild("shin_r");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition hips = partdefinition.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(0, 34).addBox(-5F, -2F, -3F, 10F, 5F, 6F), PartPose.offset(0F, 11F, 0F));
		PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 0).addBox(-7F, -12F, -4.5F, 14F, 12F, 9F).texOffs(54, 34).addBox(-6F, -14F, -3.5F, 12F, 3F, 7F).texOffs(0, 45).addBox(6.6F, -10F, -4.6F, 1.2F, 1F, 6.5F).texOffs(18, 45).addBox(6.6F, -7.4F, -4.6F, 1.2F, 1F, 6.5F).texOffs(36, 45).addBox(6.6F, -4.8F, -4.6F, 1.2F, 1F, 6.5F).texOffs(54, 45).addBox(-7.8F, -10F, -4.6F, 1.2F, 1F, 6.5F).texOffs(72, 45).addBox(-7.8F, -7.4F, -4.6F, 1.2F, 1F, 6.5F).texOffs(90, 45).addBox(-7.8F, -4.8F, -4.6F, 1.2F, 1F, 6.5F).texOffs(80, 53).addBox(-0.8F, -12.5F, 4.2F, 1.6F, 1.6F, 2.6F).texOffs(90, 53).addBox(-0.8F, -9.5F, 4.2F, 1.6F, 1.6F, 2.6F).texOffs(100, 53).addBox(-0.8F, -6.5F, 4.2F, 1.6F, 1.6F, 2.6F).texOffs(110, 53).addBox(-0.8F, -3.5F, 4.2F, 1.6F, 1.6F, 2.6F), PartPose.offsetAndRotation(0F, -2F, 0F, 0.45F, 0F, 0F));
		PartDefinition sac = torso.addOrReplaceChild("sac", CubeListBuilder.create().texOffs(92, 34).addBox(-4F, -4F, -2.5F, 8F, 7F, 3F), PartPose.offset(0F, -4F, -4.5F));
		PartDefinition tumor_0 = torso.addOrReplaceChild("tumor_0", CubeListBuilder.create().texOffs(0, 61).addBox(-1.2F, -1.2F, -1.4F, 2.4F, 2.4F, 1.6F), PartPose.offset(-4F, -9F, -4.6F));
		PartDefinition tumor_1 = torso.addOrReplaceChild("tumor_1", CubeListBuilder.create().texOffs(10, 61).addBox(-1.2F, -1.2F, -1.4F, 2.4F, 2.4F, 1.6F), PartPose.offset(3F, -7F, -4.6F));
		PartDefinition tumor_2 = torso.addOrReplaceChild("tumor_2", CubeListBuilder.create().texOffs(20, 61).addBox(-1.2F, -1.2F, -1.4F, 2.4F, 2.4F, 1.6F), PartPose.offset(-2F, -4F, -4.6F));
		PartDefinition tumor_3 = torso.addOrReplaceChild("tumor_3", CubeListBuilder.create().texOffs(30, 61).addBox(-1.2F, -1.2F, -1.4F, 2.4F, 2.4F, 1.6F), PartPose.offset(4F, -11F, -4.6F));
		PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(32, 34).addBox(-3F, -4.5F, -4F, 6F, 5.5F, 5F).texOffs(76, 61).addBox(-2.3F, 0.4F, -4.2F, 4.6F, 0.6F, 0.6F), PartPose.offsetAndRotation(0F, -12F, -3F, -0.45F, 0F, 0F));
		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(60, 53).addBox(-2.6F, 0F, -3.4F, 5.2F, 2F, 4F).texOffs(88, 61).addBox(-2.3F, -0.6F, -3.2F, 4.6F, 0.6F, 0.6F), PartPose.offset(0F, 1F, -1F));
		PartDefinition arm_r = torso.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(90, 0).addBox(-4F, -2.5F, -3.5F, 5F, 6F, 7F), PartPose.offsetAndRotation(-8F, -10F, 0F, -0.45F, 0F, 0.1F));
		PartDefinition upper_r = arm_r.addOrReplaceChild("upper_r", CubeListBuilder.create().texOffs(70, 0).addBox(-2.2F, 0F, -2.2F, 4.4F, 9F, 4.4F), PartPose.offset(-1.5F, 3F, 0F));
		PartDefinition fore_r = upper_r.addOrReplaceChild("fore_r", CubeListBuilder.create().texOffs(46, 0).addBox(-2.6F, 0F, -2.6F, 5.2F, 9F, 5.2F).texOffs(56, 21).addBox(-3.2F, 8F, -3.2F, 6.4F, 4.5F, 6.4F).texOffs(52, 61).addBox(-2.6F, 12.2F, -3.6F, 1.4F, 1.4F, 1.6F).texOffs(60, 61).addBox(-0.6F, 12.2F, -3.6F, 1.4F, 1.4F, 1.6F).texOffs(68, 61).addBox(1.4F, 12.2F, -3.6F, 1.4F, 1.4F, 1.6F), PartPose.offsetAndRotation(0F, 9F, 0F, -0.3F, 0F, 0F));
		PartDefinition arm_l = torso.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(0, 21).addBox(-1.6F, -1.6F, -1.6F, 3.2F, 9F, 3.2F), PartPose.offsetAndRotation(7.5F, -10F, 0F, -0.45F, 0F, -0.1F));
		PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l", CubeListBuilder.create().texOffs(84, 21).addBox(-1.6F, 0F, -1.6F, 3.2F, 8F, 3.2F), PartPose.offsetAndRotation(0F, 8.5F, 0F, -0.4F, 0F, 0F));
		PartDefinition claw_0 = fore_l.addOrReplaceChild("claw_0", CubeListBuilder.create().texOffs(40, 61).addBox(-0.35F, 0F, -0.35F, 0.7F, 4F, 0.7F), PartPose.offsetAndRotation(-1F, 8F, -0.5F, 0.3F, 0F, -0.3F));
		PartDefinition claw_1 = fore_l.addOrReplaceChild("claw_1", CubeListBuilder.create().texOffs(44, 61).addBox(-0.35F, 0F, -0.35F, 0.7F, 4F, 0.7F), PartPose.offsetAndRotation(0F, 8F, -0.5F, 0.3F, 0F, 0F));
		PartDefinition claw_2 = fore_l.addOrReplaceChild("claw_2", CubeListBuilder.create().texOffs(48, 61).addBox(-0.35F, 0F, -0.35F, 0.7F, 4F, 0.7F), PartPose.offsetAndRotation(1F, 8F, -0.5F, 0.3F, 0F, 0.3F));
		PartDefinition leg_l = partdefinition.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(16, 21).addBox(-2.5F, -1F, -2.5F, 5F, 8F, 5F), PartPose.offset(3.2F, 13F, 0F));
		PartDefinition shin_l = leg_l.addOrReplaceChild("shin_l", CubeListBuilder.create().texOffs(108, 45).addBox(-2F, 0F, -2F, 4F, 4F, 4F).texOffs(16, 53).addBox(-2.5F, 3F, -3.5F, 5F, 1F, 6F), PartPose.offset(0F, 7F, 0F));
		PartDefinition leg_r = partdefinition.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(36, 21).addBox(-2.5F, -1F, -2.5F, 5F, 8F, 5F), PartPose.offset(-3.2F, 13F, 0F));
		PartDefinition shin_r = leg_r.addOrReplaceChild("shin_r", CubeListBuilder.create().texOffs(0, 53).addBox(-2F, 0F, -2F, 4F, 4F, 4F).texOffs(38, 53).addBox(-2.5F, 3F, -3.5F, 5F, 1F, 6F), PartPose.offset(0F, 7F, 0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		float walk = limbSwing * 0.5F;
		float amp = Math.min(1.0F, limbSwingAmount * 1.3F);
		leg_l.xRot = Mth.cos(walk) * 0.6F * amp;
		leg_r.xRot = Mth.cos(walk + Mth.PI) * 0.6F * amp;
		hips.y += Math.abs(Mth.sin(walk)) * -0.8F * amp;
		torso.zRot = Mth.sin(walk) * 0.08F * amp;
		torso.yRot = Mth.sin(walk) * 0.1F * amp;
		float breathe = Mth.sin(age * 0.1F);
		torso.xRot += breathe * 0.03F;
		arm_r.xRot += Mth.cos(walk + Mth.PI) * 0.4F * amp + breathe * 0.05F;
		arm_l.xRot += Mth.cos(walk) * 0.5F * amp - breathe * 0.05F;
		float smash = entity.getAttackAnim(age - entity.tickCount);
		if (smash > 0) {
			float s = Mth.sin(smash * Mth.PI);
			arm_r.xRot -= s * 2.3F;
			fore_r.xRot -= s * 0.5F;
			torso.xRot -= s * 0.25F;
		}
		float pulse = 1.0F + Mth.sin(age * 0.25F) * 0.07F + entity.getSwell(age - entity.tickCount) * 0.35F;
		sac.xScale = pulse;
		sac.yScale = pulse;
		sac.zScale = 1.0F + (pulse - 1.0F) * 1.6F;
		for (int i = 0; i < 4; i++) {
			ModelPart t = torso.getChild("tumor_" + i);
			float p = 1.0F + Mth.sin(age * 0.3F + i * 1.7F) * 0.1F + entity.getSwell(age - entity.tickCount) * 0.4F;
			t.xScale = p;
			t.yScale = p;
			t.zScale = p;
		}
		head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
		jaw.xRot = 0.15F + Math.max(0, breathe) * 0.12F + smash * 0.4F;
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
