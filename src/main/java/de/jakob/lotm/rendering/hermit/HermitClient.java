package de.jakob.lotm.rendering.hermit;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.StarRefinementAbility;
import de.jakob.lotm.beyonders.abilities.hermit.passives.EyesOfMysteryPryingAbility;
import de.jakob.lotm.item.HermitItems;
import de.jakob.lotm.item.custom.hermit.SpellScrollItem;
import de.jakob.lotm.network.packets.toClient.hermit.HermitPryPacket;
import de.jakob.lotm.network.packets.toClient.hermit.HermitScenePacket;
import de.jakob.lotm.network.packets.toClient.hermit.HermitSightPacket;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class HermitClient {

    private static final int PANEL_BG = 0xCC0B0716;
    private static final int PANEL_EDGE = 0xFF9B5CF0;

    // ---- state from the server ----
    private static int pryEntity = -1;
    private static byte pryEmotion, pryFlags;
    private static int pryAura;
    private static long pryTime = -100;

    private static Vec3 scryAt;
    private static float scryRadius;
    private static long scryUntil;

    private static List<UUID> voice = List.of();
    private static long voiceUntil;

    private static Vec3 warnFrom;
    private static long warnTime = -100;

    private record Ghost(Entity entity, ResourceLocation texture, float alpha, double x, double y, double z, float yaw) {
    }

    private static List<Ghost> ghosts = List.of();
    private static long sceneStart;
    private static final int SCENE_TICKS = 20 * 12;

    private HermitClient() {
    }

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }

    public static void onPry(HermitPryPacket packet) {
        pryEntity = packet.entityId();
        pryEmotion = packet.emotion();
        pryAura = packet.aura();
        pryFlags = packet.flags();
        pryTime = now();
    }

    public static void onSight(HermitSightPacket packet) {
        switch (packet.kind()) {
            case HermitSightPacket.SCRYING -> {
                scryAt = new Vec3(packet.x(), packet.y(), packet.z());
                scryRadius = packet.radius();
                scryUntil = now() + packet.duration();
            }
            case HermitSightPacket.VOICE -> {
                voice = new ArrayList<>(packet.members());
                voiceUntil = now() + packet.duration();
            }
            case HermitSightPacket.WARNING -> {
                warnFrom = new Vec3(packet.x(), packet.y(), packet.z());
                warnTime = now();
            }
            default -> {
            }
        }
    }

    public static void onScene(HermitScenePacket packet) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        List<Ghost> out = new ArrayList<>();
        int oldest = packet.ghosts().stream().mapToInt(HermitScenePacket.Ghost::age).max().orElse(1);
        for (HermitScenePacket.Ghost g : packet.ghosts()) {
            Entity e;
            try {
                if (g.type().equals("player")) {
                    e = new RemotePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(g.name().getBytes()), g.name()));
                } else {
                    e = EntityType.byString(g.type()).map(t -> t.create(level)).orElse(null);
                }
            } catch (Exception ex) {
                e = null;
            }
            if (e == null) continue;
            e.moveTo(g.x(), g.y(), g.z(), g.yaw(), 0);
            e.setYRot(g.yaw());
            e.yRotO = g.yaw();
            if (e instanceof LivingEntity living) {
                living.yBodyRot = living.yBodyRotO = living.yHeadRot = living.yHeadRotO = g.yaw();
            }
            ResourceLocation tex;
            try {
                @SuppressWarnings("unchecked")
                EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) mc.getEntityRenderDispatcher().getRenderer(e);
                tex = renderer.getTextureLocation(e);
            } catch (Exception ex) {
                continue;
            }
            float recency = 1f - g.age() / (float) Math.max(1, oldest + 20);
            out.add(new Ghost(e, tex, 0.15f + 0.4f * recency, g.x(), g.y(), g.z(), g.yaw()));
        }
        ghosts = out;
        sceneStart = now();
    }

    // ================================================================================================================
    // HUD
    // ================================================================================================================

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hermit_overlay"),
                (graphics, delta) -> renderHud(graphics, delta.getGameTimeDeltaPartialTick(true)));
    }

    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 1 ? SpellScrollItem.sealColor(stack) : -1, HermitItems.SPELL_SCROLL.get());
    }

    private static void renderHud(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || !HermitUtil.isHermit(player)) return;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        long now = now();
        int seq = BeyonderData.getSequence(player);
        HermitComponent data = player.getData(ModAttachments.HERMIT_COMPONENT);
        boolean myopia = data.myopiaUntil() > now;

        if (seq <= 5 && !myopia) curtains(g, w, h, now, partial);
        if (now - warnTime < 16 && warnFrom != null) warning(g, player, w, h, (now - warnTime + partial) / 16f);
        if (seq <= 5 && (data.stars() > 0 || StarRefinementAbility.refining(player))) stars(g, mc.font, w, h, data.stars(), now + partial);
        if (now - pryTime <= 15) pryPanel(g, mc, w, h, myopia);
    }

    private static void pryPanel(GuiGraphics g, Minecraft mc, int w, int h, boolean myopia) {
        if (mc.level == null || !(mc.level.getEntity(pryEntity) instanceof LivingEntity target)) return;
        Font font = mc.font;
        List<Component> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        lines.add(target.getDisplayName());
        colors.add(0xFFE8DCFF);
        lines.add(Component.translatable("lotm.hermit.pry.health", String.format("%.1f", target.getHealth()), String.format("%.0f", target.getMaxHealth())));
        colors.add(0xFFFF8C9A);
        String mood = switch (pryEmotion) {
            case EyesOfMysteryPryingAbility.HOSTILE -> "hostile";
            case EyesOfMysteryPryingAbility.WARY -> "wary";
            case EyesOfMysteryPryingAbility.AFRAID -> "afraid";
            default -> "calm";
        };
        lines.add(Component.translatable("lotm.hermit.pry.emotion." + mood));
        colors.add(switch (pryEmotion) {
            case EyesOfMysteryPryingAbility.HOSTILE -> 0xFFFF6A6A;
            case EyesOfMysteryPryingAbility.WARY -> 0xFFFFC46A;
            case EyesOfMysteryPryingAbility.AFRAID -> 0xFF9AB8FF;
            default -> 0xFFA8E6A0;
        });
        if ((pryFlags & 4) != 0) {
            lines.add(Component.translatable("lotm.hermit.pry.blurred"));
            colors.add(0xFFB07CFF);
        } else if (pryAura != 0) {
            lines.add(Component.translatable("lotm.hermit.pry.beyonder"));
            colors.add(pryAura | 0xFF000000);
        } else {
            lines.add(Component.translatable("lotm.hermit.pry.mundane"));
            colors.add(0xFF9A93A8);
        }
        if ((pryFlags & 1) != 0) {
            lines.add(Component.translatable("lotm.hermit.pry.spirituality"));
            colors.add(0xFFD2B8FF);
        }
        if ((pryFlags & 2) != 0) {
            lines.add(Component.translatable("lotm.hermit.pry.concealed"));
            colors.add(0xFF7FE0FF);
        }

        int width = 0;
        for (Component c : lines) width = Math.max(width, font.width(c));
        width += 12;
        int height = lines.size() * 10 + 6;
        int x = w / 2 + 16, y = h / 2 - height / 2;
        float alpha = myopia ? 0.55f : 1f;
        g.fill(x, y, x + width, y + height, scaleAlpha(PANEL_BG, alpha));
        g.fill(x, y, x + 1, y + height, scaleAlpha(PANEL_EDGE, alpha));
        g.fill(x, y, x + width, y + 1, scaleAlpha(0x669B5CF0, alpha));
        g.fill(x, y + height - 1, x + width, y + height, scaleAlpha(0x669B5CF0, alpha));
        for (int i = 0; i < lines.size(); i++) {
            int ty = y + 4 + i * 10;
            if (i == 3 && pryAura != 0 && (pryFlags & 4) == 0) {
                g.fill(x + 5, ty + 1, x + 11, ty + 7, pryAura | 0xFF000000);
                g.drawString(font, lines.get(i), x + 14, ty, scaleAlpha(colors.get(i), alpha), true);
            } else {
                g.drawString(font, lines.get(i), x + 6, ty, scaleAlpha(colors.get(i), alpha), true);
            }
        }
        float frac = Mth.clamp(target.getHealth() / Math.max(1, target.getMaxHealth()), 0, 1);
        int barY = y + 4 + 10 + 9;
        g.fill(x + 6, barY, x + width - 6, barY + 1, 0x55FFFFFF);
        g.fill(x + 6, barY, x + 6 + (int) ((width - 12) * frac), barY + 1, scaleAlpha(0xFFFF6A80, alpha));
    }

    private static void stars(GuiGraphics g, Font font, int w, int h, int count, float time) {
        int max = StarRefinementAbility.MAX_STARS;
        int spacing = 8;
        int x0 = w / 2 - (max * spacing) / 2 + 1, y = h / 2 + 14;
        for (int i = 0; i < max; i++) {
            boolean lit = i < count;
            float tw = lit ? 0.75f + 0.25f * Mth.sin(time * 0.15f + i * 1.3f) : 0.25f;
            int a = (int) (255 * tw);
            int color = lit ? (a << 24) | 0xCFE6FF : (a << 24) | 0x6A6A8A;
            g.drawString(font, "✦", x0 + i * spacing, y, color, false);
        }
    }

    private static void warning(GuiGraphics g, Player player, int w, int h, float t) {
        Vec3 to = warnFrom.subtract(player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float rel = Mth.wrapDegrees(yaw - player.getYRot());
        int a = (int) (110 * (1 - t));
        if (a <= 0) return;
        int edge = (a << 24) | 0xC9A8FF, clear = 0x00C9A8FF;
        int band = 40;
        if (Math.abs(rel) > 135) {
            g.fillGradient(0, h - band, w, h, clear, edge);
        } else if (Math.abs(rel) < 45) {
            g.fillGradient(0, 0, w, band, edge, clear);
        } else {
            boolean right = rel > 0;
            float outer = right ? w : 0;
            float inner = right ? w - band : band;
            VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
            Matrix4f m = g.pose().last().pose();
            vc.addVertex(m, outer, 0, 0).setColor(edge);
            vc.addVertex(m, outer, h, 0).setColor(edge);
            vc.addVertex(m, inner, h, 0).setColor(clear);
            vc.addVertex(m, inner, 0, 0).setColor(clear);
            g.flush();
        }
    }

    private static void curtains(GuiGraphics g, int w, int h, long now, float partial) {
        int dark = 0x2A0A0618, clear = 0x000A0618;
        g.fillGradient(0, 0, w, 26, dark, clear);
        g.fillGradient(0, h - 26, w, h, clear, dark);
        long cycle = now % 900;
        if (cycle < 50) {
            float t = (cycle + partial) / 50f;
            int alpha = (int) (90 * Mth.sin(t * Mth.PI));
            long seed = now / 900;
            int x = (int) (StormFx.hash(seed * 1.31f) * (w - 40)) + 20;
            int y = StormFx.hash(seed * 2.77f) > 0.5f ? 8 : h - 16;
            g.drawString(Minecraft.getInstance().font, "◉", x, y, (alpha << 24) | 0xB89AE6, false);
        }
    }

    private static int scaleAlpha(int argb, float f) {
        int a = (int) (((argb >>> 24) & 0xFF) * f);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    // ================================================================================================================
    // world
    // ================================================================================================================

    /** After water, clouds and weather (like the starlight entities), so nothing translucent paints over it. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        try {
            renderWorld(event);
        } finally {
            StarFx.restoreWeatherTarget();
        }
    }

    private static void renderWorld(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) return;
        long now = now();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Matrix4f m = poseStack.last().pose();
        Vector3f eye = new Vector3f();

        if (!ghosts.isEmpty()) renderGhosts(mc, poseStack, buffers, cam, now, partial);

        boolean hermit = HermitUtil.isHermit(player);
        boolean voiceOn = now < voiceUntil && !voice.isEmpty();
        boolean scrying = now < scryUntil && scryAt != null;
        if (!hermit && !voiceOn) return;
        int seq = BeyonderData.getSequence(player);
        boolean myopia = player.getData(ModAttachments.HERMIT_COMPONENT).myopiaUntil() > now;
        float time = now + partial;

        VertexConsumer add = buffers.getBuffer(StarFx.ADD);
        if (hermit) {
            for (ItemEntity item : mc.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16))) {
                if (!EyesOfMysteryPryingAbility.hasSpirituality(item.getItem())) continue;
                Vector3f p = rel(item.getPosition(partial).add(0, 0.35, 0), cam);
                StormFx.glowSprite(add, m, p.x, p.y, p.z, eye, 0.45f, StarFx.PALE_VIOLET, 0.35f * StarFx.twinkle(time, item.getId()));
            }
        }
        buffers.endBatch(StarFx.ADD);

        VertexConsumer xray = buffers.getBuffer(StarFx.XRAY_ADD);
        if (hermit && seq <= 5) {
            int range = myopia ? 20 : 40;
            for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), e -> e != player && e.isAlive())) {
                float dist = e.distanceTo(player);
                float fade = 1f - Mth.clamp((dist - range * 0.6f) / (range * 0.4f), 0, 1);
                marker(xray, m, e, cam, partial, time, (myopia ? 0.5f : 1f) * fade * 0.8f, true);
            }
        }
        if (hermit && now - pryTime <= 15 && (pryFlags & 2) != 0 && mc.level.getEntity(pryEntity) instanceof LivingEntity hidden) {
            marker(xray, m, hidden, cam, partial, time, 1.2f, false);
        }
        if (scrying) {
            Vector3f p = rel(scryAt, cam);
            float pulse = 0.7f + 0.3f * Mth.sin(time * 0.2f);
            StarFx.star(xray, m, p.x, p.y + 1, p.z, eye, 0.9f * pulse, StarFx.PALE_VIOLET, 0.9f, time * 0.03f);
            for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(scryAt, scryAt).inflate(scryRadius),
                    e -> e != player && e.isAlive())) {
                marker(xray, m, e, cam, partial, time, 1.3f, false);
            }
        }
        if (voiceOn) {
            for (UUID id : voice) {
                Player member = mc.level.getPlayerByUUID(id);
                if (member == null || member == player) continue;
                Vector3f p = rel(member.getPosition(partial).add(0, member.getBbHeight() + 0.5, 0), cam);
                StarFx.star(xray, m, p.x, p.y, p.z, eye, 0.28f, StarFx.PALE_VIOLET, 0.85f, time * 0.04f);
            }
        }
        buffers.endBatch(StarFx.XRAY_ADD);
    }

    private static Vector3f rel(Vec3 world, Vec3 cam) {
        return new Vector3f((float) (world.x - cam.x), (float) (world.y - cam.y), (float) (world.z - cam.z));
    }

    private static void marker(VertexConsumer c, Matrix4f m, LivingEntity e, Vec3 cam, float partial, float time, float strength, boolean chaotic) {
        Vec3 base = e.getPosition(partial);
        float hgt = e.getBbHeight();
        float[] rgb = e instanceof Enemy ? new float[]{1.0f, 0.42f, 0.62f} : e instanceof Player ? StarFx.PALE_VIOLET : StarFx.STAR_BLUE;
        Vector3f eye = new Vector3f();
        int bucket = (int) (time / 4);
        for (int k = 0; k < 3; k++) {
            float y = hgt * (0.25f + 0.3f * k);
            float jx = chaotic ? (StormFx.hash(e.getId() * 3.1f + bucket * 1.7f + k) - 0.5f) * 0.35f : 0;
            float jz = chaotic ? (StormFx.hash(e.getId() * 5.3f + bucket * 2.3f + k) - 0.5f) * 0.35f : 0;
            Vector3f p = rel(base.add(jx, y, jz), cam);
            StormFx.glowSprite(c, m, p.x, p.y, p.z, eye, Math.max(0.35f, e.getBbWidth() * 0.9f), rgb, 0.16f * strength);
        }
        Vector3f head = rel(base.add(0, hgt * 0.85, 0), cam);
        StarFx.star(c, m, head.x, head.y, head.z, eye, 0.14f, rgb, 0.7f * strength * StarFx.twinkle(time, e.getId()), time * 0.02f);
    }

    // ---- Scene Depiction ----------------------------------------------------------------------------------------

    private static void renderGhosts(Minecraft mc, PoseStack poseStack, MultiBufferSource.BufferSource buffers, Vec3 cam, long now, float partial) {
        float t = now - sceneStart + partial;
        if (t > SCENE_TICKS) {
            ghosts = List.of();
            return;
        }
        float fade = Mth.clamp(t / 20f, 0, 1) * Mth.clamp((SCENE_TICKS - t) / 40f, 0, 1);
        for (Ghost ghost : ghosts) {
            float flicker = 0.85f + 0.15f * Mth.sin(t * 0.4f + ghost.entity.getId());
            int alpha = (int) (255 * ghost.alpha * fade * flicker);
            if (alpha < 4) continue;
            GhostSource source = new GhostSource(buffers, ghost.texture, alpha);
            try {
                mc.getEntityRenderDispatcher().render(ghost.entity, ghost.x - cam.x, ghost.y - cam.y, ghost.z - cam.z, ghost.yaw, 0f,
                        poseStack, source, LightTexture.FULL_BRIGHT);
            } catch (Exception ignored) {
            }
            buffers.endBatch(RenderType.entityTranslucent(ghost.texture));
        }
        VertexConsumer add = buffers.getBuffer(StarFx.ADD);
        Matrix4f m = poseStack.last().pose();
        Vector3f eye = new Vector3f();
        for (Ghost ghost : ghosts) {
            for (int k = 0; k < 3; k++) {
                float a = t * 0.05f + k * 2.1f + ghost.entity.getId();
                Vector3f p = rel(new Vec3(ghost.x + Mth.cos(a) * 0.5, ghost.y + 0.3 + k * 0.5 + 0.1 * Mth.sin(t * 0.1f + k), ghost.z + Mth.sin(a) * 0.5), cam);
                StarFx.star(add, m, p.x, p.y, p.z, eye, 0.07f, StarFx.STARLIGHT, 0.7f * fade, t * 0.05f + k);
            }
        }
        buffers.endBatch(StarFx.ADD);
    }

    private static final class GhostSource implements MultiBufferSource {
        private final MultiBufferSource delegate;
        private final ResourceLocation texture;
        private final String key;
        private final int alpha;

        GhostSource(MultiBufferSource delegate, ResourceLocation texture, int alpha) {
            this.delegate = delegate;
            this.texture = texture;
            this.key = texture.toString();
            this.alpha = alpha;
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            if (!type.toString().contains(key)) return Discard.INSTANCE;
            return new Tint(delegate.getBuffer(RenderType.entityTranslucent(texture)), alpha);
        }
    }

    private record Tint(VertexConsumer out, int alpha) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { out.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { out.setColor(190, 215, 255, alpha); return this; }
        @Override public VertexConsumer setUv(float u, float v) { out.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { out.setOverlay(OverlayTexture.NO_OVERLAY); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { out.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { out.setNormal(x, y, z); return this; }
    }

    private enum Discard implements VertexConsumer {
        INSTANCE;
        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    }
}
