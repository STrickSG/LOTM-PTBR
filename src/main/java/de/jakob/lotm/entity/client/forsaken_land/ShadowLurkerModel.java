package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.ShadowLurkerEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ShadowLurkerModel<T extends ShadowLurkerEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "shadow_lurker"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tendril_right;
    private final ModelPart tendril_left;
    private final ModelPart right_arm;
    private final ModelPart right_claw;
    private final ModelPart left_arm;
    private final ModelPart left_claw;
    private final ModelPart shroud;
    private final ModelPart right_leg;
    private final ModelPart left_leg;

    public ShadowLurkerModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.tendril_right = this.head.getChild("tendril_right");
        this.tendril_left = this.head.getChild("tendril_left");
        this.right_arm = this.body.getChild("right_arm");
        this.right_claw = this.right_arm.getChild("right_claw");
        this.left_arm = this.body.getChild("left_arm");
        this.left_claw = this.left_arm.getChild("left_claw");
        this.shroud = this.body.getChild("shroud");
        this.right_leg = root.getChild("right_leg");
        this.left_leg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 0).addBox(-3.5F, -13.0F, -2.0F, 7.0F, 13.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.18F, 0.0F, 0.0F));
        PartDefinition headDef = bodyDef.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 20).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 7.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -13.0F, -0.5F));
        PartDefinition tendril_rightDef = headDef.addOrReplaceChild("tendril_right", CubeListBuilder.create().texOffs(36, 20).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.0F, -7.0F, 0.0F, 0.25F, 0.0F, -0.45F));
        PartDefinition tendril_leftDef = headDef.addOrReplaceChild("tendril_left", CubeListBuilder.create().texOffs(36, 20).mirror().addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(2.0F, -7.0F, 0.0F, 0.25F, 0.0F, 0.45F));
        PartDefinition right_armDef = bodyDef.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 18.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.5F, -12.0F, 0.0F, 0.0F, 0.0F, 0.08F));
        PartDefinition right_clawDef = right_armDef.addOrReplaceChild("right_claw", CubeListBuilder.create().texOffs(24, 20).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 17.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition left_armDef = bodyDef.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-1.0F, -1.0F, -1.0F, 2.0F, 18.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(4.5F, -12.0F, 0.0F, 0.0F, 0.0F, -0.08F));
        PartDefinition left_clawDef = left_armDef.addOrReplaceChild("left_claw", CubeListBuilder.create().texOffs(24, 20).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(0.0F, 17.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition shroudDef = bodyDef.addOrReplaceChild("shroud", CubeListBuilder.create().texOffs(38, 0).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 14.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, 2.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition right_legDef = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(8, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 18.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-1.75F, 6.0F, 0.0F));
        PartDefinition left_legDef = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(8, 0).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 18.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(1.75F, 6.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;
        this.head.zRot = Mth.sin(t * 0.03F) * 0.15F;

        float walk = Mth.cos(limbSwing * 0.55F) * limbSwingAmount;
        this.right_leg.xRot = walk;
        this.left_leg.xRot = -walk;

        this.right_arm.xRot = -0.25F - walk * 0.6F + Mth.sin(t * 0.07F) * 0.05F;
        this.left_arm.xRot = -0.25F + walk * 0.6F + Mth.sin(t * 0.07F + 1.3F) * 0.05F;
        this.right_arm.zRot += Mth.sin(t * 0.05F) * 0.04F;
        this.left_arm.zRot -= Mth.sin(t * 0.05F) * 0.04F;
        this.right_claw.xRot += Mth.sin(t * 0.21F) * 0.12F;
        this.left_claw.xRot += Mth.sin(t * 0.19F + 2.0F) * 0.12F;

        this.body.zRot = Mth.sin(t * 0.04F) * 0.04F;
        this.shroud.xRot += Mth.sin(t * 0.11F) * 0.08F + limbSwingAmount * 0.6F;
        this.tendril_right.zRot += Mth.sin(t * 0.09F) * 0.15F;
        this.tendril_left.zRot -= Mth.sin(t * 0.09F + 1.0F) * 0.15F;

        if (this.attackTime > 0.0F) {
            float a = Mth.sin(this.attackTime * Mth.PI);
            this.right_arm.xRot = -0.25F - a * 2.2F;
            this.left_arm.xRot = -0.25F - a * 1.6F;
            this.right_claw.xRot -= a * 0.6F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
