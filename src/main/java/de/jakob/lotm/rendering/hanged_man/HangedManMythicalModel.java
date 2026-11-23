package de.jakob.lotm.rendering.hanged_man;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class HangedManMythicalModel<T extends LivingEntity> extends HierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hanged_man_mythical"), "main");

	private final ModelPart root;
	public final ModelPart all;
	public final ModelPart mass;
	public final ModelPart tumor_0;
	public final ModelPart tumor_1;
	public final ModelPart tumor_2;
	public final ModelPart tumor_3;
	public final ModelPart tumor_4;
	public final ModelPart whip_0;
	public final ModelPart whip_0_0;
	public final ModelPart whip_0_1;
	public final ModelPart whip_0_2;
	public final ModelPart whip_0_3;
	public final ModelPart whip_0_4;
	public final ModelPart whip_1;
	public final ModelPart whip_1_0;
	public final ModelPart whip_1_1;
	public final ModelPart whip_1_2;
	public final ModelPart whip_1_3;
	public final ModelPart whip_1_4;
	public final ModelPart whip_2;
	public final ModelPart whip_2_0;
	public final ModelPart whip_2_1;
	public final ModelPart whip_2_2;
	public final ModelPart whip_2_3;
	public final ModelPart whip_2_4;
	public final ModelPart whip_3;
	public final ModelPart whip_3_0;
	public final ModelPart whip_3_1;
	public final ModelPart whip_3_2;
	public final ModelPart whip_3_3;
	public final ModelPart whip_3_4;
	public final ModelPart shroud;
	public final ModelPart veil_0;
	public final ModelPart veil_1;
	public final ModelPart veil_2;
	public final ModelPart veil_3;
	public final ModelPart veil_4;
	public final ModelPart veil_5;
	public final ModelPart veil_6;
	public final ModelPart veil_7;
	public final ModelPart tendril_0;
	public final ModelPart tendril_0_0;
	public final ModelPart tendril_0_1;
	public final ModelPart tendril_0_2;
	public final ModelPart tendril_0_3;
	public final ModelPart tendril_1;
	public final ModelPart tendril_1_0;
	public final ModelPart tendril_1_1;
	public final ModelPart tendril_1_2;
	public final ModelPart tendril_1_3;
	public final ModelPart tendril_2;
	public final ModelPart tendril_2_0;
	public final ModelPart tendril_2_1;
	public final ModelPart tendril_2_2;
	public final ModelPart tendril_2_3;
	public final ModelPart tendril_3;
	public final ModelPart tendril_3_0;
	public final ModelPart tendril_3_1;
	public final ModelPart tendril_3_2;
	public final ModelPart tendril_3_3;
	public final ModelPart tendril_4;
	public final ModelPart tendril_4_0;
	public final ModelPart tendril_4_1;
	public final ModelPart tendril_4_2;
	public final ModelPart tendril_4_3;
	public final ModelPart tendril_5;
	public final ModelPart tendril_5_0;
	public final ModelPart tendril_5_1;
	public final ModelPart tendril_5_2;
	public final ModelPart tendril_5_3;
	public final ModelPart tendril_6;
	public final ModelPart tendril_6_0;
	public final ModelPart tendril_6_1;
	public final ModelPart tendril_6_2;
	public final ModelPart tendril_6_3;
	public final ModelPart tendril_7;
	public final ModelPart tendril_7_0;
	public final ModelPart tendril_7_1;
	public final ModelPart tendril_7_2;
	public final ModelPart tendril_7_3;

	public HangedManMythicalModel(ModelPart root) {
		this.root = root;
		this.all = root.getChild("all");
		this.mass = root.getChild("all").getChild("mass");
		this.tumor_0 = root.getChild("all").getChild("mass").getChild("tumor_0");
		this.tumor_1 = root.getChild("all").getChild("mass").getChild("tumor_1");
		this.tumor_2 = root.getChild("all").getChild("mass").getChild("tumor_2");
		this.tumor_3 = root.getChild("all").getChild("mass").getChild("tumor_3");
		this.tumor_4 = root.getChild("all").getChild("mass").getChild("tumor_4");
		this.whip_0 = root.getChild("all").getChild("mass").getChild("whip_0");
		this.whip_0_0 = root.getChild("all").getChild("mass").getChild("whip_0").getChild("whip_0_0");
		this.whip_0_1 = root.getChild("all").getChild("mass").getChild("whip_0").getChild("whip_0_0").getChild("whip_0_1");
		this.whip_0_2 = root.getChild("all").getChild("mass").getChild("whip_0").getChild("whip_0_0").getChild("whip_0_1").getChild("whip_0_2");
		this.whip_0_3 = root.getChild("all").getChild("mass").getChild("whip_0").getChild("whip_0_0").getChild("whip_0_1").getChild("whip_0_2").getChild("whip_0_3");
		this.whip_0_4 = root.getChild("all").getChild("mass").getChild("whip_0").getChild("whip_0_0").getChild("whip_0_1").getChild("whip_0_2").getChild("whip_0_3").getChild("whip_0_4");
		this.whip_1 = root.getChild("all").getChild("mass").getChild("whip_1");
		this.whip_1_0 = root.getChild("all").getChild("mass").getChild("whip_1").getChild("whip_1_0");
		this.whip_1_1 = root.getChild("all").getChild("mass").getChild("whip_1").getChild("whip_1_0").getChild("whip_1_1");
		this.whip_1_2 = root.getChild("all").getChild("mass").getChild("whip_1").getChild("whip_1_0").getChild("whip_1_1").getChild("whip_1_2");
		this.whip_1_3 = root.getChild("all").getChild("mass").getChild("whip_1").getChild("whip_1_0").getChild("whip_1_1").getChild("whip_1_2").getChild("whip_1_3");
		this.whip_1_4 = root.getChild("all").getChild("mass").getChild("whip_1").getChild("whip_1_0").getChild("whip_1_1").getChild("whip_1_2").getChild("whip_1_3").getChild("whip_1_4");
		this.whip_2 = root.getChild("all").getChild("mass").getChild("whip_2");
		this.whip_2_0 = root.getChild("all").getChild("mass").getChild("whip_2").getChild("whip_2_0");
		this.whip_2_1 = root.getChild("all").getChild("mass").getChild("whip_2").getChild("whip_2_0").getChild("whip_2_1");
		this.whip_2_2 = root.getChild("all").getChild("mass").getChild("whip_2").getChild("whip_2_0").getChild("whip_2_1").getChild("whip_2_2");
		this.whip_2_3 = root.getChild("all").getChild("mass").getChild("whip_2").getChild("whip_2_0").getChild("whip_2_1").getChild("whip_2_2").getChild("whip_2_3");
		this.whip_2_4 = root.getChild("all").getChild("mass").getChild("whip_2").getChild("whip_2_0").getChild("whip_2_1").getChild("whip_2_2").getChild("whip_2_3").getChild("whip_2_4");
		this.whip_3 = root.getChild("all").getChild("mass").getChild("whip_3");
		this.whip_3_0 = root.getChild("all").getChild("mass").getChild("whip_3").getChild("whip_3_0");
		this.whip_3_1 = root.getChild("all").getChild("mass").getChild("whip_3").getChild("whip_3_0").getChild("whip_3_1");
		this.whip_3_2 = root.getChild("all").getChild("mass").getChild("whip_3").getChild("whip_3_0").getChild("whip_3_1").getChild("whip_3_2");
		this.whip_3_3 = root.getChild("all").getChild("mass").getChild("whip_3").getChild("whip_3_0").getChild("whip_3_1").getChild("whip_3_2").getChild("whip_3_3");
		this.whip_3_4 = root.getChild("all").getChild("mass").getChild("whip_3").getChild("whip_3_0").getChild("whip_3_1").getChild("whip_3_2").getChild("whip_3_3").getChild("whip_3_4");
		this.shroud = root.getChild("all").getChild("shroud");
		this.veil_0 = root.getChild("all").getChild("shroud").getChild("veil_0");
		this.veil_1 = root.getChild("all").getChild("shroud").getChild("veil_1");
		this.veil_2 = root.getChild("all").getChild("shroud").getChild("veil_2");
		this.veil_3 = root.getChild("all").getChild("shroud").getChild("veil_3");
		this.veil_4 = root.getChild("all").getChild("shroud").getChild("veil_4");
		this.veil_5 = root.getChild("all").getChild("shroud").getChild("veil_5");
		this.veil_6 = root.getChild("all").getChild("shroud").getChild("veil_6");
		this.veil_7 = root.getChild("all").getChild("shroud").getChild("veil_7");
		this.tendril_0 = root.getChild("all").getChild("tendril_0");
		this.tendril_0_0 = root.getChild("all").getChild("tendril_0").getChild("tendril_0_0");
		this.tendril_0_1 = root.getChild("all").getChild("tendril_0").getChild("tendril_0_0").getChild("tendril_0_1");
		this.tendril_0_2 = root.getChild("all").getChild("tendril_0").getChild("tendril_0_0").getChild("tendril_0_1").getChild("tendril_0_2");
		this.tendril_0_3 = root.getChild("all").getChild("tendril_0").getChild("tendril_0_0").getChild("tendril_0_1").getChild("tendril_0_2").getChild("tendril_0_3");
		this.tendril_1 = root.getChild("all").getChild("tendril_1");
		this.tendril_1_0 = root.getChild("all").getChild("tendril_1").getChild("tendril_1_0");
		this.tendril_1_1 = root.getChild("all").getChild("tendril_1").getChild("tendril_1_0").getChild("tendril_1_1");
		this.tendril_1_2 = root.getChild("all").getChild("tendril_1").getChild("tendril_1_0").getChild("tendril_1_1").getChild("tendril_1_2");
		this.tendril_1_3 = root.getChild("all").getChild("tendril_1").getChild("tendril_1_0").getChild("tendril_1_1").getChild("tendril_1_2").getChild("tendril_1_3");
		this.tendril_2 = root.getChild("all").getChild("tendril_2");
		this.tendril_2_0 = root.getChild("all").getChild("tendril_2").getChild("tendril_2_0");
		this.tendril_2_1 = root.getChild("all").getChild("tendril_2").getChild("tendril_2_0").getChild("tendril_2_1");
		this.tendril_2_2 = root.getChild("all").getChild("tendril_2").getChild("tendril_2_0").getChild("tendril_2_1").getChild("tendril_2_2");
		this.tendril_2_3 = root.getChild("all").getChild("tendril_2").getChild("tendril_2_0").getChild("tendril_2_1").getChild("tendril_2_2").getChild("tendril_2_3");
		this.tendril_3 = root.getChild("all").getChild("tendril_3");
		this.tendril_3_0 = root.getChild("all").getChild("tendril_3").getChild("tendril_3_0");
		this.tendril_3_1 = root.getChild("all").getChild("tendril_3").getChild("tendril_3_0").getChild("tendril_3_1");
		this.tendril_3_2 = root.getChild("all").getChild("tendril_3").getChild("tendril_3_0").getChild("tendril_3_1").getChild("tendril_3_2");
		this.tendril_3_3 = root.getChild("all").getChild("tendril_3").getChild("tendril_3_0").getChild("tendril_3_1").getChild("tendril_3_2").getChild("tendril_3_3");
		this.tendril_4 = root.getChild("all").getChild("tendril_4");
		this.tendril_4_0 = root.getChild("all").getChild("tendril_4").getChild("tendril_4_0");
		this.tendril_4_1 = root.getChild("all").getChild("tendril_4").getChild("tendril_4_0").getChild("tendril_4_1");
		this.tendril_4_2 = root.getChild("all").getChild("tendril_4").getChild("tendril_4_0").getChild("tendril_4_1").getChild("tendril_4_2");
		this.tendril_4_3 = root.getChild("all").getChild("tendril_4").getChild("tendril_4_0").getChild("tendril_4_1").getChild("tendril_4_2").getChild("tendril_4_3");
		this.tendril_5 = root.getChild("all").getChild("tendril_5");
		this.tendril_5_0 = root.getChild("all").getChild("tendril_5").getChild("tendril_5_0");
		this.tendril_5_1 = root.getChild("all").getChild("tendril_5").getChild("tendril_5_0").getChild("tendril_5_1");
		this.tendril_5_2 = root.getChild("all").getChild("tendril_5").getChild("tendril_5_0").getChild("tendril_5_1").getChild("tendril_5_2");
		this.tendril_5_3 = root.getChild("all").getChild("tendril_5").getChild("tendril_5_0").getChild("tendril_5_1").getChild("tendril_5_2").getChild("tendril_5_3");
		this.tendril_6 = root.getChild("all").getChild("tendril_6");
		this.tendril_6_0 = root.getChild("all").getChild("tendril_6").getChild("tendril_6_0");
		this.tendril_6_1 = root.getChild("all").getChild("tendril_6").getChild("tendril_6_0").getChild("tendril_6_1");
		this.tendril_6_2 = root.getChild("all").getChild("tendril_6").getChild("tendril_6_0").getChild("tendril_6_1").getChild("tendril_6_2");
		this.tendril_6_3 = root.getChild("all").getChild("tendril_6").getChild("tendril_6_0").getChild("tendril_6_1").getChild("tendril_6_2").getChild("tendril_6_3");
		this.tendril_7 = root.getChild("all").getChild("tendril_7");
		this.tendril_7_0 = root.getChild("all").getChild("tendril_7").getChild("tendril_7_0");
		this.tendril_7_1 = root.getChild("all").getChild("tendril_7").getChild("tendril_7_0").getChild("tendril_7_1");
		this.tendril_7_2 = root.getChild("all").getChild("tendril_7").getChild("tendril_7_0").getChild("tendril_7_1").getChild("tendril_7_2");
		this.tendril_7_3 = root.getChild("all").getChild("tendril_7").getChild("tendril_7_0").getChild("tendril_7_1").getChild("tendril_7_2").getChild("tendril_7_3");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition all = partdefinition.addOrReplaceChild("all", CubeListBuilder.create(), PartPose.offset(0F, 24F, 0F));
		PartDefinition mass = all.addOrReplaceChild("mass", CubeListBuilder.create().texOffs(0, 0).addBox(-9F, -12F, -8F, 18F, 16F, 16F).texOffs(56, 32).addBox(-7F, -18F, -6F, 14F, 7F, 12F).texOffs(0, 55).addBox(-10.5F, -6F, -5F, 3F, 8F, 9F).texOffs(24, 55).addBox(7.5F, -8F, -4F, 3F, 9F, 8F).texOffs(100, 82).addBox(-5F, 3F, -9F, 10F, 4F, 3F).texOffs(46, 55).addBox(-4F, -21F, -4F, 8F, 4F, 8F), PartPose.offset(0F, -14F, 0F));
		PartDefinition tumor_0 = mass.addOrReplaceChild("tumor_0", CubeListBuilder.create().texOffs(78, 55).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F), PartPose.offset(8F, -14F, 0F));
		PartDefinition tumor_1 = mass.addOrReplaceChild("tumor_1", CubeListBuilder.create().texOffs(98, 55).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F), PartPose.offset(2.4721F, -8F, 6.6574F));
		PartDefinition tumor_2 = mass.addOrReplaceChild("tumor_2", CubeListBuilder.create().texOffs(0, 72).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F), PartPose.offset(-6.4721F, -14F, 4.1145F));
		PartDefinition tumor_3 = mass.addOrReplaceChild("tumor_3", CubeListBuilder.create().texOffs(20, 72).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F), PartPose.offset(-6.4721F, -8F, -4.1145F));
		PartDefinition tumor_4 = mass.addOrReplaceChild("tumor_4", CubeListBuilder.create().texOffs(40, 72).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F), PartPose.offset(2.4721F, -14F, -6.6574F));
		PartDefinition whip_0 = mass.addOrReplaceChild("whip_0", CubeListBuilder.create(), PartPose.offsetAndRotation(4.1267F, -17F, 2.8232F, 0F, -0.6F, -0.9F));
		PartDefinition whip_0_0 = whip_0.addOrReplaceChild("whip_0_0", CubeListBuilder.create().texOffs(0, 96).addBox(0F, -0.9F, -0.9F, 4.6F, 1.8F, 1.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_0_1 = whip_0_0.addOrReplaceChild("whip_0_1", CubeListBuilder.create().texOffs(14, 96).addBox(0F, -0.775F, -0.775F, 4.2F, 1.55F, 1.55F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_0_2 = whip_0_1.addOrReplaceChild("whip_0_2", CubeListBuilder.create().texOffs(28, 96).addBox(0F, -0.65F, -0.65F, 3.8F, 1.3F, 1.3F), PartPose.offsetAndRotation(3.6F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_0_3 = whip_0_2.addOrReplaceChild("whip_0_3", CubeListBuilder.create().texOffs(40, 96).addBox(0F, -0.525F, -0.525F, 3.4F, 1.05F, 1.05F), PartPose.offsetAndRotation(3.2F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_0_4 = whip_0_3.addOrReplaceChild("whip_0_4", CubeListBuilder.create().texOffs(64, 108).addBox(0F, -0.4F, -0.4F, 3F, 0.8F, 0.8F), PartPose.offsetAndRotation(2.8F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_1 = mass.addOrReplaceChild("whip_1", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.8232F, -17F, 4.1267F, 0F, -2.1708F, -0.9F));
		PartDefinition whip_1_0 = whip_1.addOrReplaceChild("whip_1_0", CubeListBuilder.create().texOffs(52, 96).addBox(0F, -0.9F, -0.9F, 4.6F, 1.8F, 1.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_1_1 = whip_1_0.addOrReplaceChild("whip_1_1", CubeListBuilder.create().texOffs(66, 96).addBox(0F, -0.775F, -0.775F, 4.2F, 1.55F, 1.55F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_1_2 = whip_1_1.addOrReplaceChild("whip_1_2", CubeListBuilder.create().texOffs(80, 96).addBox(0F, -0.65F, -0.65F, 3.8F, 1.3F, 1.3F), PartPose.offsetAndRotation(3.6F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_1_3 = whip_1_2.addOrReplaceChild("whip_1_3", CubeListBuilder.create().texOffs(92, 96).addBox(0F, -0.525F, -0.525F, 3.4F, 1.05F, 1.05F), PartPose.offsetAndRotation(3.2F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_1_4 = whip_1_3.addOrReplaceChild("whip_1_4", CubeListBuilder.create().texOffs(72, 108).addBox(0F, -0.4F, -0.4F, 3F, 0.8F, 0.8F), PartPose.offsetAndRotation(2.8F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_2 = mass.addOrReplaceChild("whip_2", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.1267F, -17F, -2.8232F, 0F, -3.7416F, -0.9F));
		PartDefinition whip_2_0 = whip_2.addOrReplaceChild("whip_2_0", CubeListBuilder.create().texOffs(104, 96).addBox(0F, -0.9F, -0.9F, 4.6F, 1.8F, 1.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_2_1 = whip_2_0.addOrReplaceChild("whip_2_1", CubeListBuilder.create().texOffs(0, 100).addBox(0F, -0.775F, -0.775F, 4.2F, 1.55F, 1.55F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_2_2 = whip_2_1.addOrReplaceChild("whip_2_2", CubeListBuilder.create().texOffs(14, 100).addBox(0F, -0.65F, -0.65F, 3.8F, 1.3F, 1.3F), PartPose.offsetAndRotation(3.6F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_2_3 = whip_2_2.addOrReplaceChild("whip_2_3", CubeListBuilder.create().texOffs(26, 100).addBox(0F, -0.525F, -0.525F, 3.4F, 1.05F, 1.05F), PartPose.offsetAndRotation(3.2F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_2_4 = whip_2_3.addOrReplaceChild("whip_2_4", CubeListBuilder.create().texOffs(80, 108).addBox(0F, -0.4F, -0.4F, 3F, 0.8F, 0.8F), PartPose.offsetAndRotation(2.8F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_3 = mass.addOrReplaceChild("whip_3", CubeListBuilder.create(), PartPose.offsetAndRotation(2.8232F, -17F, -4.1267F, 0F, -5.3124F, -0.9F));
		PartDefinition whip_3_0 = whip_3.addOrReplaceChild("whip_3_0", CubeListBuilder.create().texOffs(38, 100).addBox(0F, -0.9F, -0.9F, 4.6F, 1.8F, 1.8F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_3_1 = whip_3_0.addOrReplaceChild("whip_3_1", CubeListBuilder.create().texOffs(52, 100).addBox(0F, -0.775F, -0.775F, 4.2F, 1.55F, 1.55F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_3_2 = whip_3_1.addOrReplaceChild("whip_3_2", CubeListBuilder.create().texOffs(66, 100).addBox(0F, -0.65F, -0.65F, 3.8F, 1.3F, 1.3F), PartPose.offsetAndRotation(3.6F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_3_3 = whip_3_2.addOrReplaceChild("whip_3_3", CubeListBuilder.create().texOffs(78, 100).addBox(0F, -0.525F, -0.525F, 3.4F, 1.05F, 1.05F), PartPose.offsetAndRotation(3.2F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition whip_3_4 = whip_3_3.addOrReplaceChild("whip_3_4", CubeListBuilder.create().texOffs(88, 108).addBox(0F, -0.4F, -0.4F, 3F, 0.8F, 0.8F), PartPose.offsetAndRotation(2.8F, 0F, 0F, 0F, 0F, -0.15F));
		PartDefinition shroud = all.addOrReplaceChild("shroud", CubeListBuilder.create(), PartPose.offset(0F, -26F, 0F));
		PartDefinition veil_0 = shroud.addOrReplaceChild("veil_0", CubeListBuilder.create().texOffs(68, 0).addBox(-3F, 0F, 0F, 6F, 22F, 0F), PartPose.offsetAndRotation(9.5F, 0F, 0F, 0F, 1.5708F, 0F));
		PartDefinition veil_1 = shroud.addOrReplaceChild("veil_1", CubeListBuilder.create().texOffs(82, 0).addBox(-3F, 0F, 0F, 6F, 22F, 0F), PartPose.offsetAndRotation(6.7175F, 0F, 6.7175F, 0F, 0.7854F, 0F));
		PartDefinition veil_2 = shroud.addOrReplaceChild("veil_2", CubeListBuilder.create().texOffs(96, 0).addBox(-3F, 0F, 0F, 6F, 22F, 0F), PartPose.offset(0F, 0F, 9.5F));
		PartDefinition veil_3 = shroud.addOrReplaceChild("veil_3", CubeListBuilder.create().texOffs(110, 0).addBox(-3F, 0F, 0F, 6F, 22F, 0F), PartPose.offsetAndRotation(-6.7175F, 0F, 6.7175F, 0F, -0.7854F, 0F));
		PartDefinition veil_4 = shroud.addOrReplaceChild("veil_4", CubeListBuilder.create().texOffs(0, 32).addBox(-3F, 0F, 0F, 6F, 22F, 0F), PartPose.offsetAndRotation(-9.5F, 0F, 0F, 0F, -1.5708F, 0F));
		PartDefinition veil_5 = shroud.addOrReplaceChild("veil_5", CubeListBuilder.create().texOffs(14, 32).addBox(-3F, 0F, 0F, 6F, 22F, 0F), PartPose.offsetAndRotation(-6.7175F, 0F, -6.7175F, 0F, -2.3562F, 0F));
		PartDefinition veil_6 = shroud.addOrReplaceChild("veil_6", CubeListBuilder.create().texOffs(28, 32).addBox(-3F, 0F, 0F, 6F, 22F, 0F), PartPose.offsetAndRotation(0F, 0F, -9.5F, 0F, -3.1416F, 0F));
		PartDefinition veil_7 = shroud.addOrReplaceChild("veil_7", CubeListBuilder.create().texOffs(42, 32).addBox(-3F, 0F, 0F, 6F, 22F, 0F), PartPose.offsetAndRotation(6.7175F, 0F, -6.7175F, 0F, -3.927F, 0F));
		PartDefinition tendril_0 = all.addOrReplaceChild("tendril_0", CubeListBuilder.create(), PartPose.offsetAndRotation(6.8605F, -6F, 1.3907F, 0F, -0.2F, 0F));
		PartDefinition tendril_0_0 = tendril_0.addOrReplaceChild("tendril_0_0", CubeListBuilder.create().texOffs(60, 72).addBox(0F, -1.6F, -1.6F, 5.5F, 3.2F, 3.2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
		PartDefinition tendril_0_1 = tendril_0_0.addOrReplaceChild("tendril_0_1", CubeListBuilder.create().texOffs(0, 90).addBox(0F, -1.3F, -1.3F, 4.9F, 2.6F, 2.6F), PartPose.offsetAndRotation(4.6F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_0_2 = tendril_0_1.addOrReplaceChild("tendril_0_2", CubeListBuilder.create().texOffs(90, 100).addBox(0F, -1F, -1F, 4.3F, 2F, 2F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_0_3 = tendril_0_2.addOrReplaceChild("tendril_0_3", CubeListBuilder.create().texOffs(104, 100).addBox(0F, -0.7F, -0.7F, 3.7F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_1 = all.addOrReplaceChild("tendril_1", CubeListBuilder.create(), PartPose.offsetAndRotation(3.8677F, -6F, 5.8344F, 0F, -0.9854F, 0F));
		PartDefinition tendril_1_0 = tendril_1.addOrReplaceChild("tendril_1_0", CubeListBuilder.create().texOffs(80, 72).addBox(0F, -1.6F, -1.6F, 5.5F, 3.2F, 3.2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
		PartDefinition tendril_1_1 = tendril_1_0.addOrReplaceChild("tendril_1_1", CubeListBuilder.create().texOffs(16, 90).addBox(0F, -1.3F, -1.3F, 4.9F, 2.6F, 2.6F), PartPose.offsetAndRotation(4.6F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_1_2 = tendril_1_1.addOrReplaceChild("tendril_1_2", CubeListBuilder.create().texOffs(0, 104).addBox(0F, -1F, -1F, 4.3F, 2F, 2F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_1_3 = tendril_1_2.addOrReplaceChild("tendril_1_3", CubeListBuilder.create().texOffs(14, 104).addBox(0F, -0.7F, -0.7F, 3.7F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_2 = all.addOrReplaceChild("tendril_2", CubeListBuilder.create(), PartPose.offsetAndRotation(-1.3907F, -6F, 6.8605F, 0F, -1.7708F, 0F));
		PartDefinition tendril_2_0 = tendril_2.addOrReplaceChild("tendril_2_0", CubeListBuilder.create().texOffs(100, 72).addBox(0F, -1.6F, -1.6F, 5.5F, 3.2F, 3.2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
		PartDefinition tendril_2_1 = tendril_2_0.addOrReplaceChild("tendril_2_1", CubeListBuilder.create().texOffs(32, 90).addBox(0F, -1.3F, -1.3F, 4.9F, 2.6F, 2.6F), PartPose.offsetAndRotation(4.6F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_2_2 = tendril_2_1.addOrReplaceChild("tendril_2_2", CubeListBuilder.create().texOffs(26, 104).addBox(0F, -1F, -1F, 4.3F, 2F, 2F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_2_3 = tendril_2_2.addOrReplaceChild("tendril_2_3", CubeListBuilder.create().texOffs(40, 104).addBox(0F, -0.7F, -0.7F, 3.7F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_3 = all.addOrReplaceChild("tendril_3", CubeListBuilder.create(), PartPose.offsetAndRotation(-5.8344F, -6F, 3.8677F, 0F, -2.5562F, 0F));
		PartDefinition tendril_3_0 = tendril_3.addOrReplaceChild("tendril_3_0", CubeListBuilder.create().texOffs(0, 82).addBox(0F, -1.6F, -1.6F, 5.5F, 3.2F, 3.2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
		PartDefinition tendril_3_1 = tendril_3_0.addOrReplaceChild("tendril_3_1", CubeListBuilder.create().texOffs(48, 90).addBox(0F, -1.3F, -1.3F, 4.9F, 2.6F, 2.6F), PartPose.offsetAndRotation(4.6F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_3_2 = tendril_3_1.addOrReplaceChild("tendril_3_2", CubeListBuilder.create().texOffs(52, 104).addBox(0F, -1F, -1F, 4.3F, 2F, 2F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_3_3 = tendril_3_2.addOrReplaceChild("tendril_3_3", CubeListBuilder.create().texOffs(66, 104).addBox(0F, -0.7F, -0.7F, 3.7F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_4 = all.addOrReplaceChild("tendril_4", CubeListBuilder.create(), PartPose.offsetAndRotation(-6.8605F, -6F, -1.3907F, 0F, -3.3416F, 0F));
		PartDefinition tendril_4_0 = tendril_4.addOrReplaceChild("tendril_4_0", CubeListBuilder.create().texOffs(20, 82).addBox(0F, -1.6F, -1.6F, 5.5F, 3.2F, 3.2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
		PartDefinition tendril_4_1 = tendril_4_0.addOrReplaceChild("tendril_4_1", CubeListBuilder.create().texOffs(64, 90).addBox(0F, -1.3F, -1.3F, 4.9F, 2.6F, 2.6F), PartPose.offsetAndRotation(4.6F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_4_2 = tendril_4_1.addOrReplaceChild("tendril_4_2", CubeListBuilder.create().texOffs(78, 104).addBox(0F, -1F, -1F, 4.3F, 2F, 2F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_4_3 = tendril_4_2.addOrReplaceChild("tendril_4_3", CubeListBuilder.create().texOffs(92, 104).addBox(0F, -0.7F, -0.7F, 3.7F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_5 = all.addOrReplaceChild("tendril_5", CubeListBuilder.create(), PartPose.offsetAndRotation(-3.8677F, -6F, -5.8344F, 0F, -4.127F, 0F));
		PartDefinition tendril_5_0 = tendril_5.addOrReplaceChild("tendril_5_0", CubeListBuilder.create().texOffs(40, 82).addBox(0F, -1.6F, -1.6F, 5.5F, 3.2F, 3.2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
		PartDefinition tendril_5_1 = tendril_5_0.addOrReplaceChild("tendril_5_1", CubeListBuilder.create().texOffs(80, 90).addBox(0F, -1.3F, -1.3F, 4.9F, 2.6F, 2.6F), PartPose.offsetAndRotation(4.6F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_5_2 = tendril_5_1.addOrReplaceChild("tendril_5_2", CubeListBuilder.create().texOffs(104, 104).addBox(0F, -1F, -1F, 4.3F, 2F, 2F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_5_3 = tendril_5_2.addOrReplaceChild("tendril_5_3", CubeListBuilder.create().texOffs(0, 108).addBox(0F, -0.7F, -0.7F, 3.7F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_6 = all.addOrReplaceChild("tendril_6", CubeListBuilder.create(), PartPose.offsetAndRotation(1.3907F, -6F, -6.8605F, 0F, -4.9124F, 0F));
		PartDefinition tendril_6_0 = tendril_6.addOrReplaceChild("tendril_6_0", CubeListBuilder.create().texOffs(60, 82).addBox(0F, -1.6F, -1.6F, 5.5F, 3.2F, 3.2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
		PartDefinition tendril_6_1 = tendril_6_0.addOrReplaceChild("tendril_6_1", CubeListBuilder.create().texOffs(96, 90).addBox(0F, -1.3F, -1.3F, 4.9F, 2.6F, 2.6F), PartPose.offsetAndRotation(4.6F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_6_2 = tendril_6_1.addOrReplaceChild("tendril_6_2", CubeListBuilder.create().texOffs(12, 108).addBox(0F, -1F, -1F, 4.3F, 2F, 2F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_6_3 = tendril_6_2.addOrReplaceChild("tendril_6_3", CubeListBuilder.create().texOffs(26, 108).addBox(0F, -0.7F, -0.7F, 3.7F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_7 = all.addOrReplaceChild("tendril_7", CubeListBuilder.create(), PartPose.offsetAndRotation(5.8344F, -6F, -3.8677F, 0F, -5.6978F, 0F));
		PartDefinition tendril_7_0 = tendril_7.addOrReplaceChild("tendril_7_0", CubeListBuilder.create().texOffs(80, 82).addBox(0F, -1.6F, -1.6F, 5.5F, 3.2F, 3.2F), PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
		PartDefinition tendril_7_1 = tendril_7_0.addOrReplaceChild("tendril_7_1", CubeListBuilder.create().texOffs(112, 90).addBox(0F, -1.3F, -1.3F, 4.9F, 2.6F, 2.6F), PartPose.offsetAndRotation(4.6F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_7_2 = tendril_7_1.addOrReplaceChild("tendril_7_2", CubeListBuilder.create().texOffs(38, 108).addBox(0F, -1F, -1F, 4.3F, 2F, 2F), PartPose.offsetAndRotation(4F, 0F, 0F, 0F, 0F, 0.1F));
		PartDefinition tendril_7_3 = tendril_7_2.addOrReplaceChild("tendril_7_3", CubeListBuilder.create().texOffs(52, 108).addBox(0F, -0.7F, -0.7F, 3.7F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.4F, 0F, 0F, 0F, 0F, 0.1F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		float t = age * 0.08F;
		all.y += Mth.sin(t * 1.3F) * 0.6F;
		mass.xScale = 1.0F + Mth.sin(t * 2.1F) * 0.04F;
		mass.zScale = 1.0F + Mth.cos(t * 1.7F) * 0.04F;
		mass.yScale = 1.0F + Mth.sin(t * 1.9F + 1F) * 0.03F;
		mass.yRot = Mth.sin(t * 0.5F) * 0.12F;
		for (int k = 0; k < 5; k++) {
			ModelPart tumor = mass.getChild("tumor_" + k);
			float p = 1.0F + Mth.sin(t * 3F + k * 1.4F) * 0.15F;
			tumor.xScale = p;
			tumor.yScale = p;
			tumor.zScale = p;
		}
		for (int k = 0; k < 8; k++) {
			ModelPart veil = shroud.getChild("veil_" + k);
			veil.xRot = 0.15F + Mth.sin(t * 1.6F + k) * 0.18F;
			ModelPart seg = all.getChild("tendril_" + k);
			for (int s = 0; s < 4; s++) {
				seg = seg.getChild("tendril_" + k + "_" + s);
				seg.zRot += Mth.sin(t * 2.4F - s * 0.8F + k * 0.9F) * 0.22F + limbSwingAmount * Mth.sin(limbSwing * 0.6F + k) * 0.3F;
				seg.yRot += Mth.cos(t * 1.8F - s * 0.7F + k) * 0.15F;
			}
		}
		for (int k = 0; k < 4; k++) {
			ModelPart seg = mass.getChild("whip_" + k);
			for (int s = 0; s < 5; s++) {
				seg = seg.getChild("whip_" + k + "_" + s);
				seg.zRot += Mth.sin(t * 3.1F - s * 0.9F + k * 1.7F) * 0.3F;
				seg.yRot += Mth.cos(t * 2.3F - s * 0.6F + k) * 0.25F;
			}
		}
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
