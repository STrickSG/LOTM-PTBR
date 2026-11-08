package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.DegenerateEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class DegenerateModel<T extends DegenerateEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "degenerate"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart growth;
    private final ModelPart growth_small;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart right_arm;
    private final ModelPart right_hand;
    private final ModelPart left_arm;
    private final ModelPart extra_arm;
    private final ModelPart right_leg;
    private final ModelPart left_leg;

    public DegenerateModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.growth = this.body.getChild("growth");
        this.growth_small = this.body.getChild("growth_small");
        this.head = this.body.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.right_arm = this.body.getChild("right_arm");
        this.right_hand = this.right_arm.getChild("right_hand");
        this.left_arm = this.body.getChild("left_arm");
        this.extra_arm = this.body.getChild("extra_arm");
        this.right_leg = root.getChild("right_leg");
        this.left_leg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(18, 0).addBox(-5.0F, -11.0F, -3.5F, 10.0F, 11.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 11.0F, 1.0F, 0.55F, 0.0F, 0.06F));
        PartDefinition growthDef = bodyDef.addOrReplaceChild("growth", CubeListBuilder.create().texOffs(22, 36).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.0F, -9.0F, 3.0F, 0.3F, 0.5F, 0.2F));
        PartDefinition growth_smallDef = bodyDef.addOrReplaceChild("growth_small", CubeListBuilder.create().texOffs(24, 46).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.0F, -4.0F, 3.0F, 0.2F, -0.3F, 0.4F));
        PartDefinition headDef = bodyDef.addOrReplaceChild("head", CubeListBuilder.create().texOffs(28, 20).addBox(-3.5F, -6.0F, -4.0F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -11.0F, -1.5F, -0.4F, 0.0F, 0.15F));
        PartDefinition jawDef = headDef.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 46).addBox(-3.0F, 0.0F, -3.5F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -1.0F, 0.15F, 0.0F, 0.0F));
        PartDefinition right_armDef = bodyDef.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -1.0F, -2.5F, 4.0F, 15.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-5.0F, -9.0F, 0.0F, -0.75F, 0.0F, 0.2F));
        PartDefinition right_handDef = right_armDef.addOrReplaceChild("right_hand", CubeListBuilder.create().texOffs(0, 36).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)).texOffs(44, 46).addBox(-2.5F, 4.0F, -3.0F, 5.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-2.0F, 14.0F, 0.0F));
        PartDefinition left_armDef = bodyDef.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(16, 20).addBox(0.0F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(5.0F, -9.0F, 0.0F, -1.0F, 0.0F, -0.15F));
        PartDefinition extra_armDef = bodyDef.addOrReplaceChild("extra_arm", CubeListBuilder.create().texOffs(56, 20).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(36, 46).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.5F, -7.0F, 3.0F, 0.9F, -0.4F, -0.9F));
        PartDefinition right_legDef = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 20).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-2.5F, 12.0F, 1.0F));
        PartDefinition left_legDef = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 20).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(2.5F, 12.0F, 1.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
        this.head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;
        this.head.zRot += Mth.sin(t * 0.09F) * 0.12F;
        this.jaw.xRot += Mth.sin(t * 0.13F) * 0.12F;

        float swing = limbSwing * 0.6662F;
        float walk = Mth.cos(swing) * 1.2F * limbSwingAmount;
        this.right_leg.xRot = walk;
        this.left_leg.xRot = -walk;
        this.body.zRot += Mth.sin(swing) * 0.12F * limbSwingAmount + Mth.sin(t * 0.05F) * 0.03F;

        this.right_arm.xRot += -walk * 0.5F + Mth.sin(t * 0.06F) * 0.05F;
        this.left_arm.xRot += walk * 0.4F;
        this.extra_arm.zRot += Mth.sin(t * 0.35F) * 0.25F;
        this.extra_arm.xRot += Mth.cos(t * 0.27F) * 0.2F;

        float pulse = 1.0F + Mth.sin(t * 0.1F) * 0.08F;
        this.growth.xScale = pulse;
        this.growth.yScale = pulse;
        this.growth.zScale = pulse;

        if (this.attackTime > 0.0F) {
            float a = Mth.sin(this.attackTime * Mth.PI);
            this.right_arm.xRot -= a * 1.6F;
            this.right_arm.zRot += a * 0.3F;
            this.jaw.xRot += a * 0.6F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
