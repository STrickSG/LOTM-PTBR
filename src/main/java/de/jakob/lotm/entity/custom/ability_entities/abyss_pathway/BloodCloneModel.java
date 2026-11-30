package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Prepared model of a bloody human: lumpy body, bulges on the shoulders and back,
 * hanging blood drips. Independent of the player's skin.
 */
public class BloodCloneModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "blood_clone"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BloodCloneModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Head + drip from the chin
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);
        head.addOrReplaceChild("jaw_drip",
                CubeListBuilder.create().texOffs(0, 32).addBox(-1.5F, 0.0F, -4.5F, 3.0F, 5.0F, 1.0F),
                PartPose.ZERO);

        // Torso + bulges on the back and chest
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(16, 16)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.35F)),
                PartPose.ZERO);
        body.addOrReplaceChild("lump_back",
                CubeListBuilder.create().texOffs(0, 32).addBox(-3.0F, 1.0F, 2.2F, 6.0F, 6.0F, 3.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("lump_chest",
                CubeListBuilder.create().texOffs(18, 32).addBox(-2.5F, 6.0F, -3.2F, 5.0F, 4.0F, 2.0F),
                PartPose.ZERO);

        // Arms: bulge on the shoulder + a long drip from the hand
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.3F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("shoulder",
                CubeListBuilder.create().texOffs(40, 32).addBox(-4.0F, -3.0F, -2.5F, 5.0F, 4.0F, 5.0F),
                PartPose.ZERO);
        rightArm.addOrReplaceChild("drip",
                CubeListBuilder.create().texOffs(0, 44).addBox(-2.0F, 10.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                PartPose.ZERO);

        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(40, 16).mirror()
                        .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.3F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("shoulder",
                CubeListBuilder.create().texOffs(40, 32).addBox(-1.0F, -3.0F, -2.5F, 5.0F, 4.0F, 5.0F),
                PartPose.ZERO);
        leftArm.addOrReplaceChild("drip",
                CubeListBuilder.create().texOffs(4, 44).addBox(1.0F, 10.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.ZERO);

        // Legs
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.3F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 16).mirror()
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.3F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    /** "Writhing" pose: arms slightly apart, everything twitches convulsively, the body pulses like jelly. */
    public void setupAnim(float age, float headPitchDeg, float progress) {
        float k = 0.04F + 0.22F * progress;

        head.xRot = headPitchDeg * ((float) Math.PI / 180.0F) * 0.5F + Mth.sin(age * 2.3F) * k * 0.4F;
        head.yRot = Mth.sin(age * 3.1F) * k * 0.6F;
        head.zRot = Mth.cos(age * 2.7F) * k * 0.3F;

        body.xRot = 0.08F + Mth.sin(age * 1.7F) * k * 0.2F;

        rightArm.xRot = -0.5F + Mth.sin(age * 2.1F) * k;
        rightArm.zRot = 0.25F + Mth.cos(age * 2.9F) * k * 0.6F;
        leftArm.xRot = -0.5F + Mth.cos(age * 2.4F) * k;
        leftArm.zRot = -0.25F - Mth.sin(age * 3.3F) * k * 0.6F;

        rightLeg.xRot = Mth.sin(age * 2.6F) * k * 0.4F;
        rightLeg.zRot = 0.06F;
        leftLeg.xRot = Mth.cos(age * 2.2F) * k * 0.4F;
        leftLeg.zRot = -0.06F;

        // Jelly pulsation (heartbeat, speeds up toward the explosion)
        float beat = Mth.sin(age * (0.9F + 2.2F * progress)) * (0.04F + 0.08F * progress);
        body.xScale = 1.0F + beat;
        body.zScale = 1.0F + beat;
        head.xScale = 1.0F - beat * 0.5F;
        head.yScale = 1.0F + beat * 0.5F;
        rightArm.yScale = 1.0F + beat * 0.6F;
        leftArm.yScale = 1.0F + beat * 0.6F;
    }

    public void render(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int color) {
        root.render(poseStack, consumer, light, overlay, color);
    }
}
