package de.jakob.lotm.rendering.models.black_emperor;// Made with Blockbench 5.2.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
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

public class BlackEmperorMythicalCreatureModel<T extends Entity> extends HierarchicalModel<T> {
    // This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "black_emperor_mythical_creature"), "main");
    private final ModelPart root;
    private final ModelPart Creature;
    private final ModelPart Head;
    private final ModelPart Crown;
    private final ModelPart base;
    private final ModelPart Body;
    private final ModelPart mainbody;
    private final ModelPart legs;
    private final ModelPart right;
    private final ModelPart left;
    private final ModelPart arms;
    private final ModelPart arm_4;
    private final ModelPart right4;
    private final ModelPart left4;
    private final ModelPart ninth_arm;
    private final ModelPart arm1;
    private final ModelPart left1;
    private final ModelPart right1;
    private final ModelPart arm2;
    private final ModelPart left2;
    private final ModelPart right2;
    private final ModelPart arm3;
    private final ModelPart left3;
    private final ModelPart right3;
    private final ModelPart tail;

    public BlackEmperorMythicalCreatureModel(ModelPart root) {
        this.root = root;
        this.Creature = root.getChild("Creature");
        this.Head = this.Creature.getChild("Head");
        this.Crown = this.Head.getChild("Crown");
        this.base = this.Crown.getChild("base");
        this.Body = this.Creature.getChild("Body");
        this.mainbody = this.Body.getChild("mainbody");
        this.legs = this.Body.getChild("legs");
        this.right = this.legs.getChild("right");
        this.left = this.legs.getChild("left");
        this.arms = this.Body.getChild("arms");
        this.arm_4 = this.arms.getChild("arm_4");
        this.right4 = this.arm_4.getChild("right4");
        this.left4 = this.arm_4.getChild("left4");
        this.ninth_arm = this.arms.getChild("ninth_arm");
        this.arm1 = this.arms.getChild("arm1");
        this.left1 = this.arm1.getChild("left1");
        this.right1 = this.arm1.getChild("right1");
        this.arm2 = this.arms.getChild("arm2");
        this.left2 = this.arm2.getChild("left2");
        this.right2 = this.arm2.getChild("right2");
        this.arm3 = this.arms.getChild("arm3");
        this.left3 = this.arm3.getChild("left3");
        this.right3 = this.arm3.getChild("right3");
        this.tail = this.Creature.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition Creature = partdefinition.addOrReplaceChild("Creature", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 13.0F));

        PartDefinition Head = Creature.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(66, 0).addBox(-5.0F, -7.0F, -6.0F, 10.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-6.0F, -5.0F, -2.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(5.0F, -5.0F, -2.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -20.0F, -21.0F));

