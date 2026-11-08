package de.jakob.lotm.dimension.forsaken_land.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenDarkness;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class ForsakenLandClientEvents {

    private ForsakenLandClientEvents() {}

    private static final ResourceLocation VIGNETTE = ResourceLocation.withDefaultNamespace("textures/misc/vignette.png");
    private static final ResourceLocation DARKNESS_LAYER = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "forsaken_darkness");

    private static final float FOG_FAR = 120f;

    private static boolean wasInside;
    private static int exposure;
    private static int exposurePrev;
    private static int ticks;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        boolean inside = level != null && ForsakenLand.isIn(level);
        if (!inside) {
            if (wasInside) {
                ForsakenStorm.reset();
                exposure = exposurePrev = 0;
            }
            wasInside = false;
            return;
        }
        wasInside = true;
        if (mc.isPaused()) return;

        ticks++;
        ForsakenStorm.tick(level);

        LocalPlayer player = mc.player;
        exposurePrev = exposure;
        int sequence = player == null ? LOTMCraft.NON_BEYONDER_SEQ : ClientBeyonderCache.getSequence(player.getUUID());
        if (player == null || !player.isAlive() || ForsakenDarkness.isExempt(player)
                || (sequence >= 0 && sequence <= 2) || ForsakenDarkness.isLit(player)) {
            exposure = Math.max(0, exposure - 6);
            exposurePrev = Math.min(exposurePrev, exposure + 6);
            return;
        }
        exposure++;
        if (exposure == 40) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), 0.6f, 0.7f));
        }
    }

    private static float darkness(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0f;
        boolean darknessPathway = "darkness".equals(ClientBeyonderCache.getPathway(mc.player.getUUID()));
        int grace = ForsakenDarkness.graceTicks(darknessPathway);
        float e = Mth.lerp(partialTick, exposurePrev, exposure);
        return Mth.clamp((e - 20f) / (grace - 20f), 0f, 1f);
    }

    private static boolean inside(Camera camera) {
        return camera.getEntity() != null && camera.getEntity().level() instanceof ClientLevel level && ForsakenLand.isIn(level);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!inside(event.getCamera())) return;
        if (event.getType() != FogType.NONE) return;
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;

        float partial = (float) event.getPartialTick();
        float barrier = ForsakenLand.barrierFactor(event.getCamera().getPosition().x);
        float dark = darkness(partial);

        float far = Math.min(event.getFarPlaneDistance(), FOG_FAR);
        float near = far * 0.12f;
        far *= 1f - 0.65f * dark;
        near *= 1f - dark;

        event.setFarPlaneDistance(Mth.lerp(barrier, far, 6f));
        event.setNearPlaneDistance(Mth.lerp(barrier, near, 0f));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Camera camera = event.getCamera();
        if (!inside(camera)) return;
        if (camera.getFluidInCamera() != FogType.NONE) return;

        float partial = (float) event.getPartialTick();
        Vec3 c = ForsakenSkyColors.horizon(ForsakenStorm.lightFlash(partial), ForsakenLand.barrierFactor(camera.getPosition().x))
                .scale(1f - 0.8f * darkness(partial));
        event.setRed((float) c.x);
        event.setGreen((float) c.y);
        event.setBlue((float) c.z);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, DARKNESS_LAYER, ForsakenLandClientEvents::renderDarkness);
    }

    private static void renderDarkness(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !ForsakenLand.isIn(mc.level)) return;
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float d = darkness(partial);
        if (d <= 0.001f) return;

        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float pulse = d >= 1f ? 0.85f + 0.15f * Mth.sin((ticks + partial) * 0.3f) : 1f;
        float k = Mth.clamp(d * pulse, 0f, 1f);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        graphics.setColor(k, k, k, 1f);
        graphics.blit(VIGNETTE, 0, 0, -90, 0f, 0f, w, h, w, h);
        if (k > 0.5f) graphics.blit(VIGNETTE, 0, 0, -90, 0f, 0f, w, h, w, h);
        graphics.setColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();

        int alpha = (int) (k * k * 120);
        if (alpha > 0) graphics.fill(0, 0, w, h, alpha << 24);

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
