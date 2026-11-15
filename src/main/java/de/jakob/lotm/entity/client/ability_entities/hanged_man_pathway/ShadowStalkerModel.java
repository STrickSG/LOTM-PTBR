package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowStalkerEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ShadowStalkerModel<T extends ShadowStalkerEntity> extends HierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "shadow_stalker"), "main");

	private final ModelPart root;
	public final ModelPart hips;
	public final ModelPart torso;
	public final ModelPart shroud_0;
	public final ModelPart shroud_1;
	public final ModelPart shroud_2;
	public final ModelPart shroud_3;
	public final ModelPart neck;
	public final ModelPart head;
	public final ModelPart arm_l;
	public final ModelPart fore_l;
	public final ModelPart hand_l;
	public final ModelPart finger_l_0;
	public final ModelPart finger_l_1;
	public final ModelPart finger_l_2;
	public final ModelPart arm_r;
	public final ModelPart fore_r;
	public final ModelPart hand_r;
	public final ModelPart finger_r_0;
	public final ModelPart finger_r_1;
	public final ModelPart finger_r_2;
	public final ModelPart thigh_l;
	public final ModelPart shin_l;
	public final ModelPart thigh_r;
	public final ModelPart shin_r;

	public ShadowStalkerModel(ModelPart root) {
		this.root = root;
		this.hips = root.getChild("hips");
		this.torso = root.getChild("hips").getChild("torso");
		this.shroud_0 = root.getChild("hips").getChild("torso").getChild("shroud_0");
		this.shroud_1 = root.getChild("hips").getChild("torso").getChild("shroud_1");
		this.shroud_2 = root.getChild("hips").getChild("torso").getChild("shroud_2");
		this.shroud_3 = root.getChild("hips").getChild("torso").getChild("shroud_3");
		this.neck = root.getChild("hips").getChild("torso").getChild("neck");
		this.head = root.getChild("hips").getChild("torso").getChild("neck").getChild("head");
		this.arm_l = root.getChild("hips").getChild("torso").getChild("arm_l");
		this.fore_l = root.getChild("hips").getChild("torso").getChild("arm_l").getChild("fore_l");
		this.hand_l = root.getChild("hips").getChild("torso").getChild("arm_l").getChild("fore_l").getChild("hand_l");
		this.finger_l_0 = root.getChild("hips").getChild("torso").getChild("arm_l").getChild("fore_l").getChild("hand_l").getChild("finger_l_0");
		this.finger_l_1 = root.getChild("hips").getChild("torso").getChild("arm_l").getChild("fore_l").getChild("hand_l").getChild("finger_l_1");
		this.finger_l_2 = root.getChild("hips").getChild("torso").getChild("arm_l").getChild("fore_l").getChild("hand_l").getChild("finger_l_2");
		this.arm_r = root.getChild("hips").getChild("torso").getChild("arm_r");
		this.fore_r = root.getChild("hips").getChild("torso").getChild("arm_r").getChild("fore_r");
		this.hand_r = root.getChild("hips").getChild("torso").getChild("arm_r").getChild("fore_r").getChild("hand_r");
		this.finger_r_0 = root.getChild("hips").getChild("torso").getChild("arm_r").getChild("fore_r").getChild("hand_r").getChild("finger_r_0");
		this.finger_r_1 = root.getChild("hips").getChild("torso").getChild("arm_r").getChild("fore_r").getChild("hand_r").getChild("finger_r_1");
		this.finger_r_2 = root.getChild("hips").getChild("torso").getChild("arm_r").getChild("fore_r").getChild("hand_r").getChild("finger_r_2");
		this.thigh_l = root.getChild("thigh_l");
		this.shin_l = root.getChild("thigh_l").getChild("shin_l");
		this.thigh_r = root.getChild("thigh_r");
		this.shin_r = root.getChild("thigh_r").getChild("shin_r");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition hips = partdefinition.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(28, 29).addBox(-3F, -1F, -2F, 6F, 3F, 4F), PartPose.offset(0F, 6F, 0F));
		PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -12F, -2.5F, 9F, 12F, 5F).texOffs(0, 40).addBox(-3.5F, -3F, -2F, 7F, 3F, 4F).texOffs(0, 58).addBox(-4F, -10F, -2.9F, 8F, 0.8F, 0.6F).texOffs(18, 58).addBox(-4F, -7.6F, -2.9F, 8F, 0.8F, 0.6F).texOffs(36, 58).addBox(-4F, -5.2F, -2.9F, 8F, 0.8F, 0.6F).texOffs(48, 47).addBox(-0.6F, -11.5F, 2.3F, 1.2F, 1.8F, 1.6F).texOffs(56, 47).addBox(-0.6F, -8.5F, 2.3F, 1.2F, 1.8F, 1.6F).texOffs(0, 54).addBox(-0.6F, -5.5F, 2.3F, 1.2F, 1.8F, 1.6F).texOffs(8, 54).addBox(-0.6F, -2.5F, 2.3F, 1.2F, 1.8F, 1.6F), PartPose.offsetAndRotation(0F, -1F, 0F, 0.38F, 0F, 0F));
		PartDefinition shroud_0 = torso.addOrReplaceChild("shroud_0", CubeListBuilder.create().texOffs(0, 17).addBox(-1.1F, 0F, 0F, 2.2F, 11F, 0F), PartPose.offset(-3.5F, -0.5F, -2.6F));
		PartDefinition shroud_1 = torso.addOrReplaceChild("shroud_1", CubeListBuilder.create().texOffs(28, 0).addBox(-1.1F, 0F, 0F, 2.2F, 14F, 0F), PartPose.offset(-1.2F, -0.5F, 2.6F));
		PartDefinition shroud_2 = torso.addOrReplaceChild("shroud_2", CubeListBuilder.create().texOffs(8, 17).addBox(-1.1F, 0F, 0F, 2.2F, 11F, 0F), PartPose.offset(1.2F, -0.5F, -2.6F));
		PartDefinition shroud_3 = torso.addOrReplaceChild("shroud_3", CubeListBuilder.create().texOffs(36, 0).addBox(-1.1F, 0F, 0F, 2.2F, 14F, 0F), PartPose.offset(3.5F, -0.5F, 2.6F));
		PartDefinition neck = torso.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(22, 40).addBox(-1.5F, -3.5F, -1.5F, 3F, 4F, 3F), PartPose.offsetAndRotation(0F, -12F, -0.5F, 0.3F, 0F, 0F));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(44, 0).addBox(-2.5F, -8.5F, -3F, 5F, 8.5F, 5F).texOffs(16, 54).addBox(-2.8F, -6.8F, -3.3F, 5.6F, 1.2F, 1.6F), PartPose.offsetAndRotation(0F, -3.5F, 0F, -0.45F, 0F, 0F));
		PartDefinition horn_l = head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(34, 40).addBox(-0.6F, -5F, -0.6F, 1.2F, 5F, 1.2F), PartPose.offsetAndRotation(2F, -7.5F, 0.5F, -0.5F, 0F, 0.45F));
		PartDefinition horn_l_2 = horn_l.addOrReplaceChild("horn_l_2", CubeListBuilder.create().texOffs(40, 47).addBox(-0.35F, -3.5F, -0.35F, 0.7F, 3.5F, 0.7F), PartPose.offsetAndRotation(0F, -5F, 0F, -0.5F, 0F, -0.2F));
		PartDefinition horn_r = head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(42, 40).addBox(-0.6F, -5F, -0.6F, 1.2F, 5F, 1.2F), PartPose.offsetAndRotation(-2F, -7.5F, 0.5F, -0.5F, 0F, -0.45F));
		PartDefinition horn_r_2 = horn_r.addOrReplaceChild("horn_r_2", CubeListBuilder.create().texOffs(44, 47).addBox(-0.35F, -3.5F, -0.35F, 0.7F, 3.5F, 0.7F), PartPose.offsetAndRotation(0F, -5F, 0F, -0.5F, 0F, 0.2F));
		PartDefinition arm_l = torso.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(16, 17).addBox(-1F, -1F, -1F, 2F, 10F, 2F), PartPose.offsetAndRotation(5F, -11F, 0F, 0F, 0F, 0.12F));
		PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l", CubeListBuilder.create().texOffs(24, 17).addBox(-0.8F, 0F, -0.8F, 1.6F, 10F, 1.6F), PartPose.offset(0F, 9F, 0F));
		PartDefinition hand_l = fore_l.addOrReplaceChild("hand_l", CubeListBuilder.create().texOffs(32, 54).addBox(-1F, 0F, -1F, 2F, 2F, 1.6F), PartPose.offset(0F, 10F, 0F));
		PartDefinition finger_l_0 = hand_l.addOrReplaceChild("finger_l_0", CubeListBuilder.create().texOffs(50, 40).addBox(-0.25F, 0F, -0.25F, 0.5F, 5.5F, 0.5F), PartPose.offsetAndRotation(-0.7F, 1.8F, 0F, 0.15F, 0F, -0.25F));
		PartDefinition finger_l_1 = hand_l.addOrReplaceChild("finger_l_1", CubeListBuilder.create().texOffs(54, 40).addBox(-0.25F, 0F, -0.25F, 0.5F, 5.5F, 0.5F), PartPose.offsetAndRotation(0F, 1.8F, 0F, 0.15F, 0F, 0F));
		PartDefinition finger_l_2 = hand_l.addOrReplaceChild("finger_l_2", CubeListBuilder.create().texOffs(58, 40).addBox(-0.25F, 0F, -0.25F, 0.5F, 5.5F, 0.5F), PartPose.offsetAndRotation(0.7F, 1.8F, 0F, 0.15F, 0F, 0.25F));
		PartDefinition arm_r = torso.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(32, 17).addBox(-1F, -1F, -1F, 2F, 10F, 2F), PartPose.offsetAndRotation(-5F, -11F, 0F, 0F, 0F, -0.12F));
		PartDefinition fore_r = arm_r.addOrReplaceChild("fore_r", CubeListBuilder.create().texOffs(40, 17).addBox(-0.8F, 0F, -0.8F, 1.6F, 10F, 1.6F), PartPose.offset(0F, 9F, 0F));
		PartDefinition hand_r = fore_r.addOrReplaceChild("hand_r", CubeListBuilder.create().texOffs(40, 54).addBox(-1F, 0F, -1F, 2F, 2F, 1.6F), PartPose.offset(0F, 10F, 0F));
		PartDefinition finger_r_0 = hand_r.addOrReplaceChild("finger_r_0", CubeListBuilder.create().texOffs(0, 47).addBox(-0.25F, 0F, -0.25F, 0.5F, 5.5F, 0.5F), PartPose.offsetAndRotation(-0.7F, 1.8F, 0F, 0.15F, 0F, -0.25F));
		PartDefinition finger_r_1 = hand_r.addOrReplaceChild("finger_r_1", CubeListBuilder.create().texOffs(4, 47).addBox(-0.25F, 0F, -0.25F, 0.5F, 5.5F, 0.5F), PartPose.offsetAndRotation(0F, 1.8F, 0F, 0.15F, 0F, 0F));
		PartDefinition finger_r_2 = hand_r.addOrReplaceChild("finger_r_2", CubeListBuilder.create().texOffs(8, 47).addBox(-0.25F, 0F, -0.25F, 0.5F, 5.5F, 0.5F), PartPose.offsetAndRotation(0.7F, 1.8F, 0F, 0.15F, 0F, 0.25F));
		PartDefinition thigh_l = partdefinition.addOrReplaceChild("thigh_l", CubeListBuilder.create().texOffs(48, 17).addBox(-1.2F, 0F, -1.2F, 2.4F, 8F, 2.4F), PartPose.offsetAndRotation(2F, 7F, 0F, -0.35F, 0F, 0F));
		PartDefinition shin_l = thigh_l.addOrReplaceChild("shin_l", CubeListBuilder.create().texOffs(12, 29).addBox(-0.9F, 0F, -0.9F, 1.8F, 8F, 1.8F), PartPose.offsetAndRotation(0F, 8F, 0F, 0.7F, 0F, 0F));
		PartDefinition foot_l = shin_l.addOrReplaceChild("foot_l", CubeListBuilder.create().texOffs(12, 47).addBox(-1.2F, 0F, -3F, 2.4F, 1.5F, 4F), PartPose.offsetAndRotation(0F, 8F, 0F, -0.35F, 0F, 0F));
		PartDefinition thigh_r = partdefinition.addOrReplaceChild("thigh_r", CubeListBuilder.create().texOffs(0, 29).addBox(-1.2F, 0F, -1.2F, 2.4F, 8F, 2.4F), PartPose.offsetAndRotation(-2F, 7F, 0F, -0.35F, 0F, 0F));
		PartDefinition shin_r = thigh_r.addOrReplaceChild("shin_r", CubeListBuilder.create().texOffs(20, 29).addBox(-0.9F, 0F, -0.9F, 1.8F, 8F, 1.8F), PartPose.offsetAndRotation(0F, 8F, 0F, 0.7F, 0F, 0F));
		PartDefinition foot_r = shin_r.addOrReplaceChild("foot_r", CubeListBuilder.create().texOffs(26, 47).addBox(-1.2F, 0F, -3F, 2.4F, 1.5F, 4F), PartPose.offsetAndRotation(0F, 8F, 0F, -0.35F, 0F, 0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		float walk = limbSwing * 0.55F;
		float amp = Math.min(1.0F, limbSwingAmount * 1.3F);
		thigh_l.xRot += Mth.cos(walk) * 0.7F * amp;
		thigh_r.xRot += Mth.cos(walk + Mth.PI) * 0.7F * amp;
		shin_l.xRot += Math.max(0, Mth.sin(walk)) * 0.6F * amp;
		shin_r.xRot += Math.max(0, -Mth.sin(walk)) * 0.6F * amp;
		hips.y += Mth.sin(walk * 2) * 0.5F * amp;
		torso.zRot = Mth.sin(walk) * 0.06F * amp + Mth.sin(age * 0.05F) * 0.03F;
		torso.xRot += Mth.sin(age * 0.08F) * 0.04F;
		float sway = Mth.sin(age * 0.07F);
		arm_l.xRot = Mth.cos(walk + Mth.PI) * 0.45F * amp + sway * 0.08F - 0.15F;
		arm_r.xRot = Mth.cos(walk) * 0.45F * amp - sway * 0.08F - 0.15F;
		fore_l.xRot = -0.3F - Math.abs(sway) * 0.1F;
		fore_r.xRot = -0.3F - Math.abs(sway) * 0.1F;
		float strike = entity.getAttackAnim(age - entity.tickCount);
		if (strike > 0) {
			float s = Mth.sin(strike * Mth.PI);
			arm_r.xRot -= s * 2.2F;
			arm_r.zRot -= s * 0.4F;
			fore_r.xRot -= s * 0.6F;
			arm_l.xRot -= Mth.sin(Math.max(0, strike - 0.2F) / 0.8F * Mth.PI) * 1.8F;
		}
		for (ModelPart finger : new ModelPart[]{finger_l_0, finger_l_1, finger_l_2, finger_r_0, finger_r_1, finger_r_2}) {
			finger.xRot += 0.2F + Mth.sin(age * 0.2F + finger.x) * 0.12F;
		}
		float twitch = Mth.sin(age * 0.9F) * Mth.sin(age * 0.13F);
		head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F + (twitch > 0.85F ? 0.25F : 0F);
		head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;
		head.zRot = Mth.sin(age * 0.06F) * 0.08F;
		shroud_0.xRot = 0.1F + Mth.sin(age * 0.11F) * 0.12F + amp * 0.3F;
		shroud_1.xRot = -0.1F - Mth.sin(age * 0.13F + 1F) * 0.12F - amp * 0.3F;
		shroud_2.xRot = 0.1F + Mth.sin(age * 0.12F + 2F) * 0.12F + amp * 0.3F;
		shroud_3.xRot = -0.1F - Mth.sin(age * 0.1F + 3F) * 0.12F - amp * 0.3F;
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
