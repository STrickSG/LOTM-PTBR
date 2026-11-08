package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.DeepSeaNagaEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class DeepSeaNagaModel<T extends DeepSeaNagaEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "deep_sea_naga"), "main");

    private final ModelPart root;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart crest;
    private final ModelPart hair;
    private final ModelPart right_arm;
    private final ModelPart left_arm;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart tail4;
    private final ModelPart tail_fin;

    public DeepSeaNagaModel(ModelPart root) {
        this.root = root;
        this.torso = root.getChild("torso");
        this.head = this.torso.getChild("head");
        this.crest = this.head.getChild("crest");
        this.hair = this.head.getChild("hair");
        this.right_arm = this.torso.getChild("right_arm");
        this.left_arm = this.torso.getChild("left_arm");
        this.tail1 = root.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.tail4 = this.tail3.getChild("tail4");
        this.tail_fin = this.tail4.getChild("tail_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition torsoDef = partdefinition.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -11.0F, -2.0F, 8.0F, 11.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition headDef = torsoDef.addOrReplaceChild("head", CubeListBuilder.create().texOffs(24, 0).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -11.0F, 0.0F));
        PartDefinition crestDef = headDef.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(28, 28).addBox(0.0F, -3.0F, -2.0F, 0.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -7.0F, -1.0F));
        PartDefinition hairDef = headDef.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(0, 15).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 13.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -6.0F, 3.5F, 0.25F, 0.0F, 0.0F));
        PartDefinition right_armDef = torsoDef.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(52, 0).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.1F));
        PartDefinition left_armDef = torsoDef.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(52, 0).mirror().addBox(0.0F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(4.0F, -10.0F, 0.0F, 0.0F, 0.0F, -0.1F));
        PartDefinition tail1Def = partdefinition.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(14, 15).addBox(-3.5F, 0.0F, -2.5F, 7.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition tail2Def = tail1Def.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(38, 15).addBox(-3.0F, 0.0F, -2.0F, 6.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.45F, 0.0F, 0.0F));
        PartDefinition tail3Def = tail2Def.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(12, 28).addBox(-2.5F, 0.0F, -1.5F, 5.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition tail4Def = tail3Def.addOrReplaceChild("tail4", CubeListBuilder.create().texOffs(40, 28).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition tail_finDef = tail4Def.addOrReplaceChild("tail_fin", CubeListBuilder.create().texOffs(0, 28).addBox(0.0F, 0.0F, -3.0F, 0.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 6.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        boolean swimming = entity.isInWater();
        float speed = swimming ? 0.25F : 0.12F;
        float amp = swimming ? 0.3F + limbSwingAmount * 0.4F : 0.1F + limbSwingAmount * 0.3F;
        this.tail1.zRot = Mth.sin(t * speed) * amp * 0.5F;
        this.tail2.zRot = Mth.sin(t * speed - 0.8F) * amp;
        this.tail3.zRot = Mth.sin(t * speed - 1.6F) * amp;
        this.tail4.zRot = Mth.sin(t * speed - 2.4F) * amp;
        this.tail_fin.zRot = Mth.sin(t * speed - 3.2F) * amp;
        this.torso.zRot = -Mth.sin(t * speed) * amp * 0.15F;

        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;
        this.hair.xRot += Mth.sin(t * 0.1F) * 0.1F + (swimming ? 0.5F : 0.0F);
        this.crest.xRot = Mth.sin(t * 0.15F) * 0.05F;
        this.right_arm.xRot = Mth.sin(t * 0.1F) * 0.15F - (swimming ? 0.4F : 0.0F);
        this.left_arm.xRot = Mth.sin(t * 0.1F + 1.0F) * 0.15F - (swimming ? 0.4F : 0.0F);

        if (this.attackTime > 0.0F) {
            float a = Mth.sin(this.attackTime * Mth.PI);
            this.right_arm.xRot -= a * 1.8F;
            this.left_arm.xRot -= a * 1.2F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
