package de.jakob.lotm.rendering.models.justiciar;// Made with Blockbench 5.1.4
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class JusticiarMythicalCreatureModel<T extends Entity> extends HierarchicalModel<T> {
	// <tweaks:fields>
	private final ModelPart tw_Earth;
	private final ModelPart tw_Earth2;
	private final ModelPart tw_Free_clouds;
	private final ModelPart tw_Middle_clouds;
	private final ModelPart tw_Second_middle_clouds;
	private final ModelPart tw_back_clouds;
	private final ModelPart tw_ex_beam;
	private final ModelPart tw_ex_halo;
	private final ModelPart tw_ex_pan_l;
	private final ModelPart tw_ex_pan_r;
	private final ModelPart tw_ex_scales;
	private final ModelPart tw_ex_sword;
	private final ModelPart tw_front_clouds;
	// </tweaks:fields>
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "justiciar_mythical_creature"), "main");
	private final ModelPart root;
	private final ModelPart Entire_body;
	private final ModelPart Pillar;
	private final ModelPart Pillar_body;
	private final ModelPart Foundations;
	private final ModelPart Enchanting_particles;
	private final ModelPart bone2;
	private final ModelPart bone3;
	private final ModelPart bone;
	private final ModelPart Earths;
	private final ModelPart Earth2;
	private final ModelPart Earth;
	private final ModelPart Heaven;
	private final ModelPart Free_clouds;
	private final ModelPart Main_Cloud;
	private final ModelPart back_clouds;
	private final ModelPart Second_middle_clouds;
	private final ModelPart Middle_clouds;
	private final ModelPart front_clouds;

	private AnimationState idleAnimationState = new AnimationState();
	private AnimationState walkAnimationState = new AnimationState();


	public JusticiarMythicalCreatureModel(ModelPart root) {
		this.root = root;
		this.Entire_body = root.getChild("Entire_body");
		this.Pillar = this.Entire_body.getChild("Pillar");
		this.Pillar_body = this.Pillar.getChild("Pillar_body");
		this.Foundations = this.Pillar.getChild("Foundations");
		this.Enchanting_particles = this.Entire_body.getChild("Enchanting_particles");
		this.bone2 = this.Enchanting_particles.getChild("bone2");
		this.bone3 = this.Enchanting_particles.getChild("bone3");
		this.bone = this.Enchanting_particles.getChild("bone");
		this.Earths = this.Entire_body.getChild("Earths");
		this.Earth2 = this.Earths.getChild("Earth2");
		this.Earth = this.Earths.getChild("Earth");
		this.Heaven = this.Entire_body.getChild("Heaven");
		this.Free_clouds = this.Heaven.getChild("Free_clouds");
		this.Main_Cloud = this.Heaven.getChild("Main_Cloud");
		this.back_clouds = this.Main_Cloud.getChild("back_clouds");
		this.Second_middle_clouds = this.Main_Cloud.getChild("Second_middle_clouds");
		this.Middle_clouds = this.Main_Cloud.getChild("Middle_clouds");
		this.front_clouds = this.Main_Cloud.getChild("front_clouds");
		// <tweaks:init>
		this.tw_Earth = root.getChild("Entire_body").getChild("Earths").getChild("Earth");
		this.tw_Earth2 = root.getChild("Entire_body").getChild("Earths").getChild("Earth2");
		this.tw_Free_clouds = root.getChild("Entire_body").getChild("Heaven").getChild("Free_clouds");
		this.tw_Middle_clouds = root.getChild("Entire_body").getChild("Heaven").getChild("Main_Cloud").getChild("Middle_clouds");
		this.tw_Second_middle_clouds = root.getChild("Entire_body").getChild("Heaven").getChild("Main_Cloud").getChild("Second_middle_clouds");
		this.tw_back_clouds = root.getChild("Entire_body").getChild("Heaven").getChild("Main_Cloud").getChild("back_clouds");
		this.tw_ex_beam = root.getChild("Entire_body").getChild("Heaven").getChild("ex_scales").getChild("ex_beam");
		this.tw_ex_halo = root.getChild("Entire_body").getChild("Heaven").getChild("ex_halo");
		this.tw_ex_pan_l = root.getChild("Entire_body").getChild("Heaven").getChild("ex_scales").getChild("ex_beam").getChild("ex_pan_l");
		this.tw_ex_pan_r = root.getChild("Entire_body").getChild("Heaven").getChild("ex_scales").getChild("ex_beam").getChild("ex_pan_r");
		this.tw_ex_scales = root.getChild("Entire_body").getChild("Heaven").getChild("ex_scales");
		this.tw_ex_sword = root.getChild("Entire_body").getChild("Heaven").getChild("ex_sword");
		this.tw_front_clouds = root.getChild("Entire_body").getChild("Heaven").getChild("Main_Cloud").getChild("front_clouds");
		// </tweaks:init>
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition Entire_body = partdefinition.addOrReplaceChild("Entire_body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition Pillar = Entire_body.addOrReplaceChild("Pillar", CubeListBuilder.create(), PartPose.offset(0.0F, -17.0F, 0.0F));

		PartDefinition Pillar_body = Pillar.addOrReplaceChild("Pillar_body", CubeListBuilder.create().texOffs(0, 11).addBox(-3.0F, -11.0F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 17.0F, 0.0F));

		PartDefinition cube_r1 = Pillar_body.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(0, 11).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.5F, 0.0F, 0.0F, -1.5708F, 0.0F));

		PartDefinition cube_r2 = Pillar_body.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -28.5F, 0.0F, 0.0F, 0.0F, -3.1416F));

		PartDefinition cube_r3 = Pillar_body.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(0, 11).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -23.5F, 0.0F, 0.0F, 1.5708F, 0.0F));

		PartDefinition cube_r4 = Pillar_body.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(0, 11).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -18.5F, 0.0F, 0.0F, 3.1416F, 0.0F));

		PartDefinition cube_r5 = Pillar_body.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.5F, 0.0F, 0.0F, 1.5708F, 3.1416F));

		PartDefinition Foundations = Pillar.addOrReplaceChild("Foundations", CubeListBuilder.create().texOffs(0, 34).addBox(-4.0F, -2.0F, -4.1F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 34).addBox(-4.0F, -32.0F, -4.1F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 17.0F, 0.0F));

		PartDefinition cube_r6 = Foundations.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -30.0F, -3.0F, 0.0F, -2.3387F, -3.1416F));

		PartDefinition cube_r7 = Foundations.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -30.0F, 3.0F, 0.0F, 2.4435F, -3.1416F));

		PartDefinition cube_r8 = Foundations.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -30.0F, 3.0F, 0.0F, 0.7156F, -3.1416F));

		PartDefinition cube_r9 = Foundations.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -30.0F, -3.0F, 0.0F, -0.6981F, -3.1416F));

		PartDefinition cube_r10 = Foundations.addOrReplaceChild("cube_r10", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -2.0F, -3.0F, 0.0F, -2.2689F, 0.0F));

		PartDefinition cube_r11 = Foundations.addOrReplaceChild("cube_r11", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -2.0F, 3.0F, 0.0F, 0.7505F, 0.0F));

		PartDefinition cube_r12 = Foundations.addOrReplaceChild("cube_r12", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -2.0F, 3.0F, 0.0F, 2.4435F, 0.0F));

		PartDefinition cube_r13 = Foundations.addOrReplaceChild("cube_r13", CubeListBuilder.create().texOffs(0, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -2.0F, -3.0F, 0.0F, -0.7505F, 0.0F));

		PartDefinition Enchanting_particles = Entire_body.addOrReplaceChild("Enchanting_particles", CubeListBuilder.create(), PartPose.offset(0.0F, -16.85F, 0.0F));

		PartDefinition bone2 = Enchanting_particles.addOrReplaceChild("bone2", CubeListBuilder.create(), PartPose.offset(0.5F, -1.15F, -0.1F));

		PartDefinition cube_r14 = bone2.addOrReplaceChild("cube_r14", CubeListBuilder.create().texOffs(0, 12).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 0.0F, 6.1F, -0.4363F, -0.1309F, 0.0F));

		PartDefinition cube_r15 = bone2.addOrReplaceChild("cube_r15", CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, 2.0F, -3.9F, -0.9157F, 1.0141F, -0.8961F));

		PartDefinition cube_r16 = bone2.addOrReplaceChild("cube_r16", CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.5F, 14.0F, 2.1F, 0.4631F, -1.3945F, -0.2328F));

		PartDefinition bone3 = Enchanting_particles.addOrReplaceChild("bone3", CubeListBuilder.create(), PartPose.offset(0.6F, -1.25F, -0.9F));

		PartDefinition cube_r17 = bone3.addOrReplaceChild("cube_r17", CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.1F, -3.1F, -5.2F, 0.3409F, 0.1414F, -0.2328F));

		PartDefinition cube_r18 = bone3.addOrReplaceChild("cube_r18", CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.4F, 6.1F, -3.1F, 0.3409F, 0.1414F, -0.2328F));

		PartDefinition cube_r19 = bone3.addOrReplaceChild("cube_r19", CubeListBuilder.create().texOffs(0, 12).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.6F, -6.9F, -3.1F, -0.9157F, 1.0141F, -0.8961F));

		PartDefinition bone = Enchanting_particles.addOrReplaceChild("bone", CubeListBuilder.create(), PartPose.offset(0.2333F, 1.171F, 0.87F));

		PartDefinition cube_r20 = bone.addOrReplaceChild("cube_r20", CubeListBuilder.create().texOffs(0, 14).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.1F, 6.1F, 3.0288F, 2.7245F, -0.4597F));

		PartDefinition cube_r21 = bone.addOrReplaceChild("cube_r21", CubeListBuilder.create().texOffs(0, 12).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.7667F, 0.679F, -0.87F, -0.4363F, -0.1309F, 0.0F));

		PartDefinition cube_r22 = bone.addOrReplaceChild("cube_r22", CubeListBuilder.create().texOffs(0, 12).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.2333F, 6.679F, 5.13F, -0.7571F, -0.9146F, 0.5818F));

		PartDefinition Earths = Entire_body.addOrReplaceChild("Earths", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition Earth2 = Earths.addOrReplaceChild("Earth2", CubeListBuilder.create().texOffs(24, 0).addBox(-3.0F, 0.0F, -8.0F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(24, 6).addBox(-8.0F, 0.0F, -8.0F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r23 = Earth2.addOrReplaceChild("cube_r23", CubeListBuilder.create().texOffs(24, 0).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -0.5F, -0.5F, 0.0F, -1.5708F, 0.0F));

		PartDefinition cube_r24 = Earth2.addOrReplaceChild("cube_r24", CubeListBuilder.create().texOffs(-5, 23).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -0.5F, -0.5F, 0.0F, 1.5708F, 0.0F));

		PartDefinition cube_r25 = Earth2.addOrReplaceChild("cube_r25", CubeListBuilder.create().texOffs(24, 6).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -0.5F, 4.5F, 0.0F, 3.1416F, 0.0F));

		PartDefinition cube_r26 = Earth2.addOrReplaceChild("cube_r26", CubeListBuilder.create().texOffs(24, 6).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -0.5F, -5.5F, 0.0F, -1.5708F, 0.0F));

		PartDefinition cube_r27 = Earth2.addOrReplaceChild("cube_r27", CubeListBuilder.create().texOffs(24, 0).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.5F, -0.5F, -0.5F, 0.0F, 1.5708F, 0.0F));

		PartDefinition cube_r28 = Earth2.addOrReplaceChild("cube_r28", CubeListBuilder.create().texOffs(24, 0).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -0.5F, 4.5F, 0.0F, 3.1416F, 0.0F));

		PartDefinition cube_r29 = Earth2.addOrReplaceChild("cube_r29", CubeListBuilder.create().texOffs(24, 6).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.5F, -0.5F, 4.5F, 0.0F, 1.5708F, 0.0F));

		PartDefinition Earth = Earths.addOrReplaceChild("Earth", CubeListBuilder.create().texOffs(24, 0).addBox(-3.0F, 0.0F, -8.0F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(24, 6).addBox(-8.0F, 0.0F, -8.0F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r30 = Earth.addOrReplaceChild("cube_r30", CubeListBuilder.create().texOffs(24, 0).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -0.5F, -0.5F, 0.0F, -1.5708F, 0.0F));

		PartDefinition cube_r31 = Earth.addOrReplaceChild("cube_r31", CubeListBuilder.create().texOffs(24, 6).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -0.5F, 4.5F, 0.0F, 3.1416F, 0.0F));

		PartDefinition cube_r32 = Earth.addOrReplaceChild("cube_r32", CubeListBuilder.create().texOffs(24, 6).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -0.5F, -5.5F, 0.0F, -1.5708F, 0.0F));

		PartDefinition cube_r33 = Earth.addOrReplaceChild("cube_r33", CubeListBuilder.create().texOffs(24, 0).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.5F, -0.5F, -0.5F, 0.0F, 1.5708F, 0.0F));

		PartDefinition cube_r34 = Earth.addOrReplaceChild("cube_r34", CubeListBuilder.create().texOffs(24, 0).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -0.5F, 4.5F, 0.0F, 3.1416F, 0.0F));

		PartDefinition cube_r35 = Earth.addOrReplaceChild("cube_r35", CubeListBuilder.create().texOffs(-5, 23).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -0.5F, -0.5F, 0.0F, 1.5708F, 0.0F));

		PartDefinition cube_r36 = Earth.addOrReplaceChild("cube_r36", CubeListBuilder.create().texOffs(24, 6).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.5F, -0.5F, 4.5F, 0.0F, 1.5708F, 0.0F));

		PartDefinition Heaven = Entire_body.addOrReplaceChild("Heaven", CubeListBuilder.create(), PartPose.offset(0.0F, -33.0F, 0.0F));

		PartDefinition Free_clouds = Heaven.addOrReplaceChild("Free_clouds", CubeListBuilder.create().texOffs(23, 16).addBox(-9.1F, -1.0F, -6.5F, 4.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(23, 18).addBox(-2.2F, 1.0F, 5.5F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(2.8F, -3.0F, -7.5F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(1.1F, 5.0F, -0.3F));

		PartDefinition Main_Cloud = Heaven.addOrReplaceChild("Main_Cloud", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));

		PartDefinition back_clouds = Main_Cloud.addOrReplaceChild("back_clouds", CubeListBuilder.create().texOffs(20, 16).addBox(7.5667F, -1.0F, -2.9F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(5.6667F, -1.0F, -8.6F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(5.6667F, -1.0F, 1.0F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.7333F, 1.0F, -1.2F));

		PartDefinition Second_middle_clouds = Main_Cloud.addOrReplaceChild("Second_middle_clouds", CubeListBuilder.create().texOffs(20, 16).addBox(-8.72F, -0.58F, -0.24F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-1.72F, -0.58F, -0.24F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-1.72F, -0.58F, -7.24F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-1.62F, -0.58F, -2.54F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-3.72F, -2.68F, -7.24F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-1.72F, -0.58F, -14.14F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(5.62F, 0.58F, 3.14F));

		PartDefinition Middle_clouds = Main_Cloud.addOrReplaceChild("Middle_clouds", CubeListBuilder.create().texOffs(20, 16).addBox(-10.1462F, -0.6077F, 0.2308F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-3.2462F, -0.6077F, -2.8692F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-3.2462F, -2.6077F, -2.8692F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-3.1462F, -0.6077F, -9.7692F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-5.0462F, -0.6077F, 2.1308F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-5.0462F, -0.6077F, -8.5692F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(1.9539F, -0.6077F, -8.5692F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-6.6462F, -2.7077F, -2.8692F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-10.1462F, -0.6077F, -2.8692F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-10.1462F, -0.6077F, 0.2308F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-8.3461F, -0.6077F, -5.9692F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.1462F, 0.6077F, -1.2308F));

		PartDefinition front_clouds = Main_Cloud.addOrReplaceChild("front_clouds", CubeListBuilder.create().texOffs(20, 16).addBox(-4.925F, -1.0F, -2.425F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-3.025F, -1.0F, -0.525F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-3.025F, -1.0F, -5.525F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(20, 16).addBox(-3.025F, -1.0F, -5.525F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(-10.175F, 1.0F, -1.675F));

		// <tweaks:parts>
		PartDefinition ex_halo = Heaven.addOrReplaceChild("ex_halo", CubeListBuilder.create(), PartPose.offset(0F, -5F, 0F));
		PartDefinition ex_halo_0 = ex_halo.addOrReplaceChild("ex_halo_0", CubeListBuilder.create().texOffs(8, 65).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F).texOffs(28, 60).addBox(-0.3F, -2.2F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offsetAndRotation(6F, 0F, 0F, 0F, 1.5708F, 0F));
		PartDefinition ex_halo_1 = ex_halo.addOrReplaceChild("ex_halo_1", CubeListBuilder.create().texOffs(18, 65).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F), PartPose.offsetAndRotation(5.1962F, 0F, 3F, 0F, 1.0472F, 0F));
		PartDefinition ex_halo_2 = ex_halo.addOrReplaceChild("ex_halo_2", CubeListBuilder.create().texOffs(28, 65).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F), PartPose.offsetAndRotation(3F, 0F, 5.1962F, 0F, 0.5236F, 0F));
		PartDefinition ex_halo_3 = ex_halo.addOrReplaceChild("ex_halo_3", CubeListBuilder.create().texOffs(38, 65).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F).texOffs(32, 60).addBox(-0.3F, -2.2F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offset(0F, 0F, 6F));
		PartDefinition ex_halo_4 = ex_halo.addOrReplaceChild("ex_halo_4", CubeListBuilder.create().texOffs(0, 68).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F), PartPose.offsetAndRotation(-3F, 0F, 5.1962F, 0F, -0.5236F, 0F));
		PartDefinition ex_halo_5 = ex_halo.addOrReplaceChild("ex_halo_5", CubeListBuilder.create().texOffs(10, 68).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F), PartPose.offsetAndRotation(-5.1962F, 0F, 3F, 0F, -1.0472F, 0F));
		PartDefinition ex_halo_6 = ex_halo.addOrReplaceChild("ex_halo_6", CubeListBuilder.create().texOffs(20, 68).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F).texOffs(36, 60).addBox(-0.3F, -2.2F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offsetAndRotation(-6F, 0F, 0F, 0F, -1.5708F, 0F));
		PartDefinition ex_halo_7 = ex_halo.addOrReplaceChild("ex_halo_7", CubeListBuilder.create().texOffs(30, 68).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F), PartPose.offsetAndRotation(-5.1962F, 0F, -3F, 0F, -2.0944F, 0F));
		PartDefinition ex_halo_8 = ex_halo.addOrReplaceChild("ex_halo_8", CubeListBuilder.create().texOffs(0, 70).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F), PartPose.offsetAndRotation(-3F, 0F, -5.1962F, 0F, -2.618F, 0F));
		PartDefinition ex_halo_9 = ex_halo.addOrReplaceChild("ex_halo_9", CubeListBuilder.create().texOffs(10, 70).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F).texOffs(40, 60).addBox(-0.3F, -2.2F, -0.3F, 0.6F, 1.8F, 0.6F), PartPose.offsetAndRotation(0F, 0F, -6F, 0F, -3.1416F, 0F));
		PartDefinition ex_halo_10 = ex_halo.addOrReplaceChild("ex_halo_10", CubeListBuilder.create().texOffs(20, 70).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F), PartPose.offsetAndRotation(3F, 0F, -5.1962F, 0F, -3.6652F, 0F));
		PartDefinition ex_halo_11 = ex_halo.addOrReplaceChild("ex_halo_11", CubeListBuilder.create().texOffs(30, 70).addBox(-1.65F, -0.4F, -0.4F, 3.3F, 0.8F, 0.8F), PartPose.offsetAndRotation(5.1962F, 0F, -3F, 0F, -4.1888F, 0F));
		PartDefinition ex_scales = Heaven.addOrReplaceChild("ex_scales", CubeListBuilder.create().texOffs(6, 48).addBox(-0.2F, 0F, -0.2F, 0.4F, 4F, 0.4F), PartPose.offset(0F, 6.5F, -8F));
		PartDefinition ex_beam = ex_scales.addOrReplaceChild("ex_beam", CubeListBuilder.create().texOffs(0, 72).addBox(-4.5F, -0.3F, -0.3F, 9F, 0.6F, 0.6F).texOffs(16, 60).addBox(-0.6F, -0.9F, -0.6F, 1.2F, 1.2F, 1.2F), PartPose.offset(0F, 4F, 0F));
		PartDefinition ex_pan_r = ex_beam.addOrReplaceChild("ex_pan_r", CubeListBuilder.create().texOffs(10, 48).addBox(-0.15F, 0F, -0.15F, 0.3F, 3.5F, 0.3F).texOffs(14, 48).addBox(-1.6F, 3.5F, -1.6F, 3.2F, 0.5F, 3.2F), PartPose.offset(-4.2F, 0F, 0F));
		PartDefinition ex_pan_l = ex_beam.addOrReplaceChild("ex_pan_l", CubeListBuilder.create().texOffs(30, 48).addBox(-0.15F, 0F, -0.15F, 0.3F, 3.5F, 0.3F).texOffs(0, 60).addBox(-1.6F, 3.5F, -1.6F, 3.2F, 0.5F, 3.2F), PartPose.offset(4.2F, 0F, 0F));
		PartDefinition ex_sword = Heaven.addOrReplaceChild("ex_sword", CubeListBuilder.create().texOffs(0, 48).addBox(-0.6F, 0F, -0.2F, 1.2F, 11F, 0.4F).texOffs(44, 60).addBox(-0.3F, 11F, -0.15F, 0.6F, 1.2F, 0.3F).texOffs(20, 72).addBox(-2.5F, -0.8F, -0.5F, 5F, 0.8F, 1F).texOffs(24, 60).addBox(-0.4F, -3.4F, -0.4F, 0.8F, 2.6F, 0.8F).texOffs(0, 65).addBox(-0.7F, -4.4F, -0.7F, 1.4F, 1F, 1.4F), PartPose.offset(0F, 13F, 8.5F));
		// </tweaks:parts>
		return LayerDefinition.create(meshdefinition, 48, 74);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount,
	                      float ageInTicks, float netHeadYaw, float headPitch) {

		this.root().getAllParts().forEach(ModelPart::resetPose);

		boolean isWalking = limbSwingAmount > 0.01F;

		if (isWalking) {
			this.idleAnimationState.stop();
			this.walkAnimationState.startIfStopped((int) ageInTicks);
			this.animate(this.walkAnimationState, JusticiarMythicalCreatureAnimations.Walk, ageInTicks, 1.0F);
		} else {
			this.walkAnimationState.stop();
			this.idleAnimationState.startIfStopped((int) ageInTicks);
			this.animate(this.idleAnimationState, JusticiarMythicalCreatureAnimations.Idle, ageInTicks, 1.0F);
		}
		tweakAnim(ageInTicks / 20F, Mth.clamp(limbSwingAmount * 1.6F, 0F, 1F), limbSwing * 0.6662F); // tweaks:call
	}


	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
		root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
	}

	@Override
	public ModelPart root() {
		return root;
	}
	// <tweaks:anim>
	/** Procedural layer from tools/fx/mythic_tweaks.py, added on top of the keyframe pose. */
	private void tweakAnim(float t, float w, float c) {
		tw_ex_halo.yRot += t * 0.6F;
		tw_ex_halo.y += Mth.sin(t * 1.1F) * 0.4F;
		tw_ex_scales.zRot += Mth.sin(t * 0.7F) * 0.05F + Mth.sin(c) * 0.08F * w;
		tw_ex_beam.zRot += Mth.sin(t * 0.9F) * 0.2F;
		tw_ex_pan_l.zRot += -Mth.sin(t * 0.9F) * 0.2F - Mth.sin(t * 0.7F) * 0.05F;
		tw_ex_pan_r.zRot += -Mth.sin(t * 0.9F) * 0.2F - Mth.sin(t * 0.7F) * 0.05F;
		tw_ex_sword.y += Mth.sin(t * 1.3F) * 0.8F;
		tw_ex_sword.yRot += t * 0.5F;
		tw_Earth.yRot += t * 0.25F;
		tw_Earth2.yRot += -t * 0.18F;
		tw_back_clouds.x += Mth.sin(t * 0.45F + 0.0F) * 0.6F;
		tw_back_clouds.y += Mth.sin(t * 0.6F + 0.0F) * 0.25F;
		tw_Second_middle_clouds.x += Mth.sin(t * 0.45F + 1.7F) * 0.6F;
		tw_Second_middle_clouds.y += Mth.sin(t * 0.6F + 2.3F) * 0.25F;
		tw_Middle_clouds.x += Mth.sin(t * 0.45F + 3.4F) * 0.6F;
		tw_Middle_clouds.y += Mth.sin(t * 0.6F + 4.6F) * 0.25F;
		tw_front_clouds.x += Mth.sin(t * 0.45F + 5.1F) * 0.6F;
		tw_front_clouds.y += Mth.sin(t * 0.6F + 6.9F) * 0.25F;
		tw_Free_clouds.yRot += Mth.sin(t * 0.3F) * 0.15F;
	}

	private static float gate(float v, float threshold) {
		return v > threshold ? 1F : 0F;
	}
	// </tweaks:anim>
}