package de.jakob.lotm.rendering.ascension;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.toClient.AscensionVisualPacket;
import de.jakob.lotm.rendering.ascension.AscensionDraw.Col;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.SequencedMap;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class AscensionClient {

    private AscensionClient() {}

    private static final Map<Integer, Ascension> ACTIVE = new ConcurrentHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();

    private static MultiBufferSource.BufferSource buffers;

    private static TitleCard title;
    private static float flash;
    private static Col flashColor = Col.WHITE;
    private static float kick;

    private record TitleCard(String pathway, int sequence, int tier, boolean failed, Col color, int[] age) {
        int life() {
            return failed ? 80 : 110 + tier * 20;
        }
    }

    public static void handle(AscensionVisualPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        switch (p.phase()) {
            case AscensionVisualPacket.START -> {
                Ascension a = new Ascension(p.entityId(), p.pathway(), p.sequence(), p.duration());
                if (a.prime(mc.level)) ACTIVE.put(p.entityId(), a);
            }
            case AscensionVisualPacket.SUCCESS -> {
                Ascension a = ACTIVE.get(p.entityId());
                if (a == null) {
                    // an apotheosis hands over its five-minute channel, so the climax picks up its wings and rings
                    a = ApotheosisClient.takeCore(p.entityId(), mc.level);
                    if (a != null) ACTIVE.put(p.entityId(), a);
                }
                if (a == null) {
                    // joined mid-advancement: still show the climax
                    a = new Ascension(p.entityId(), p.pathway(), p.sequence(), 20);
                    if (!a.prime(mc.level)) return;
                    ACTIVE.put(p.entityId(), a);
                }
                a.succeed();
                if (mc.player != null && mc.player.getId() == p.entityId()) {
                    title = new TitleCard(p.pathway(), p.sequence(), a.tier, false, a.primary, new int[]{0});
                }
                flashFrom(a, 1f);
            }
            case AscensionVisualPacket.FAILURE -> {
                Ascension a = ACTIVE.get(p.entityId());
                if (a == null) return;
                a.fail();
                if (mc.player != null && mc.player.getId() == p.entityId()) {
                    title = new TitleCard(p.pathway(), p.sequence(), a.tier, true, new Col(1f, 0.32f, 0.3f), new int[]{0});
                }
                flashColor = new Col(0.6f, 0, 0);
                flash = Math.max(flash, weight(a) * 0.8f);
            }
            default -> {
                Ascension a = ACTIVE.get(p.entityId());
                if (a != null) a.cancel();
            }
        }
    }

    private static void flashFrom(Ascension a, float strength) {
        float w = weight(a);
        if (w <= 0) return;
        float f = w * strength * (0.45f + a.tier * 0.18f);
        if (f > flash) {
            flash = Math.min(1, f);
            flashColor = Col.WHITE.mix(a.primary, 0.35f);
        }
        kick = Math.max(kick, w * (0.4f + a.tier * 0.3f));
    }

    private static float weight(Ascension a) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        if (mc.player.getId() == a.entityId) return 1;
        float range = switch (a.tier) {
            case 0 -> 12;
            case 1 -> 24;
            case 2 -> 80;
            default -> 220;
        };
        double dist = mc.player.position().distanceTo(a.center());
        return (float) Mth.clamp(1 - dist / range, 0, 1) * (a.tier >= 2 ? 0.7f : 0.45f);
    }

    private static Ascension focus() {
        Ascension best = null;
        float bw = 0;
        for (Ascension a : ACTIVE.values()) {
            float w = weight(a);
            if (w > bw) {
                bw = w;
                best = a;
            }
        }
        return best;
    }

    private static boolean isOwn(Ascension a) {
        Minecraft mc = Minecraft.getInstance();
        return a != null && mc.player != null && mc.player.getId() == a.entityId;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            ACTIVE.clear();
            title = null;
            return;
        }
        if (mc.isPaused()) return;
        Iterator<Ascension> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            Ascension a = it.next();
            a.tick(level);
            if (a.finished()) it.remove();
        }
        flash *= 0.88f;
        kick *= 0.9f;
        if (title != null && ++title.age()[0] > title.life()) title = null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        title = null;
        flash = 0;
    }

    private static MultiBufferSource.BufferSource buffers() {
        if (buffers == null) {
            SequencedMap<RenderType, ByteBufferBuilder> map = new LinkedHashMap<>();
            map.put(AscensionRenderTypes.SHADE, new ByteBufferBuilder(1 << 18));
            map.put(AscensionRenderTypes.GLOW, new ByteBufferBuilder(1 << 20));
            buffers = MultiBufferSource.immediateWithBuffers(map, new ByteBufferBuilder(1 << 12));
        }
        return buffers;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource src = buffers();

        float fogStart = RenderSystem.getShaderFogStart();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        for (Ascension a : ACTIVE.values()) {
            Entity e = a.entity();
            Vec3 anchor = e != null ? e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0) : a.center();
            ps.pushPose();
            ps.translate(anchor.x - cam.x, anchor.y - cam.y, anchor.z - cam.z);
            Matrix4f m = ps.last().pose();
            VertexConsumer glow = src.getBuffer(AscensionRenderTypes.GLOW);
            VertexConsumer shade = src.getBuffer(AscensionRenderTypes.SHADE);
            Vector3f camRel = new Vector3f((float) (cam.x - anchor.x), (float) (cam.y - anchor.y), (float) (cam.z - anchor.z));
            AscensionDraw d = new AscensionDraw(glow, shade, m, camRel, new Vector3f(camera.getLeftVector()), new Vector3f(camera.getUpVector()));
            try {
                a.render(d, partial);
            } catch (RuntimeException ex) {
                LOTMCraft.LOGGER.error("Ascension visuals failed for {} seq {}", a.pathway, a.sequence, ex);
                a.cancel();
            }
            ps.popPose();
        }
        src.endBatch(AscensionRenderTypes.SHADE);
        src.endBatch(AscensionRenderTypes.GLOW);
        RenderSystem.setShaderFogStart(fogStart);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Ascension a = focus();
        float partial = (float) event.getPartialTick();
        float shake = kick * 2.5f;
        if (a != null && a.state() == Ascension.State.CHANNEL) {
            float c = a.charge(partial);
            shake += weight(a) * Mth.clamp((c - 0.4f) / 0.6f, 0, 1) * (0.3f + a.tier * 0.45f);
            shake += weight(a) * a.crescendo(a.age + partial) * (0.6f + a.tier * 0.6f);
        }
        if (shake <= 0.001f) return;
        event.setPitch(event.getPitch() + (RANDOM.nextFloat() - 0.5f) * shake);
        event.setYaw(event.getYaw() + (RANDOM.nextFloat() - 0.5f) * shake);
        event.setRoll(event.getRoll() + (RANDOM.nextFloat() - 0.5f) * shake * 0.6f);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        Ascension a = focus();
        double mult = 1 + kick * 0.15;
        if (a != null && a.state() == Ascension.State.CHANNEL) {
            float t = a.age + (float) event.getPartialTick();
            mult *= 1 - weight(a) * a.crescendo(t) * 0.12 + weight(a) * 0.015 * Mth.sin(t * 0.3f) * a.charge(0);
        }
        if (mult != 1) event.setFOV(event.getFOV() * mult);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFog(ViewportEvent.RenderFog event) {
        Ascension a = focus();
        if (!isOwn(a) || a.state() == Ascension.State.SHATTER) return;
        float vis = a.visibility((float) event.getPartialTick());
        if (vis <= 0.01f) return;
        float far = a.tier >= 2 ? 48 : 28;
        float near = a.tier >= 2 ? 4 : 2;
        event.setFarPlaneDistance(Mth.lerp(vis, event.getFarPlaneDistance(), Math.min(event.getFarPlaneDistance(), far)));
        event.setNearPlaneDistance(Mth.lerp(vis, event.getNearPlaneDistance(), Math.min(event.getNearPlaneDistance(), near)));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Ascension a = focus();
        if (a == null) return;
        float partial = (float) event.getPartialTick();
        float vis = a.visibility(partial) * weight(a);
        if (vis <= 0.01f) return;
        float t = a.age + partial;
        float breathe = 0.5f + 0.5f * Mth.sin(t * 0.05f);
        Col target = a.state() == Ascension.State.SHATTER ? new Col(0.25f, 0, 0) : a.primary.mix(Col.BLACK, a.tier >= 2 ? 0.75f : 0.45f).mix(a.primary, breathe * 0.25f);
        float k = vis * (a.tier >= 2 ? 0.95f : 0.7f);
        event.setRed(Mth.lerp(k, event.getRed(), target.r()));
        event.setGreen(Mth.lerp(k, event.getGreen(), target.g()));
        event.setBlue(Mth.lerp(k, event.getBlue(), target.b()));
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "ascension_overlay"),
                (g, delta) -> renderHud(g, delta.getGameTimeDeltaPartialTick(true)));
    }

    private static void renderHud(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight();

        Ascension a = focus();
        if (a != null) {
            float wgt = weight(a);
            float t = a.age + partial;
            float vis = a.visibility(partial);
            float c = a.charge(partial);
            float beat = Mth.abs(Mth.sin(t * Mth.PI / Math.max(8, 22 - 14 * c)));
            float alpha = wgt * vis * (0.25f + 0.4f * c + a.tier * 0.06f) * (0.8f + 0.2f * beat);
            Col col = a.state() == Ascension.State.SHATTER ? new Col(0.6f, 0, 0) : a.primary;
            vignette(g, w, h, col, Mth.clamp(alpha, 0, 0.85f));
            float cr = a.crescendo(t) * wgt;
            if (cr > 0) g.fill(0, 0, w, h, argb(Col.WHITE, cr * 0.25f));
        }

        if (flash > 0.01f) g.fill(0, 0, w, h, argb(flashColor, Math.min(1, flash)));

        if (title != null) renderTitle(g, mc.font, w, h, title.age()[0] + partial);
    }

    private static int argb(Col c, float a) {
        return ((int) (Mth.clamp(a, 0, 1) * 255) << 24) | ((int) (c.r() * 255) << 16) | ((int) (c.g() * 255) << 8) | (int) (c.b() * 255);
    }

    private static void vignette(GuiGraphics g, int w, int h, Col col, float a) {
        if (a <= 0.01f) return;
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f m = g.pose().last().pose();
        float cx = w / 2f, cy = h / 2f;
        float rx = w * 0.42f, ry = h * 0.42f;
        float ox = w * 1.0f, oy = h * 1.0f;
        int seg = 48;
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg, a1 = Mth.TWO_PI * (i + 1) / seg;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vc.addVertex(m, cx + c0 * rx, cy + s0 * ry, 0).setColor(col.r(), col.g(), col.b(), 0f);
            vc.addVertex(m, cx + c0 * ox, cy + s0 * oy, 0).setColor(col.r(), col.g(), col.b(), a);
            vc.addVertex(m, cx + c1 * ox, cy + s1 * oy, 0).setColor(col.r(), col.g(), col.b(), a);
            vc.addVertex(m, cx + c1 * rx, cy + s1 * ry, 0).setColor(col.r(), col.g(), col.b(), 0f);
        }
        g.flush();
    }

    private static void renderTitle(GuiGraphics g, Font font, int w, int h, float age) {
        TitleCard tc = title;
        float life = tc.life();
        float in = Mth.clamp((age - 6) / 14f, 0, 1);
        float out = Mth.clamp((life - age) / 20f, 0, 1);
        float a = in * out;
        if (a <= 0.02f) return;
        int alpha = Math.max(4, (int) (a * 255));
        int col = (alpha << 24) | (argb(tc.color().mix(Col.WHITE, 0.25f), 1) & 0xFFFFFF);
        int white = (alpha << 24) | 0xF4F0E8;
        float cy = h * 0.3f;

        if (tc.failed()) {
            int band = (int) (a * 120) << 24;
            g.fillGradient(0, (int) cy - 20, w, (int) cy + 8, 0, band);
            g.fillGradient(0, (int) cy + 8, w, (int) cy + 40, band, 0);
            String lost = Component.translatable("lotm.ascension.lost_control").getString().toUpperCase(Locale.ROOT);
            drawCentered(g, font, spaced(lost), w / 2f, cy, 2.4f, col);
            return;
        }

        int band = (int) (a * 110) << 24;
        g.fillGradient(0, (int) cy - 24, w, (int) cy + 20, 0, band);
        g.fillGradient(0, (int) cy + 20, w, (int) cy + 90 + tc.tier() * 6, band, 0);

        float rule = 40 + 110 * ease(Mth.clamp((age - 4) / 25f, 0, 1));
        int ruleCol = ((int) (a * 200) << 24) | (col & 0xFFFFFF);
        g.fill((int) (w / 2f - rule), (int) cy + 13, (int) (w / 2f + rule), (int) cy + 14, ruleCol);
        g.fill((int) (w / 2f - 2), (int) cy + 11, (int) (w / 2f + 2), (int) cy + 16, ruleCol);

        String seqLine = Component.translatable("lotm.ascension.sequence", tc.sequence()).getString().toUpperCase(Locale.ROOT);
        drawCentered(g, font, spaced(seqLine), w / 2f, cy, 1f, white);

        String name = de.jakob.lotm.util.BeyonderData.getSequenceName(tc.pathway(), tc.sequence());
        float scale = 2.2f + tc.tier() * 0.35f;
        float rise = (1 - ease(in)) * 6;
        drawCentered(g, font, name, w / 2f, cy + 22 + rise, scale, col);

        String pathway = Component.translatable("lotm.pathway." + tc.pathway()).getString();
        String sub = Component.translatable("lotm.ascension.pathway", pathway).getString();
        float subY = cy + 26 + 9 * scale;
        drawCentered(g, font, sub, w / 2f, subY, 1f, white);

        String rank = switch (tc.sequence()) {
            case 4, 3 -> "lotm.ascension.rank.demigod";
            case 2, 1 -> "lotm.ascension.rank.angel";
            case 0 -> "lotm.ascension.rank.true_god";
            default -> null;
        };
        if (rank != null) {
            float ra = Mth.clamp((age - 25) / 15f, 0, 1) * out;
            if (ra > 0.02f) {
                int rc = ((int) (ra * 255) << 24) | (col & 0xFFFFFF);
                drawCentered(g, font, "— " + spaced(Component.translatable(rank).getString().toUpperCase(Locale.ROOT)) + " —", w / 2f, subY + 16, 1.4f, rc);
            }
        }
    }

    private static float ease(float x) {
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    private static String spaced(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0) b.append(' ');
            b.append(s.charAt(i));
        }
        return b.toString();
    }

    private static void drawCentered(GuiGraphics g, Font font, String s, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, s, -font.width(s) / 2, 0, color, true);
        g.pose().popPose();
    }
}
