package de.jakob.lotm.rendering.demoness;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.ChaosAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class DemonessEntityFx {

    public static final ResourceLocation BLACK_FIRE_0 = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "block/black_fire_0");
    public static final ResourceLocation BLACK_FIRE_1 = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "block/black_fire_1");
    private static final ResourceLocation ICE = ResourceLocation.withDefaultNamespace("block/ice");
    private static final ResourceLocation PACKED_ICE = ResourceLocation.withDefaultNamespace("block/packed_ice");

    private DemonessEntityFx() {
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!DemonessClientState.hasAny(entity)) return;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        float partial = event.getPartialTick();
        if (DemonessClientState.has(entity, DemonessStatus.Kind.BLACK_FLAME)) renderBlackFire(pose, buffers, entity);
        if (DemonessClientState.has(entity, DemonessStatus.Kind.FROST_SEAL)) renderGlacier(pose, buffers, entity, event.getPackedLight(), partial);
        if (DemonessClientState.has(entity, DemonessStatus.Kind.UNRAVEL)) renderUnravel(pose, buffers, entity, partial);
        if (DemonessClientState.has(entity, DemonessStatus.Kind.CHAOS_BARRIER)) renderBarrier(pose, buffers, entity, partial);
        if (DemonessClientState.has(entity, DemonessStatus.Kind.DESTABILIZED)) renderDestabilized(pose, buffers, entity, partial);
    }

    private static TextureAtlasSprite sprite(ResourceLocation location) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(location);
    }

    private static void renderBlackFire(PoseStack pose, MultiBufferSource buffers, LivingEntity entity) {
        TextureAtlasSprite fire0 = sprite(BLACK_FIRE_0);
        TextureAtlasSprite fire1 = sprite(BLACK_FIRE_1);
        pose.pushPose();
        float scale = entity.getBbWidth() * 1.4f;
        pose.scale(scale, scale, scale);
        float halfWidth = 0.5f;
        float height = entity.getBbHeight() / scale;
        float y = 0;
        float z = 0;
        pose.mulPose(Axis.YP.rotationDegrees(-Minecraft.getInstance().gameRenderer.getMainCamera().getYRot()));
        pose.translate(0, 0, 0.3f - (int) height * 0.02f);
        VertexConsumer consumer = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose last = pose.last();
        for (int i = 0; height > 0; i++) {
            TextureAtlasSprite sprite = i % 2 == 0 ? fire0 : fire1;
            float u0 = sprite.getU0(), v0 = sprite.getV0(), u1 = sprite.getU1(), v1 = sprite.getV1();
            if (i / 2 % 2 == 0) {
                float swap = u1;
                u1 = u0;
                u0 = swap;
            }
            fireVertex(last, consumer, halfWidth, -y, z, u1, v1);
            fireVertex(last, consumer, -halfWidth, -y, z, u0, v1);
            fireVertex(last, consumer, -halfWidth, 1.4f - y, z, u0, v0);
            fireVertex(last, consumer, halfWidth, 1.4f - y, z, u1, v0);
            height -= 0.45f;
            y += 0.45f;
            halfWidth *= 0.9f;
            z += 0.03f;
        }
        pose.popPose();
    }

    private static void fireVertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setUv1(0, 10).setLight(240).setNormal(pose, 0, 1, 0);
    }

    private static void renderGlacier(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, int light, float partial) {
        long age = DemonessClientState.age(entity, DemonessStatus.Kind.FROST_SEAL);
        float grow = Mth.clamp((age + partial) / 6f, 0.05f, 1f);
        float radius = entity.getBbWidth() * 0.5f + 0.38f;
        float height = (entity.getBbHeight() + 0.35f) * grow;
        Random random = new Random(entity.getId() * 31L);
        TextureAtlasSprite ice = sprite(ICE);
        TextureAtlasSprite packed = sprite(PACKED_ICE);

        int sides = 7;
        float[] jitter = new float[sides];
        for (int i = 0; i < sides; i++) jitter[i] = 0.85f + random.nextFloat() * 0.3f;
        float apexX = (random.nextFloat() - 0.5f) * radius * 0.5f;
        float apexZ = (random.nextFloat() - 0.5f) * radius * 0.5f;

        VertexConsumer shell = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose last = pose.last();
        int tint = 0xC8D8F0FF;
        for (int i = 0; i < sides; i++) {
            int j = (i + 1) % sides;
            float a0 = i * Mth.TWO_PI / sides, a1 = j * Mth.TWO_PI / sides;
            float x0 = Mth.cos(a0) * radius * jitter[i], z0 = Mth.sin(a0) * radius * jitter[i];
            float x1 = Mth.cos(a1) * radius * jitter[j], z1 = Mth.sin(a1) * radius * jitter[j];
            float shoulder = height * (0.72f + 0.12f * jitter[i]);
            float shoulder1 = height * (0.72f + 0.12f * jitter[j]);
            quad(shell, last, ice, tint, light, x0, -0.05f, z0, x1, -0.05f, z1, x1, shoulder1, z1, x0, shoulder, z0);
            tri(shell, last, ice, tint, light, x0, shoulder, z0, x1, shoulder1, z1, apexX, height + 0.2f * grow, apexZ);
        }
        for (int c = 0; c < 6; c++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float tilt = 0.35f + random.nextFloat() * 0.5f;
            float length = (0.6f + random.nextFloat() * 0.7f) * grow;
            float base = radius * (0.7f + random.nextFloat() * 0.3f);
            float bx = Mth.cos(angle) * base, bz = Mth.sin(angle) * base;
            float by = random.nextFloat() * height * 0.5f;
            Vector3f dir = new Vector3f(Mth.cos(angle) * Mth.sin(tilt), Mth.cos(tilt), Mth.sin(angle) * Mth.sin(tilt));
            spike(shell, last, packed, 0xE0E8F8FF, light, bx, by, bz, dir, length, 0.13f + random.nextFloat() * 0.08f);
        }

        int stage = DemonessClientState.amount(entity, DemonessStatus.Kind.FROST_SEAL);
        if (stage > 0) {
            VertexConsumer cracks = buffers.getBuffer(ModelBakery.DESTROY_TYPES.get(Math.min(9, stage)));
            for (int i = 0; i < sides; i++) {
                int j = (i + 1) % sides;
                float a0 = i * Mth.TWO_PI / sides, a1 = j * Mth.TWO_PI / sides;
                float x0 = Mth.cos(a0) * radius * jitter[i] * 1.01f, z0 = Mth.sin(a0) * radius * jitter[i] * 1.01f;
                float x1 = Mth.cos(a1) * radius * jitter[j] * 1.01f, z1 = Mth.sin(a1) * radius * jitter[j] * 1.01f;
                float top = height * 0.72f;
                crackVertex(cracks, last, x0, -0.05f, z0, 0, 1, light);
                crackVertex(cracks, last, x1, -0.05f, z1, 1, 1, light);
                crackVertex(cracks, last, x1, top, z1, 1, 0, light);
                crackVertex(cracks, last, x0, top, z0, 0, 0, light);
            }
        }
    }

    private static void spike(VertexConsumer consumer, PoseStack.Pose pose, TextureAtlasSprite sprite, int color, int light,
                              float bx, float by, float bz, Vector3f dir, float length, float width) {
        Vector3f side = new Vector3f(dir).cross(0, 1, 0);
        if (side.lengthSquared() < 1.0e-4f) side.set(1, 0, 0);
        side.normalize(width);
        Vector3f up = new Vector3f(dir).cross(side).normalize(width);
        float tx = bx + dir.x * length, ty = by + dir.y * length, tz = bz + dir.z * length;
        Vector3f[] ring = new Vector3f[4];
        for (int k = 0; k < 4; k++) {
            float a = k * Mth.HALF_PI;
            ring[k] = new Vector3f(bx, by, bz).add(new Vector3f(side).mul(Mth.cos(a))).add(new Vector3f(up).mul(Mth.sin(a)));
        }
        for (int k = 0; k < 4; k++) {
            Vector3f p0 = ring[k], p1 = ring[(k + 1) % 4];
            tri(consumer, pose, sprite, color, light, p0.x, p0.y, p0.z, p1.x, p1.y, p1.z, tx, ty, tz);
        }
    }

    private static void quad(VertexConsumer c, PoseStack.Pose pose, TextureAtlasSprite s, int color, int light,
                             float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        Vector3f n = normal(x0, y0, z0, x1, y1, z1, x2, y2, z2);
        float width = (float) Math.sqrt((x1 - x0) * (x1 - x0) + (z1 - z0) * (z1 - z0));
        float u1 = s.getU(Math.min(1f, width)), v1 = s.getV(Math.min(1f, (y3 - y0)));
        vertex(c, pose, x0, y0, z0, s.getU0(), v1, color, light, n);
        vertex(c, pose, x1, y1, z1, u1, v1, color, light, n);
        vertex(c, pose, x2, y2, z2, u1, s.getV0(), color, light, n);
        vertex(c, pose, x3, y3, z3, s.getU0(), s.getV0(), color, light, n);
    }

    private static void tri(VertexConsumer c, PoseStack.Pose pose, TextureAtlasSprite s, int color, int light,
                            float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2) {
        Vector3f n = normal(x0, y0, z0, x1, y1, z1, x2, y2, z2);
        vertex(c, pose, x0, y0, z0, s.getU0(), s.getV1(), color, light, n);
        vertex(c, pose, x1, y1, z1, s.getU1(), s.getV1(), color, light, n);
        vertex(c, pose, x2, y2, z2, s.getU(0.5f), s.getV0(), color, light, n);
        vertex(c, pose, x2, y2, z2, s.getU(0.5f), s.getV0(), color, light, n);
    }

    private static Vector3f normal(float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2) {
        Vector3f n = new Vector3f(x1 - x0, y1 - y0, z1 - z0).cross(x2 - x0, y2 - y0, z2 - z0);
        return n.lengthSquared() < 1.0e-8f ? new Vector3f(0, 1, 0) : n.normalize();
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color, int light, Vector3f n) {
        c.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    private static void crackVertex(VertexConsumer c, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light) {
        c.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setLight(light).setNormal(pose, 0, 0, 1);
    }

    private static void renderUnravel(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, float partial) {
        float time = DemonessClientState.ticks() + partial;
        float age = DemonessClientState.age(entity, DemonessStatus.Kind.UNRAVEL) + partial;
        float total = ChaosAuthorityAbility.UNRAVEL_TICKS;
        float progress = Mth.clamp(age / total, 0f, 1f);
        float grow = Mth.clamp(age / 10f, 0f, 1f);
        float burst = Mth.clamp((age - total) / 10f, 0f, 1f);
        float bodyR = entity.getBbWidth() * 0.5f + 0.05f;
        float height = entity.getBbHeight();
        Matrix4f m = pose.last().pose();
        // two passes: the shared buffer ends a batch whenever another custom type is requested
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer blend = pass == 0 ? buffers.getBuffer(ChaosFx.BLEND) : null;
            VertexConsumer add = pass == 1 ? buffers.getBuffer(ChaosFx.ADD) : null;
            float[] c = new float[3];

            float threadAlpha = grow * (1f - burst);
            if (threadAlpha > 0.01f) {
                int threads = 9;
                for (int k = 0; k < threads; k++) {
                    float seed = entity.getId() * 0.37f + k * 5.13f;
                    float anchorY = height * (0.15f + 0.75f * ChaosFx.hash(seed));
                    float a0 = k * Mth.TWO_PI / threads + ChaosFx.hash(seed + 1) * 0.5f;
                    float reach = 0.4f + 2.6f * progress;
                    Vector3f prev = null, prevSide = null;
                    int prevCol = 0;
                    for (int i = 0; i <= 20; i++) {
                        float t = i / 20f;
                        float angle = a0 + t * (1.8f + progress * 2f) + time * 0.06f;
                        float r = bodyR + t * reach;
                        float y = anchorY + t * reach * (0.6f + ChaosFx.hash(seed + 2) * 0.6f) + Mth.sin(t * 7 + time * 0.2f + seed) * 0.08f;
                        Vector3f p = new Vector3f(Mth.cos(angle) * r, y, Mth.sin(angle) * r);
                        Vector3f side = new Vector3f(0, 0.022f + 0.01f * (1 - t), 0);
                        ChaosFx.sheen(ChaosFx.hash(seed + 3) + t * 0.6f + time * 0.008f, c);
                        int col = ChaosFx.argb(c[0], c[1], c[2], 0.85f * (1f - t * t) * threadAlpha);
                        if (prev != null) ChaosFx.strip(add, m, prev, p, prevSide, side, prevCol, col);
                        prev = p;
                        prevSide = side;
                        prevCol = col;
                    }
                }
            }

            int shards = 34;
            for (int k = 0; k < shards; k++) {
                float seed = entity.getId() * 0.61f + k * 2.71f;
                if (ChaosFx.hash(seed + 7) > 0.25f + progress * 0.75f && burst <= 0) continue;
                float cycle = (time * (0.02f + ChaosFx.hash(seed) * 0.02f) + ChaosFx.hash(seed + 1)) % 1f;
                float a = ChaosFx.hash(seed + 2) * Mth.TWO_PI + cycle * 2.4f;
                float out = bodyR + cycle * (0.8f + progress * 1.6f);
                float y = height * ChaosFx.hash(seed + 3) + cycle * 0.9f;
                float alpha = ChaosFx.smooth(0f, 0.12f, cycle) * ChaosFx.smooth(1f, 0.7f, cycle) * grow;
                if (burst > 0) {
                    float fly = 1f - (1f - burst) * (1f - burst);
                    out = bodyR + fly * (2.5f + ChaosFx.hash(seed + 4) * 2.5f);
                    y = height * 0.5f + (ChaosFx.hash(seed + 3) - 0.5f) * height * (1 + fly * 2);
                    alpha = 1f - burst;
                }
                float size = 0.07f + ChaosFx.hash(seed + 5) * 0.11f;
                ChaosFx.shard(blend, add, m, Mth.cos(a) * out, y, Mth.sin(a) * out, size, ChaosFx.tumble(seed, time), ChaosFx.material(seed),
                        alpha, time * 0.3f + seed * 9f, seed);
            }

            float floorAlpha = grow * (1f - burst);
            if (floorAlpha > 0.01f) {
                float radius = bodyR + 0.7f + progress * 0.9f;
                for (int arm = 0; arm < 4; arm++) {
                    Vector3f prev = null, prevSide = null;
                    int prevCol = 0;
                    for (int i = 0; i <= 24; i++) {
                        float t = i / 24f;
                        float u = 1f - t * 0.9f;
                        float angle = arm * Mth.HALF_PI + time * 0.08f - (float) Math.log(u) * 2f;
                        Vector3f p = new Vector3f(Mth.cos(angle) * radius * u, 0.03f, Mth.sin(angle) * radius * u);
                        Vector3f side = new Vector3f(Mth.cos(angle), 0, Mth.sin(angle)).mul(0.16f * u + 0.03f);
                        int col = ChaosFx.argb(ChaosFx.SMOKE_R, ChaosFx.SMOKE_G, ChaosFx.SMOKE_B,
                                0.6f * ChaosFx.smooth(0f, 0.2f, t) * ChaosFx.smooth(1f, 0.7f, t) * floorAlpha);
                        if (prev != null) ChaosFx.strip(blend, m, prev, p, prevSide, side, prevCol, col);
                        prev = p;
                        prevSide = side;
                        prevCol = col;
                    }
                }
            }
        }
    }

    private static void renderBarrier(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, float partial) {
        float time = DemonessClientState.ticks() + partial;
        float age = DemonessClientState.age(entity, DemonessStatus.Kind.CHAOS_BARRIER) + partial;
        float radius = Math.max(1.6f, DemonessClientState.amount(entity, DemonessStatus.Kind.CHAOS_BARRIER) / 10f);
        float grow = 1f - (float) Math.pow(1f - Mth.clamp(age / 14f, 0f, 1f), 3);
        float centerY = entity.getBbHeight() * 0.5f;

        pose.pushPose();
        pose.translate(0, centerY, 0);
        Matrix4f m = pose.last().pose();
        // two passes: the shared buffer ends a batch whenever another custom type is requested
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer blend = pass == 0 ? buffers.getBuffer(ChaosFx.BLEND) : null;
            VertexConsumer add = pass == 1 ? buffers.getBuffer(ChaosFx.ADD) : null;

            if (add != null) {
                Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                Vector3f eye = new Vector3f(
                        (float) (cam.x - Mth.lerp(partial, entity.xo, entity.getX())),
                        (float) (cam.y - Mth.lerp(partial, entity.yo, entity.getY()) - centerY),
                        (float) (cam.z - Mth.lerp(partial, entity.zo, entity.getZ())));
                float r = radius * grow;
                int lat = 18, lon = 36;
                float[] c = new float[3];
                Vector3f[][] p = new Vector3f[lat + 1][lon + 1];
                int[][] col = new int[lat + 1][lon + 1];
                for (int i = 0; i <= lat; i++) {
                    float phi = Mth.PI * i / lat;
                    for (int j = 0; j <= lon; j++) {
                        float theta = Mth.TWO_PI * j / lon;
                        Vector3f n = new Vector3f(Mth.sin(phi) * Mth.cos(theta), Mth.cos(phi), Mth.sin(phi) * Mth.sin(theta));
                        float ripple = 1f + 0.025f * Mth.sin(theta * 3 + phi * 4 + time * 0.15f) + 0.015f * Mth.sin(theta * 7 - time * 0.23f);
                        Vector3f pos = new Vector3f(n).mul(r * ripple);
                        Vector3f toEye = new Vector3f(eye).sub(pos);
                        float facing = toEye.lengthSquared() < 1.0e-4f ? 1f : Math.abs(n.dot(toEye.normalize()));
                        float fresnel = (1f - facing) * (1f - facing);
                        float swirl = n.y * 0.7f + theta / Mth.TWO_PI + 0.15f * Mth.sin(phi * 5 + theta * 2 + time * 0.07f) + time * 0.004f;
                        ChaosFx.sheen(swirl, c);
                        p[i][j] = pos;
                        col[i][j] = ChaosFx.argb(c[0], c[1], c[2], (0.03f + 0.4f * fresnel) * grow);
                    }
                }
                for (int i = 0; i < lat; i++) {
                    for (int j = 0; j < lon; j++) {
                        Vector3f a = p[i][j], b = p[i][j + 1], d = p[i + 1][j + 1], e = p[i + 1][j];
                        ChaosFx.quad(add, m, a.x, a.y, a.z, col[i][j], b.x, b.y, b.z, col[i][j + 1], d.x, d.y, d.z, col[i + 1][j + 1], e.x, e.y, e.z, col[i + 1][j]);
                    }
                }
            }

            int shards = 72;
            for (int k = 0; k < shards; k++) {
                float seed = k * 4.37f + 1.3f;
                Quaternionf orbit = new Quaternionf().rotationXYZ(ChaosFx.hash(seed) * Mth.PI, ChaosFx.hash(seed + 1) * Mth.TWO_PI, ChaosFx.hash(seed + 2) * Mth.PI);
                float dir = ChaosFx.hash(seed + 3) < 0.5f ? 1f : -1f;
                float angle = ChaosFx.hash(seed + 4) * Mth.TWO_PI + time * dir * (0.012f + ChaosFx.hash(seed + 5) * 0.02f);
                float orbitR = radius * (0.88f + ChaosFx.hash(seed + 6) * 0.2f) * (1f + (1f - grow) * 2.5f);
                Vector3f pos = new Vector3f(Mth.cos(angle) * orbitR, Mth.sin(time * 0.05f + seed) * 0.12f, Mth.sin(angle) * orbitR);
                orbit.transform(pos);
                float size = 0.1f + ChaosFx.hash(seed + 7) * 0.16f;
                ChaosFx.shard(blend, add, m, pos.x, pos.y, pos.z, size, ChaosFx.tumble(seed, time), ChaosFx.material(seed), grow * 0.95f,
                        time * 0.17f + seed * 9f, seed);
            }
        }
        pose.popPose();
    }

    private static void renderDestabilized(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, float partial) {
        float time = DemonessClientState.ticks() + partial;
        float age = DemonessClientState.age(entity, DemonessStatus.Kind.DESTABILIZED) + partial;
        float left = DemonessClientState.remaining(entity, DemonessStatus.Kind.DESTABILIZED) - partial;
        float alpha = ChaosFx.smooth(0f, 10f, age) * ChaosFx.smooth(0f, 20f, left);
        if (alpha <= 0.01f) return;
        float seed = entity.getId() * 0.83f;
        float radius = Math.max(0.3f, entity.getBbWidth() * 0.45f);
        Quaternionf q = new Quaternionf()
                .rotateY(time * 0.07f + seed)
                .rotateX(0.38f + Mth.sin(time * 0.21f + seed) * 0.16f)
                .rotateZ(Mth.sin(time * 0.13f + seed * 2) * 0.12f);
        Vector3f center = new Vector3f(Mth.sin(time * 0.09f + seed) * 0.06f, entity.getBbHeight() + 0.32f, Mth.cos(time * 0.09f + seed) * 0.06f);
        Matrix4f m = pose.last().pose();
        VertexConsumer add = buffers.getBuffer(ChaosFx.ADD);
        float[] c = new float[3];
        int seg = 32;
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            if (a0 > Mth.TWO_PI * 0.88f) continue;
            Vector3f p0 = q.transform(new Vector3f(Mth.cos(a0) * radius, 0, Mth.sin(a0) * radius)).add(center);
            Vector3f p1 = q.transform(new Vector3f(Mth.cos(a1) * radius, 0, Mth.sin(a1) * radius)).add(center);
            Vector3f side = q.transform(new Vector3f(0, 0.022f, 0));
            ChaosFx.sheen(seed + i / (float) seg + time * 0.01f, c);
            int col = ChaosFx.argb(c[0], c[1], c[2], 0.7f * alpha);
            ChaosFx.strip(add, m, p0, p1, side, side, col, col);
        }
    }
}
