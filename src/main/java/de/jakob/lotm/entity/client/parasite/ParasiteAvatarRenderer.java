package de.jakob.lotm.entity.client.parasite;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ParasiteAvatarEntity;
import de.jakob.lotm.util.shapeShifting.PlayerSkinData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ParasiteAvatarRenderer extends LivingEntityRenderer<ParasiteAvatarEntity, PlayerModel<ParasiteAvatarEntity>> {

    private static final Set<UUID> REQUESTED = ConcurrentHashMap.newKeySet();

    private final PlayerModel<ParasiteAvatarEntity> wideModel;
    private final PlayerModel<ParasiteAvatarEntity> slimModel;

    public ParasiteAvatarRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.wideModel = this.getModel();
        this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(ParasiteAvatarEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        PlayerSkin skin = resolveSkin(entity.skinId());
        this.model = skin.model() == PlayerSkin.Model.SLIM ? slimModel : wideModel;
        this.model.rightArmPose = entity.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        this.model.leftArmPose = entity.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(ParasiteAvatarEntity entity) {
        return resolveSkin(entity.skinId()).texture();
    }

    private static PlayerSkin resolveSkin(UUID id) {
        if (id == null) return DefaultPlayerSkin.get(new UUID(0, 0));
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            PlayerInfo info = connection.getPlayerInfo(id);
            if (info != null) return info.getSkin();
        }
        ResourceLocation cached = PlayerSkinData.getSkinTexture(id);
        if (cached != null) {
            return new PlayerSkin(cached, null, null, null,
                    PlayerSkinData.isSlimModel(id) ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, true);
        }
        if (REQUESTED.add(id)) PlayerSkinData.fetchAndCacheSkin(id);
        return DefaultPlayerSkin.get(id);
    }
}
