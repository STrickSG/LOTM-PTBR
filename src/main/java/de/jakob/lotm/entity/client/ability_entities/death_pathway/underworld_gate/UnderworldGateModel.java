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

		PartDefinition plinth = partdefinition.addOrReplaceChild("plinth", CubeListBuilder.create().texOffs(76, 97).addBox(-47F, -2F, -14F, 31F, 2F, 27F).texOffs(0, 64).addBox(-16F, -3F, -15F, 33F, 3F, 30F).texOffs(0, 185).addBox(17F, -2F, -12F, 28F, 2F, 25F).texOffs(110, 353).addBox(-24F, -5F, -4F, 48F, 2F, 8F), PartPose.offset(0F, 0F, 0F));
		PartDefinition fragment = plinth.addOrReplaceChild("fragment", CubeListBuilder.create().texOffs(120, 364).addBox(-3F, -4F, -2.5F, 7F, 4F, 5F).texOffs(158, 383).addBox(5F, -2F, -1F, 3F, 2F, 3F), PartPose.offsetAndRotation(41F, 0F, -17F, 0F, 0.45F, 0.06F));
		PartDefinition chip = plinth.addOrReplaceChild("chip", CubeListBuilder.create().texOffs(18, 374).addBox(-4F, -1F, -3F, 8F, 1F, 6F), PartPose.offsetAndRotation(-50F, 0F, 6F, 0F, -0.3F, 0F));
		PartDefinition pillar_l = partdefinition.addOrReplaceChild("pillar_l", CubeListBuilder.create().texOffs(126, 64).addBox(-38F, -12F, -11F, 16F, 9F, 22F).texOffs(0, 157).addBox(-36F, -22F, -9F, 14F, 10F, 18F).texOffs(126, 239).addBox(-36.5F, -30F, -8.5F, 14.5F, 8F, 17F).texOffs(106, 185).addBox(-36F, -39F, -9F, 14F, 9F, 18F).texOffs(170, 185).addBox(-35F, -49F, -8.5F, 13F, 10F, 17F).texOffs(66, 212).addBox(-36F, -57F, -9F, 14F, 8F, 18F).texOffs(0, 212).addBox(-36.5F, -66F, -9F, 14.5F, 9F, 18F).texOffs(0, 265).addBox(-38F, -68F, -10F, 17F, 2F, 20F).texOffs(46, 374).addBox(-30F, -52F, -14F, 2F, 2F, 5F).texOffs(94, 393).addBox(-30F, -50F, -14.5F, 2F, 1F, 1F).texOffs(220, 374).addBox(-31.5F, -48F, -16.5F, 1F, 5F, 1F).texOffs(224, 374).addBox(-31.5F, -48F, -12.5F, 1F, 5F, 1F).texOffs(228, 374).addBox(-27.5F, -48F, -16.5F, 1F, 5F, 1F).texOffs(232, 374).addBox(-27.5F, -48F, -12.5F, 1F, 5F, 1F).texOffs(60, 374).addBox(-32F, -49F, -17F, 6F, 1F, 6F).texOffs(236, 374).addBox(-31.5F, -43F, -16.5F, 5F, 1F, 5F), PartPose.offset(0F, 0F, 0F));
		PartDefinition pillar_l_flame = pillar_l.addOrReplaceChild("pillar_l_flame", CubeListBuilder.create().texOffs(0, 383).addBox(-1F, -4F, -1F, 2F, 4F, 2F, new CubeDeformation(0.25F)), PartPose.offset(-29F, -43F, -14F));
		PartDefinition pillar_r = partdefinition.addOrReplaceChild("pillar_r", CubeListBuilder.create().texOffs(0, 97).addBox(22F, -12F, -11F, 16F, 9F, 22F).texOffs(130, 212).addBox(22F, -21F, -8.5F, 14.5F, 9F, 17F).texOffs(64, 157).addBox(22F, -31F, -9F, 14F, 10F, 18F).texOffs(0, 239).addBox(22F, -39F, -9F, 13.5F, 8F, 18F).texOffs(64, 239).addBox(22F, -48F, -8.5F, 14F, 9F, 17F).texOffs(128, 157).addBox(22F, -58F, -9F, 14.5F, 10F, 18F).texOffs(190, 239).addBox(22F, -66F, -8.5F, 14F, 8F, 17F).texOffs(74, 265).addBox(21F, -68F, -10F, 17F, 2F, 20F).texOffs(84, 374).addBox(28F, -52F, -14F, 2F, 2F, 5F).texOffs(100, 393).addBox(28F, -50F, -14.5F, 2F, 1F, 1F).texOffs(8, 383).addBox(30.5F, -48F, -16.5F, 1F, 5F, 1F).texOffs(12, 383).addBox(30.5F, -48F, -12.5F, 1F, 5F, 1F).texOffs(16, 383).addBox(26.5F, -48F, -16.5F, 1F, 5F, 1F).texOffs(20, 383).addBox(26.5F, -48F, -12.5F, 1F, 5F, 1F).texOffs(98, 374).addBox(26F, -49F, -17F, 6F, 1F, 6F).texOffs(24, 383).addBox(26.5F, -43F, -16.5F, 5F, 1F, 5F), PartPose.offset(0F, 0F, 0F));
		PartDefinition pillar_r_flame = pillar_r.addOrReplaceChild("pillar_r_flame", CubeListBuilder.create().texOffs(44, 383).addBox(-1F, -4F, -1F, 2F, 4F, 2F, new CubeDeformation(0.25F)), PartPose.offset(29F, -43F, -14F));
		PartDefinition arch = partdefinition.addOrReplaceChild("arch", CubeListBuilder.create().texOffs(0, 128).addBox(-42F, -77F, -10F, 69F, 9F, 20F).texOffs(52, 383).addBox(-30F, -75F, -10.5F, 52F, 5F, 1F).texOffs(0, 287).addBox(-38F, -80F, -9F, 74F, 3F, 18F).texOffs(0, 308).addBox(-27F, -83F, -7F, 54F, 3F, 14F).texOffs(184, 287).addBox(-6F, -89F, -6F, 12F, 6F, 12F), PartPose.offset(0F, 0F, 0F));
		PartDefinition lintel_end = arch.addOrReplaceChild("lintel_end", CubeListBuilder.create().texOffs(178, 128).addBox(0F, -9F, -10F, 14F, 9F, 20F), PartPose.offsetAndRotation(27F, -68F, 0F, 0F, 0F, 0.045F));
		PartDefinition abyss = partdefinition.addOrReplaceChild("abyss", CubeListBuilder.create().texOffs(100, 0).addBox(-22F, -66F, 3F, 44F, 61F, 1F), PartPose.offset(0F, 0F, 0F));
		PartDefinition door_l = partdefinition.addOrReplaceChild("door_l", CubeListBuilder.create().texOffs(0, 0).addBox(0F, -66F, -1F, 22F, 61F, 3F).texOffs(190, 0).addBox(0F, -66F, -2F, 3F, 61F, 1F).texOffs(198, 0).addBox(19F, -66F, -2F, 3F, 61F, 1F).texOffs(0, 389).addBox(3F, -66F, -2F, 16F, 3F, 1F).texOffs(84, 389).addBox(3F, -46F, -2F, 16F, 2F, 1F).texOffs(118, 389).addBox(3F, -27F, -2F, 16F, 2F, 1F).texOffs(170, 383).addBox(3F, -9F, -2F, 16F, 4F, 1F).texOffs(106, 393).addBox(1F, -65F, -2.6F, 1F, 1F, 0.6F).texOffs(110, 393).addBox(20F, -65F, -2.6F, 1F, 1F, 0.6F).texOffs(114, 393).addBox(1F, -45F, -2.6F, 1F, 1F, 0.6F).texOffs(118, 393).addBox(20F, -45F, -2.6F, 1F, 1F, 0.6F).texOffs(122, 393).addBox(1F, -26F, -2.6F, 1F, 1F, 0.6F).texOffs(126, 393).addBox(20F, -26F, -2.6F, 1F, 1F, 0.6F).texOffs(130, 393).addBox(1F, -7F, -2.6F, 1F, 1F, 0.6F).texOffs(134, 393).addBox(20F, -7F, -2.6F, 1F, 1F, 0.6F).texOffs(152, 389).addBox(0F, -60F, -2.4F, 9F, 2F, 0.4F).texOffs(172, 389).addBox(0F, -32F, -2.4F, 9F, 2F, 0.4F).texOffs(192, 389).addBox(0F, -15F, -2.4F, 9F, 2F, 0.4F).texOffs(34, 389).addBox(15F, -38F, -2.6F, 3F, 3F, 0.6F).texOffs(204, 383).addBox(14F, -35F, -3F, 1F, 4F, 1F).texOffs(208, 383).addBox(18F, -35F, -3F, 1F, 4F, 1F).texOffs(138, 393).addBox(14F, -31F, -3F, 5F, 1F, 1F), PartPose.offset(-22F, 0F, 0F));
		PartDefinition door_r = partdefinition.addOrReplaceChild("door_r", CubeListBuilder.create().texOffs(50, 0).addBox(-22F, -66F, -1F, 22F, 61F, 3F).texOffs(206, 0).addBox(-3F, -66F, -2F, 3F, 61F, 1F).texOffs(214, 0).addBox(-22F, -66F, -2F, 3F, 61F, 1F).texOffs(42, 389).addBox(-19F, -66F, -2F, 16F, 3F, 1F).texOffs(212, 389).addBox(-19F, -46F, -2F, 16F, 2F, 1F).texOffs(0, 393).addBox(-19F, -27F, -2F, 16F, 2F, 1F).texOffs(212, 383).addBox(-19F, -9F, -2F, 16F, 4F, 1F).texOffs(150, 393).addBox(-2F, -65F, -2.6F, 1F, 1F, 0.6F).texOffs(154, 393).addBox(-21F, -65F, -2.6F, 1F, 1F, 0.6F).texOffs(158, 393).addBox(-2F, -45F, -2.6F, 1F, 1F, 0.6F).texOffs(162, 393).addBox(-21F, -45F, -2.6F, 1F, 1F, 0.6F).texOffs(166, 393).addBox(-2F, -26F, -2.6F, 1F, 1F, 0.6F).texOffs(170, 393).addBox(-21F, -26F, -2.6F, 1F, 1F, 0.6F).texOffs(174, 393).addBox(-2F, -7F, -2.6F, 1F, 1F, 0.6F).texOffs(178, 393).addBox(-21F, -7F, -2.6F, 1F, 1F, 0.6F).texOffs(34, 393).addBox(-9F, -60F, -2.4F, 9F, 2F, 0.4F).texOffs(54, 393).addBox(-9F, -32F, -2.4F, 9F, 2F, 0.4F).texOffs(74, 393).addBox(-9F, -15F, -2.4F, 9F, 2F, 0.4F).texOffs(76, 389).addBox(-18F, -38F, -2.6F, 3F, 3F, 0.6F).texOffs(246, 383).addBox(-15F, -35F, -3F, 1F, 4F, 1F).texOffs(250, 383).addBox(-19F, -35F, -3F, 1F, 4F, 1F).texOffs(182, 393).addBox(-19F, -31F, -3F, 5F, 1F, 1F), PartPose.offset(22F, 0F, 0F));
		PartDefinition tentacles = partdefinition.addOrReplaceChild("tentacles", CubeListBuilder.create(), PartPose.offset(0F, -30F, 0F));
		PartDefinition t0_0 = tentacles.addOrReplaceChild("t0_0", CubeListBuilder.create().texOffs(136, 308).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(-13F, -12F, 1F, -0.44F, 0.6823F, 0F));
		PartDefinition t0_1 = t0_0.addOrReplaceChild("t0_1", CubeListBuilder.create().texOffs(164, 308).addBox(-2.75F, -2.75F, -8F, 5.5F, 5.5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t0_2 = t0_1.addOrReplaceChild("t0_2", CubeListBuilder.create().texOffs(28, 339).addBox(-2.5F, -2.5F, -7F, 5F, 5F, 7F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t0_3 = t0_2.addOrReplaceChild("t0_3", CubeListBuilder.create().texOffs(196, 339).addBox(-2F, -2F, -7F, 4F, 4F, 7F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t0_4 = t0_3.addOrReplaceChild("t0_4", CubeListBuilder.create().texOffs(222, 353).addBox(-1.75F, -1.75F, -6F, 3.5F, 3.5F, 6F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t0_5 = t0_4.addOrReplaceChild("t0_5", CubeListBuilder.create().texOffs(144, 364).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t0_6 = t0_5.addOrReplaceChild("t0_6", CubeListBuilder.create().texOffs(122, 374).addBox(-1F, -1F, -5F, 2F, 2F, 5F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t1_0 = tentacles.addOrReplaceChild("t1_0", CubeListBuilder.create().texOffs(192, 308).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(12F, -15F, 1F, -0.5F, -0.6435F, 0F));
		PartDefinition t1_1 = t1_0.addOrReplaceChild("t1_1", CubeListBuilder.create().texOffs(220, 308).addBox(-2.75F, -2.75F, -8F, 5.5F, 5.5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t1_2 = t1_1.addOrReplaceChild("t1_2", CubeListBuilder.create().texOffs(52, 339).addBox(-2.5F, -2.5F, -7F, 5F, 5F, 7F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t1_3 = t1_2.addOrReplaceChild("t1_3", CubeListBuilder.create().texOffs(218, 339).addBox(-2F, -2F, -7F, 4F, 4F, 7F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t1_4 = t1_3.addOrReplaceChild("t1_4", CubeListBuilder.create().texOffs(0, 364).addBox(-1.75F, -1.75F, -6F, 3.5F, 3.5F, 6F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t1_5 = t1_4.addOrReplaceChild("t1_5", CubeListBuilder.create().texOffs(162, 364).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t1_6 = t1_5.addOrReplaceChild("t1_6", CubeListBuilder.create().texOffs(136, 374).addBox(-1F, -1F, -5F, 2F, 2F, 5F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t2_0 = tentacles.addOrReplaceChild("t2_0", CubeListBuilder.create().texOffs(0, 325).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(-7F, 8F, 1F, -0.04F, 0.4124F, 0F));
		PartDefinition t2_1 = t2_0.addOrReplaceChild("t2_1", CubeListBuilder.create().texOffs(28, 325).addBox(-2.75F, -2.75F, -8F, 5.5F, 5.5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t2_2 = t2_1.addOrReplaceChild("t2_2", CubeListBuilder.create().texOffs(76, 339).addBox(-2.5F, -2.5F, -7F, 5F, 5F, 7F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t2_3 = t2_2.addOrReplaceChild("t2_3", CubeListBuilder.create().texOffs(0, 353).addBox(-2F, -2F, -7F, 4F, 4F, 7F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t2_4 = t2_3.addOrReplaceChild("t2_4", CubeListBuilder.create().texOffs(20, 364).addBox(-1.75F, -1.75F, -6F, 3.5F, 3.5F, 6F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t2_5 = t2_4.addOrReplaceChild("t2_5", CubeListBuilder.create().texOffs(180, 364).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t2_6 = t2_5.addOrReplaceChild("t2_6", CubeListBuilder.create().texOffs(150, 374).addBox(-1F, -1F, -5F, 2F, 2F, 5F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t3_0 = tentacles.addOrReplaceChild("t3_0", CubeListBuilder.create().texOffs(56, 325).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(8F, 12F, 1F, 0.04F, -0.4636F, 0F));
		PartDefinition t3_1 = t3_0.addOrReplaceChild("t3_1", CubeListBuilder.create().texOffs(84, 325).addBox(-2.75F, -2.75F, -8F, 5.5F, 5.5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t3_2 = t3_1.addOrReplaceChild("t3_2", CubeListBuilder.create().texOffs(100, 339).addBox(-2.5F, -2.5F, -7F, 5F, 5F, 7F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t3_3 = t3_2.addOrReplaceChild("t3_3", CubeListBuilder.create().texOffs(22, 353).addBox(-2F, -2F, -7F, 4F, 4F, 7F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t3_4 = t3_3.addOrReplaceChild("t3_4", CubeListBuilder.create().texOffs(40, 364).addBox(-1.75F, -1.75F, -6F, 3.5F, 3.5F, 6F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t3_5 = t3_4.addOrReplaceChild("t3_5", CubeListBuilder.create().texOffs(198, 364).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t3_6 = t3_5.addOrReplaceChild("t3_6", CubeListBuilder.create().texOffs(164, 374).addBox(-1F, -1F, -5F, 2F, 2F, 5F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t4_0 = tentacles.addOrReplaceChild("t4_0", CubeListBuilder.create().texOffs(112, 325).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(1F, -27F, 1F, -0.74F, -0.0624F, 0F));
		PartDefinition t4_1 = t4_0.addOrReplaceChild("t4_1", CubeListBuilder.create().texOffs(140, 325).addBox(-2.75F, -2.75F, -8F, 5.5F, 5.5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t4_2 = t4_1.addOrReplaceChild("t4_2", CubeListBuilder.create().texOffs(124, 339).addBox(-2.5F, -2.5F, -7F, 5F, 5F, 7F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t4_3 = t4_2.addOrReplaceChild("t4_3", CubeListBuilder.create().texOffs(44, 353).addBox(-2F, -2F, -7F, 4F, 4F, 7F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t4_4 = t4_3.addOrReplaceChild("t4_4", CubeListBuilder.create().texOffs(60, 364).addBox(-1.75F, -1.75F, -6F, 3.5F, 3.5F, 6F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t4_5 = t4_4.addOrReplaceChild("t4_5", CubeListBuilder.create().texOffs(216, 364).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t4_6 = t4_5.addOrReplaceChild("t4_6", CubeListBuilder.create().texOffs(178, 374).addBox(-1F, -1F, -5F, 2F, 2F, 5F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t5_0 = tentacles.addOrReplaceChild("t5_0", CubeListBuilder.create().texOffs(168, 325).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(-16F, 18F, 1F, 0.16F, 0.7854F, 0F));
		PartDefinition t5_1 = t5_0.addOrReplaceChild("t5_1", CubeListBuilder.create().texOffs(196, 325).addBox(-2.75F, -2.75F, -8F, 5.5F, 5.5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t5_2 = t5_1.addOrReplaceChild("t5_2", CubeListBuilder.create().texOffs(148, 339).addBox(-2.5F, -2.5F, -7F, 5F, 5F, 7F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t5_3 = t5_2.addOrReplaceChild("t5_3", CubeListBuilder.create().texOffs(66, 353).addBox(-2F, -2F, -7F, 4F, 4F, 7F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t5_4 = t5_3.addOrReplaceChild("t5_4", CubeListBuilder.create().texOffs(80, 364).addBox(-1.75F, -1.75F, -6F, 3.5F, 3.5F, 6F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t5_5 = t5_4.addOrReplaceChild("t5_5", CubeListBuilder.create().texOffs(234, 364).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t5_6 = t5_5.addOrReplaceChild("t5_6", CubeListBuilder.create().texOffs(192, 374).addBox(-1F, -1F, -5F, 2F, 2F, 5F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t6_0 = tentacles.addOrReplaceChild("t6_0", CubeListBuilder.create().texOffs(224, 325).addBox(-3F, -3F, -8F, 6F, 6F, 8F), PartPose.offsetAndRotation(16F, 16F, 1F, 0.12F, -0.7854F, 0F));
		PartDefinition t6_1 = t6_0.addOrReplaceChild("t6_1", CubeListBuilder.create().texOffs(0, 339).addBox(-2.75F, -2.75F, -8F, 5.5F, 5.5F, 8F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t6_2 = t6_1.addOrReplaceChild("t6_2", CubeListBuilder.create().texOffs(172, 339).addBox(-2.5F, -2.5F, -7F, 5F, 5F, 7F), PartPose.offset(0F, 0F, -8F));
		PartDefinition t6_3 = t6_2.addOrReplaceChild("t6_3", CubeListBuilder.create().texOffs(88, 353).addBox(-2F, -2F, -7F, 4F, 4F, 7F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t6_4 = t6_3.addOrReplaceChild("t6_4", CubeListBuilder.create().texOffs(100, 364).addBox(-1.75F, -1.75F, -6F, 3.5F, 3.5F, 6F), PartPose.offset(0F, 0F, -7F));
		PartDefinition t6_5 = t6_4.addOrReplaceChild("t6_5", CubeListBuilder.create().texOffs(0, 374).addBox(-1.5F, -1.5F, -6F, 3F, 3F, 6F), PartPose.offset(0F, 0F, -6F));
		PartDefinition t6_6 = t6_5.addOrReplaceChild("t6_6", CubeListBuilder.create().texOffs(206, 374).addBox(-1F, -1F, -5F, 2F, 2F, 5F), PartPose.offset(0F, 0F, -6F));

		return LayerDefinition.create(meshdefinition, 256, 512);
	}

	private static float phase(float age, float start, float end) {
		return Mth.clamp((age - start) / (end - start), 0, 1);
	}

	private static float easeOut(float t) {
		float u = 1 - t;
		return 1 - u * u * u;
	}

	private static float heavySwing(float t) {
		if (t < 0.12F) {
			float k = t / 0.12F;
			return 0.04F * Mth.sin(k * Mth.PI * 0.5F);
		}
		float k = (t - 0.12F) / 0.88F;
		return 0.04F + 0.96F * k * k * (3 - 2 * k);
	}

	private static void flame(ModelPart flame, float age, float seed) {
		float f = 0.12F * Mth.sin(age * 0.53F + seed) + 0.07F * Mth.sin(age * 1.31F + seed * 2) + 0.04F * Mth.sin(age * 2.9F + seed);
		flame.yScale = 1 + f;
		flame.xScale = flame.zScale = 1 - f * 0.35F;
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

		float open = heavySwing(phase(age, OPEN_START, OPEN_END));
		float lag = heavySwing(phase(age, OPEN_START + 1.5F, OPEN_END + 1.5F));
		door_l.yRot = Mth.DEG_TO_RAD * 96 * open;
		door_r.yRot = -Mth.DEG_TO_RAD * 93 * lag;

		flame(pillar_l_flame, age, 0);
		flame(pillar_r_flame, age, 3.1F);

		tentacles.visible = tentaclesOut && age > TENTACLE_START;
		if (tentacles.visible) {
			float grow = easeOut(phase(age, TENTACLE_START, TENTACLE_START + 16));
			for (int i = 0; i < segments.length; i++) {
				ModelPart[] chain = segments[i];
				float s = Math.max(0.01F, grow);
				chain[0].xScale = s;
				chain[0].yScale = s;
				chain[0].zScale = s;
				float speed = 0.07F + 0.02F * ((i * 5) % 3);
				for (int j = 0; j < chain.length; j++) {
					float wave = age * speed + i * 1.7F - j * 0.5F;
					float amp = 0.1F + 0.035F * j;
					float curl = (1 - grow) * 0.5F * (j > 0 ? 1 : 0);
					float twitch = 0.04F * Mth.sin(age * 0.37F + i * 2.3F) * Mth.sin(age * 0.09F + i);
					chain[j].xRot = baseX[i][j] + amp * Mth.sin(wave) - curl + twitch;
					chain[j].yRot = baseY[i][j] + amp * 1.2F * Mth.cos(wave * 0.73F + i);
				}
			}
		}
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
		root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
	}
}