        PartDefinition Crown = Head.addOrReplaceChild("Crown", CubeListBuilder.create().texOffs(66, 27).addBox(6.0F, -14.0F, -14.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 29).addBox(6.0F, -14.0F, -16.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(86, 27).addBox(-3.0F, -14.0F, -16.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 29).addBox(6.0F, -14.0F, -9.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 27).addBox(3.0F, -14.0F, -9.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(74, 29).addBox(0.0F, -14.0F, -9.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(78, 27).addBox(-3.0F, -14.0F, -11.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(82, 27).addBox(6.0F, -14.0F, -11.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(78, 29).addBox(-3.0F, -14.0F, -9.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(66, 29).addBox(0.0F, -14.0F, -16.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(86, 29).addBox(3.0F, -14.0F, -16.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(70, 27).addBox(-3.0F, -14.0F, -14.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, 4.0F, 10.0F));

        PartDefinition base = Crown.addOrReplaceChild("base", CubeListBuilder.create().texOffs(66, 18).addBox(-7.0F, -12.0F, -16.0F, 10.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(4.0F, 0.0F, 0.0F));

        PartDefinition Body = Creature.addOrReplaceChild("Body", CubeListBuilder.create(), PartPose.offset(0.0F, -6.0F, 0.0F));

        PartDefinition mainbody = Body.addOrReplaceChild("mainbody", CubeListBuilder.create(), PartPose.offset(0.0F, -4.0F, 0.0F));

        PartDefinition chest_r1 = mainbody.addOrReplaceChild("chest_r1", CubeListBuilder.create().texOffs(58, 60).addBox(-7.0F, -7.9746F, -8.8604F, 15.0F, 14.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, -2.0F, -0.1745F, 0.0F, 0.0F));

        PartDefinition chest_r2 = mainbody.addOrReplaceChild("chest_r2", CubeListBuilder.create().texOffs(58, 33).addBox(-8.0F, -4.6729F, -12.3091F, 17.0F, 15.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, -7.0F, -0.1745F, 0.0F, 0.0F));

        PartDefinition waist_r1 = mainbody.addOrReplaceChild("waist_r1", CubeListBuilder.create().texOffs(0, 33).addBox(-6.0F, -5.7439F, -10.9277F, 13.0F, 12.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-5.0F, -5.0911F, -8.9581F, 11.0F, 11.0F, 22.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, -0.1745F, 0.0F, 0.0F));

        PartDefinition legs = Body.addOrReplaceChild("legs", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition right = legs.addOrReplaceChild("right", CubeListBuilder.create().texOffs(102, 0).addBox(-3.0F, -1.0F, -3.0F, 5.0F, 13.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.0F, -6.0F, 10.0F));

        PartDefinition left = legs.addOrReplaceChild("left", CubeListBuilder.create().texOffs(104, 84).addBox(-2.0F, -1.0F, -3.0F, 5.0F, 13.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(5.0F, -6.0F, 10.0F));

        PartDefinition arms = Body.addOrReplaceChild("arms", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition arm_4 = arms.addOrReplaceChild("arm_4", CubeListBuilder.create(), PartPose.offset(-12.0F, -15.0F, -18.0F));

        PartDefinition right4 = arm_4.addOrReplaceChild("right4", CubeListBuilder.create().texOffs(28, 61).addBox(-6.0F, -3.0F, -3.0F, 8.0F, 23.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(4.0F, 1.0F, 1.0F));

        PartDefinition left4 = arm_4.addOrReplaceChild("left4", CubeListBuilder.create().texOffs(0, 61).addBox(-1.0F, -2.0F, -4.0F, 8.0F, 23.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(20.0F, 0.0F, 2.0F));

        PartDefinition ninth_arm = arms.addOrReplaceChild("ninth_arm", CubeListBuilder.create(), PartPose.offset(0.0F, -18.0F, -12.0F));

        PartDefinition ninth_arm_r1 = ninth_arm.addOrReplaceChild("ninth_arm_r1", CubeListBuilder.create().texOffs(104, 103).addBox(-4.0F, -11.5642F, -2.5448F, 6.0F, 14.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, -2.0F, 2.0F, -1.1781F, 0.0F, 0.0F));

        PartDefinition ninth_arm_r2 = ninth_arm.addOrReplaceChild("ninth_arm_r2", CubeListBuilder.create().texOffs(64, 108).addBox(-4.0F, -8.5642F, -2.5448F, 6.0F, 11.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, -6.0F, 14.0F, -1.6144F, 0.0F, 0.0F));

        PartDefinition arm1 = arms.addOrReplaceChild("arm1", CubeListBuilder.create(), PartPose.offset(7.0F, -8.0F, 1.0F));

        PartDefinition left1 = arm1.addOrReplaceChild("left1", CubeListBuilder.create().texOffs(108, 60).addBox(-1.0F, 0.0F, -2.0F, 5.0F, 13.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -3.0F, 0.0F));

        PartDefinition right1 = arm1.addOrReplaceChild("right1", CubeListBuilder.create().texOffs(44, 108).addBox(-3.0F, -2.0F, -5.0F, 5.0F, 13.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-14.0F, -1.0F, 3.0F));

        PartDefinition arm2 = arms.addOrReplaceChild("arm2", CubeListBuilder.create(), PartPose.offset(8.0F, -12.0F, -5.0F));

        PartDefinition left2 = arm2.addOrReplaceChild("left2", CubeListBuilder.create().texOffs(22, 90).addBox(-1.0F, -1.0F, -2.0F, 6.0F, 16.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.0F, 0.0F, 0.0F));

        PartDefinition right2 = arm2.addOrReplaceChild("right2", CubeListBuilder.create().texOffs(0, 90).addBox(-4.0F, -1.0F, -2.0F, 6.0F, 16.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-15.0F, 0.0F, 0.0F));

        PartDefinition arm3 = arms.addOrReplaceChild("arm3", CubeListBuilder.create(), PartPose.offset(7.0F, -12.0F, -11.0F));

        PartDefinition left3 = arm3.addOrReplaceChild("left3", CubeListBuilder.create().texOffs(80, 84).addBox(-1.0F, -3.0F, -2.0F, 7.0F, 19.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition right3 = arm3.addOrReplaceChild("right3", CubeListBuilder.create().texOffs(56, 84).addBox(-19.0F, -3.0F, -2.0F, 7.0F, 19.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition tail = Creature.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r1 = tail.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(102, 19).addBox(0.0F, -2.0F, -4.0F, 2.0F, 2.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, -11.0F, 14.0F, -0.6981F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    private float walkBlend = 0.0F;
    private static final float BLEND_SPEED = 0.1F;

    // Pre-allocate to avoid per-frame garbage
    private float[] idlePose;
    private float[] walkPose;
    private static final int FLOATS_PER_PART = 6; // x, y, z, xRot, yRot, zRot
    private AnimationState idleAnimationState = new AnimationState();
    private AnimationState walkAnimationState = new AnimationState();

    private void capturePoseInto(float[] buffer) {
        int i = 0;
        for (var part : (Iterable<ModelPart>) this.root().getAllParts()::iterator) {
            buffer[i++] = part.x;    buffer[i++] = part.y;    buffer[i++] = part.z;
            buffer[i++] = part.xRot; buffer[i++] = part.yRot; buffer[i++] = part.zRot;
        }
    }

    private void applyBlendedPose(float[] from, float[] to, float blend) {
        int i = 0;
        for (var part : (Iterable<ModelPart>) this.root().getAllParts()::iterator) {
            part.x    = Mth.lerp(blend, from[i], to[i]); i++;
            part.y    = Mth.lerp(blend, from[i], to[i]); i++;
            part.z    = Mth.lerp(blend, from[i], to[i]); i++;
            part.xRot = Mth.lerp(blend, from[i], to[i]); i++;
            part.yRot = Mth.lerp(blend, from[i], to[i]); i++;
            part.zRot = Mth.lerp(blend, from[i], to[i]); i++;
        }
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {

        if (this.idlePose == null) {
            int partCount = (int) this.root().getAllParts().count();
            this.idlePose = new float[partCount * FLOATS_PER_PART];
            this.walkPose = new float[partCount * FLOATS_PER_PART];
        }

        if (entity instanceof LivingEntity living) {
            boolean isWalking = limbSwingAmount > 0.01F;
            this.walkBlend = Mth.lerp(BLEND_SPEED, this.walkBlend, isWalking ? 1.0F : 0.0F);

            this.idleAnimationState.startIfStopped((int) ageInTicks);
            this.root().getAllParts().forEach(ModelPart::resetPose);
            this.animate(this.idleAnimationState, BlackEmperorMythicalCreatureAnimation.idle, ageInTicks, 1.0F);
            capturePoseInto(this.idlePose);

            this.root().getAllParts().forEach(ModelPart::resetPose);
            this.animateWalk(BlackEmperorMythicalCreatureAnimation.walk, limbSwing, limbSwingAmount, 1.0F, 1.0F);
            capturePoseInto(this.walkPose);

            applyBlendedPose(this.idlePose, this.walkPose, this.walkBlend);
        }
    }

    @Override
    public ModelPart root() {
        return this.root;
    }
    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        Creature.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}