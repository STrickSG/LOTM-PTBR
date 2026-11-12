package de.jakob.lotm.entity.client.ability_entities.death_pathway.underworld_gate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.death_pathway.UnderworldGateEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class UnderworldGateModel<T extends UnderworldGateEntity> extends EntityModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "underworld_gate"), "main");

	public static final int OPEN_START = 17;
	public static final int OPEN_END = 33;
	public static final int TENTACLE_START = 26;

	private final ModelPart root;
	public final ModelPart plinth;
	public final ModelPart pillar_l;
	public final ModelPart pillar_l_flame;
	public final ModelPart pillar_r;
	public final ModelPart pillar_r_flame;
	public final ModelPart arch;
	public final ModelPart crest;
	public final ModelPart abyss;
	public final ModelPart door_l;
	public final ModelPart door_r;
	public final ModelPart tentacles;
	public final ModelPart t0_0;
	public final ModelPart t0_1;
	public final ModelPart t0_2;
	public final ModelPart t0_3;
	public final ModelPart t0_4;
	public final ModelPart t0_5;
	public final ModelPart t0_6;
	public final ModelPart t1_0;
	public final ModelPart t1_1;
	public final ModelPart t1_2;
	public final ModelPart t1_3;
	public final ModelPart t1_4;
	public final ModelPart t1_5;
	public final ModelPart t1_6;
	public final ModelPart t2_0;
	public final ModelPart t2_1;
	public final ModelPart t2_2;
	public final ModelPart t2_3;
	public final ModelPart t2_4;
	public final ModelPart t2_5;
	public final ModelPart t2_6;
	public final ModelPart t3_0;
	public final ModelPart t3_1;
	public final ModelPart t3_2;
	public final ModelPart t3_3;
	public final ModelPart t3_4;
	public final ModelPart t3_5;
	public final ModelPart t3_6;
	public final ModelPart t4_0;
	public final ModelPart t4_1;
	public final ModelPart t4_2;
	public final ModelPart t4_3;
	public final ModelPart t4_4;
	public final ModelPart t4_5;
	public final ModelPart t4_6;
	public final ModelPart t5_0;
	public final ModelPart t5_1;
	public final ModelPart t5_2;
	public final ModelPart t5_3;
	public final ModelPart t5_4;
	public final ModelPart t5_5;
	public final ModelPart t5_6;
	public final ModelPart t6_0;
	public final ModelPart t6_1;
	public final ModelPart t6_2;
	public final ModelPart t6_3;
	public final ModelPart t6_4;
	public final ModelPart t6_5;
	public final ModelPart t6_6;
	private final ModelPart[][] segments;
	private final float[][] baseX;
	private final float[][] baseY;

	public UnderworldGateModel(ModelPart root) {
		this.root = root;
		this.plinth = root.getChild("plinth");
		this.pillar_l = root.getChild("pillar_l");
		this.pillar_l_flame = root.getChild("pillar_l").getChild("pillar_l_flame");
		this.pillar_r = root.getChild("pillar_r");
		this.pillar_r_flame = root.getChild("pillar_r").getChild("pillar_r_flame");
		this.arch = root.getChild("arch");
		this.crest = root.getChild("arch").getChild("crest");
		this.abyss = root.getChild("abyss");
		this.door_l = root.getChild("door_l");
		this.door_r = root.getChild("door_r");
		this.tentacles = root.getChild("tentacles");
		this.t0_0 = root.getChild("tentacles").getChild("t0_0");
		this.t0_1 = root.getChild("tentacles").getChild("t0_0").getChild("t0_1");
		this.t0_2 = root.getChild("tentacles").getChild("t0_0").getChild("t0_1").getChild("t0_2");
		this.t0_3 = root.getChild("tentacles").getChild("t0_0").getChild("t0_1").getChild("t0_2").getChild("t0_3");
		this.t0_4 = root.getChild("tentacles").getChild("t0_0").getChild("t0_1").getChild("t0_2").getChild("t0_3").getChild("t0_4");
		this.t0_5 = root.getChild("tentacles").getChild("t0_0").getChild("t0_1").getChild("t0_2").getChild("t0_3").getChild("t0_4").getChild("t0_5");
		this.t0_6 = root.getChild("tentacles").getChild("t0_0").getChild("t0_1").getChild("t0_2").getChild("t0_3").getChild("t0_4").getChild("t0_5").getChild("t0_6");
		this.t1_0 = root.getChild("tentacles").getChild("t1_0");
		this.t1_1 = root.getChild("tentacles").getChild("t1_0").getChild("t1_1");
		this.t1_2 = root.getChild("tentacles").getChild("t1_0").getChild("t1_1").getChild("t1_2");
		this.t1_3 = root.getChild("tentacles").getChild("t1_0").getChild("t1_1").getChild("t1_2").getChild("t1_3");
		this.t1_4 = root.getChild("tentacles").getChild("t1_0").getChild("t1_1").getChild("t1_2").getChild("t1_3").getChild("t1_4");
		this.t1_5 = root.getChild("tentacles").getChild("t1_0").getChild("t1_1").getChild("t1_2").getChild("t1_3").getChild("t1_4").getChild("t1_5");
		this.t1_6 = root.getChild("tentacles").getChild("t1_0").getChild("t1_1").getChild("t1_2").getChild("t1_3").getChild("t1_4").getChild("t1_5").getChild("t1_6");
		this.t2_0 = root.getChild("tentacles").getChild("t2_0");
		this.t2_1 = root.getChild("tentacles").getChild("t2_0").getChild("t2_1");
		this.t2_2 = root.getChild("tentacles").getChild("t2_0").getChild("t2_1").getChild("t2_2");
		this.t2_3 = root.getChild("tentacles").getChild("t2_0").getChild("t2_1").getChild("t2_2").getChild("t2_3");
		this.t2_4 = root.getChild("tentacles").getChild("t2_0").getChild("t2_1").getChild("t2_2").getChild("t2_3").getChild("t2_4");
		this.t2_5 = root.getChild("tentacles").getChild("t2_0").getChild("t2_1").getChild("t2_2").getChild("t2_3").getChild("t2_4").getChild("t2_5");
		this.t2_6 = root.getChild("tentacles").getChild("t2_0").getChild("t2_1").getChild("t2_2").getChild("t2_3").getChild("t2_4").getChild("t2_5").getChild("t2_6");
		this.t3_0 = root.getChild("tentacles").getChild("t3_0");
		this.t3_1 = root.getChild("tentacles").getChild("t3_0").getChild("t3_1");
		this.t3_2 = root.getChild("tentacles").getChild("t3_0").getChild("t3_1").getChild("t3_2");
		this.t3_3 = root.getChild("tentacles").getChild("t3_0").getChild("t3_1").getChild("t3_2").getChild("t3_3");
		this.t3_4 = root.getChild("tentacles").getChild("t3_0").getChild("t3_1").getChild("t3_2").getChild("t3_3").getChild("t3_4");
		this.t3_5 = root.getChild("tentacles").getChild("t3_0").getChild("t3_1").getChild("t3_2").getChild("t3_3").getChild("t3_4").getChild("t3_5");
		this.t3_6 = root.getChild("tentacles").getChild("t3_0").getChild("t3_1").getChild("t3_2").getChild("t3_3").getChild("t3_4").getChild("t3_5").getChild("t3_6");
		this.t4_0 = root.getChild("tentacles").getChild("t4_0");
		this.t4_1 = root.getChild("tentacles").getChild("t4_0").getChild("t4_1");
		this.t4_2 = root.getChild("tentacles").getChild("t4_0").getChild("t4_1").getChild("t4_2");
		this.t4_3 = root.getChild("tentacles").getChild("t4_0").getChild("t4_1").getChild("t4_2").getChild("t4_3");
		this.t4_4 = root.getChild("tentacles").getChild("t4_0").getChild("t4_1").getChild("t4_2").getChild("t4_3").getChild("t4_4");
		this.t4_5 = root.getChild("tentacles").getChild("t4_0").getChild("t4_1").getChild("t4_2").getChild("t4_3").getChild("t4_4").getChild("t4_5");
		this.t4_6 = root.getChild("tentacles").getChild("t4_0").getChild("t4_1").getChild("t4_2").getChild("t4_3").getChild("t4_4").getChild("t4_5").getChild("t4_6");
		this.t5_0 = root.getChild("tentacles").getChild("t5_0");
		this.t5_1 = root.getChild("tentacles").getChild("t5_0").getChild("t5_1");
		this.t5_2 = root.getChild("tentacles").getChild("t5_0").getChild("t5_1").getChild("t5_2");
		this.t5_3 = root.getChild("tentacles").getChild("t5_0").getChild("t5_1").getChild("t5_2").getChild("t5_3");
		this.t5_4 = root.getChild("tentacles").getChild("t5_0").getChild("t5_1").getChild("t5_2").getChild("t5_3").getChild("t5_4");
		this.t5_5 = root.getChild("tentacles").getChild("t5_0").getChild("t5_1").getChild("t5_2").getChild("t5_3").getChild("t5_4").getChild("t5_5");
		this.t5_6 = root.getChild("tentacles").getChild("t5_0").getChild("t5_1").getChild("t5_2").getChild("t5_3").getChild("t5_4").getChild("t5_5").getChild("t5_6");
		this.t6_0 = root.getChild("tentacles").getChild("t6_0");
		this.t6_1 = root.getChild("tentacles").getChild("t6_0").getChild("t6_1");
		this.t6_2 = root.getChild("tentacles").getChild("t6_0").getChild("t6_1").getChild("t6_2");
		this.t6_3 = root.getChild("tentacles").getChild("t6_0").getChild("t6_1").getChild("t6_2").getChild("t6_3");
		this.t6_4 = root.getChild("tentacles").getChild("t6_0").getChild("t6_1").getChild("t6_2").getChild("t6_3").getChild("t6_4");
		this.t6_5 = root.getChild("tentacles").getChild("t6_0").getChild("t6_1").getChild("t6_2").getChild("t6_3").getChild("t6_4").getChild("t6_5");
		this.t6_6 = root.getChild("tentacles").getChild("t6_0").getChild("t6_1").getChild("t6_2").getChild("t6_3").getChild("t6_4").getChild("t6_5").getChild("t6_6");
		this.segments = new ModelPart[][]{{t0_0, t0_1, t0_2, t0_3, t0_4, t0_5, t0_6}, {t1_0, t1_1, t1_2, t1_3, t1_4, t1_5, t1_6}, {t2_0, t2_1, t2_2, t2_3, t2_4, t2_5, t2_6}, {t3_0, t3_1, t3_2, t3_3, t3_4, t3_5, t3_6}, {t4_0, t4_1, t4_2, t4_3, t4_4, t4_5, t4_6}, {t5_0, t5_1, t5_2, t5_3, t5_4, t5_5, t5_6}, {t6_0, t6_1, t6_2, t6_3, t6_4, t6_5, t6_6}};
		this.baseX = new float[segments.length][];
		this.baseY = new float[segments.length][];
		for (int i = 0; i < segments.length; i++) {
			baseX[i] = new float[segments[i].length];
			baseY[i] = new float[segments[i].length];
			for (int j = 0; j < segments[i].length; j++) {
				baseX[i][j] = segments[i][j].xRot;
				baseY[i][j] = segments[i][j].yRot;
			}
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition plinth = partdefinition.addOrReplaceChild("plinth", CubeListBuilder.create().texOffs(0, 96).addBox(-48F, -3F, -15F, 96F, 3F, 30F).texOffs(0, 289).addBox(-42F, -5F, -11F, 84F, 2F, 22F).texOffs(0, 462).addBox(-26F, -6F, -12F, 52F, 1F, 6F), PartPose.offset(0F, 0F, 0F));
		PartDefinition pillar_l = partdefinition.addOrReplaceChild("pillar_l", CubeListBuilder.create().texOffs(0, 129).addBox(-40F, -13F, -10F, 16F, 8F, 20F).texOffs(0, 313).addBox(-41F, -15F, -11F, 18F, 2F, 22F).texOffs(0, 0).addBox(-38F, -54F, -8F, 12F, 39F, 16F).texOffs(146, 55).addBox(-34F, -51F, -9F, 4F, 33F, 1F).texOffs(224, 0).addBox(-39F, -54F, -9F, 2F, 39F, 2F).texOffs(232, 0).addBox(-27F, -54F, -9F, 2F, 39F, 2F).texOffs(240, 0).addBox(-39F, -54F, 7F, 2F, 39F, 2F).texOffs(248, 0).addBox(-27F, -54F, 7F, 2F, 39F, 2F).texOffs(0, 337).addBox(-39F, -48F, -9F, 14F, 2F, 18F, new CubeDeformation(0.05F)).texOffs(64, 337).addBox(-39F, -39F, -9F, 14F, 2F, 18F, new CubeDeformation(0.05F)).texOffs(128, 337).addBox(-39F, -30F, -9F, 14F, 2F, 18F, new CubeDeformation(0.05F)).texOffs(192, 337).addBox(-39F, -21F, -9F, 14F, 2F, 18F, new CubeDeformation(0.05F)).texOffs(0, 238).addBox(-40F, -60F, -10F, 16F, 6F, 20F).texOffs(144, 238).addBox(-41F, -63F, -11F, 18F, 3F, 22F).texOffs(0, 377).addBox(-36F, -62F, -14F, 8F, 8F, 6F).texOffs(54, 453).addBox(-35F, -55F, -13F, 6F, 3F, 5F).texOffs(160, 313).addBox(-36F, -73F, -6F, 8F, 10F, 12F).texOffs(0, 418).addBox(-35F, -75F, -5F, 6F, 2F, 10F).texOffs(28, 377).addBox(-34F, -83F, -3F, 4F, 8F, 6F).texOffs(96, 442).addBox(-33F, -88F, -2F, 2F, 5F, 4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition pillar_l_flame = pillar_l.addOrReplaceChild("pillar_l_flame", CubeListBuilder.create().texOffs(108, 442).addBox(-1.5F, -6F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.2F)), PartPose.offset(-32F, -90F, 0F));
		PartDefinition pillar_r = partdefinition.addOrReplaceChild("pillar_r", CubeListBuilder.create().texOffs(72, 129).addBox(24F, -13F, -10F, 16F, 8F, 20F).texOffs(80, 313).addBox(23F, -15F, -11F, 18F, 2F, 22F).texOffs(56, 0).addBox(26F, -54F, -8F, 12F, 39F, 16F).texOffs(156, 55).addBox(30F, -51F, -9F, 4F, 33F, 1F).texOffs(0, 55).addBox(37F, -54F, -9F, 2F, 39F, 2F).texOffs(8, 55).addBox(25F, -54F, -9F, 2F, 39F, 2F).texOffs(16, 55).addBox(37F, -54F, 7F, 2F, 39F, 2F).texOffs(24, 55).addBox(25F, -54F, 7F, 2F, 39F, 2F).texOffs(0, 357).addBox(25F, -48F, -9F, 14F, 2F, 18F, new CubeDeformation(0.05F)).texOffs(64, 357).addBox(25F, -39F, -9F, 14F, 2F, 18F, new CubeDeformation(0.05F)).texOffs(128, 357).addBox(25F, -30F, -9F, 14F, 2F, 18F, new CubeDeformation(0.05F)).texOffs(192, 357).addBox(25F, -21F, -9F, 14F, 2F, 18F, new CubeDeformation(0.05F)).texOffs(72, 238).addBox(24F, -60F, -10F, 16F, 6F, 20F).texOffs(0, 264).addBox(23F, -63F, -11F, 18F, 3F, 22F).texOffs(48, 377).addBox(28F, -62F, -14F, 8F, 8F, 6F).texOffs(76, 453).addBox(29F, -55F, -13F, 6F, 3F, 5F).texOffs(200, 313).addBox(28F, -73F, -6F, 8F, 10F, 12F).texOffs(32, 418).addBox(29F, -75F, -5F, 6F, 2F, 10F).texOffs(76, 377).addBox(30F, -83F, -3F, 4F, 8F, 6F).texOffs(120, 442).addBox(31F, -88F, -2F, 2F, 5F, 4F), PartPose.offset(0F, 0F, 0F));
		PartDefinition pillar_r_flame = pillar_r.addOrReplaceChild("pillar_r_flame", CubeListBuilder.create().texOffs(132, 442).addBox(-1.5F, -6F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.2F)), PartPose.offset(32F, -90F, 0F));
		PartDefinition arch = partdefinition.addOrReplaceChild("arch", CubeListBuilder.create().texOffs(166, 55).addBox(-5F, -84F, -10F, 10F, 14F, 20F).texOffs(66, 442).addBox(-3F, -82F, -11F, 6F, 9F, 1F), PartPose.offset(0F, 0F, 0F));
		PartDefinition voussoir_l0 = arch.addOrReplaceChild("voussoir_l0", CubeListBuilder.create().texOffs(144, 129).addBox(-36.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(24, 430).addBox(-28.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(2.08F, -44F, 0F, 0F, 0F, 0.1067F));
		PartDefinition voussoir_l1 = arch.addOrReplaceChild("voussoir_l1", CubeListBuilder.create().texOffs(198, 129).addBox(-36.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(32, 430).addBox(-28.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(2.08F, -44F, 0F, 0F, 0F, 0.3201F));
		PartDefinition voussoir_l2 = arch.addOrReplaceChild("voussoir_l2", CubeListBuilder.create().texOffs(0, 157).addBox(-36.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(40, 430).addBox(-28.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(2.08F, -44F, 0F, 0F, 0F, 0.5335F));
		PartDefinition voussoir_l3 = arch.addOrReplaceChild("voussoir_l3", CubeListBuilder.create().texOffs(54, 157).addBox(-36.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(48, 430).addBox(-28.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(2.08F, -44F, 0F, 0F, 0F, 0.747F));
		PartDefinition voussoir_l4 = arch.addOrReplaceChild("voussoir_l4", CubeListBuilder.create().texOffs(108, 157).addBox(-36.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(56, 430).addBox(-28.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(2.08F, -44F, 0F, 0F, 0F, 0.9604F));
		PartDefinition voussoir_l5 = arch.addOrReplaceChild("voussoir_l5", CubeListBuilder.create().texOffs(162, 157).addBox(-36.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(64, 430).addBox(-28.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(2.08F, -44F, 0F, 0F, 0F, 1.1738F));
		PartDefinition voussoir_l6 = arch.addOrReplaceChild("voussoir_l6", CubeListBuilder.create().texOffs(0, 184).addBox(-36.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(72, 430).addBox(-28.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(2.08F, -44F, 0F, 0F, 0F, 1.3872F));
		PartDefinition voussoir_r0 = arch.addOrReplaceChild("voussoir_r0", CubeListBuilder.create().texOffs(54, 184).addBox(27.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(80, 430).addBox(27.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(-2.08F, -44F, 0F, 0F, 0F, -0.1067F));
		PartDefinition voussoir_r1 = arch.addOrReplaceChild("voussoir_r1", CubeListBuilder.create().texOffs(108, 184).addBox(27.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(88, 430).addBox(27.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(-2.08F, -44F, 0F, 0F, 0F, -0.3201F));
		PartDefinition voussoir_r2 = arch.addOrReplaceChild("voussoir_r2", CubeListBuilder.create().texOffs(162, 184).addBox(27.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(96, 430).addBox(27.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(-2.08F, -44F, 0F, 0F, 0F, -0.5335F));
		PartDefinition voussoir_r3 = arch.addOrReplaceChild("voussoir_r3", CubeListBuilder.create().texOffs(0, 211).addBox(27.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(104, 430).addBox(27.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(-2.08F, -44F, 0F, 0F, 0F, -0.747F));
		PartDefinition voussoir_r4 = arch.addOrReplaceChild("voussoir_r4", CubeListBuilder.create().texOffs(54, 211).addBox(27.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(112, 430).addBox(27.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(-2.08F, -44F, 0F, 0F, 0F, -0.9604F));
		PartDefinition voussoir_r5 = arch.addOrReplaceChild("voussoir_r5", CubeListBuilder.create().texOffs(108, 211).addBox(27.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(120, 430).addBox(27.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(-2.08F, -44F, 0F, 0F, 0F, -1.1738F));
		PartDefinition voussoir_r6 = arch.addOrReplaceChild("voussoir_r6", CubeListBuilder.create().texOffs(162, 211).addBox(27.08F, -4.5F, -9F, 9F, 9F, 18F).texOffs(128, 430).addBox(27.08F, -4.5F, -10F, 2F, 9F, 2F), PartPose.offsetAndRotation(-2.08F, -44F, 0F, 0F, 0F, -1.3872F));
		PartDefinition crest = arch.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(80, 264).addBox(-7F, -12F, -8F, 14F, 12F, 13F).texOffs(96, 377).addBox(-5F, -2F, -9F, 10F, 4F, 10F), PartPose.offset(0F, -84F, -3F));
		PartDefinition horn_l0 = crest.addOrReplaceChild("horn_l0", CubeListBuilder.create().texOffs(84, 391).addBox(-2.5F, -8F, -2.5F, 5F, 8F, 5F), PartPose.offsetAndRotation(6F, -9F, -2F, 0F, 0F, 1.15F));
		PartDefinition horn_l1 = horn_l0.addOrReplaceChild("horn_l1", CubeListBuilder.create().texOffs(64, 418).addBox(-2F, -8F, -2F, 4F, 8F, 4F), PartPose.offsetAndRotation(0F, -8F, 0F, 0.12F, 0F, -0.42F));
		PartDefinition horn_l2 = horn_l1.addOrReplaceChild("horn_l2", CubeListBuilder.create().texOffs(136, 430).addBox(-1.5F, -8F, -1.5F, 3F, 8F, 3F), PartPose.offsetAndRotation(0F, -8F, 0F, 0.12F, 0F, -0.42F));
		PartDefinition horn_l3 = horn_l2.addOrReplaceChild("horn_l3", CubeListBuilder.create().texOffs(80, 442).addBox(-1F, -8F, -1F, 2F, 8F, 2F), PartPose.offsetAndRotation(0F, -8F, 0F, 0.12F, 0F, -0.42F));
		PartDefinition horn_l4 = horn_l3.addOrReplaceChild("horn_l4", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, -8F, 0F, 0.12F, 0F, -0.42F));
		PartDefinition horn_r0 = crest.addOrReplaceChild("horn_r0", CubeListBuilder.create().texOffs(104, 391).addBox(-2.5F, -8F, -2.5F, 5F, 8F, 5F), PartPose.offsetAndRotation(-6F, -9F, -2F, 0F, 0F, -1.15F));
		PartDefinition horn_r1 = horn_r0.addOrReplaceChild("horn_r1", CubeListBuilder.create().texOffs(80, 418).addBox(-2F, -8F, -2F, 4F, 8F, 4F), PartPose.offsetAndRotation(0F, -8F, 0F, 0.12F, 0F, 0.42F));
		PartDefinition horn_r2 = horn_r1.addOrReplaceChild("horn_r2", CubeListBuilder.create().texOffs(148, 430).addBox(-1.5F, -8F, -1.5F, 3F, 8F, 3F), PartPose.offsetAndRotation(0F, -8F, 0F, 0.12F, 0F, 0.42F));
		PartDefinition horn_r3 = horn_r2.addOrReplaceChild("horn_r3", CubeListBuilder.create().texOffs(88, 442).addBox(-1F, -8F, -1F, 2F, 8F, 2F), PartPose.offsetAndRotation(0F, -8F, 0F, 0.12F, 0F, 0.42F));
		PartDefinition horn_r4 = horn_r3.addOrReplaceChild("horn_r4", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, -8F, 0F, 0.12F, 0F, 0.42F));
		PartDefinition abyss = partdefinition.addOrReplaceChild("abyss", CubeListBuilder.create().texOffs(32, 55).addBox(-25F, -44F, 3F, 50F, 39F, 1F).texOffs(0, 483).addBox(-25F, -48F, 3F, 50F, 4F, 1F).texOffs(102, 483).addBox(-24F, -52F, 3F, 48F, 4F, 1F).texOffs(0, 488).addBox(-22.5F, -56F, 3F, 45F, 4F, 1F).texOffs(92, 488).addBox(-20F, -60F, 3F, 40F, 4F, 1F).texOffs(174, 488).addBox(-16.5F, -64F, 3F, 33F, 4F, 1F).texOffs(0, 493).addBox(-11.5F, -68F, 3F, 23F, 4F, 1F), PartPose.offset(0F, 0F, 0F));
		PartDefinition door_l = partdefinition.addOrReplaceChild("door_l", CubeListBuilder.create().texOffs(112, 0).addBox(0F, -44F, -1F, 25F, 39F, 3F).texOffs(116, 462).addBox(1F, -48F, -1F, 24F, 4F, 3F).texOffs(170, 462).addBox(2F, -52F, -1F, 23F, 4F, 3F).texOffs(0, 469).addBox(3F, -56F, -1F, 22F, 4F, 3F).texOffs(50, 469).addBox(5F, -60F, -1F, 20F, 4F, 3F).texOffs(96, 469).addBox(9F, -64F, -1F, 16F, 4F, 3F).texOffs(134, 469).addBox(14F, -68F, -1F, 11F, 4F, 3F).texOffs(68, 493).addBox(1F, -14F, -2F, 23F, 2F, 1F).texOffs(116, 493).addBox(1F, -30F, -2F, 23F, 2F, 1F).texOffs(134, 55).addBox(22F, -42F, -2F, 2F, 36F, 1F).texOffs(144, 442).addBox(9F, -42F, -3F, 7F, 7F, 2F).texOffs(48, 493).addBox(17F, -25F, -3F, 4F, 4F, 1F).texOffs(48, 498).addBox(2F, -40F, -2F, 1F, 1F, 1F).texOffs(52, 498).addBox(7F, -40F, -2F, 1F, 1F, 1F).texOffs(56, 498).addBox(12F, -40F, -2F, 1F, 1F, 1F).texOffs(60, 498).addBox(17F, -40F, -2F, 1F, 1F, 1F).texOffs(64, 498).addBox(2F, -21F, -2F, 1F, 1F, 1F).texOffs(68, 498).addBox(7F, -21F, -2F, 1F, 1F, 1F).texOffs(72, 498).addBox(12F, -21F, -2F, 1F, 1F, 1F).texOffs(76, 498).addBox(17F, -21F, -2F, 1F, 1F, 1F).texOffs(80, 498).addBox(2F, -9F, -2F, 1F, 1F, 1F).texOffs(84, 498).addBox(7F, -9F, -2F, 1F, 1F, 1F).texOffs(88, 498).addBox(12F, -9F, -2F, 1F, 1F, 1F).texOffs(92, 498).addBox(17F, -9F, -2F, 1F, 1F, 1F), PartPose.offset(-25F, 0F, 0F));
		PartDefinition door_r = partdefinition.addOrReplaceChild("door_r", CubeListBuilder.create().texOffs(168, 0).addBox(-25F, -44F, -1F, 25F, 39F, 3F).texOffs(162, 469).addBox(-25F, -48F, -1F, 24F, 4F, 3F).texOffs(0, 476).addBox(-25F, -52F, -1F, 23F, 4F, 3F).texOffs(52, 476).addBox(-25F, -56F, -1F, 22F, 4F, 3F).texOffs(102, 476).addBox(-25F, -60F, -1F, 20F, 4F, 3F).texOffs(148, 476).addBox(-25F, -64F, -1F, 16F, 4F, 3F).texOffs(186, 476).addBox(-25F, -68F, -1F, 11F, 4F, 3F).texOffs(164, 493).addBox(-24F, -14F, -2F, 23F, 2F, 1F).texOffs(0, 498).addBox(-24F, -30F, -2F, 23F, 2F, 1F).texOffs(140, 55).addBox(-24F, -42F, -2F, 2F, 36F, 1F).texOffs(162, 442).addBox(-16F, -42F, -3F, 7F, 7F, 2F).texOffs(58, 493).addBox(-21F, -25F, -3F, 4F, 4F, 1F).texOffs(96, 498).addBox(-3F, -40F, -2F, 1F, 1F, 1F).texOffs(100, 498).addBox(-8F, -40F, -2F, 1F, 1F, 1F).texOffs(104, 498).addBox(-13F, -40F, -2F, 1F, 1F, 1F).texOffs(108, 498).addBox(-18F, -40F, -2F, 1F, 1F, 1F).texOffs(112, 498).addBox(-3F, -21F, -2F, 1F, 1F, 1F).texOffs(116, 498).addBox(-8F, -21F, -2F, 1F, 1F, 1F).texOffs(120, 498).addBox(-13F, -21F, -2F, 1F, 1F, 1F).texOffs(124, 498).addBox(-18F, -21F, -2F, 1F, 1F, 1F).texOffs(128, 498).addBox(-3F, -9F, -2F, 1F, 1F, 1F).texOffs(132, 498).addBox(-8F, -9F, -2F, 1F, 1F, 1F).texOffs(136, 498).addBox(-13F, -9F, -2F, 1F, 1F, 1F).texOffs(140, 498).addBox(-18F, -9F, -2F, 1F, 1F, 1F), PartPose.offset(25F, 0F, 0F));
		PartDefinition tentacles = partdefinition.addOrReplaceChild("tentacles", CubeListBuilder.create(), PartPose.offset(0F, -24F, 0F));
		PartDefinition t0_0 = tentacles.addOrReplaceChild("t0_0", CubeListBuilder.create().texOffs(136, 377).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(-14F, -14F, 1F, -0.48F, 0.7188F, 0F));
		PartDefinition t0_1 = t0_0.addOrReplaceChild("t0_1", CubeListBuilder.create().texOffs(124, 391).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t0_2 = t0_1.addOrReplaceChild("t0_2", CubeListBuilder.create().texOffs(150, 391).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t0_3 = t0_2.addOrReplaceChild("t0_3", CubeListBuilder.create().texOffs(96, 418).addBox(-2F, -2F, -8F, 4F, 4F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t0_4 = t0_3.addOrReplaceChild("t0_4", CubeListBuilder.create().texOffs(160, 430).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t0_5 = t0_4.addOrReplaceChild("t0_5", CubeListBuilder.create().texOffs(180, 442).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t0_6 = t0_5.addOrReplaceChild("t0_6", CubeListBuilder.create().texOffs(98, 453).addBox(-1F, -1F, -6F, 2F, 2F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t1_0 = tentacles.addOrReplaceChild("t1_0", CubeListBuilder.create().texOffs(164, 377).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(14F, -16F, 1F, -0.52F, -0.7188F, 0F));
		PartDefinition t1_1 = t1_0.addOrReplaceChild("t1_1", CubeListBuilder.create().texOffs(176, 391).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t1_2 = t1_1.addOrReplaceChild("t1_2", CubeListBuilder.create().texOffs(202, 391).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t1_3 = t1_2.addOrReplaceChild("t1_3", CubeListBuilder.create().texOffs(120, 418).addBox(-2F, -2F, -8F, 4F, 4F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t1_4 = t1_3.addOrReplaceChild("t1_4", CubeListBuilder.create().texOffs(182, 430).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t1_5 = t1_4.addOrReplaceChild("t1_5", CubeListBuilder.create().texOffs(198, 442).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t1_6 = t1_5.addOrReplaceChild("t1_6", CubeListBuilder.create().texOffs(114, 453).addBox(-1F, -1F, -6F, 2F, 2F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t2_0 = tentacles.addOrReplaceChild("t2_0", CubeListBuilder.create().texOffs(192, 377).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(-8F, 6F, 1F, -0.08F, 0.4636F, 0F));
		PartDefinition t2_1 = t2_0.addOrReplaceChild("t2_1", CubeListBuilder.create().texOffs(228, 391).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t2_2 = t2_1.addOrReplaceChild("t2_2", CubeListBuilder.create().texOffs(0, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t2_3 = t2_2.addOrReplaceChild("t2_3", CubeListBuilder.create().texOffs(144, 418).addBox(-2F, -2F, -8F, 4F, 4F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t2_4 = t2_3.addOrReplaceChild("t2_4", CubeListBuilder.create().texOffs(204, 430).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t2_5 = t2_4.addOrReplaceChild("t2_5", CubeListBuilder.create().texOffs(216, 442).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t2_6 = t2_5.addOrReplaceChild("t2_6", CubeListBuilder.create().texOffs(130, 453).addBox(-1F, -1F, -6F, 2F, 2F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t3_0 = tentacles.addOrReplaceChild("t3_0", CubeListBuilder.create().texOffs(220, 377).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(9F, 8F, 1F, -0.04F, -0.5124F, 0F));
		PartDefinition t3_1 = t3_0.addOrReplaceChild("t3_1", CubeListBuilder.create().texOffs(26, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t3_2 = t3_1.addOrReplaceChild("t3_2", CubeListBuilder.create().texOffs(52, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t3_3 = t3_2.addOrReplaceChild("t3_3", CubeListBuilder.create().texOffs(168, 418).addBox(-2F, -2F, -8F, 4F, 4F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t3_4 = t3_3.addOrReplaceChild("t3_4", CubeListBuilder.create().texOffs(226, 430).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t3_5 = t3_4.addOrReplaceChild("t3_5", CubeListBuilder.create().texOffs(234, 442).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t3_6 = t3_5.addOrReplaceChild("t3_6", CubeListBuilder.create().texOffs(146, 453).addBox(-1F, -1F, -6F, 2F, 2F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t4_0 = tentacles.addOrReplaceChild("t4_0", CubeListBuilder.create().texOffs(0, 391).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(0F, -30F, 1F, -0.8F, 0F, 0F));
		PartDefinition t4_1 = t4_0.addOrReplaceChild("t4_1", CubeListBuilder.create().texOffs(78, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t4_2 = t4_1.addOrReplaceChild("t4_2", CubeListBuilder.create().texOffs(104, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t4_3 = t4_2.addOrReplaceChild("t4_3", CubeListBuilder.create().texOffs(192, 418).addBox(-2F, -2F, -8F, 4F, 4F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t4_4 = t4_3.addOrReplaceChild("t4_4", CubeListBuilder.create().texOffs(0, 442).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t4_5 = t4_4.addOrReplaceChild("t4_5", CubeListBuilder.create().texOffs(0, 453).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t4_6 = t4_5.addOrReplaceChild("t4_6", CubeListBuilder.create().texOffs(162, 453).addBox(-1F, -1F, -6F, 2F, 2F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t5_0 = tentacles.addOrReplaceChild("t5_0", CubeListBuilder.create().texOffs(28, 391).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(-18F, 12F, 1F, 0.04F, 0.8442F, 0F));
		PartDefinition t5_1 = t5_0.addOrReplaceChild("t5_1", CubeListBuilder.create().texOffs(130, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t5_2 = t5_1.addOrReplaceChild("t5_2", CubeListBuilder.create().texOffs(156, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t5_3 = t5_2.addOrReplaceChild("t5_3", CubeListBuilder.create().texOffs(216, 418).addBox(-2F, -2F, -8F, 4F, 4F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t5_4 = t5_3.addOrReplaceChild("t5_4", CubeListBuilder.create().texOffs(22, 442).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t5_5 = t5_4.addOrReplaceChild("t5_5", CubeListBuilder.create().texOffs(18, 453).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t5_6 = t5_5.addOrReplaceChild("t5_6", CubeListBuilder.create().texOffs(178, 453).addBox(-1F, -1F, -6F, 2F, 2F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t6_0 = tentacles.addOrReplaceChild("t6_0", CubeListBuilder.create().texOffs(56, 391).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(18F, 10F, 1F, 0F, -0.8442F, 0F));
		PartDefinition t6_1 = t6_0.addOrReplaceChild("t6_1", CubeListBuilder.create().texOffs(182, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t6_2 = t6_1.addOrReplaceChild("t6_2", CubeListBuilder.create().texOffs(208, 405).addBox(-2.5F, -2.5F, -8F, 5F, 5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t6_3 = t6_2.addOrReplaceChild("t6_3", CubeListBuilder.create().texOffs(0, 430).addBox(-2F, -2F, -8F, 4F, 4F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t6_4 = t6_3.addOrReplaceChild("t6_4", CubeListBuilder.create().texOffs(44, 442).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t6_5 = t6_4.addOrReplaceChild("t6_5", CubeListBuilder.create().texOffs(36, 453).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t6_6 = t6_5.addOrReplaceChild("t6_6", CubeListBuilder.create().texOffs(194, 453).addBox(-1F, -1F, -6F, 2F, 2F, 6F), PartPose.offset(0F, 0F, -6F));

		return LayerDefinition.create(meshdefinition, 256, 512);
	}

	private static float phase(float age, float start, float end) {
		return Mth.clamp((age - start) / (end - start), 0, 1);
	}

	private static float easeOut(float t) {
		float u = 1 - t;
		return 1 - u * u * u;
	}

	private static float easeOutBack(float t) {
		float c1 = 1.70158F, c3 = c1 + 1;
		return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
	}

	private static float landing(float t) {
		if (t < 0.7F) {
			float k = t / 0.7F;
			return k * k;
		}
		float k = (t - 0.7F) / 0.3F;
		return 1 + 0.08F * Mth.sin(k * Mth.PI);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
		setupAnim(age, entity.hasTentacles());
	}

	public void setupAnim(float age, boolean tentaclesOut) {
		float left = easeOut(phase(age, 0, 10));
		float right = easeOut(phase(age, 2, 12));
		plinth.y = 7 * (1 - easeOut(phase(age, 0, 6)));
		pillar_l.y = 92 * (1 - left);
		pillar_r.y = 92 * (1 - right);
		float doorsUp = easeOut(phase(age, 1, 12));
		door_l.y = 92 * (1 - doorsUp);
		door_r.y = 92 * (1 - doorsUp);
		abyss.y = 92 * (1 - doorsUp);
		arch.y = -70 * (1 - landing(phase(age, 9, 17)));
		arch.visible = age > 8;

		float open = easeOutBack(phase(age, OPEN_START, OPEN_END));
		float creak = age > OPEN_END ? 0.015F * Mth.sin(age * 0.05F) : 0;
		door_l.yRot = Mth.DEG_TO_RAD * 104 * open + creak;
		door_r.yRot = -Mth.DEG_TO_RAD * 104 * open - creak;

		crest.xRot = 0.03F * Mth.sin(age * 0.04F);
		float flicker = 1 + 0.18F * Mth.sin(age * 0.6F) + 0.08F * Mth.sin(age * 1.7F);
		pillar_l_flame.yScale = flicker;
		pillar_r_flame.yScale = 2.0F - flicker;
		pillar_l_flame.yRot = age * 0.08F;
		pillar_r_flame.yRot = -age * 0.08F;

		tentacles.visible = tentaclesOut && age > TENTACLE_START;
		if (tentacles.visible) {
			float grow = easeOut(phase(age, TENTACLE_START, TENTACLE_START + 16));
			for (int i = 0; i < segments.length; i++) {
				ModelPart[] chain = segments[i];
				float s = Math.max(0.01F, grow);
				chain[0].xScale = s;
				chain[0].yScale = s;
				chain[0].zScale = s;
				for (int j = 0; j < chain.length; j++) {
					float wave = age * 0.11F + i * 1.7F - j * 0.55F;
					float curl = (1 - grow) * 0.5F * (j > 0 ? 1 : 0);
					chain[j].xRot = baseX[i][j] + 0.22F * Mth.sin(wave) - curl;
					chain[j].yRot = baseY[i][j] + 0.26F * Mth.cos(wave * 0.8F + i);
				}
			}
		}
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
		root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
	}
}
