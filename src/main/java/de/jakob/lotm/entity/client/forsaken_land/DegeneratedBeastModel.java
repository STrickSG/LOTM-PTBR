package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.DegeneratedBeastEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class DegeneratedBeastModel<T extends DegeneratedBeastEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "degenerated_beast"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart spine;
    private final ModelPart head;
    private final ModelPart lower_jaw;
    private final ModelPart leg_front_right;
    private final ModelPart leg_front_left;
    private final ModelPart leg_back_right;
    private final ModelPart leg_back_left;
    private final ModelPart tail;

    public DegeneratedBeastModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.spine = this.body.getChild("spine");
        this.head = root.getChild("head");
        this.lower_jaw = this.head.getChild("lower_jaw");
        this.leg_front_right = root.getChild("leg_front_right");
        this.leg_front_left = root.getChild("leg_front_left");
        this.leg_back_right = root.getChild("leg_back_right");
        this.leg_back_left = root.getChild("leg_back_left");
        this.tail = root.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.5F, -8.0F, 7.0F, 7.0F, 15.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition spineDef = bodyDef.addOrReplaceChild("spine", CubeListBuilder.create().texOffs(0, 22).addBox(0.0F, -3.0F, -7.0F, 0.0F, 3.0F, 13.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -3.5F, 0.0F));
        PartDefinition headDef = partdefinition.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 38).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(40, 38).addBox(-2.0F, -1.0F, -9.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(56, 38).addBox(-3.0F, -5.0F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(60, 38).addBox(2.0F, -5.0F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 10.0F, -8.0F));
        PartDefinition lower_jawDef = headDef.addOrReplaceChild("lower_jaw", CubeListBuilder.create().texOffs(22, 38).addBox(-2.0F, 0.0F, -5.0F, 4.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, -4.0F, 0.15F, 0.0F, 0.0F));
        PartDefinition leg_front_rightDef = partdefinition.addOrReplaceChild("leg_front_right", CubeListBuilder.create().texOffs(26, 22).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-2.5F, 14.0F, -5.5F));
        PartDefinition leg_front_leftDef = partdefinition.addOrReplaceChild("leg_front_left", CubeListBuilder.create().texOffs(26, 22).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(2.5F, 14.0F, -5.5F));
        PartDefinition leg_back_rightDef = partdefinition.addOrReplaceChild("leg_back_right", CubeListBuilder.create().texOffs(26, 22).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(-2.5F, 14.0F, 5.5F));
        PartDefinition leg_back_leftDef = partdefinition.addOrReplaceChild("leg_back_left", CubeListBuilder.create().texOffs(26, 22).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(2.5F, 14.0F, 5.5F));
        PartDefinition tailDef = partdefinition.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(38, 22).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 9.5F, 7.0F, -0.3F, 0.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;

        float w = limbSwing * 0.6662F;
        this.leg_front_right.xRot = Mth.cos(w) * 1.4F * limbSwingAmount;
        this.leg_back_left.xRot = Mth.cos(w) * 1.4F * limbSwingAmount;
        this.leg_front_left.xRot = Mth.cos(w + Mth.PI) * 1.4F * limbSwingAmount;
        this.leg_back_right.xRot = Mth.cos(w + Mth.PI) * 1.4F * limbSwingAmount;

        this.tail.yRot = Mth.sin(t * 0.2F) * 0.25F + Mth.cos(w) * 0.3F * limbSwingAmount;
        this.tail.xRot += Mth.sin(t * 0.07F) * 0.08F;
        this.lower_jaw.xRot += Mth.sin(t * 0.1F) * 0.08F;
        this.body.xRot += Mth.sin(t * 0.12F) * 0.015F;

        if (this.attackTime > 0.0F) {
            float a = Mth.sin(this.attackTime * Mth.PI);
            this.lower_jaw.xRot += a * 0.9F;
            this.head.xRot -= a * 0.35F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
