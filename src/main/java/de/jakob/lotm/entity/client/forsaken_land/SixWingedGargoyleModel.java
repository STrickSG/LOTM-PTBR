package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.SixWingedGargoyleEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class SixWingedGargoyleModel<T extends SixWingedGargoyleEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "six_winged_gargoyle"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart horn_right;
    private final ModelPart horn_left;
    private final ModelPart right_arm;
    private final ModelPart right_claw;
    private final ModelPart left_arm;
    private final ModelPart left_claw;
    private final ModelPart wing_right_upper;
    private final ModelPart wing_left_upper;
    private final ModelPart wing_right_middle;
    private final ModelPart wing_left_middle;
    private final ModelPart wing_right_lower;
    private final ModelPart wing_left_lower;
    private final ModelPart tail;
    private final ModelPart tail_tip;
    private final ModelPart right_leg;
    private final ModelPart right_shin;
    private final ModelPart left_leg;
    private final ModelPart left_shin;

    public SixWingedGargoyleModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.horn_right = this.head.getChild("horn_right");
        this.horn_left = this.head.getChild("horn_left");
        this.right_arm = this.body.getChild("right_arm");
        this.right_claw = this.right_arm.getChild("right_claw");
        this.left_arm = this.body.getChild("left_arm");
        this.left_claw = this.left_arm.getChild("left_claw");
        this.wing_right_upper = this.body.getChild("wing_right_upper");
        this.wing_left_upper = this.body.getChild("wing_left_upper");
        this.wing_right_middle = this.body.getChild("wing_right_middle");
        this.wing_left_middle = this.body.getChild("wing_left_middle");
        this.wing_right_lower = this.body.getChild("wing_right_lower");
        this.wing_left_lower = this.body.getChild("wing_left_lower");
        this.tail = this.body.getChild("tail");
        this.tail_tip = this.tail.getChild("tail_tip");
        this.right_leg = root.getChild("right_leg");
        this.right_shin = this.right_leg.getChild("right_shin");
        this.left_leg = root.getChild("left_leg");
        this.left_shin = this.left_leg.getChild("left_shin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partdefinition = mesh.getRoot();

        PartDefinition bodyDef = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -11.0F, -3.0F, 9.0F, 11.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition headDef = bodyDef.addOrReplaceChild("head", CubeListBuilder.create().texOffs(42, 0).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)).texOffs(18, 40).addBox(-2.0F, -3.5F, -5.5F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -11.0F, -1.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition horn_rightDef = headDef.addOrReplaceChild("horn_right", CubeListBuilder.create().texOffs(108, 30).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.5F, -6.0F, 0.0F, -0.5F, 0.0F, -0.35F));
        PartDefinition horn_leftDef = headDef.addOrReplaceChild("horn_left", CubeListBuilder.create().texOffs(108, 30).mirror().addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(2.5F, -6.0F, 0.0F, -0.5F, 0.0F, 0.35F));
        PartDefinition right_armDef = bodyDef.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(30, 0).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.5F, -10.0F, 0.0F, -0.5F, 0.0F, 0.1F));
        PartDefinition right_clawDef = right_armDef.addOrReplaceChild("right_claw", CubeListBuilder.create().texOffs(94, 30).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-1.5F, 11.0F, 0.0F));
        PartDefinition left_armDef = bodyDef.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(30, 0).mirror().addBox(0.0F, -1.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(4.5F, -10.0F, 0.0F, -0.5F, 0.0F, -0.1F));
        PartDefinition left_clawDef = left_armDef.addOrReplaceChild("left_claw", CubeListBuilder.create().texOffs(94, 30).mirror().addBox(-1.5F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(1.5F, 11.0F, 0.0F));
        PartDefinition wing_right_upperDef = bodyDef.addOrReplaceChild("wing_right_upper", CubeListBuilder.create().texOffs(0, 17).addBox(-17.0F, 0.0F, 0.0F, 17.0F, 0.0F, 13.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.0F, -9.0F, 3.0F, 0.0F, 0.45F, 0.45F));
        PartDefinition wing_left_upperDef = bodyDef.addOrReplaceChild("wing_left_upper", CubeListBuilder.create().texOffs(0, 17).mirror().addBox(0.0F, 0.0F, 0.0F, 17.0F, 0.0F, 13.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(2.0F, -9.0F, 3.0F, 0.0F, -0.45F, -0.45F));
        PartDefinition wing_right_middleDef = bodyDef.addOrReplaceChild("wing_right_middle", CubeListBuilder.create().texOffs(0, 30).addBox(-14.0F, 0.0F, 0.0F, 14.0F, 0.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.0F, -6.0F, 3.0F, 0.0F, 0.55F, 0.1F));
        PartDefinition wing_left_middleDef = bodyDef.addOrReplaceChild("wing_left_middle", CubeListBuilder.create().texOffs(0, 30).mirror().addBox(0.0F, 0.0F, 0.0F, 14.0F, 0.0F, 10.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(2.0F, -6.0F, 3.0F, 0.0F, -0.55F, -0.1F));
        PartDefinition wing_right_lowerDef = bodyDef.addOrReplaceChild("wing_right_lower", CubeListBuilder.create().texOffs(60, 30).addBox(-10.0F, 0.0F, 0.0F, 10.0F, 0.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.0F, -3.0F, 3.0F, 0.0F, 0.65F, -0.25F));
        PartDefinition wing_left_lowerDef = bodyDef.addOrReplaceChild("wing_left_lower", CubeListBuilder.create().texOffs(60, 30).mirror().addBox(0.0F, 0.0F, 0.0F, 10.0F, 0.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(2.0F, -3.0F, 3.0F, 0.0F, -0.65F, 0.25F));
        PartDefinition tailDef = bodyDef.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(60, 17).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, 3.0F, -0.6F, 0.0F, 0.0F));
        PartDefinition tail_tipDef = tailDef.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(30, 40).addBox(-2.0F, -0.5F, 0.0F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 10.0F));
        PartDefinition right_legDef = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(84, 17).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.5F, 9.0F, 0.5F, -0.4F, 0.0F, 0.0F));
        PartDefinition right_shinDef = right_legDef.addOrReplaceChild("right_shin", CubeListBuilder.create().texOffs(48, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(0, 40).addBox(-2.0F, 6.0F, -3.5F, 4.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition left_legDef = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(84, 17).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(2.5F, 9.0F, 0.5F, -0.4F, 0.0F, 0.0F));
        PartDefinition left_shinDef = left_legDef.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(48, 30).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false).texOffs(0, 40).mirror().addBox(-2.0F, 6.0F, -3.5F, 4.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.4F, 0.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float t = ageInTicks;
        if (entity.isAwake()) {
            this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
            this.head.xRot += headPitch * Mth.DEG_TO_RAD;
            boolean flying = !entity.onGround();
            float amp = flying ? 0.75F : 0.18F;
            float speed = flying ? 0.45F : 0.15F;
            this.wing_right_upper.zRot += Mth.sin(t * speed) * amp;
            this.wing_left_upper.zRot -= Mth.sin(t * speed) * amp;
            this.wing_right_middle.zRot += Mth.sin(t * speed - 0.6F) * amp;
            this.wing_left_middle.zRot -= Mth.sin(t * speed - 0.6F) * amp;
            this.wing_right_lower.zRot += Mth.sin(t * speed - 1.2F) * amp;
            this.wing_left_lower.zRot -= Mth.sin(t * speed - 1.2F) * amp;
            if (flying) {
                this.body.xRot += 0.3F;
                this.right_leg.xRot += 0.7F;
                this.left_leg.xRot += 0.7F;
                this.right_shin.xRot += 0.5F;
                this.left_shin.xRot += 0.5F;
                this.right_arm.xRot -= 0.4F;
                this.left_arm.xRot -= 0.4F;
                this.tail.xRot += Mth.sin(t * 0.2F) * 0.15F;
            } else {
                float walk = Mth.cos(limbSwing * 0.6662F) * limbSwingAmount;
                this.right_leg.xRot += walk;
                this.left_leg.xRot -= walk;
                this.right_arm.xRot -= walk * 0.5F;
                this.left_arm.xRot += walk * 0.5F;
            }
            this.tail.yRot = Mth.sin(t * 0.1F) * 0.2F;
            if (this.attackTime > 0.0F) {
                float a = Mth.sin(this.attackTime * Mth.PI);
                this.right_arm.xRot -= a * 1.5F;
                this.left_arm.xRot -= a * 1.5F;
            }
        } else {
            // perched like a statue, wings folded up behind its back
            this.head.xRot += 0.35F;
            this.wing_right_upper.zRot = 1.2F;
            this.wing_right_upper.yRot = 0.9F;
            this.wing_left_upper.zRot = -1.2F;
            this.wing_left_upper.yRot = -0.9F;
            this.wing_right_middle.zRot = 1.0F;
            this.wing_right_middle.yRot = 0.8F;
            this.wing_left_middle.zRot = -1.0F;
            this.wing_left_middle.yRot = -0.8F;
            this.wing_right_lower.zRot = 0.8F;
            this.wing_right_lower.yRot = 0.7F;
            this.wing_left_lower.zRot = -0.8F;
            this.wing_left_lower.yRot = -0.7F;
            this.right_arm.xRot = -0.9F;
            this.left_arm.xRot = -0.9F;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
