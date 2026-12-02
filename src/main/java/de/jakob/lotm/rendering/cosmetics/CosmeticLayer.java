package de.jakob.lotm.rendering.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rewards.ContestRewards;
import de.jakob.lotm.rewards.RewardCosmetic;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.List;

public class CosmeticLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private final CosmeticRavenModel raven;

    public CosmeticLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        this.raven = new CosmeticRavenModel(models.bakeLayer(CosmeticRavenModel.LAYER));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        List<String> ids = ClientCosmetics.get(player.getUUID());
        if (ids.isEmpty()) return;
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        for (String id : ids) {
            RewardCosmetic cosmetic = ContestRewards.cosmeticById(id);
            if (cosmetic == null) continue;
            switch (cosmetic.look) {
                case GLITCH_CROWN -> {
                    if (model.head.visible) GlitchCrownRenderer.render(pose, buffers, player, model.head, age);
                }
                case CHAIN_GLASSES -> {
                    if (model.head.visible) ChainGlassesRenderer.render(pose, buffers, player, model.head, light, age, limbSwing, limbSwingAmount);
                }
                case MONOCLE_RAVEN -> {
                    if (model.body.visible) RavenCompanionRenderer.render(pose, buffers, player, model.body, raven, light, age, limbSwing, limbSwingAmount);
                }
                case ANGEL_WINGS -> {
                    if (model.body.visible) AngelWingsRenderer.render(pose, buffers, player, model.body, light, age, limbSwingAmount);
                }
                case DOOR_ORBIT -> {
                    if (model.head.visible) DoorOrbitRenderer.render(pose, buffers, model.head, age);
                }
            }
        }
    }

    @EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
    public static final class Events {

        private Events() {
        }

        @SubscribeEvent
        public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(CosmeticRavenModel.LAYER, CosmeticRavenModel::createLayer);
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (var skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new CosmeticLayer(renderer, event.getEntityModels()));
                }
            }
        }

        @SubscribeEvent
        public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientCosmetics.clear();
        }
    }
}
