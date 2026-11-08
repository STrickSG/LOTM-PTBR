package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.AncientWraithEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class AncientWraithModel<T extends AncientWraithEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "ancient_wraith"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart right_arm;
    private final ModelPart right_hand;
    private final ModelPart left_arm;
    private final ModelPart left_hand;
    private final ModelPart lower_robe;
    private final ModelPart robe_tail;
    private final ModelPart wisp;

    public AncientWraithModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.right_arm = this.body.getChild("right_arm");
        this.right_hand = this.right_arm.getChild("right_hand");
        this.left_arm = this.body.getChild("left_arm");
        this.left_hand = this.left_arm.getChild("left_hand");
        this.lower_robe = this.body.getChild("lower_robe");
        this.robe_tail = this.lower_robe.getChild("robe_tail");
        this.wisp = this.robe_tail.getChild("wisp");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(28, 0).addBox(-4.0F, -10.0F, -2.5F, 8.0F, 10.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition headDef = bodyDef.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -8.0F, -3.5F, 7.0F, 8.0F, 7.0F, new CubeDeformation(0.0F)).texOffs(36, 15).addBox(-3.5F, -6.5F, -3.5F, 7.0F, 1.0F, 7.0F, new CubeDeformation(0.3F)),
                PartPose.offset(0.0F, -10.0F, 0.0F));
        PartDefinition right_armDef = bodyDef.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 15).addBox(-3.0F, -1.0F, -2.0F, 3.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.0F, -9.0F, 0.0F, -0.5F, 0.0F, 0.1F));
        PartDefinition right_handDef = right_armDef.addOrReplaceChild("right_hand", CubeListBuilder.create().texOffs(16, 29).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-1.5F, 9.0F, 0.0F));
        PartDefinition left_armDef = bodyDef.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(0, 15).mirror().addBox(0.0F, -1.0F, -2.0F, 3.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(4.0F, -9.0F, 0.0F, -0.5F, 0.0F, -0.1F));
        PartDefinition left_handDef = left_armDef.addOrReplaceChild("left_hand", CubeListBuilder.create().texOffs(16, 29).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(1.5F, 9.0F, 0.0F));
        PartDefinition lower_robeDef = bodyDef.addOrReplaceChild("lower_robe", CubeListBuilder.create().texOffs(14, 15).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition robe_tailDef = lower_robeDef.addOrReplaceChild("robe_tail", CubeListBuilder.create().texOffs(0, 29).addBox(-2.5F, 0.0F, -1.5F, 5.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition wispDef = robe_tailDef.addOrReplaceChild("wisp", CubeListBuilder.create().texOffs(24, 29).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 5.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        this.body.y += Mth.sin(t * 0.07F) * 1.5F;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;

        this.right_arm.xRot += Mth.sin(t * 0.05F) * 0.1F;
        this.left_arm.xRot += Mth.sin(t * 0.05F + 1.5F) * 0.1F;
        this.right_arm.zRot += Mth.sin(t * 0.04F) * 0.05F;
        this.left_arm.zRot -= Mth.sin(t * 0.04F) * 0.05F;
        this.right_hand.xRot = Mth.sin(t * 0.09F) * 0.15F;
        this.left_hand.xRot = Mth.sin(t * 0.09F + 2.0F) * 0.15F;

        this.lower_robe.xRot = limbSwingAmount * 0.4F + Mth.sin(t * 0.06F) * 0.05F;
        this.robe_tail.xRot = limbSwingAmount * 0.3F + Mth.sin(t * 0.08F + 1.0F) * 0.1F;
        this.robe_tail.zRot = Mth.sin(t * 0.05F) * 0.08F;
        this.wisp.xRot = Mth.sin(t * 0.12F + 2.0F) * 0.25F + limbSwingAmount * 0.3F;

        if (this.attackTime > 0.0F) {
            float a = Mth.sin(this.attackTime * Mth.PI);
            this.right_arm.xRot -= a * 1.2F;
            this.left_arm.xRot -= a * 1.2F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
