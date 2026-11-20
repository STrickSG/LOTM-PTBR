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
import net.minecraft.client.model.geom.builders.CubeDeformation;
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

public class FleshBodyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation SUIT = layer("flesh_suit");
    public static final ModelLayerLocation PLATES = layer("hardened_skin");
    public static final ModelLayerLocation MANTLE = layer("flesh_mantle");

    private static final ResourceLocation CLOAK_TEX = tex("flesh_cloak");
    private static final ResourceLocation CLOAK_GLOW = tex("flesh_cloak_glow");
    private static final ResourceLocation PLATE_TEX = tex("hardened_skin");
    private static final ResourceLocation MANTLE_TEX = tex("flesh_mantle");
    private static final ResourceLocation MANTLE_GLOW = tex("flesh_mantle_glow");

    private final PlayerModel<AbstractClientPlayer> suit;
    private final PlayerModel<AbstractClientPlayer> plates;
    private final ModelPart mantle;

    public FleshBodyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        suit = new PlayerModel<>(models.bakeLayer(SUIT), false);
        plates = new PlayerModel<>(models.bakeLayer(PLATES), false);
        mantle = models.bakeLayer(MANTLE).getChild("mantle");
        for (PlayerModel<AbstractClientPlayer> model : java.util.List.of(suit, plates)) {
            model.hat.visible = false;
            model.jacket.visible = false;
            model.leftSleeve.visible = false;
            model.rightSleeve.visible = false;
            model.leftPants.visible = false;
            model.rightPants.visible = false;
        }
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, name), "main");
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/" + name + ".png");
    }

    public static LayerDefinition createSuit() {
        return LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.34f), false), 64, 64);
    }

    public static LayerDefinition createPlates() {
        return LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.14f), false), 64, 64);
    }

    public static LayerDefinition createMantle() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(0, 0).addBox(-6f, 0f, 0f, 12f, 20f, 1f),
                PartPose.offset(0f, 0f, 2.6f));
        return LayerDefinition.create(mesh, 64, 32);
    }

    public static float heartbeat(float age) {
        float t = (age % 24f) / 24f;
        float a = Math.max(0, 1 - Math.abs(t - 0.1f) * 12f);
        float b = Math.max(0, 1 - Math.abs(t - 0.28f) * 12f) * 0.7f;
        return Math.max(a, b);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
        HangedManComponent data = player.getData(ModAttachments.HANGED_MAN_COMPONENT);
        if (data.getForm() != HangedManComponent.FORM_NORMAL) return;

        if (data.isHardened(player.level().getGameTime())) {
            getParentModel().copyPropertiesTo(plates);
            plates.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(PLATE_TEX)), light, OverlayTexture.NO_OVERLAY, -1);
        }

        boolean devouring = data.getDevouring() >= 0;
        if (!data.hasCloak() && !devouring) return;

        getParentModel().copyPropertiesTo(suit);
        float beat = heartbeat((age + player.getId()) * (devouring ? 1.8f : 1f));
        int tone = (int) (225 + 30 * beat);
        suit.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(CLOAK_TEX)), light, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, tone, tone, tone));
        int glow = (int) (90 + 165 * beat);
        suit.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(CLOAK_GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, glow, glow, glow));

        if (!data.hasCloak()) return;
        ModelPart body = getParentModel().body;
        mantle.x = body.x;
        mantle.y = body.y;
        mantle.z = body.z + (player.isCrouching() ? 1.2f : 2.6f);
        double dx = Mth.lerp(partialTick, player.xCloakO, player.xCloak) - Mth.lerp(partialTick, player.xo, player.getX());
        double dz = Mth.lerp(partialTick, player.zCloakO, player.zCloak) - Mth.lerp(partialTick, player.zo, player.getZ());
        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(bodyYaw);
        double cos = -Mth.cos(bodyYaw);
        float back = Mth.clamp((float) (dx * sin + dz * cos) * 100f, 0f, 120f);
        float sway = Mth.sin(age * 0.07f) * 2.5f;
        mantle.xRot = body.xRot + (6f + back * 0.6f + sway + (player.isCrouching() ? 20f : 0f)) * Mth.DEG_TO_RAD;
        mantle.yRot = body.yRot;
        mantle.zRot = Mth.sin(age * 0.05f) * 0.03f;
        mantle.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(MANTLE_TEX)), light, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, tone, tone, tone));
        mantle.render(poseStack, buffer.getBuffer(RenderType.eyes(MANTLE_GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, glow, glow, glow));
    }
}
