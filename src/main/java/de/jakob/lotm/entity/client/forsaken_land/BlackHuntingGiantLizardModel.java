package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.BlackHuntingGiantLizardEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class BlackHuntingGiantLizardModel<T extends BlackHuntingGiantLizardEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "black_hunting_giant_lizard"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart spines;
    private final ModelPart head;
    private final ModelPart lower_jaw;
    private final ModelPart leg_front_right;
    private final ModelPart leg_front_right_lower;
    private final ModelPart leg_front_left;
    private final ModelPart leg_front_left_lower;
    private final ModelPart leg_back_right;
    private final ModelPart leg_back_right_lower;
    private final ModelPart leg_back_left;
    private final ModelPart leg_back_left_lower;
    private final ModelPart tail;
    private final ModelPart tail_tip;

    public BlackHuntingGiantLizardModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.spines = this.body.getChild("spines");
        this.head = root.getChild("head");
        this.lower_jaw = this.head.getChild("lower_jaw");
        this.leg_front_right = root.getChild("leg_front_right");
        this.leg_front_right_lower = this.leg_front_right.getChild("leg_front_right_lower");
        this.leg_front_left = root.getChild("leg_front_left");
        this.leg_front_left_lower = this.leg_front_left.getChild("leg_front_left_lower");
        this.leg_back_right = root.getChild("leg_back_right");
        this.leg_back_right_lower = this.leg_back_right.getChild("leg_back_right_lower");
        this.leg_back_left = root.getChild("leg_back_left");
        this.leg_back_left_lower = this.leg_back_left.getChild("leg_back_left_lower");
        this.tail = root.getChild("tail");
        this.tail_tip = this.tail.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -3.0F, -10.0F, 8.0F, 6.0F, 20.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 17.0F, 0.0F));
        PartDefinition spinesDef = bodyDef.addOrReplaceChild("spines", CubeListBuilder.create().texOffs(56, 0).addBox(0.0F, -3.0F, -8.0F, 0.0F, 3.0F, 16.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -3.0F, 0.0F));
        PartDefinition headDef = partdefinition.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 26).addBox(-3.0F, -3.0F, -7.0F, 6.0F, 5.0F, 7.0F, new CubeDeformation(0.0F)).texOffs(84, 26).addBox(-2.5F, -2.0F, -11.0F, 5.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 16.0F, -10.0F));
        PartDefinition lower_jawDef = headDef.addOrReplaceChild("lower_jaw", CubeListBuilder.create().texOffs(64, 26).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 1.5F, -6.0F));
        PartDefinition leg_front_rightDef = partdefinition.addOrReplaceChild("leg_front_right", CubeListBuilder.create().texOffs(102, 26).addBox(-4.0F, -1.0F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-4.0F, 18.0F, -7.0F));
        PartDefinition leg_front_right_lowerDef = leg_front_rightDef.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create().texOffs(52, 26).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-3.5F, 1.0F, 0.0F));
        PartDefinition leg_front_leftDef = partdefinition.addOrReplaceChild("leg_front_left", CubeListBuilder.create().texOffs(102, 26).mirror().addBox(0.0F, -1.0F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(4.0F, 18.0F, -7.0F));
        PartDefinition leg_front_left_lowerDef = leg_front_leftDef.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create().texOffs(52, 26).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(3.5F, 1.0F, 0.0F));
        PartDefinition leg_back_rightDef = partdefinition.addOrReplaceChild("leg_back_right", CubeListBuilder.create().texOffs(102, 26).addBox(-4.0F, -1.0F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-4.0F, 18.0F, 7.0F));
        PartDefinition leg_back_right_lowerDef = leg_back_rightDef.addOrReplaceChild("leg_back_right_lower", CubeListBuilder.create().texOffs(52, 26).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-3.5F, 1.0F, 0.0F));
        PartDefinition leg_back_leftDef = partdefinition.addOrReplaceChild("leg_back_left", CubeListBuilder.create().texOffs(102, 26).mirror().addBox(0.0F, -1.0F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(4.0F, 18.0F, 7.0F));
        PartDefinition leg_back_left_lowerDef = leg_back_leftDef.addOrReplaceChild("leg_back_left_lower", CubeListBuilder.create().texOffs(52, 26).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(3.5F, 1.0F, 0.0F));
        PartDefinition tailDef = partdefinition.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(88, 0).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 4.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 16.0F, 10.0F));
        PartDefinition tail_tipDef = tailDef.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(26, 26).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 10.0F));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        float partial = ageInTicks - entity.tickCount;
        float w = limbSwing * 0.9F;
        float amp = limbSwingAmount;
        this.leg_front_right.yRot = Mth.cos(w) * 0.6F * amp;
        this.leg_back_left.yRot = Mth.cos(w) * 0.6F * amp;
        this.leg_front_left.yRot = Mth.cos(w + Mth.PI) * 0.6F * amp;
        this.leg_back_right.yRot = Mth.cos(w + Mth.PI) * 0.6F * amp;
        this.leg_front_right_lower.xRot = Math.max(0.0F, Mth.sin(w)) * -0.5F * amp;
        this.leg_back_left_lower.xRot = Math.max(0.0F, Mth.sin(w)) * -0.5F * amp;
        this.leg_front_left_lower.xRot = Math.max(0.0F, -Mth.sin(w)) * -0.5F * amp;
        this.leg_back_right_lower.xRot = Math.max(0.0F, -Mth.sin(w)) * -0.5F * amp;

        this.body.yRot = Mth.sin(w) * 0.12F * amp;
        this.tail.yRot = -Mth.sin(w) * 0.25F * amp + Mth.sin(t * 0.04F) * 0.1F;
        this.tail_tip.yRot = -Mth.sin(w - 0.8F) * 0.35F * amp + Mth.sin(t * 0.05F) * 0.15F;

        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F + entity.headLower(partial);
        this.lower_jaw.xRot = 0.05F + Mth.sin(t * 0.06F) * 0.03F;

        float sweep = entity.getTailSweep(partial);
        if (sweep > 0.0F) {
            float s = Mth.sin(sweep * Mth.PI);
            this.tail.yRot += s * 1.3F;
            this.tail_tip.yRot += s * 0.8F;
            this.body.yRot -= s * 0.3F;
        }
        if (this.attackTime > 0.0F) {
            float a = Mth.sin(this.attackTime * Mth.PI);
            this.lower_jaw.xRot += a * 0.8F;
            this.head.xRot -= a * 0.3F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
