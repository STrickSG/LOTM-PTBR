package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.StormRemnantEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class StormRemnantModel<T extends StormRemnantEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "storm_remnant"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart core;
    private final ModelPart ring;
    private final ModelPart crown;
    private final ModelPart base;
    private final ModelPart tendril_1;
    private final ModelPart tendril_2;
    private final ModelPart tendril_3;

    public StormRemnantModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.core = this.body.getChild("core");
        this.ring = this.body.getChild("ring");
        this.crown = this.body.getChild("crown");
        this.base = this.body.getChild("base");
        this.tendril_1 = this.body.getChild("tendril_1");
        this.tendril_2 = this.body.getChild("tendril_2");
        this.tendril_3 = this.body.getChild("tendril_3");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition coreDef = bodyDef.addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition ringDef = bodyDef.addOrReplaceChild("ring", CubeListBuilder.create().texOffs(0, 22).addBox(4.0F, -3.5F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(20, 31).addBox(1.3F, -1.5F, 3.6F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(28, 12).addBox(-6.2F, -3.5F, 3.1F, 6.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(38, 22).addBox(-8.5F, -2.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(0, 31).addBox(-5.8F, -3.0F, -8.1F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(20, 22).addBox(1.3F, -1.5F, -8.1F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition crownDef = bodyDef.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(24, 0).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)).texOffs(36, 31).addBox(-2.5F, -5.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -5.0F, 0.0F));
        PartDefinition baseDef = bodyDef.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 12).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition tendril_1Def = bodyDef.addOrReplaceChild("tendril_1", CubeListBuilder.create().texOffs(54, 22).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.3F, 6.0F, 0.97F, 0.0F, -0.4F, 0.0F));
        PartDefinition tendril_2Def = bodyDef.addOrReplaceChild("tendril_2", CubeListBuilder.create().texOffs(54, 22).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-1.99F, 6.0F, 1.51F, 0.0F, -2.494F, 0.0F));
        PartDefinition tendril_3Def = bodyDef.addOrReplaceChild("tendril_3", CubeListBuilder.create().texOffs(54, 22).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-0.31F, 6.0F, -2.48F, 0.0F, -4.589F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        this.body.y += Mth.sin(t * 0.08F) * 1.2F;
        this.ring.yRot = t * 0.06F;
        this.core.yRot = t * 0.15F;
        this.core.xRot = t * 0.11F;
        float pulse = 1.0F + Mth.sin(t * 0.5F) * 0.06F;
        if (entity.isCharging()) pulse += 0.25F + Mth.sin(t * 1.7F) * 0.1F;
        this.core.xScale = pulse;
        this.core.yScale = pulse;
        this.core.zScale = pulse;
        this.crown.yRot = -t * 0.03F;
        this.base.yRot = t * 0.045F;
        this.tendril_1.xRot = Mth.sin(t * 0.13F) * 0.25F;
        this.tendril_1.zRot = Mth.cos(t * 0.11F) * 0.25F;
        this.tendril_2.xRot = Mth.sin(t * 0.13F + 2.0F) * 0.25F;
        this.tendril_2.zRot = Mth.cos(t * 0.11F + 4.0F) * 0.25F;
        this.tendril_3.xRot = Mth.sin(t * 0.13F + 4.0F) * 0.25F;
        this.tendril_3.zRot = Mth.cos(t * 0.11F + 2.0F) * 0.25F;
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
