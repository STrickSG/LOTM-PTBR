package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.MonsterBirdEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class MonsterBirdModel<T extends MonsterBirdEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "monster_bird"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart wing_right;
    private final ModelPart wing_left;
    private final ModelPart tail;
    private final ModelPart legs;

    public MonsterBirdModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.wing_right = this.body.getChild("wing_right");
        this.wing_left = this.body.getChild("wing_left");
        this.tail = this.body.getChild("tail");
        this.legs = this.body.getChild("legs");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition headDef = bodyDef.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 12).addBox(-1.5F, -3.0F, -3.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(38, 12).addBox(-0.5F, -2.0F, -6.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -1.0F, -4.0F));
        PartDefinition wing_rightDef = bodyDef.addOrReplaceChild("wing_right", CubeListBuilder.create().texOffs(24, 0).addBox(-12.0F, 0.0F, 0.0F, 12.0F, 0.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-2.0F, -1.5F, -2.0F));
        PartDefinition wing_leftDef = bodyDef.addOrReplaceChild("wing_left", CubeListBuilder.create().texOffs(24, 0).mirror().addBox(0.0F, 0.0F, 0.0F, 12.0F, 0.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(2.0F, -1.5F, -2.0F));
        PartDefinition tailDef = bodyDef.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 12).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, 4.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition legsDef = bodyDef.addOrReplaceChild("legs", CubeListBuilder.create().texOffs(30, 12).addBox(-1.5F, 0.0F, 0.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(34, 12).addBox(0.5F, 0.0F, 0.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 2.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (!entity.onGround()) {
            float flap = Mth.sin(t * 1.1F) * 0.9F;
            this.wing_right.zRot = flap;
            this.wing_left.zRot = -flap;
            this.legs.xRot = 1.2F;
            this.tail.xRot += Mth.sin(t * 0.3F) * 0.1F;
            this.body.y += Mth.sin(t * 1.1F) * 0.3F;
        } else {
            // perched, wings folded along the body
            this.wing_right.zRot = -1.4F;
            this.wing_right.yRot = 0.6F;
            this.wing_left.zRot = 1.4F;
            this.wing_left.yRot = -0.6F;
            this.body.xRot = -0.35F;
            this.legs.xRot = 0.35F;
        }
        if (this.attackTime > 0.0F) {
            this.head.xRot += Mth.sin(this.attackTime * Mth.PI) * 0.8F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
