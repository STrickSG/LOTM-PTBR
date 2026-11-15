package de.jakob.lotm.rendering.hanged_man;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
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

public class BlackArmorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "black_armor"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/black_armor.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/black_armor_glow.png");

    private final HumanoidModel<AbstractClientPlayer> armor;

    public BlackArmorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        armor = new HumanoidModel<>(models.bakeLayer(LAYER));
        armor.hat.visible = false;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(1.15f), 0f);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(0, 32).addBox(-1f, -12.5f, -4.5f, 2f, 4f, 9f), PartPose.ZERO);
        head.addOrReplaceChild("horn_left", CubeListBuilder.create().texOffs(24, 32).addBox(-1f, -4f, -1f, 2f, 4f, 2f),
                PartPose.offsetAndRotation(4.2f, -8.5f, 0f, 0f, 0f, 0.5f));
        head.addOrReplaceChild("horn_right", CubeListBuilder.create().texOffs(24, 32).mirror().addBox(-1f, -4f, -1f, 2f, 4f, 2f),
                PartPose.offsetAndRotation(-4.2f, -8.5f, 0f, 0f, 0f, -0.5f));
        PartDefinition body = root.getChild("body");
        body.addOrReplaceChild("plackart", CubeListBuilder.create().texOffs(0, 48).addBox(-4.5f, 1f, -3.9f, 9f, 6f, 1f), PartPose.ZERO);
        body.addOrReplaceChild("faulds", CubeListBuilder.create().texOffs(24, 48).addBox(-4.5f, 10f, -3.2f, 9f, 4f, 6f, new CubeDeformation(0.4f)), PartPose.ZERO);
        root.getChild("right_arm").addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(40, 32).addBox(-4.8f, -3.6f, -3f, 5f, 4f, 6f, new CubeDeformation(0.3f)), PartPose.ZERO);
        root.getChild("left_arm").addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(40, 32).mirror().addBox(-0.2f, -3.6f, -3f, 5f, 4f, 6f, new CubeDeformation(0.3f)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
        HangedManComponent data = player.getData(ModAttachments.HANGED_MAN_COMPONENT);
        if (!data.hasBlackArmor() || data.getForm() != HangedManComponent.FORM_NORMAL) return;
        getParentModel().copyPropertiesTo(armor);
        armor.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        float strength = 0.35f + 0.65f * data.getArmorCharges() / 3f;
        int glow = (int) (255 * strength * (0.75f + 0.25f * Mth.sin(age * 0.2f)));
        armor.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, glow, glow, glow));
    }
}
