package de.jakob.lotm.entity.client.severed_limb;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.custom.SeveredLimbItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class SeveredLimbItemRenderer extends BlockEntityWithoutLevelRenderer {
    private PlayerModel<AbstractClientPlayer> wide;
    private PlayerModel<AbstractClientPlayer> slim;

    public SeveredLimbItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private SeveredLimbItemRenderer renderer;

            @Override
            public @NotNull BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new SeveredLimbItemRenderer();
                return renderer;
            }
        }, ModItems.SEVERED_LIMB.get());
    }

    private static PlayerSkin skin(CompoundTag tag) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!tag.hasUUID("owner")) return DefaultPlayerSkin.get(new UUID(0L, 0L));
        UUID owner = tag.getUUID("owner");
        Player player = minecraft.level == null ? null : minecraft.level.getPlayerByUUID(owner);
        if (player instanceof AbstractClientPlayer clientPlayer) return clientPlayer.getSkin();
        if (!tag.contains("textures")) return DefaultPlayerSkin.get(owner);
        GameProfile profile = new GameProfile(owner, tag.getString("name"));
        profile.getProperties().put("textures", new Property("textures", tag.getString("textures"), tag.contains("signature") ? tag.getString("signature") : null));
        return minecraft.getSkinManager().getInsecureSkin(profile);
    }

    @Override
    public void renderByItem(@NotNull ItemStack stack, @NotNull ItemDisplayContext context, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, int overlay) {
        if (wide == null) {
            wide = new PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        CompoundTag tag = SeveredLimbItem.data(stack);
        int part = tag.getInt("part");
        PlayerSkin skin = skin(tag);
        boolean thin = skin.model() == PlayerSkin.Model.SLIM;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (part != 5) pose.mulPose(Axis.ZP.rotationDegrees(45f));
        pose.scale(-1f, -1f, 1f);
        SeveredLimbEntityRenderer.drawPart(thin ? slim : wide, thin, part, pose, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light);
        pose.popPose();
    }
}
