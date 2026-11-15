package de.jakob.lotm.rendering.hanged_man;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class ExtraArmsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "extra_arms"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/extra_arms.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/extra_arms_glow.png");

    private static final String[] ARMS = {"upper_left", "upper_right", "lower_left", "lower_right"};

    private final ModelPart torso;
    private final ModelPart[] arms = new ModelPart[4];

    public ExtraArmsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        torso = models.bakeLayer(LAYER).getChild("torso");
        for (int i = 0; i < 4; i++) arms[i] = torso.getChild(ARMS[i]);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition torso = mesh.getRoot().addOrReplaceChild("torso", CubeListBuilder.create(), PartPose.ZERO);
        float[][] pivots = {{4.6f, 3.2f, 1.4f}, {-4.6f, 3.2f, 1.4f}, {4.2f, 6.8f, 1.0f}, {-4.2f, 6.8f, 1.0f}};
        for (int i = 0; i < 4; i++) {
            torso.addOrReplaceChild(ARMS[i], CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-1.5f, -1f, -1.5f, 3f, 13f, 3f)
                            .texOffs(12, 0).addBox(-1.4f, 11f, -0.5f, 1f, 4f, 1f)
                            .texOffs(12, 0).addBox(0.4f, 11f, -0.5f, 1f, 4f, 1f),
                    PartPose.offset(pivots[i][0], pivots[i][1], pivots[i][2]));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
        HangedManComponent data = player.getData(ModAttachments.HANGED_MAN_COMPONENT);
        if (data.getForm() != HangedManComponent.FORM_NORMAL || !data.hasExtraArms(player.level().getGameTime())) return;

        PlayerModel<AbstractClientPlayer> parent = getParentModel();
        torso.copyFrom(parent.body);
        float attack = parent.attackTime;
        for (int i = 0; i < 4; i++) {
            ModelPart arm = arms[i];
            arm.resetPose();
            float side = (i % 2 == 0) ? 1f : -1f;
            boolean lower = i >= 2;
            float phase = (lower ? Mth.PI : 0f) + (side > 0 ? 0f : Mth.PI);
            arm.xRot = Mth.cos(limbSwing * 0.6662f + phase) * 0.9f * limbSwingAmount + Mth.sin(age * 0.09f + i) * 0.06f + 0.15f;
            arm.zRot = side * (lower ? 0.55f : 0.32f) + side * Mth.sin(age * 0.07f + i * 1.3f) * 0.05f;
            arm.yRot = side * (lower ? -0.25f : -0.1f);
            if (attack > 0) {
                float swing = Mth.sin(Mth.sqrt(attack) * Mth.PI);
                float delay = Mth.sin(Mth.clamp(attack * 1.4f - (lower ? 0.35f : 0.15f), 0, 1) * Mth.PI);
                arm.xRot -= (lower ? delay : swing) * 1.9f;
                arm.zRot -= side * (lower ? delay : swing) * 0.4f;
            }
        }
        torso.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        int glow = (int) (110 + 145 * FleshBodyLayer.heartbeat(age + player.getId() * 3));
        torso.render(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, glow, glow, glow));
    }
}
