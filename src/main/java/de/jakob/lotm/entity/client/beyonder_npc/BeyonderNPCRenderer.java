package de.jakob.lotm.entity.client.beyonder_npc;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.beyonders.quest.dialogue.NpcPersonality;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.npc.FactionNPCEntity;
import de.jakob.lotm.faction.ClientFactions;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.faction.PlayerFactions;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.rendering.moon.MoonFormClient;
import de.jakob.lotm.rewards.ContestRewards;
import de.jakob.lotm.util.shapeShifting.PlayerSkinData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class BeyonderNPCRenderer extends MobRenderer<BeyonderNPCEntity, PlayerModel<BeyonderNPCEntity>> {
    private final PlayerModel<BeyonderNPCEntity> wideModel;
    private final PlayerModel<BeyonderNPCEntity> slimModel;
    private static final double LEADER_TAG_RANGE = 24.0;

    public BeyonderNPCRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wideModel = this.model;
        this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(new TradeIndicatorLayer(this));
        this.addLayer(new PuppetSoldierLayer(this, context.getModelSet()));
    }

    @Override
    public void render(BeyonderNPCEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (MoonFormClient.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight)) return;
        // switch the active model every frame (the renderer is shared, so it must not keep the last NPC's choice)
        boolean slim = entity.getTargetPlayerUUID()
                .map(PlayerSkinData::isSlimModel)
                .orElseGet(() -> ContestRewards.isSlimSkin(entity.getSkinName()));
        this.model = slim ? slimModel : wideModel;

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    protected boolean shouldShowName(BeyonderNPCEntity entity) {
        if (BrassUi.isRenderingPortrait()) return false;
        if (super.shouldShowName(entity)) return true;
        if (!Minecraft.renderNames() || entity.isRogue() || entity.isInvisible()) return false;
        if (entity instanceof FactionNPCEntity factionNpc && factionNpc.isLeader()
                && this.entityRenderDispatcher.distanceToSqr(entity) < LEADER_TAG_RANGE * LEADER_TAG_RANGE) return true;
        return entity == this.entityRenderDispatcher.crosshairPickEntity;
    }

    @Override
    protected void renderNameTag(BeyonderNPCEntity entity, Component displayName, PoseStack poseStack, MultiBufferSource buffer, int packedLight, float partialTick) {
        if (!entity.isRogue()) {
            Component name = entity.hasCustomName() ? displayName : Component.literal(NpcPersonality.name(entity));
            displayName = name.copy()
                    .append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("faction.lotmcraft." + entity.getFactionId()).withColor(relationColor(entity.getFactionId())));
        }
        super.renderNameTag(entity, displayName, poseStack, buffer, packedLight, partialTick);

        if (entity instanceof FactionNPCEntity factionNpc && factionNpc.leaderRank() != null) {
            FactionRank rank = factionNpc.leaderRank();
            Component title = Component.literal("★ ")
                    .append(Component.translatableWithFallback("faction.lotmcraft." + entity.getFactionId() + ".rank." + rank.getSerializedName(), rank.genericTitle().getString()))
                    .append(" ★")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            poseStack.pushPose();
            poseStack.translate(0.0, 0.27, 0.0);
            super.renderNameTag(entity, title, poseStack, buffer, packedLight, partialTick);
            poseStack.popPose();
        }
    }

    private static int relationColor(String factionId) {
        Player viewer = Minecraft.getInstance().player;
        if (viewer == null) return 0xFFAA00;
        FactionData data = PlayerFactions.get(viewer);
        if (data.isMemberOf(factionId)) return 0x55FFFF;
        if (data.isMember() && ClientFactions.areAllies(factionId, data.getFaction())) return 0x55FF55;
        if (data.isMember() && ClientFactions.areEnemies(factionId, data.getFaction())) return 0xFF5555;
        return switch (data.getStanding(factionId)) {
            case HOSTILE -> 0xFF5555;
            case DISLIKED -> 0xFFAA55;
            case NEUTRAL -> 0xFFAA00;
            case FRIENDLY -> 0x8FD694;
            case HONORED -> 0x6FE0E0;
        };
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(BeyonderNPCEntity entity) {
        if (entity.getTargetPlayerUUID().isPresent()) {

            // try to get the cached skin
            ResourceLocation cached = PlayerSkinData.getSkinTexture(entity.getTargetPlayerUUID().get());
            if (cached != null) {
                return cached;
            }

            // trigger background fetch if not cached
            PlayerSkinData.fetchAndCacheSkin(entity.getTargetPlayerUUID().get());

            // return vanilla default (should be the same skin as the player even for non original minecraft)
            return DefaultPlayerSkin.get(entity.getTargetPlayerUUID().get()).texture();
        }
        else {
            return entity.getSkinTexture();
        }
    }
}