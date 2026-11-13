package de.jakob.lotm.entity.client.ability_entities.justiciar_pathway.judgment_sword;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public class JudgmentSwordModel<T extends Entity> extends EntityModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "judgment_sword"), "main");

    private final ModelPart bb_main;

    public JudgmentSwordModel(ModelPart root) {
        this.bb_main = root.getChild("bb_main");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition bb_main = partdefinition.addOrReplaceChild("bb_main", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -24F, -0.8F, 7F, 40F, 1.6F).texOffs(40, 42).addBox(-2.8F, 16F, -0.7F, 5.6F, 3F, 1.4F).texOffs(102, 48).addBox(-2F, 19F, -0.7F, 4F, 2F, 1.4F).texOffs(114, 48).addBox(-1.2F, 21F, -0.7F, 2.4F, 2F, 1.4F).texOffs(20, 57).addBox(-0.5F, 23F, -0.7F, 1F, 1F, 1.4F).texOffs(18, 0).addBox(-4F, -24F, -0.5F, 0.6F, 40F, 1F).texOffs(22, 0).addBox(3.4F, -24F, -0.5F, 0.6F, 40F, 1F).texOffs(26, 0).addBox(-0.8F, -23F, -0.95F, 1.6F, 34F, 1.9F).texOffs(56, 42).addBox(-0.6F, -21.2F, -1F, 1.2F, 2.4F, 2F).texOffs(64, 42).addBox(-0.4F, -17F, -1F, 0.8F, 2.4F, 2F).texOffs(70, 42).addBox(-0.6F, -12.8F, -1F, 1.2F, 2.4F, 2F).texOffs(78, 42).addBox(-0.4F, -8.6F, -1F, 0.8F, 2.4F, 2F).texOffs(84, 42).addBox(-0.6F, -4.4F, -1F, 1.2F, 2.4F, 2F).texOffs(92, 42).addBox(-0.4F, -0.2F, -1F, 0.8F, 2.4F, 2F).texOffs(98, 42).addBox(-0.6F, 4F, -1F, 1.2F, 2.4F, 2F).texOffs(106, 42).addBox(-0.4F, 8.2F, -1F, 0.8F, 2.4F, 2F).texOffs(84, 0).addBox(-4.5F, -24.25F, -1.1F, 9F, 2.5F, 2.2F).texOffs(34, 0).addBox(-1.2F, -37F, -1.2F, 2.4F, 8F, 2.4F).texOffs(0, 53).addBox(-1.5F, -36.9F, -1.5F, 3F, 0.8F, 3F).texOffs(12, 53).addBox(-1.5F, -33.4F, -1.5F, 3F, 0.8F, 3F).texOffs(24, 53).addBox(-1.5F, -29.9F, -1.5F, 3F, 0.8F, 3F).texOffs(108, 0).addBox(-2F, -39F, -2F, 4F, 2F, 4F).texOffs(46, 0).addBox(-2.5F, -43F, -2.5F, 5F, 4F, 5F).texOffs(36, 53).addBox(-1.2F, -42.2F, -2.8F, 2.4F, 2.4F, 0.4F).texOffs(44, 53).addBox(-1.2F, -42.2F, 2.4F, 2.4F, 2.4F, 0.4F).texOffs(52, 53).addBox(0.9142F, -45.4F, 0.9142F, 1F, 2.4F, 1F).texOffs(56, 53).addBox(-1.9142F, -45.4F, 0.9142F, 1F, 2.4F, 1F).texOffs(60, 53).addBox(-1.9142F, -45.4F, -1.9142F, 1F, 2.4F, 1F).texOffs(64, 53).addBox(0.9142F, -45.4F, -1.9142F, 1F, 2.4F, 1F).texOffs(68, 53).addBox(-0.8F, -46F, -0.8F, 1.6F, 2F, 1.6F), PartPose.offset(0F, 0F, 0F));
		PartDefinition guard = bb_main.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(0, 48).addBox(-12F, -1F, -1.3F, 24F, 2F, 2.6F).texOffs(66, 0).addBox(-2.5F, -2F, -1.7F, 5F, 4F, 3.4F).texOffs(76, 53).addBox(-1.2F, -1.2F, -2.2F, 2.4F, 2.4F, 0.6F).texOffs(54, 48).addBox(-12.8F, -1.5F, -0.8F, 1.6F, 3F, 1.6F).texOffs(26, 57).addBox(-12.25F, 2.05F, -0.25F, 0.5F, 1.1F, 0.5F).texOffs(30, 57).addBox(-12.25F, 3.35F, -0.25F, 0.5F, 1.1F, 0.5F).texOffs(34, 57).addBox(-12.25F, 4.65F, -0.25F, 0.5F, 1.1F, 0.5F).texOffs(38, 57).addBox(-12.25F, 5.95F, -0.25F, 0.5F, 1.1F, 0.5F).texOffs(0, 42).addBox(-14.5F, 7.6F, -2.5F, 5F, 0.8F, 5F).texOffs(62, 48).addBox(-13.8F, 7.1F, -1.8F, 3.6F, 0.6F, 3.6F).texOffs(78, 48).addBox(11.2F, -1.5F, -0.8F, 1.6F, 3F, 1.6F).texOffs(42, 57).addBox(11.75F, 2.05F, -0.25F, 0.5F, 1.1F, 0.5F).texOffs(46, 57).addBox(11.75F, 3.35F, -0.25F, 0.5F, 1.1F, 0.5F).texOffs(50, 57).addBox(11.75F, 4.65F, -0.25F, 0.5F, 1.1F, 0.5F).texOffs(54, 57).addBox(11.75F, 5.95F, -0.25F, 0.5F, 1.1F, 0.5F).texOffs(20, 42).addBox(9.5F, 7.6F, -2.5F, 5F, 0.8F, 5F).texOffs(86, 48).addBox(10.2F, 7.1F, -1.8F, 3.6F, 0.6F, 3.6F), PartPose.offset(0F, -27F, 0F));
		PartDefinition wing_l = guard.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(84, 53).addBox(-3.3F, -1.7F, -0.8F, 2.6F, 1.4F, 1.6F).texOffs(94, 53).addBox(-5.7F, -2.225F, -0.7F, 2.6F, 1.25F, 1.4F).texOffs(104, 53).addBox(-8.1F, -2.75F, -0.6F, 2.6F, 1.1F, 1.2F).texOffs(58, 57).addBox(-10.5F, -3.275F, -0.5F, 2.6F, 0.95F, 1F), PartPose.offsetAndRotation(-2.5F, -1F, 0F, 0F, 0F, -0.2F));
		PartDefinition wing_r = guard.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(114, 53).addBox(0.7F, -1.7F, -0.8F, 2.6F, 1.4F, 1.6F).texOffs(0, 57).addBox(3.1F, -2.225F, -0.7F, 2.6F, 1.25F, 1.4F).texOffs(10, 57).addBox(5.5F, -2.75F, -0.6F, 2.6F, 1.1F, 1.2F).texOffs(66, 57).addBox(7.9F, -3.275F, -0.5F, 2.6F, 0.95F, 1F), PartPose.offsetAndRotation(2.5F, -1F, 0F, 0F, 0F, 0.2F));

        return LayerDefinition.create(meshdefinition, 128, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        bb_main.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
