package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.SwampGiantEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class SwampGiantModel<T extends SwampGiantEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "swamp_giant"), "main");

    private final ModelPart root;
    private final ModelPart right_leg;
    private final ModelPart left_leg;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart right_arm;
    private final ModelPart right_forearm;
    private final ModelPart left_arm;
    private final ModelPart left_forearm;
    private final ModelPart vines;

    public SwampGiantModel(ModelPart root) {
        this.root = root;
        this.right_leg = root.getChild("right_leg");
        this.left_leg = root.getChild("left_leg");
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.right_arm = this.body.getChild("right_arm");
        this.right_forearm = this.right_arm.getChild("right_forearm");
        this.left_arm = this.body.getChild("left_arm");
        this.left_forearm = this.left_arm.getChild("left_forearm");
        this.vines = this.body.getChild("vines");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition right_legDef = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(52, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 18.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-4.5F, 6.0F, 0.0F));
        PartDefinition left_legDef = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(52, 0).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 18.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(4.5F, 6.0F, 0.0F));
        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -20.0F, -5.0F, 16.0F, 20.0F, 10.0F, new CubeDeformation(0.0F)).texOffs(60, 30).addBox(-6.0F, -23.0F, -3.0F, 12.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition headDef = bodyDef.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 30).addBox(-4.0F, -7.0F, -4.0F, 8.0F, 7.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -20.0F, -4.0F, -0.15F, 0.0F, 0.0F));
        PartDefinition right_armDef = bodyDef.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(76, 0).addBox(-6.0F, -2.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-8.0F, -18.0F, 0.0F, -0.1F, 0.0F, 0.1F));
        PartDefinition right_forearmDef = right_armDef.addOrReplaceChild("right_forearm", CubeListBuilder.create().texOffs(100, 0).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 14.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.0F, 14.0F, 0.0F, -0.25F, 0.0F, 0.0F));
        PartDefinition left_armDef = bodyDef.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(76, 0).mirror().addBox(0.0F, -2.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(8.0F, -18.0F, 0.0F, -0.1F, 0.0F, -0.1F));
        PartDefinition left_forearmDef = left_armDef.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(100, 0).mirror().addBox(-3.5F, 0.0F, -3.5F, 7.0F, 14.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(3.0F, 14.0F, 0.0F, -0.25F, 0.0F, 0.0F));
        PartDefinition vinesDef = bodyDef.addOrReplaceChild("vines", CubeListBuilder.create().texOffs(32, 30).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 14.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -18.0F, -5.1F));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        float partial = ageInTicks - entity.tickCount;
        float w = limbSwing * 0.45F;
        float walk = Mth.cos(w) * 0.9F * limbSwingAmount;
        this.right_leg.xRot = walk;
        this.left_leg.xRot = -walk;
        this.right_arm.xRot += -walk * 0.6F;
        this.left_arm.xRot += walk * 0.6F;
        this.body.zRot = Mth.sin(w) * 0.08F * limbSwingAmount + Mth.sin(t * 0.03F) * 0.02F;
        this.body.xRot += Mth.sin(t * 0.05F) * 0.02F;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        this.head.xRot += headPitch * Mth.DEG_TO_RAD * 0.4F;
        this.right_forearm.xRot += Mth.sin(t * 0.04F) * 0.03F;
        this.left_forearm.xRot += Mth.sin(t * 0.04F + 1.0F) * 0.03F;
        this.vines.xRot = Mth.sin(t * 0.07F) * 0.08F + limbSwingAmount * 0.3F;

        float slam = entity.getSlam(partial);
        if (slam > 0.0F) {
            // both fists go up, then come crashing down
            float raise = slam < 0.55F ? slam / 0.55F : Math.max(0.0F, 1.0F - (slam - 0.55F) / 0.12F);
            this.right_arm.xRot -= raise * 2.7F;
            this.left_arm.xRot -= raise * 2.7F;
            this.body.xRot += slam > 0.55F ? 0.35F : -0.2F * raise;
        }
        if (this.attackTime > 0.0F) {
            float a = Mth.sin(this.attackTime * Mth.PI);
            this.right_arm.xRot -= a * 2.0F;
            this.right_arm.zRot += a * 0.2F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
