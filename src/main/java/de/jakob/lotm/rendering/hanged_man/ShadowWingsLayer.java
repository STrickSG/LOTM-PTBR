package de.jakob.lotm.rendering.hanged_man;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.ClientBeyonderCache;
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

public class ShadowWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "shadow_wings"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/shadow_wings.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/shadow_wings_glow.png");

    private final ModelPart torso;
    private final ModelPart left;
    private final ModelPart leftTip;
    private final ModelPart right;
    private final ModelPart rightTip;

    public ShadowWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        torso = models.bakeLayer(LAYER).getChild("torso");
        left = torso.getChild("left");
        leftTip = left.getChild("left_tip");
        right = torso.getChild("right");
        rightTip = right.getChild("right_tip");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition torso = mesh.getRoot().addOrReplaceChild("torso", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition left = torso.addOrReplaceChild("left", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(0f, -1f, 0f, 12f, 2f, 1f)
                        .texOffs(0, 4).addBox(0f, -1f, 0.5f, 12f, 16f, 0f),
                PartPose.offsetAndRotation(1.5f, 2f, 2.2f, 0f, -0.35f, -0.2f));
        left.addOrReplaceChild("left_tip", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(0f, -1f, 0f, 10f, 2f, 1f)
                        .texOffs(0, 26).addBox(0f, -1f, 0.5f, 10f, 18f, 0f),
                PartPose.offsetAndRotation(12f, 0f, 0f, 0f, 0.3f, 0f));
        PartDefinition right = torso.addOrReplaceChild("right", CubeListBuilder.create()
                        .texOffs(0, 0).mirror().addBox(-12f, -1f, 0f, 12f, 2f, 1f)
                        .texOffs(0, 4).mirror().addBox(-12f, -1f, 0.5f, 12f, 16f, 0f),
                PartPose.offsetAndRotation(-1.5f, 2f, 2.2f, 0f, 0.35f, 0.2f));
        right.addOrReplaceChild("right_tip", CubeListBuilder.create()
                        .texOffs(0, 22).mirror().addBox(-10f, -1f, 0f, 10f, 2f, 1f)
                        .texOffs(0, 26).mirror().addBox(-10f, -1f, 0.5f, 10f, 18f, 0f),
                PartPose.offsetAndRotation(-12f, 0f, 0f, 0f, -0.3f, 0f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static boolean shouldRender(AbstractClientPlayer player) {
        if (!"hanged_man".equals(ClientBeyonderCache.getPathway(player.getUUID())) || ClientBeyonderCache.getSequence(player.getUUID()) > 2) return false;
        return LOTMCraft.abilityHandler.getById("angel_authority_flight") instanceof ToggleAbility flight && flight.isActiveForEntity(player);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
        if (!shouldRender(player)) return;
        torso.copyFrom(getParentModel().body);
        left.resetPose();
        right.resetPose();
        leftTip.resetPose();
        rightTip.resetPose();
        float beat = Mth.sin(age * (player.getAbilities().flying ? 0.35f : 0.1f));
        left.yRot += beat * 0.45f;
        right.yRot -= beat * 0.45f;
        left.zRot -= beat * 0.15f;
        right.zRot += beat * 0.15f;
        leftTip.yRot += Mth.sin(age * 0.35f - 0.8f) * 0.3f;
        rightTip.yRot -= Mth.sin(age * 0.35f - 0.8f) * 0.3f;
        torso.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        int glow = (int) (140 + 115 * Mth.sin(age * 0.12f));
        torso.render(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, glow, glow, glow));
    }
}
