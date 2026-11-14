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

public class TrinityHeadsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "trinity_heads"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/trinity_heads.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/trinity_heads_glow.png");

    private final ModelPart torso;
    private final ModelPart young;
    private final ModelPart old;

    public TrinityHeadsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        torso = models.bakeLayer(LAYER).getChild("torso");
        young = torso.getChild("young");
        old = torso.getChild("old");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition torso = mesh.getRoot().addOrReplaceChild("torso", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition young = torso.addOrReplaceChild("young", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-1.5f, -2f, -1.5f, 3f, 3f, 3f)
                        .texOffs(0, 0).addBox(-3.5f, -8.5f, -3.5f, 7f, 7f, 7f),
                PartPose.offsetAndRotation(6.5f, -0.5f, 0.5f, 0f, -0.25f, 0.28f));
        PartDefinition old = torso.addOrReplaceChild("old", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-1.5f, -2f, -1.5f, 3f, 3f, 3f)
                        .texOffs(0, 16).addBox(-3.5f, -8.5f, -3.5f, 7f, 7f, 7f)
                        .texOffs(0, 32).addBox(-3f, -2.5f, -4f, 6f, 3f, 1f),
                PartPose.offsetAndRotation(-6.5f, -0.5f, 0.5f, 0f, 0.25f, -0.28f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
        HangedManComponent data = player.getData(ModAttachments.HANGED_MAN_COMPONENT);
        if (!data.hasTrinity() || data.getForm() != HangedManComponent.FORM_NORMAL || data.getTrinityHeads() <= 0) return;
        torso.copyFrom(getParentModel().body);
        young.resetPose();
        old.resetPose();
        young.yRot += Mth.sin(age * 0.05f) * 0.4f + netHeadYaw * Mth.DEG_TO_RAD * 0.3f;
        young.xRot += Mth.sin(age * 0.07f + 1f) * 0.15f;
        old.yRot += Mth.sin(age * 0.04f + 2f) * 0.35f - netHeadYaw * Mth.DEG_TO_RAD * 0.2f;
        old.xRot += Mth.cos(age * 0.06f) * 0.12f + 0.1f;
        old.visible = data.getTrinityHeads() >= 2;
        torso.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        int glow = (int) (180 + 75 * Mth.sin(age * 0.15f));
        torso.render(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, glow, glow, glow));
    }
}
