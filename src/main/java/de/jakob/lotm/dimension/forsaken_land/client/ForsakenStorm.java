package de.jakob.lotm.dimension.forsaken_land.client;

import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class ForsakenStorm {

    private ForsakenStorm() {}

    public static final float SKY_RADIUS = 100f;
    public static final float CLOUD_HEIGHT = 22f;

    static final List<Bolt> BOLTS = new ArrayList<>();
    private static final List<Thunder> THUNDER = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();

    private static int cooldown = 40;
    private static float vanillaFlash;
    private static float vanillaFlashPrev;

    public static void tick(ClientLevel level) {
        float day = ForsakenLand.dayFactor(level.getDayTime());

        if (--cooldown <= 0) {
            spawn(day);
            float mean = Mth.lerp(day, 320f, 55f);
            cooldown = RANDOM.nextFloat() < 0.25f
                    ? 4 + RANDOM.nextInt(12)            // storms come in bursts
                    : Mth.ceil(mean * (0.35f + RANDOM.nextFloat() * 1.3f));
        }

        Iterator<Bolt> it = BOLTS.iterator();
        while (it.hasNext()) {
            Bolt bolt = it.next();
            if (++bolt.age > bolt.life) it.remove();
        }

        Iterator<Thunder> thunder = THUNDER.iterator();
        while (thunder.hasNext()) {
            Thunder t = thunder.next();
            if (--t.delay > 0) continue;
            thunder.remove();
            playThunder(t);
        }

        vanillaFlashPrev = vanillaFlash;
        vanillaFlash = level.getSkyFlashTime() > 0 ? 1f : vanillaFlash * 0.6f;
    }

    public static void reset() {
        BOLTS.clear();
        THUNDER.clear();
        cooldown = 40;
        vanillaFlash = vanillaFlashPrev = 0f;
    }

    public static float lightFlash(float partialTick) {
        float f = Mth.lerp(partialTick, vanillaFlashPrev, vanillaFlash);
        for (Bolt bolt : BOLTS) f = Math.max(f, bolt.intensity(partialTick) * bolt.illumination);
        return Mth.clamp(f, 0f, 1f);
    }

    private static void spawn(float day) {
        boolean ground = RANDOM.nextFloat() < 0.35f;
        Bolt bolt = ground ? groundStrike() : cloudCrawler();
        BOLTS.add(bolt);

        float distance = bolt.center.length() / SKY_RADIUS;
        Thunder t = new Thunder();
        t.delay = 8 + Mth.ceil(distance * 30) + RANDOM.nextInt(20);
        t.direction = new Vec3(bolt.center.x, bolt.center.y, bolt.center.z).normalize();
        t.volume = ground ? 0.9f + RANDOM.nextFloat() * 0.4f : 0.45f + RANDOM.nextFloat() * 0.3f;
        t.pitch = 0.45f + RANDOM.nextFloat() * 0.35f;
        THUNDER.add(t);
    }

    private static Bolt cloudCrawler() {
        float angle = RANDOM.nextFloat() * Mth.TWO_PI;
        float dist = 10f + RANDOM.nextFloat() * 70f;
        Vector3f start = new Vector3f(Mth.cos(angle) * dist, CLOUD_HEIGHT - 1.5f - RANDOM.nextFloat() * 2f, Mth.sin(angle) * dist);

        float dir = RANDOM.nextFloat() * Mth.TWO_PI;
        float length = 45f + RANDOM.nextFloat() * 70f;
        Vector3f end = new Vector3f(start.x + Mth.cos(dir) * length, start.y - RANDOM.nextFloat() * 3f, start.z + Mth.sin(dir) * length);
        clampToSky(end);

        Bolt bolt = new Bolt(0.35f + RANDOM.nextFloat() * 0.25f);
        jag(bolt, start, end, length * 0.16f, 6, 1.0f, 1.0f, true);
        bolt.finish();
        return bolt;
    }

    private static Bolt groundStrike() {
        float angle = RANDOM.nextFloat() * Mth.TWO_PI;
        float dist = 62f + RANDOM.nextFloat() * 28f;
        Vector3f top = new Vector3f(Mth.cos(angle) * dist, CLOUD_HEIGHT - 1f, Mth.sin(angle) * dist);
        Vector3f bottom = new Vector3f(top.x + (RANDOM.nextFloat() - 0.5f) * 14f, -12f, top.z + (RANDOM.nextFloat() - 0.5f) * 14f);

        Bolt bolt = new Bolt(0.75f + RANDOM.nextFloat() * 0.25f);
        jag(bolt, top, bottom, 7f, 6, 1.3f, 1.0f, false);
        bolt.finish();
        return bolt;
    }

    private static void jag(Bolt bolt, Vector3f a, Vector3f b, float displacement, int depth,
                            float width, float brightness, boolean horizontal) {
        if (depth == 0) {
            bolt.segments.add(new Segment(new Vector3f(a), new Vector3f(b), width, brightness));
            return;
        }
        Vector3f axis = new Vector3f(b).sub(a);
        Vector3f offset = new Vector3f(RANDOM.nextFloat() - 0.5f, horizontal ? (RANDOM.nextFloat() - 0.5f) * 0.25f : RANDOM.nextFloat() - 0.5f, RANDOM.nextFloat() - 0.5f);
        if (axis.lengthSquared() > 1.0E-4f) {
            Vector3f n = new Vector3f(axis).normalize();
            offset.sub(new Vector3f(n).mul(offset.dot(n)));
        }
        if (offset.lengthSquared() > 1.0E-6f) offset.normalize(displacement * (0.6f + RANDOM.nextFloat() * 0.8f));

        Vector3f mid = new Vector3f(a).add(b).mul(0.5f).add(offset);
        jag(bolt, a, mid, displacement * 0.55f, depth - 1, width, brightness, horizontal);
        jag(bolt, mid, b, displacement * 0.55f, depth - 1, width, brightness, horizontal);

        if (depth >= 2 && depth <= 5 && RANDOM.nextFloat() < (horizontal ? 0.35f : 0.25f)) {
            Vector3f dir = new Vector3f(b).sub(a).mul(0.7f + RANDOM.nextFloat() * 0.6f);
            dir.add((RANDOM.nextFloat() - 0.5f) * dir.length(), horizontal ? 0 : -RANDOM.nextFloat() * dir.length() * 0.3f,
                    (RANDOM.nextFloat() - 0.5f) * dir.length());
            Vector3f branchEnd = new Vector3f(mid).add(dir);
            clampToSky(branchEnd);
            jag(bolt, mid, branchEnd, displacement * 0.5f, depth - 2, width * 0.55f, brightness * 0.6f, horizontal);
        }
    }

    private static void clampToSky(Vector3f v) {
        float horizontal = Mth.sqrt(v.x * v.x + v.z * v.z);
        float max = SKY_RADIUS * 0.95f;
        if (horizontal > max) {
            v.x *= max / horizontal;
            v.z *= max / horizontal;
        }
    }

    private static void playThunder(Thunder t) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !ForsakenLand.isIn(mc.level)) return;
        Vec3 pos = mc.gameRenderer.getMainCamera().getPosition().add(t.direction.scale(10));
        mc.getSoundManager().play(new SimpleSoundInstance(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER,
                t.volume, t.pitch, RANDOM, pos.x, pos.y, pos.z));
    }

    record Segment(Vector3f from, Vector3f to, float width, float brightness) {}

    private static final class Thunder {
        int delay;
        Vec3 direction;
        float volume;
        float pitch;
    }

    static final class Bolt {
        final List<Segment> segments = new ArrayList<>();
        final Vector3f center = new Vector3f();
        final float illumination;
        final float[] strokes;
        final int life;
        int age;

        Bolt(float illumination) {
            this.illumination = illumination;
            int count = 1 + RANDOM.nextInt(3);
            this.strokes = new float[count];
            float t = 0;
            for (int i = 0; i < count; i++) {
                strokes[i] = t;
                t += 2 + RANDOM.nextInt(4);
            }
            this.life = Mth.ceil(t) + 10;
        }

        void finish() {
            for (Segment s : segments) center.add(s.from()).add(s.to());
            if (!segments.isEmpty()) center.div(segments.size() * 2f);
        }

        float intensity(float partialTick) {
            float t = age + partialTick;
            float v = 0f;
            for (float s : strokes) {
                float d = t - s;
                if (d < 0) continue;
                v = Math.max(v, (float) Math.exp(-d * 0.6f));
            }
            return v;
        }
    }
}
