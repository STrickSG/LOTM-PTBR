package de.jakob.lotm.rendering.hanged_man;

import de.jakob.lotm.entity.client.severed_limb.SeveredLimbEntityRenderer;
import de.jakob.lotm.beyonders.permanentWounds.WoundLimbs;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.hanged_man.FleshRugAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway.*;
import de.jakob.lotm.rendering.HudTheme;
import de.jakob.lotm.rendering.AbilityHotBarRenderer;
import de.jakob.lotm.rendering.HudWidgets;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class HangedManClientEvents {

    private static final ResourceLocation POOL = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/blood_pool.png");
    private static final ResourceLocation HIGHLIGHT = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/blood_pool_highlight.png");
    private static final int SEGMENTS = 32;
    private static final int RINGS = 5;

    private static final ResourceLocation RUG = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/devour_flesh.png");
    private static final ResourceLocation RUG_GLOW = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/devour_flesh_glow.png");
    private static java.lang.reflect.Field SHADOW_RADIUS;
    private static boolean cameraOnHost = false;
    private static float shownReserve = -1;

    private HangedManClientEvents() {
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ShadowHoundModel.LAYER_LOCATION, ShadowHoundModel::createBodyLayer);
        event.registerLayerDefinition(ShadowRavenModel.LAYER_LOCATION, ShadowRavenModel::createBodyLayer);
        event.registerLayerDefinition(ShadowStalkerModel.LAYER_LOCATION, ShadowStalkerModel::createBodyLayer);
        event.registerLayerDefinition(ShadowChrysalisModel.LAYER_LOCATION, ShadowChrysalisModel::createBodyLayer);
        event.registerLayerDefinition(FleshLumpModel.LAYER_LOCATION, FleshLumpModel::createBodyLayer);
        event.registerLayerDefinition(FleshServantModel.LAYER_LOCATION, FleshServantModel::createBodyLayer);
        event.registerLayerDefinition(FleshBodyLayer.SUIT, FleshBodyLayer::createSuit);
        event.registerLayerDefinition(FleshBodyLayer.PLATES, FleshBodyLayer::createPlates);
        event.registerLayerDefinition(FleshBodyLayer.MANTLE, FleshBodyLayer::createMantle);
        event.registerLayerDefinition(ExtraArmsLayer.LAYER, ExtraArmsLayer::createLayer);
        event.registerLayerDefinition(BlackArmorLayer.LAYER, BlackArmorLayer::createLayer);
        event.registerLayerDefinition(TrinityHeadsLayer.LAYER, TrinityHeadsLayer::createLayer);
        event.registerLayerDefinition(ShadowWingsLayer.LAYER, ShadowWingsLayer::createLayer);
        event.registerLayerDefinition(HangedManMythicalModel.LAYER_LOCATION, HangedManMythicalModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SHADOW_HOUND.get(), ShadowHoundRenderer::new);
        event.registerEntityRenderer(ModEntities.SEVERED_LIMB.get(), SeveredLimbEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_RAVEN.get(), ShadowRavenRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_STALKER.get(), ShadowStalkerRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_CHRYSALIS.get(), ShadowChrysalisRenderer::new);
        event.registerEntityRenderer(ModEntities.FLESH_BOMB.get(), FleshLumpRenderer::new);
        event.registerEntityRenderer(ModEntities.FLESH_BULLET.get(), FleshLumpRenderer::new);
        event.registerEntityRenderer(ModEntities.FLESH_SERVANT.get(), FleshServantRenderer::new);
        event.registerEntityRenderer(ModEntities.CORROSIVE_BLOOD_POOL.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_CAGE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.DARKNESS_OCEAN.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.DEVOURING_DARKNESS.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.DEPRAVED_SHADOW.get(), DepravedShadowRenderer::new);
        event.registerEntityRenderer(ModEntities.RISEN_SHADOW.get(), RisenShadowRenderer::new);
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new FleshBodyLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new ExtraArmsLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new HangedManEntityLayer<>(renderer));
                renderer.addLayer(new BlackArmorLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new TrinityHeadsLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new ShadowWingsLayer(renderer, event.getEntityModels()));
            }
        }
        for (EntityType<?> type : event.getEntityTypes()) {
            if (event.getRenderer(type) instanceof LivingEntityRenderer living) {
                living.addLayer(new HangedManEntityLayer(living));
            }
        }
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "flesh_reserve"),
                (graphics, delta) -> renderReserve(graphics, delta.getGameTimeDeltaPartialTick(false)));
    }

    private static void renderReserve(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;
        if (!"hanged_man".equals(ClientBeyonderCache.getPathway(player.getUUID())) || ClientBeyonderCache.getSequence(player.getUUID()) > 6) {
            shownReserve = -1;
            return;
        }
        float reserve = Mth.clamp(player.getData(ModAttachments.HANGED_MAN_COMPONENT).getFleshReserve() / HangedManUtil.maxReserve(ClientBeyonderCache.getSequence(player.getUUID())), 0f, 1f);
        shownReserve = shownReserve < 0 ? reserve : Mth.lerp(0.15f, shownReserve, reserve);
        int w = 82;
        int h = 10;
        int iconX = graphics.guiWidth() / 2 - 91 - 22 - 5 - (player.getOffhandItem().isEmpty() ? 0 : 30) - AbilityHotBarRenderer.getSideOffset();
        int x = iconX - w - 6;
        int y = graphics.guiHeight() - 11 - h / 2;
        float time = (player.tickCount + partial) / 20f;
        HudWidgets.drawTube(graphics, x, y, w, h, shownReserve, 0xFFB01628, time, shownReserve < 0.2f);
        graphics.drawString(mc.font, Component.translatable("hud.lotmcraft.flesh_reserve"), x + 3, y - mc.font.lineHeight, HudTheme.PARCHMENT_DIM, true);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        for (Player player : mc.level.players()) {
            Pose desired = WoundLimbs.desiredPose(player);
            if (player.getForcedPose() != desired) player.setForcedPose(desired);
        }
        HangedManComponent own = mc.player.getData(ModAttachments.HANGED_MAN_COMPONENT);
        Entity host = own.isInHost() ? mc.level.getEntity(own.getHostId()) : null;
        if (host != null) {
            if (mc.getCameraEntity() != host) mc.setCameraEntity(host);
            cameraOnHost = true;
        } else if (cameraOnHost) {
            mc.setCameraEntity(mc.player);
            cameraOnHost = false;
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && player.getData(ModAttachments.HANGED_MAN_COMPONENT).getForm() != HangedManComponent.FORM_NORMAL) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        HangedManComponent data = player.getData(ModAttachments.HANGED_MAN_COMPONENT);
        applyShadow(event.getRenderer(), data.getShadowCharges() <= 0 && HangedManUtil.PATHWAY.equals(ClientBeyonderCache.getPathway(player.getUUID()))
                && ClientBeyonderCache.getSequence(player.getUUID()) <= 3);
        if (data.getForm() == HangedManComponent.FORM_NORMAL) return;
        event.setCanceled(true);
        if (data.isPuddle() || data.getForm() == HangedManComponent.FORM_REBUILDING) {
            renderPuddle((AbstractClientPlayer) player, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        } else if (data.getForm() == HangedManComponent.FORM_RUG) {
            renderRug((AbstractClientPlayer) player, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        }
    }

    private static void applyShadow(EntityRenderer<?> renderer, boolean shadowless) {
        try {
            if (SHADOW_RADIUS == null) {
                SHADOW_RADIUS = EntityRenderer.class.getDeclaredField("shadowRadius");
                SHADOW_RADIUS.setAccessible(true);
            }
            SHADOW_RADIUS.setFloat(renderer, shadowless ? 0f : 0.5f);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    private static void renderRug(AbstractClientPlayer player, float partial, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = player.tickCount + partial;
        int cells = 14;
        float half = (float) FleshRugAbility.HALF_SIZE;
        float cell = half * 2 / cells;
        float[][] height = new float[cells + 1][cells + 1];
        for (int i = 0; i <= cells; i++) {
            for (int j = 0; j <= cells; j++) {
                float x = -half + i * cell, z = -half + j * cell;
                float edge = Math.min(Math.min(i, cells - i), Math.min(j, cells - j)) / (float) cells;
                height[i][j] = 0.03f + 0.06f * Mth.sin(x * 1.3f + time * 0.18f) * Mth.cos(z * 1.1f - time * 0.14f) * Math.min(1f, edge * 4f)
                        + 0.05f * Math.min(1f, edge * 3f);
            }
        }
        poseStack.pushPose();
        Matrix4f m = poseStack.last().pose();
        PoseStack.Pose pose = poseStack.last();
        int glow = (int) (90 + 140 * FleshBodyLayer.heartbeat(time));
        rugSheet(buffers.getBuffer(RenderType.entityCutoutNoCull(RUG)), m, pose, height, cells, cell, half, 0f, 255, light);
        rugSheet(buffers.getBuffer(RenderType.eyes(RUG_GLOW)), m, pose, height, cells, cell, half, 0.002f, glow, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    private static void rugSheet(VertexConsumer consumer, Matrix4f m, PoseStack.Pose pose, float[][] height, int cells, float cell, float half,
                                 float lift, int tone, int light) {
        for (int i = 0; i < cells; i++) {
            for (int j = 0; j < cells; j++) {
                int[][] quad = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                for (int[] v : quad) {

                    float x = -half + v[0] * cell, z = -half + v[1] * cell;
                    float u = v[0] / (float) cells * 2f, w = v[1] / (float) cells * 2f;
                    consumer.addVertex(m, x, height[v[0]][v[1]] + lift, z).setColor(tone, tone, tone, 255).setUv(u, w)
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
                }
            }
        }
    }

    private static void renderPuddle(AbstractClientPlayer player, float partial, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = player.tickCount + partial;
        Vec3 velocity = new Vec3(player.getX() - player.xo, 0, player.getZ() - player.zo);
        double speed = Math.min(0.4, velocity.length());
        double dirX = speed > 1.0E-3 ? velocity.x / velocity.length() : 0;
        double dirZ = speed > 1.0E-3 ? velocity.z / velocity.length() : 0;
        float stretch = (float) (1 + speed * 4.5);
        float form = Mth.clamp(time / 10f, 0f, 1f);
        float baseRadius = 0.78f * (0.4f + 0.6f * form);
        double worldX = Mth.lerp(partial, player.xo, player.getX());
        double worldZ = Mth.lerp(partial, player.zo, player.getZ());

        float[][] px = new float[RINGS + 1][SEGMENTS + 1];
        float[][] py = new float[RINGS + 1][SEGMENTS + 1];
        float[][] pz = new float[RINGS + 1][SEGMENTS + 1];
        for (int ring = 0; ring <= RINGS; ring++) {
            float rn = ring / (float) RINGS;
            for (int seg = 0; seg <= SEGMENTS; seg++) {
                float angle = seg / (float) SEGMENTS * Mth.TWO_PI;
                float wobble = 1 + 0.10f * Mth.sin(3 * angle + time * 0.11f) + 0.06f * Mth.sin(5 * angle - time * 0.17f)
                        + 0.04f * Mth.sin(7 * angle + time * 0.07f);
                float r = baseRadius * rn * wobble;
                double x = Math.cos(angle) * r;
                double z = Math.sin(angle) * r;
                double along = x * dirX + z * dirZ;
                double factor = along < 0 ? stretch : 1 + (stretch - 1) * 0.3;
                x += dirX * along * (factor - 1);
                z += dirZ * along * (factor - 1);
                float height = 0.16f * (float) Math.pow(1 - rn * rn, 1.4) * (1 + 0.15f * Mth.sin(time * 0.2f + angle * 2)) * form;
                px[ring][seg] = (float) x;
                py[ring][seg] = 0.015f + height;
                pz[ring][seg] = (float) z;
            }
        }

        poseStack.pushPose();
        Matrix4f m = poseStack.last().pose();
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(POOL));
        float scroll = time * 0.004f;
        for (int ring = 0; ring < RINGS; ring++) {
            for (int seg = 0; seg < SEGMENTS; seg++) {
                int[][] quad = {{ring, seg}, {ring + 1, seg}, {ring + 1, seg + 1}, {ring, seg + 1}};
                for (int[] v : quad) {
                    float x = px[v[0]][v[1]], y = py[v[0]][v[1]], z = pz[v[0]][v[1]];
                    float shade = 0.72f + 0.28f * (1 - v[0] / (float) RINGS) + 0.12f * (float) (-x - z);
                    int c = (int) (Mth.clamp(shade, 0.4f, 1.15f) * 220);
                    int alpha = v[0] == RINGS ? 170 : 245;
                    float u = (float) (worldX + x) * 0.35f + scroll;
                    float vv = (float) (worldZ + z) * 0.35f - scroll * 0.7f;
                    consumer.addVertex(m, x, y, z).setColor(Math.min(255, c), Math.min(255, (int) (c * 0.9f)), Math.min(255, (int) (c * 0.9f)), alpha)
                            .setUv(u, vv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
                }
            }
        }

        VertexConsumer shine = buffers.getBuffer(RenderType.entityTranslucentEmissive(HIGHLIGHT));
        float hs = baseRadius * 0.55f;
        float hy = py[0][0] + 0.004f;
        float hx = -baseRadius * 0.18f;
        float hz = -baseRadius * 0.18f;
        int sa = (int) (120 + 60 * Mth.sin(time * 0.12f));
        float[][] corners = {{-hs, -hs, 0, 0}, {-hs, hs, 0, 1}, {hs, hs, 1, 1}, {hs, -hs, 1, 0}};
        for (float[] cnr : corners) {
            shine.addVertex(m, hx + cnr[0], hy, hz + cnr[1] * 0.7f).setColor(255, 225, 225, sa).setUv(cnr[2], cnr[3])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        }
        poseStack.popPose();
    }
}
