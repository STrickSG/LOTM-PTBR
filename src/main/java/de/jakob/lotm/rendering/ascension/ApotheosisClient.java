package de.jakob.lotm.rendering.ascension;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ApotheosisComponent;
import de.jakob.lotm.network.packets.toClient.SyncApotheosisPacket;
import de.jakob.lotm.rendering.ascension.AscensionDraw.Col;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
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
public final class ApotheosisClient {

    private ApotheosisClient() {}

    private static final Map<Integer, Apotheosis> ACTIVE = new ConcurrentHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static final Map<Integer, String> NAMES = new ConcurrentHashMap<>();

    private static MultiBufferSource.BufferSource buffers;

    private record Subtitle(Apotheosis source, String key, boolean withName, int[] age) {
        int life() {
            return 130;
        }
    }

    private record RingToast(Apotheosis source, int sequence, int[] age) {
        int life() {
            return 90;
        }
    }

    private static Subtitle subtitle;
    private static RingToast toast;

    // ---------------------------------------------------------------------------------------------- state

    public static void handle(SyncApotheosisPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!p.name().isEmpty()) NAMES.put(p.entityId(), p.name());
        Apotheosis a = ACTIVE.get(p.entityId());
        switch (p.state()) {
            case ApotheosisComponent.STATE_ACTIVE -> {
                if (p.ticks() <= 0 || !BeyonderData.pathwayInfos.containsKey(p.pathway())) return;
                if (a == null || a.state != Apotheosis.State.ACTIVE || !a.pathway.equals(p.pathway())) {
                    ACTIVE.put(p.entityId(), new Apotheosis(p.entityId(), p.pathway(), p.ticks(), p.total(),
                            new Vec3(p.anchorX(), p.anchorY(), p.anchorZ())));
                } else {
                    a.sync(p.ticks(), p.total());
                }
            }
            case ApotheosisComponent.STATE_COMPLETE -> {
                if (a != null) a.complete();
            }
            default -> {
                if (a != null) a.collapse();
            }
        }
    }

    static Ascension takeCore(int entityId, ClientLevel level) {
        Apotheosis a = ACTIVE.get(entityId);
        return a == null ? null : a.takeCore(level);
    }

    public static boolean isAscending(int entityId) {
        Apotheosis a = ACTIVE.get(entityId);
        return a != null && a.state == Apotheosis.State.ACTIVE;
    }

    static float weight(Apotheosis a) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        if (mc.player.getId() == a.entityId) return 1;
        double dist = mc.player.position().distanceTo(a.center());
        return (float) Mth.clamp(1 - (dist - 96) / 520, 0, 1);
    }

    static float skyWeight(Apotheosis a) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        if (mc.player.getId() == a.entityId) return 1;
        double dist = mc.player.position().distanceTo(a.center());
        return (float) Mth.clamp(1 - (dist - 160) / 640, 0, 1);
    }

    private static boolean isOwn(Apotheosis a) {
        Minecraft mc = Minecraft.getInstance();
        return a != null && mc.player != null && mc.player.getId() == a.entityId;
    }

    private static Apotheosis focus() {
        Apotheosis best = null;
        float bw = 0;
        for (Apotheosis a : ACTIVE.values()) {
            float w = weight(a);
            if (w > bw) {
                bw = w;
                best = a;
            }
        }
        return best;
    }

    static void subtitle(Apotheosis a, String key, boolean withName) {
        if (weight(a) < 0.02f) return;
        if (withName && isOwn(a)) return;
        subtitle = new Subtitle(a, key, withName, new int[]{0});
    }

    static void ringToast(Apotheosis a, int sequence) {
        if (weight(a) < 0.02f) return;
        toast = new RingToast(a, sequence, new int[]{0});
    }

    private static String nameOf(Apotheosis a) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Entity e = mc.level.getEntity(a.entityId);
            if (e != null) return e.getName().getString();
        }
        return NAMES.getOrDefault(a.entityId, "?");
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            reset();
            return;
        }
        if (mc.isPaused()) return;
        Iterator<Apotheosis> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            Apotheosis a = it.next();
            a.tick(level);
            if (a.finished()) it.remove();
        }
        if (subtitle != null && ++subtitle.age()[0] > subtitle.life()) subtitle = null;
        if (toast != null && ++toast.age()[0] > toast.life()) toast = null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    private static void reset() {
        ACTIVE.clear();
        NAMES.clear();
        subtitle = null;
        toast = null;
    }

    // ---------------------------------------------------------------------------------------------- world

    private static MultiBufferSource.BufferSource buffers() {
        if (buffers == null) {
            SequencedMap<RenderType, ByteBufferBuilder> map = new LinkedHashMap<>();
            map.put(AscensionRenderTypes.SHADE, new ByteBufferBuilder(1 << 18));
            map.put(AscensionRenderTypes.GLOW, new ByteBufferBuilder(1 << 21));
            buffers = MultiBufferSource.immediateWithBuffers(map, new ByteBufferBuilder(1 << 12));
        }
        return buffers;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            renderSky(event.getPoseStack(), event.getCamera(), partial);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            renderWorld(event.getPoseStack(), event.getCamera(), partial);
        }
    }

    private static void renderWorld(PoseStack ps, Camera camera, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = camera.getPosition();
        MultiBufferSource.BufferSource src = buffers();

        float fogStart = RenderSystem.getShaderFogStart();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        for (Apotheosis a : ACTIVE.values()) {
            Entity e = mc.level.getEntity(a.entityId);
            Vec3 at = e != null ? e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0) : a.center();
            ps.pushPose();
            ps.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
            Matrix4f m = ps.last().pose();
            VertexConsumer glow = src.getBuffer(AscensionRenderTypes.GLOW);
            VertexConsumer shade = src.getBuffer(AscensionRenderTypes.SHADE);
            Vector3f camRel = new Vector3f((float) (cam.x - at.x), (float) (cam.y - at.y), (float) (cam.z - at.z));
            AscensionDraw d = new AscensionDraw(glow, shade, m, camRel, new Vector3f(camera.getLeftVector()), new Vector3f(camera.getUpVector()));
            try {
                a.renderCore(d, partial);
                a.render(d.glow(), partial, at);
            } catch (RuntimeException ex) {
                LOTMCraft.LOGGER.error("Apotheosis visuals failed for {}", a.pathway, ex);
                a.collapse();
            }
            ps.popPose();
        }
        src.endBatch(AscensionRenderTypes.SHADE);
        src.endBatch(AscensionRenderTypes.GLOW);
        RenderSystem.setShaderFogStart(fogStart);
    }

    // ---------------------------------------------------------------------------------------------- sky

    private record SkyState(Apotheosis source, float darkness, float flash) {}

    private static SkyState sky(float partial) {
        Apotheosis best = null;
        float dark = 0, flash = 0;
        for (Apotheosis a : ACTIVE.values()) {
            float w = skyWeight(a);
            float dd = a.skyDarkness(partial) * w;
            float ff = a.skyFlash(partial) * w;
            if (best == null || dd + ff > dark + flash) {
                best = a;
                dark = dd;
                flash = ff;
            }
        }
        return best == null ? null : new SkyState(best, dark, flash);
    }

    private static final int LAT = 10, LON = 32;

    private static void renderSky(PoseStack ps, Camera camera, float partial) {
        SkyState s = sky(partial);
        if (s == null || (s.darkness() < 0.01f && s.flash() < 0.01f)) return;
        Apotheosis a = s.source();
        Vec3 toGate = a.gateCenter().subtract(camera.getPosition()).normalize();

        RenderSystem.enableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = ps.last().pose();
        float radius = 60;

        if (s.darkness() > 0.01f) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Col tint = a.deep;
            dome(b, m, radius, (dir, lat) -> {
                float up = Mth.clamp(dir.y, 0, 1);
                float alpha = s.darkness() * (dir.y < 0 ? 0.6f : 0.68f + 0.32f * up);
                return new float[]{tint.r(), tint.g(), tint.b(), Math.min(0.92f, alpha)};
            });
            draw(b);
        }

        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Col glow = a.primary;
        Col flashCol = Col.WHITE.mix(a.primary, 0.4f);
        float time = (Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime()) + partial;
        dome(b, m, radius, (dir, lat) -> {
            float dot = (float) Math.max(0, dir.x * toGate.x + dir.y * toGate.y + dir.z * toGate.z);
            float shimmer = 0.85f + 0.15f * Mth.sin(time * 0.05f + dir.x * 6 + dir.z * 6);
            float g = s.darkness() * 0.75f * (float) Math.pow(dot, 9) * shimmer + s.darkness() * 0.12f * (1 - Math.abs(dir.y));
            float f = s.flash() * (0.35f + 0.65f * dot * dot);
            float r = glow.r() * g + flashCol.r() * f, gg = glow.g() * g + flashCol.g() * f, bb = glow.b() * g + flashCol.b() * f;
            float alpha = Math.min(1, g + f);
            float norm = alpha > 0 ? 1 / Math.max(0.001f, g + f) : 0;
            return new float[]{Math.min(1, r * norm), Math.min(1, gg * norm), Math.min(1, bb * norm), alpha};
        });
        draw(b);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private interface DomeColor {
        float[] at(Vector3f dir, float lat);
    }

    private static void dome(BufferBuilder b, Matrix4f m, float radius, DomeColor color) {
        float lat0 = -0.45f, lat1 = Mth.HALF_PI;
        for (int i = 0; i < LAT; i++) {
            float la = Mth.lerp(i / (float) LAT, lat0, lat1), lb = Mth.lerp((i + 1) / (float) LAT, lat0, lat1);
            for (int j = 0; j < LON; j++) {
                float oa = Mth.TWO_PI * j / LON, ob = Mth.TWO_PI * (j + 1) / LON;
                vertex(b, m, radius, la, oa, color);
                vertex(b, m, radius, la, ob, color);
                vertex(b, m, radius, lb, ob, color);
                vertex(b, m, radius, lb, oa, color);
            }
        }
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float radius, float lat, float lon, DomeColor color) {
        Vector3f dir = new Vector3f(Mth.cos(lat) * Mth.cos(lon), Mth.sin(lat), Mth.cos(lat) * Mth.sin(lon));
        float[] c = color.at(dir, lat);
        b.addVertex(m, dir.x * radius, dir.y * radius, dir.z * radius).setColor(c[0], c[1], c[2], Mth.clamp(c[3], 0, 1));
    }

    private static void draw(BufferBuilder b) {
        MeshData mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (ACTIVE.isEmpty()) return;
        SkyState s = sky((float) event.getPartialTick());
        if (s == null) return;
        Col target = s.source().deep.mix(s.source().primary, 0.12f);
        float k = Math.min(0.9f, s.darkness() * 1.1f);
        float r = Mth.lerp(k, event.getRed(), target.r()), g = Mth.lerp(k, event.getGreen(), target.g()), b = Mth.lerp(k, event.getBlue(), target.b());
        if (s.flash() > 0.01f) {
            Col f = Col.WHITE.mix(s.source().primary, 0.4f);
            float fk = s.flash() * 0.6f;
            r = Mth.lerp(fk, r, f.r());
            g = Mth.lerp(fk, g, f.g());
            b = Mth.lerp(fk, b, f.b());
        }
        event.setRed(r);
        event.setGreen(g);
        event.setBlue(b);
    }

    // ---------------------------------------------------------------------------------------------- camera

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (ACTIVE.isEmpty()) return;
        float partial = (float) event.getPartialTick();
        float shake = 0;
        for (Apotheosis a : ACTIVE.values()) {
            float w = weight(a);
            if (w <= 0) continue;
            boolean late = a.phase() == Apotheosis.Phase.DIVINITY || a.phase() == Apotheosis.Phase.CRESCENDO;
            float rumble = a.state == Apotheosis.State.ACTIVE && late ? 0.03f + a.progress(partial) * 0.05f : 0;
            shake += w * (a.kick * 2.2f + a.crescendo(partial) * (a.state == Apotheosis.State.ACTIVE ? 1.3f : 0) + rumble);
        }
        if (shake <= 0.001f) return;
        event.setPitch(event.getPitch() + (RANDOM.nextFloat() - 0.5f) * shake);
        event.setYaw(event.getYaw() + (RANDOM.nextFloat() - 0.5f) * shake);
        event.setRoll(event.getRoll() + (RANDOM.nextFloat() - 0.5f) * shake * 0.6f);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        Apotheosis a = focus();
        if (a == null) return;
        float partial = (float) event.getPartialTick();
        float w = weight(a);
        double mult = 1 - w * (a.crescendo(partial) * 0.05 + a.implode(partial) * 0.12) + w * a.kick * 0.03;
        if (mult != 1) event.setFOV(event.getFOV() * mult);
    }

    // ---------------------------------------------------------------------------------------------- HUD

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "apotheosis_overlay"),
                (g, delta) -> renderHud(g, delta.getGameTimeDeltaPartialTick(true)));
    }

    private static void renderHud(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || ACTIVE.isEmpty()) return;
        int w = g.guiWidth(), h = g.guiHeight();

        Apotheosis a = focus();
        if (a != null) {
            float wgt = weight(a);
            float vis = a.state == Apotheosis.State.ACTIVE ? 1 : a.visibility(partial);
            float va = wgt * (0.1f + 0.22f * a.progress(partial) + 0.3f * a.crescendo(partial)) * vis;
            vignette(g, w, h, a.primary, Mth.clamp(va, 0, 0.8f));
            float imp = a.implode(partial);
            if (imp > 0) g.fill(0, 0, w, h, argb(Col.WHITE, imp * imp * 0.6f * wgt));
            if (a.state == Apotheosis.State.RELEASE && !isOwn(a)) {
                float fl = a.skyFlash(partial) * wgt;
                if (fl > 0.01f) g.fill(0, 0, w, h, argb(Col.WHITE.mix(a.primary, 0.3f), fl * 0.45f));
            }
        }

        int y = 6;
        for (Apotheosis ap : ACTIVE.values()) {
            float alpha = ap.state == Apotheosis.State.ACTIVE ? Mth.clamp((ap.age + partial) / 20f, 0, 1) : ap.visibility(partial);
            if (alpha <= 0.03f) continue;
            renderBar(g, mc.font, ap, w / 2, y, alpha, partial);
            y += 34;
        }

        if (toast != null) renderToast(g, mc.font, w, toast.age()[0] + partial);
        if (subtitle != null) renderSubtitle(g, mc.font, w, h, subtitle.age()[0] + partial);
    }

    private static final int BAR_W = 182;

    private static void renderBar(GuiGraphics g, Font font, Apotheosis a, int cx, int y, float alpha, float partial) {
        float p = a.progress(partial);
        Col col = a.primary;
        Col light = col.mix(Col.WHITE, 0.35f);

        String title = Component.translatable("lotm.apotheosis.title", nameOf(a)).getString();
        drawCentered(g, font, "✦ " + title + " ✦", cx, y, 1f, textColor(light, alpha));

        int x0 = cx - BAR_W / 2, by = y + 11;
        g.fill(x0 - 1, by - 1, x0 + BAR_W + 1, by + 6, argb(col.mix(Col.BLACK, 0.6f), 0.85f * alpha));
        g.fill(x0, by, x0 + BAR_W, by + 5, argb(Col.BLACK, 0.75f * alpha));
        int fill = Math.round(BAR_W * p);
        if (fill > 0) {
            g.fillGradient(x0, by, x0 + fill, by + 5, argb(light, alpha), argb(col.mix(Col.BLACK, 0.25f), alpha));
            float time = (a.age + partial) * 1.6f;
            int gx = x0 + (int) (time % Math.max(1, fill + 30)) - 15;
            for (int i = -6; i <= 6; i++) {
                int px = gx + i;
                if (px < x0 || px >= x0 + fill) continue;
                g.fill(px, by, px + 1, by + 5, argb(Col.WHITE, alpha * 0.45f * (1 - Math.abs(i) / 7f)));
            }
            g.fill(x0 + fill - 1, by - 1, x0 + fill + 1, by + 6, argb(Col.WHITE, alpha * 0.9f));
        }
        float t = a.age + partial;
        for (int i = 0; i < 9; i++) {
            int mx = x0 + Math.round(BAR_W * (Apotheosis.RING_START + i * Apotheosis.RING_STEP));
            boolean lit = a.state == Apotheosis.State.RELEASE || a.ringLit(i, t) > 0;
            g.fill(mx, by - 2, mx + 1, by + 7, lit ? argb(Col.WHITE, alpha) : argb(new Col(0.45f, 0.45f, 0.5f), alpha * 0.8f));
        }
        int gx = x0 + Math.round(BAR_W * Apotheosis.GATE_OPEN);
        g.fill(gx - 1, by - 3, gx + 2, by + 8, argb(p >= Apotheosis.GATE_OPEN ? light : new Col(0.4f, 0.4f, 0.45f), alpha));
        int cx0 = x0 + Math.round(BAR_W * (1 - Apotheosis.CRESCENDO / (float) a.total));
        g.fill(cx0, by + 5, x0 + BAR_W, by + 6, argb(Col.WHITE, alpha * 0.5f));

        String phase;
        if (a.state == Apotheosis.State.RELEASE) phase = Component.translatable("lotm.apotheosis.phase.complete").getString();
        else if (a.state == Apotheosis.State.COLLAPSE) phase = Component.translatable("lotm.apotheosis.phase.collapse").getString();
        else {
            int left = Math.max(0, a.total - a.age) / 20;
            phase = Component.translatable("lotm.apotheosis.phase." + a.phase().name().toLowerCase(Locale.ROOT)).getString()
                    + "  ·  " + (left / 60) + ":" + String.format("%02d", left % 60);
        }
        drawCentered(g, font, phase, cx, by + 9, 0.75f, textColor(new Col(0.78f, 0.78f, 0.8f), alpha));
    }

    private static void renderToast(GuiGraphics g, Font font, int w, float age) {
        RingToast tt = toast;
        float life = tt.life();
        float a = Mth.clamp(age / 8f, 0, 1) * Mth.clamp((life - age) / 20f, 0, 1);
        if (a <= 0.03f) return;
        Apotheosis ap = tt.source();
        String name = BeyonderData.getSequenceName(ap.pathway, tt.sequence());
        String line = Component.translatable("lotm.apotheosis.sequence", tt.sequence(), name).getString();
        float rise = (1 - Mth.clamp(age / 10f, 0, 1)) * 4;
        drawCentered(g, font, line, w / 2f, 6 + 34 * Math.max(1, ACTIVE.size()) + rise, 1f, textColor(ap.primary.mix(Col.WHITE, 0.5f), a));
    }

    private static void renderSubtitle(GuiGraphics g, Font font, int w, int h, float age) {
        Subtitle st = subtitle;
        float life = st.life();
        float a = Mth.clamp((age - 4) / 16f, 0, 1) * Mth.clamp((life - age) / 28f, 0, 1);
        if (a <= 0.03f) return;
        Apotheosis ap = st.source();
        String text = st.withName()
                ? Component.translatable(st.key(), nameOf(ap)).getString()
                : Component.translatable(st.key()).getString();
        float cy = h * 0.3f;
        int band = (int) (a * 90) << 24;
        g.fillGradient(0, (int) cy - 14, w, (int) cy + 6, 0, band);
        g.fillGradient(0, (int) cy + 6, w, (int) cy + 26, band, 0);
        float rule = 30 + 90 * ease(Mth.clamp(age / 30f, 0, 1));
        int ruleCol = textColor(ap.primary.mix(Col.WHITE, 0.3f), a * 0.8f);
        g.fill((int) (w / 2f - rule), (int) cy + 17, (int) (w / 2f + rule), (int) cy + 18, ruleCol);
        drawCentered(g, font, spaced(text.toUpperCase(Locale.ROOT)), w / 2f, cy, 1.5f, textColor(ap.primary.mix(Col.WHITE, 0.45f), a));
    }

    // ---------------------------------------------------------------------------------------------- drawing helpers

    private static float ease(float x) {
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    private static int textColor(Col c, float a) {
        int alpha = Math.max(5, (int) (Mth.clamp(a, 0, 1) * 255));
        return (alpha << 24) | (argb(c, 1) & 0xFFFFFF);
    }

    private static int argb(Col c, float a) {
        return ((int) (Mth.clamp(a, 0, 1) * 255) << 24) | ((int) (c.r() * 255) << 16) | ((int) (c.g() * 255) << 8) | (int) (c.b() * 255);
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
}
