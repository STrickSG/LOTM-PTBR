package de.jakob.lotm.rendering.ascension;

import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.rendering.ascension.AscensionDraw.Col;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static de.jakob.lotm.rendering.ascension.AscensionDraw.*;
import static de.jakob.lotm.rendering.ascension.PathwaySignature.Wings.*;

public final class PathwaySignatures {

    private PathwaySignatures() {}

    private static final Map<String, Supplier<PathwaySignature>> REGISTRY = new HashMap<>();

    public static PathwaySignature get(String pathway) {
        Supplier<PathwaySignature> s = REGISTRY.get(pathway);
        return s == null ? new Generic() : s.get();
    }

    static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    static RandomSource rs(long seed) {
        return RandomSource.create(seed);
    }

    static Vector3f sideToCam(AscensionDraw d, Vector3f p) {
        Vector3f to = new Vector3f(d.cam).sub(p);
        to.y = 0;
        if (to.lengthSquared() < 1e-4f) to.set(0, 0, 1);
        return new Vector3f(Y).cross(to).normalize();
    }

    static Vec3 rel(Ascension a, float x, float y, float z) {
        Vec3 c = a.center();
        return new Vec3(c.x + x, c.y + y, c.z + z);
    }

    static Vec3 around(Ascension a, RandomSource r, float radius) {
        return rel(a, (r.nextFloat() - 0.5f) * 2 * radius, (r.nextFloat() - 0.5f) * 2 * radius, (r.nextFloat() - 0.5f) * 2 * radius);
    }

    abstract static class Base extends PathwaySignature {
        private final Supplier<ParticleOptions> accent;

        Base(int secondary, int points, int step, Wings wings, Supplier<ParticleOptions> accent) {
            super(secondary, points, step, wings);
            this.accent = accent;
        }

        @Override
        public void accent(Ascension a, ClientLevel level, RandomSource r) {
            a.particle(accent.get(), around(a, r, 1.2f + a.tier * 0.6f), 0, 0.02, 0);
        }
    }

    static final class Generic extends Base {
        Generic() {
            super(0xFFFFFF, 8, 3, FEATHER, () -> ParticleTypes.END_ROD);
        }

        @Override
        public void render(Ascension a, AscensionDraw d, float t, float k) {
        }
    }

    static final float[][] ICOSA_V, OCTA_V, CUBE_V;
    static final int[][] ICOSA_E, OCTA_E, CUBE_E;

    static {
        float p = (1 + Mth.sqrt(5)) / 2;
        List<float[]> ico = new ArrayList<>();
        for (int s1 = -1; s1 <= 1; s1 += 2)
            for (int s2 = -1; s2 <= 1; s2 += 2) {
                ico.add(new float[]{0, s1, s2 * p});
                ico.add(new float[]{s1, s2 * p, 0});
                ico.add(new float[]{s2 * p, 0, s1});
            }
        ICOSA_V = normalize(ico.toArray(new float[0][]));
        ICOSA_E = edges(ICOSA_V);
        OCTA_V = new float[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        OCTA_E = edges(OCTA_V);
        List<float[]> cube = new ArrayList<>();
        for (int x = -1; x <= 1; x += 2) for (int y = -1; y <= 1; y += 2) for (int z = -1; z <= 1; z += 2) cube.add(new float[]{x, y, z});
        CUBE_V = normalize(cube.toArray(new float[0][]));
        CUBE_E = edges(CUBE_V);
    }

    private static float[][] normalize(float[][] v) {
        for (float[] q : v) {
            float l = Mth.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]);
            q[0] /= l;
            q[1] /= l;
            q[2] /= l;
        }
        return v;
    }

    private static int[][] edges(float[][] v) {
        float min = Float.MAX_VALUE;
        for (int i = 0; i < v.length; i++) for (int j = i + 1; j < v.length; j++) min = Math.min(min, d2(v[i], v[j]));
        List<int[]> e = new ArrayList<>();
        for (int i = 0; i < v.length; i++) for (int j = i + 1; j < v.length; j++) if (d2(v[i], v[j]) < min * 1.05f) e.add(new int[]{i, j});
        return e.toArray(new int[0][]);
    }

    private static float d2(float[] a, float[] b) {
        float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        return x * x + y * y + z * z;
    }

    static {
        REGISTRY.put("fool", () -> new Base(0xC8C8D8, 7, 3, WORMS, () -> ParticleTypes.WHITE_ASH) {
            final Col[] seven = {Col.of(0xFF4040), Col.of(0xFF9A30), Col.of(0xFFE840), Col.of(0x50FF70), Col.of(0x40D0FF), Col.of(0x4060FF), Col.of(0xB050FF)};

            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public Col wingColor() {
                return secondary;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                d.shade();
                d.disk(add(g, Y, 0.2f), X, Z, 6 + 26 * c, 0.35f, new Col(0.55f, 0.55f, 0.6f), 0.4f * k * c);
                d.glow();
                for (int i = 0; i < 7; i++) {
                    float rv = Mth.clamp(c * 7 - i * 0.7f, 0, 1);
                    Vector3f p = add(s, Y, i * 1.6f - 5);
                    float r = 5 + i * 2.6f;
                    d.ring(p, X, Z, r, 0.22f, seven[i], 0.8f * k * rv, t * 0.012f * (i % 2 == 0 ? 1 : -1), Mth.TWO_PI * 0.9f, 64);
                    d.softRing(p, X, Z, r, 1.2f, seven[i], 0.25f * k * rv);
                }
                float ta = k * Mth.clamp(c * 2 - 0.3f, 0, 1) * 0.55f;
                for (int i = 0; i < 22; i++) {
                    RandomSource r = rs(a.seed + i);
                    float ang = r.nextFloat() * Mth.TWO_PI + Mth.sin(t * 0.02f + i) * 0.08f;
                    float rr = 8 + r.nextFloat() * 9;
                    Vector3f end = add(g, v(Mth.cos(ang), 0, Mth.sin(ang)), rr).add(0, 0.3f + Mth.sin(t * 0.05f + i) * 0.3f, 0);
                    d.line(v(0, 0.2f, 0), end, 0.03f, Col.WHITE.mix(primary, 0.4f), ta, ta * 0.25f);
                }
                float cv = ease(c * 2);
                for (int i = 0; i < 8; i++) {
                    float ang = t * 0.03f + i * Mth.TWO_PI / 8;
                    Vector3f out = v(Mth.cos(ang), 0, Mth.sin(ang));
                    Vector3f p = add(out, Y, 0).mul(3.2f).add(0, Mth.sin(t * 0.05f + i) * 0.4f, 0);
                    float spin = t * 0.08f + i;
                    Vector3f tan = v(-Mth.sin(ang), 0, Mth.cos(ang)).mul(Mth.cos(spin)).add(new Vector3f(out).mul(Mth.sin(spin)));
                    d.fillRect(p, tan, Y, 0.55f, 0.85f, Col.WHITE, 0.3f * k * cv);
                    d.rect(p, tan, Y, 0.55f, 0.85f, 0.04f, primary, 0.85f * k * cv);
                    d.polygram(p, tan, Y, 0.18f, 4, 1, t * 0.1f, 0.03f, primary, 0.8f * k * cv);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 3; i++) a.particle(a.dust(new Col(0.6f, 0.6f, 0.65f), 2.5f), a.onGround(r, 18), 0, 0.03, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 80; i++) {
                    double ang = Math.PI * 2 * i / 80;
                    a.particle(ParticleTypes.CLOUD, new Vec3(a.center().x, a.groundWorldY() + 0.5, a.center().z), Math.cos(ang) * 1.3, 0.05, Math.sin(ang) * 1.3);
                }
                a.sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 4f, 0.6f);
                a.sound(SoundEvents.BELL_RESONATE, 4f, 0.5f);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.ILLUSIONER_PREPARE_MIRROR;
            }
        });

        REGISTRY.put("error", () -> new Base(0x7FE0FF, 9, 4, NONE, () -> ParticleTypes.REVERSE_PORTAL) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                float rv = ease(c * 1.5f);
                float R = 16;
                d.ring(s, X, Z, R, 0.4f, primary, 0.9f * k * rv);
                d.ring(s, X, Z, R * 0.93f, 0.14f, secondary, 0.7f * k * rv);
                d.softDisk(s, X, Z, R * 1.3f, primary, 0.25f * k * rv);
                for (int i = 0; i < 60; i++) {
                    float ang = i * Mth.TWO_PI / 60;
                    float in = i % 5 == 0 ? 0.78f : 0.87f;
                    d.flatLine(on(s, X, Z, R * in, ang), on(s, X, Z, R * 0.92f, ang), X, Z, i % 5 == 0 ? 0.45f : 0.15f, Col.WHITE, 0.8f * k * rv);
                }
                float step = Mth.floor(t / 4);
                float jump = rs(a.seed + (long) step).nextFloat() < 0.2f ? 1.4f : 0;
                d.flatLine(s, on(s, X, Z, R * 0.5f, -step * 0.08f + jump), X, Z, 0.8f, Col.WHITE, 0.9f * k * rv);
                d.flatLine(s, on(s, X, Z, R * 0.85f, -step * 0.55f - jump * 2), X, Z, 0.45f, secondary, 0.9f * k * rv);
                d.glowBall(s, 1.4f, Col.WHITE, k * rv);
                float cv = ease(c * 2.5f);
                for (int w = 0; w < 3; w++) {
                    for (int sg = 0; sg < 14; sg++) {
                        float tt = t * 0.05f - sg * 0.16f;
                        Vector3f p = v(Mth.sin(tt * 1.3f + w * 2) * 3.2f, Mth.sin(tt * 2.1f + w) * 1.3f, Mth.cos(tt * 1.7f + w * 2) * 3.2f);
                        float size = 0.3f * (1 - sg / 16f);
                        d.glowBall(p, size * 1.8f, primary, 0.55f * k * cv);
                        d.ring(p, d.camLeft, d.camUp, size, 0.05f, secondary, 0.8f * k * cv, 0, Mth.TWO_PI, 10);
                    }
                }
                long bucket = (long) (t / 6);
                RandomSource gr = rs(a.seed + bucket * 13);
                if (gr.nextFloat() < 0.45f) {
                    Vector3f off = v((gr.nextFloat() - 0.5f) * 3, 0, (gr.nextFloat() - 0.5f) * 3);
                    d.glyphCircle(add(g, off, 1), X, Z, a.groundRadius() * (0.7f + gr.nextFloat() * 0.5f), t * 0.1f,
                            gr.nextBoolean() ? secondary : new Col(1, 0.2f, 0.45f), 0.5f * k, 9, 4, a.seed + bucket, 1);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.ELECTRIC_SPARK, around(a, r, 4), 0, 0, 0);
                a.particle(ParticleTypes.REVERSE_PORTAL, a.onGround(r, 10), 0, 0.1, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.BELL_BLOCK, 5f, 0.5f);
                a.sound(SoundEvents.BELL_BLOCK, 5f, 0.6f);
                for (int i = 0; i < 120; i++) a.particle(ParticleTypes.REVERSE_PORTAL, around(a, r, 8), 0, 0, 0);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.BELL_RESONATE;
            }
        });

        REGISTRY.put("door", () -> new Base(0xFFFFFF, 8, 3, NONE, () -> ParticleTypes.PORTAL) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            void door(AscensionDraw d, Vector3f center, Vector3f tan, Vector3f in, float w, float h, float open, float k, long seed, float t) {
                d.rect(center, tan, Y, w, h, Math.max(0.08f, w * 0.04f), primary, 0.9f * k);
                d.shade();
                d.fillRect(center, tan, Y, w * 0.94f, h * 0.96f, new Col(0.02f, 0.02f, 0.08f), 0.85f * k * open);
                d.glow();
                RandomSource r = rs(seed);
                int stars = (int) (8 + w * h * 0.6f);
                for (int s = 0; s < stars; s++) {
                    Vector3f p = add(add(center, tan, (r.nextFloat() - 0.5f) * w * 0.85f), Y, (r.nextFloat() - 0.5f) * h * 0.9f);
                    d.glowBall(p, (0.05f + r.nextFloat() * 0.08f) * Math.max(1, w * 0.3f), s % 4 == 0 ? primary : Col.WHITE,
                            open * k * (0.5f + 0.5f * Mth.sin(t * 0.3f + s)));
                }
                for (int side = -1; side <= 1; side += 2) {
                    Vector3f hinge = add(center, tan, side * w / 2);
                    float o = open * 1.7f;
                    Vector3f ld = new Vector3f(tan).mul(-side * Mth.cos(o)).add(new Vector3f(in).mul(Mth.sin(o)));
                    Vector3f lc = add(hinge, ld, w / 4);
                    d.fillRect(lc, ld, Y, w / 2, h, primary.bright(0.6f), 0.3f * k);
                    d.rect(lc, ld, Y, w / 2, h, 0.05f * Math.max(1, w * 0.2f), Col.WHITE, 0.6f * k);
                }
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                for (int i = 0; i < 8; i++) {
                    float ang = i * Mth.TWO_PI / 8 + t * 0.004f;
                    Vector3f in = v(-Mth.cos(ang), 0, -Mth.sin(ang));
                    Vector3f tan = v(-Mth.sin(ang), 0, Mth.cos(ang));
                    float cv = Mth.clamp(c * 3 - i * 0.25f, 0, 1);
                    float open = ease((c - 0.25f) * 2 - i * 0.04f);
                    door(d, add(on(g, X, Z, 5.5f, ang), Y, 1.7f), tan, in, 1.7f, 3.3f, open, k * cv, a.seed + i, t);
                }
                Vector3f u = sideToCam(d, s);
                Vector3f n = new Vector3f(u).cross(Y);
                float rv = ease(c * 1.4f);
                door(d, add(s, Y, 2), u, n, 14 * rv, 22 * rv, ease(c * 1.6f - 0.4f), k, a.seed + 77, t);
                for (int i = 0; i < 60; i++) {
                    float ang = i * 0.41f + t * 0.02f;
                    float rad = Mth.sqrt(i / 60f) * 6 * rv;
                    d.glowBall(add(add(add(s, Y, 2), u, Mth.cos(ang) * rad), Y, Mth.sin(ang) * rad * 1.5f), 0.25f, Col.WHITE, 0.6f * k * ease(c * 1.6f - 0.4f));
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 2; i++) a.particle(ModParticles.STAR.get(), around(a, r, 12), 0, 0, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.END_GATEWAY_SPAWN, 6f, 0.8f);
                a.sound(SoundEvents.ENDERMAN_TELEPORT, 3f, 0.5f);
                for (int i = 0; i < 100; i++) a.particle(ModParticles.STAR.get(), a.center(), (r.nextDouble() - 0.5) * 2, (r.nextDouble() - 0.5) * 2, (r.nextDouble() - 0.5) * 2);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.PORTAL_AMBIENT;
            }
        });

        REGISTRY.put("visionary", () -> new Base(0xFFB3F0, 10, 4, NONE, () -> ParticleTypes.GLOW) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Col hue = primary.mix(secondary, 0.5f + 0.5f * Mth.sin(t * 0.05f));
                Col hue2 = secondary.mix(Col.of(0x9FD8FF), 0.5f + 0.5f * Mth.sin(t * 0.04f + 2));
                Vector3f s = add(a.sky(), Y, 6);
                float open = ease(c * 1.4f - 0.2f);
                if (t % 110 < 7) open *= Math.abs((t % 110) - 3.5f) / 3.5f;
                d.softDisk(s, d.camLeft, d.camUp, 30, hue, 0.3f * k * open);
                d.eye(s, d.camLeft, d.camUp, 14, open, Mth.sin(t * 0.02f) * 0.5f, 0, Col.WHITE, hue2, k);
                for (int i = 0; i < 18; i++) {
                    float ang = i * Mth.TWO_PI / 18 + t * 0.003f;
                    d.line(on(s, d.camLeft, d.camUp, 15, ang), on(s, d.camLeft, d.camUp, 21 + (i % 2) * 4, ang), 0.3f, hue, 0.5f * k * open, 0);
                }
                for (int i = 0; i < 5; i++) {
                    float r = (t * 0.12f + i * 3) % 15;
                    d.ring(v(0, 0, 0), d.camLeft, d.camUp, r, 0.12f, i % 2 == 0 ? hue : hue2, (1 - r / 15) * 0.7f * k * c);
                    d.ring(add(a.ground(), Y, 0.1f), X, Z, r * 1.3f, 0.15f, hue2, (1 - r / 15) * 0.5f * k * c);
                }
                float cv = ease(c * 2);
                for (int i = 0; i < 6; i++) {
                    float ang = t * 0.025f + i * Mth.TWO_PI / 6;
                    Vector3f p = v(Mth.cos(ang) * 2.7f, Mth.sin(t * 0.04f + i) * 0.7f + 0.3f, Mth.sin(ang) * 2.7f);
                    float blink = (t + i * 17) % 70 < 5 ? 0.1f : 1;
                    d.eye(p, d.camLeft, d.camUp, 0.45f, blink * cv, 0, 0, Col.WHITE, hue, 0.9f * k * cv);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.GLOW, around(a, r, 6), 0, 0.02, 0);
                a.particle(a.dust(secondary, 1.5f), around(a, r, 4), 0, 0.01, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.ILLUSIONER_CAST_SPELL, 5f, 0.6f);
                a.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 5f, 1.2f);
                for (int i = 0; i < 80; i++) a.particle(ParticleTypes.GLOW, a.center(), (r.nextDouble() - 0.5) * 1.5, (r.nextDouble() - 0.5) * 1.5, (r.nextDouble() - 0.5) * 1.5);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.AMETHYST_BLOCK_RESONATE;
            }
        });

        REGISTRY.put("sun", () -> new Base(0xFFF3C4, 12, 5, FEATHER, () -> ParticleTypes.END_ROD) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public Col wingColor() {
                return primary.mix(Col.WHITE, 0.3f);
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f s = a.sky();
                float R = 9 * ease(c * 1.5f);
                d.disk(s, X, Z, R, 0.8f, Col.WHITE.mix(primary, 0.2f), 0.95f * k);
                d.softDisk(s, X, Z, R * 2.8f, primary, 0.5f * k);
                d.softRing(s, X, Z, R * 1.6f, 3, secondary, 0.4f * k);
                for (int i = 0; i < 24; i++) {
                    float ang = i * Mth.TWO_PI / 24 + t * 0.006f;
                    float len = R * (1.6f + 0.6f * (i % 2)) + Mth.sin(t * 0.1f + i) * 1.5f;
                    Vector3f tan = v(-Mth.sin(ang), 0, Mth.cos(ang));
                    d.feather(on(s, X, Z, R * 0.95f, ang), on(s, X, Z, R + len, ang), tan, 1.3f, 0, secondary, 0.7f * k, 0);
                    float a2 = -ang * 1.3f;
                    d.feather(on(s, X, Z, R, a2), on(s, X, Z, R * 2.2f, a2), v(-Mth.sin(a2), 0, Mth.cos(a2)), 0.5f, 0, Col.WHITE, 0.5f * k, 0);
                }
                Vector3f back = a.facing().negate();
                Vector3f right = new Vector3f(back).cross(Y).normalize();
                Vector3f head = add(v(0, a.height() * 0.42f, 0), back, 0.45f);
                float hv = ease(c * 2) * k;
                d.ring(head, right, Y, 0.7f, 0.08f, Col.WHITE, 0.9f * hv);
                d.polygram(head, right, Y, 0.62f, 12, 5, t * 0.02f, 0.03f, secondary, 0.8f * hv);
                d.softDisk(head, right, Y, 1.4f, primary, 0.5f * hv);
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ModParticles.HOLY_FLAME.get(), a.onGround(r, a.groundRadius()), 0, 0.08, 0);
                if (r.nextFloat() < 0.4f) a.particle(ModParticles.GOLDEN_NOTE.get(), around(a, r, 3), 0, 0.05, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.BELL_BLOCK, 5f, 1.5f);
                a.sound(SoundEvents.BEACON_ACTIVATE, 5f, 1.5f);
                for (int i = 0; i < 120; i++) {
                    double ang = Math.PI * 2 * i / 120;
                    a.particle(ModParticles.HOLY_FLAME.get(), a.center(), Math.cos(ang) * 0.8, (r.nextDouble() - 0.3) * 0.5, Math.sin(ang) * 0.8);
                }
            }
        });

        REGISTRY.put("tyrant", () -> new Base(0xBFEFFF, 6, 1, LIGHTNING, () -> ParticleTypes.ELECTRIC_SPARK) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public boolean replacesPillar() {
                return true;
            }

            @Override
            public Col wingColor() {
                return secondary;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground();
                float H = 58 * ease(c * 1.3f);
                for (int i = 0; i < 24; i++) {
                    float y = i / 24f * H;
                    float rr = 2.2f + y * 0.33f + Mth.sin(t * 0.1f + i) * 0.4f;
                    Vector3f ctr = add(g, Y, y).add(Mth.sin(t * 0.03f + i * 0.4f) * y * 0.04f, 0, Mth.cos(t * 0.027f + i * 0.4f) * y * 0.04f);
                    d.ring(ctr, X, Z, rr, 0.12f + y * 0.01f, primary.mix(Col.WHITE, 0.3f), 0.35f * k * (1 - y / Math.max(1, H) * 0.5f), t * (0.14f - i * 0.003f), Mth.TWO_PI * 0.7f, 40);
                    d.softRing(ctr, X, Z, rr, 0.8f + y * 0.03f, secondary, 0.1f * k);
                }
                for (int sp = 0; sp < 4; sp++) {
                    Vector3f prev = null;
                    for (int j = 0; j <= 40; j++) {
                        float f = j / 40f, y = f * H;
                        float ang = t * 0.15f + sp * Mth.HALF_PI + f * 14;
                        float rr = 2.4f + y * 0.33f;
                        Vector3f p = add(g, v(Mth.cos(ang) * rr, y, Mth.sin(ang) * rr), 1);
                        if (prev != null) d.line(prev, p, 0.15f + y * 0.01f, Col.WHITE, 0.4f * k * (1 - f));
                        prev = p;
                    }
                }
                long bucket = (long) (t / 7);
                if (t % 7 < 3) for (int b = 0; b < 2; b++) {
                    RandomSource r = rs(a.seed + bucket * 31 + b);
                    float ang = r.nextFloat() * Mth.TWO_PI, dist = 6 + r.nextFloat() * 18;
                    Vector3f to = add(g, v(Mth.cos(ang), 0, Mth.sin(ang)), dist);
                    Vector3f from = add(g, v(Mth.cos(ang) * dist * 0.5f, 52, Mth.sin(ang) * dist * 0.5f), 1);
                    d.bolt(from, to, a.seed + bucket * 31 + b, 5, 0.3f, primary.mix(Col.WHITE, 0.4f), k * c);
                    d.softDisk(add(to, Y, 0.1f), X, Z, 3, Col.WHITE, 0.6f * k * c);
                }
                d.shade();
                d.disk(add(g, Y, 0.1f), X, Z, 16 * c, 0.6f, new Col(0.02f, 0.08f, 0.25f), 0.45f * k);
                d.glow();
                for (int i = 0; i < 4; i++) {
                    float r = (t * 0.2f + i * 4) % 16;
                    d.softRing(add(g, Y, 0.15f), X, Z, r, 0.6f, secondary, (1 - r / 16) * 0.4f * k * c);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 4; i++) {
                    Vec3 p = a.onGround(r, 16);
                    a.particle(ParticleTypes.FALLING_WATER, new Vec3(p.x, p.y + 18 + r.nextDouble() * 6, p.z), 0, -1, 0);
                }
                a.particle(ParticleTypes.SPLASH, a.onGround(r, 12), 0, 0.2, 0);
                if (a.age % 7 == 0 && r.nextFloat() < 0.5f) a.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.8f + r.nextFloat() * 0.6f);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 10f, 0.6f);
                a.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 6f, 0.8f);
                for (int i = 0; i < 100; i++) {
                    double ang = Math.PI * 2 * i / 100;
                    a.particle(ParticleTypes.SPLASH, new Vec3(a.center().x + Math.cos(ang) * 3, a.groundWorldY() + 0.3, a.center().z + Math.sin(ang) * 3), Math.cos(ang), 0.6, Math.sin(ang));
                }
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.WEATHER_RAIN_ABOVE;
            }
        });

        REGISTRY.put("white_tower", () -> new Base(0xFFFFFF, 6, 2, FEATHER, () -> ParticleTypes.ENCHANT) {
            @Override
            public boolean replacesPillar() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground();
                float cv = ease(c * 1.8f);
                d.wire(v(0, 0, 0), ICOSA_V, ICOSA_E, 2.6f * cv, t * 0.02f, t * 0.013f, 0.05f, Col.WHITE.mix(primary, 0.4f), 0.8f * k * cv);
                d.wire(v(0, 0, 0), OCTA_V, OCTA_E, 1.6f * cv, -t * 0.03f, t * 0.02f, 0.05f, primary, 0.8f * k * cv);
                d.wire(v(0, 0, 0), CUBE_V, CUBE_E, 4.4f * cv, t * 0.008f, -t * 0.01f, 0.04f, primary, 0.5f * k * cv);
                float H = 54 * ease(c * 1.3f);
                int floors = 26;
                Vector3f[] prev = null;
                for (int i = 0; i < floors; i++) {
                    float y = i * H / floors;
                    float side = 5.2f - i * 0.09f;
                    float rot = i * 0.25f + t * 0.004f * (i % 2 == 0 ? 1 : -1);
                    Vector3f u = v(Mth.cos(rot), 0, Mth.sin(rot)), w = v(-Mth.sin(rot), 0, Mth.cos(rot));
                    Vector3f fc = add(g, Y, y);
                    float fa = 0.6f * k * (1 - i / (float) floors * 0.4f);
                    d.rect(fc, u, w, side, side, 0.12f, Col.WHITE.mix(primary, i / (float) floors), fa);
                    Vector3f[] corners = new Vector3f[4];
                    for (int q = 0; q < 4; q++) corners[q] = add(add(fc, u, (q == 0 || q == 3 ? -1 : 1) * side / 2), w, (q < 2 ? -1 : 1) * side / 2);
                    if (prev != null) for (int q = 0; q < 4; q++) d.line(prev[q], corners[q], 0.06f, Col.WHITE, fa * 0.6f);
                    prev = corners;
                }
                d.beam(g, H, 0.5f, Col.WHITE, 0.4f * k, 0.1f * k);
                for (int p = 0; p < 16; p++) {
                    RandomSource r = rs(a.seed + p);
                    float phase = (t * 0.01f + r.nextFloat()) % 1;
                    float ang = r.nextFloat() * Mth.TWO_PI + t * 0.01f;
                    float rad = 2 + r.nextFloat() * 4;
                    Vector3f pos = v(Mth.cos(ang) * rad, -2 + phase * 10, Mth.sin(ang) * rad);
                    Vector3f tan = v(-Mth.sin(ang + t * 0.05f), 0, Mth.cos(ang + t * 0.05f));
                    d.fillRect(pos, tan, Y, 0.35f, 0.5f, Col.WHITE, 0.5f * k * Mth.sin(Mth.PI * phase));
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 6; i++) a.particle(ParticleTypes.ENCHANT, a.center(), (r.nextDouble() - 0.5) * 8, (r.nextDouble() - 0.5) * 8, (r.nextDouble() - 0.5) * 8);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.ENCHANTMENT_TABLE_USE, 5f, 0.6f);
                a.sound(SoundEvents.BOOK_PAGE_TURN, 5f, 0.6f);
                a.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 5f, 1.5f);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.BOOK_PAGE_TURN;
            }
        });

        REGISTRY.put("hanged_man", () -> new Base(0x1A0000, 7, 2, DARK_FEATHER, () -> ModParticles.BLACK.get()) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public boolean replacesPillar() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                float R = 4 + 16 * c;
                d.shade();
                d.disk(add(g, Y, 0.08f), X, Z, R, 0.7f, Col.BLACK, 0.75f * k);
                d.beam(g, 60 * c, 1.2f, Col.BLACK, 0.6f * k, 0);
                d.glow();
                d.beam(g, 60 * c, 1.7f, primary, 0.15f * k, 0);
                for (int i = 0; i < 14; i++) {
                    float ang = i * Mth.TWO_PI / 14 + rs(a.seed + i).nextFloat() * 0.3f;
                    d.bolt(on(add(g, Y, 0.15f), X, Z, 1, ang), on(add(g, Y, 0.15f), X, Z, R * 0.9f, ang), a.seed + i, 1.2f, 0.08f, primary, 0.6f * k);
                }
                Vector3f u = sideToCam(d, s);
                float rv = ease(c * 1.4f);
                Vector3f top = add(s, Y, 8 * rv), bottom = add(s, Y, -14 * rv);
                Vector3f barC = add(s, Y, -8 * rv);
                d.ring(barC, u, Y, 8 * rv, 0.4f, primary, 0.8f * k);
                d.softRing(barC, u, Y, 8 * rv, 2.5f, primary, 0.4f * k);
                d.shade();
                d.quad(add(top, u, -1.2f), add(top, u, 1.2f), add(bottom, u, 1.2f), add(bottom, u, -1.2f), Col.BLACK, 0.9f * k);
                d.quad(add(add(barC, u, -5 * rv), Y, -1.1f), add(add(barC, u, 5 * rv), Y, -1.1f), add(add(barC, u, 5 * rv), Y, 1.1f), add(add(barC, u, -5 * rv), Y, 1.1f), Col.BLACK, 0.9f * k);
                d.glow();
                d.rect(add(s, Y, -3 * rv), u, Y, 2.6f, 22 * rv, 0.15f, primary, 0.8f * k);
                d.rect(barC, u, Y, 10 * rv, 2.4f, 0.15f, primary, 0.8f * k);
                for (int i = 0; i < 8; i++) {
                    float ang = i * Mth.TWO_PI / 8 + t * 0.01f;
                    Vector3f prev = on(g, X, Z, R * 0.7f, ang);
                    d.shade();
                    for (int j = 1; j <= 10; j++) {
                        float f = j / 10f;
                        Vector3f p = new Vector3f(on(g, X, Z, R * 0.7f * (1 - f), ang + Mth.sin(t * 0.08f + j + i) * 0.3f)).add(0, f * (g.y * -1) * Math.min(1, c * 1.5f), 0);
                        d.line(prev, p, 0.25f * (1 - f * 0.6f), Col.BLACK, 0.8f * k);
                        prev = p;
                    }
                    d.glow();
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ModParticles.BLACK.get(), a.onGround(r, 12), 0, 0.05, 0);
                a.particle(a.dust(primary, 1.8f), a.onGround(r, 8), 0, 0.1, 0);
                a.particle(ParticleTypes.SQUID_INK, around(a, r, 3), 0, 0, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.WARDEN_EMERGE, 4f, 0.8f);
                a.sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 4f, 0.5f);
                for (int i = 0; i < 100; i++) a.particle(ParticleTypes.SQUID_INK, a.center(), (r.nextDouble() - 0.5) * 1.5, (r.nextDouble() - 0.5) * 1.5, (r.nextDouble() - 0.5) * 1.5);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.WARDEN_AMBIENT;
            }
        });

        REGISTRY.put("darkness", () -> new Base(0xB48CFF, 8, 2, DARK_FEATHER, () -> ParticleTypes.SQUID_INK) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public Col wingColor() {
                return secondary;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground();
                float R = 75 * ease(c * 1.2f);
                Vector3f dome = add(g, Y, 34);
                d.shade();
                d.disk(dome, X, Z, R, 0.75f, new Col(0.01f, 0, 0.03f), 0.85f * k);
                d.disk(add(g, Y, 0.08f), X, Z, 12 * c, 0.5f, Col.BLACK, 0.5f * k);
                d.glow();
                RandomSource r = rs(a.seed);
                for (int i = 0; i < 160; i++) {
                    float ang = r.nextFloat() * Mth.TWO_PI, rad = Mth.sqrt(r.nextFloat()) * R * 0.95f;
                    float tw = 0.5f + 0.5f * Mth.sin(t * 0.2f + i * 1.7f);
                    d.glowBall(add(dome, v(Mth.cos(ang) * rad, -0.5f - r.nextFloat() * 2, Mth.sin(ang) * rad), 1), 0.25f + 0.35f * r.nextFloat(),
                            i % 5 == 0 ? secondary : Col.WHITE, k * tw * 0.9f);
                }
                Vector3f bh = add(g, Y, 28);
                float bv = ease(c * 1.5f - 0.2f);
                Vector3f[] b = tilted(0.35f + Mth.sin(t * 0.01f) * 0.1f, 0.2f);
                d.softRing(bh, b[0], b[1], 9 * bv, 3, primary, 0.6f * k);
                d.ring(bh, b[0], b[1], 7 * bv, 0.5f, secondary, 0.8f * k, t * 0.05f, Mth.TWO_PI, 64);
                d.shade();
                d.disk(bh, d.camLeft, d.camUp, 5 * bv, 0.85f, Col.BLACK, k);
                d.glow();
                d.softRing(bh, d.camLeft, d.camUp, 5.2f * bv, 0.8f, secondary, 0.7f * k);
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ModParticles.STAR.get(), around(a, r, 14), 0, 0, 0);
                a.particle(ModParticles.BLACK.get(), a.onGround(r, 10), 0, 0.05, 0);
                a.particle(a.dust(secondary, 1.4f), around(a, r, 3), 0, 0, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 4f, 0.4f);
                a.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 4f, 0.5f);
                for (int i = 0; i < 100; i++) a.particle(ModParticles.STAR.get(), around(a, r, 10), 0, 0, 0);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.SCULK_CATALYST_BLOOM;
            }
        });

        REGISTRY.put("death", () -> new Base(0xD8F5D0, 9, 2, BONE, () -> ParticleTypes.SOUL) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                // in front, where the forced third-person camera looks
                Vector3f front = a.facing();
                Vector3f right = new Vector3f(front).cross(Y).normalize();
                Vector3f gc = add(g, front, 7);
                float cv = ease(c * 1.6f);
                float H = 11 * cv;
                d.beam(add(gc, right, 3.2f), H, 0.5f, secondary, 0.5f * k, 0.3f * k);
                d.beam(add(gc, right, -3.2f), H, 0.5f, secondary, 0.5f * k, 0.3f * k);
                d.ring(add(gc, Y, H), right, Y, 3.2f, 0.45f, secondary, 0.8f * k * cv, 0, Mth.PI, 20);
                d.shade();
                d.fillRect(add(gc, Y, H / 2), right, Y, 6, H, Col.BLACK, 0.6f * k * cv);
                d.disk(add(gc, Y, H), right, Y, 3, 0.95f, Col.BLACK, 0.6f * k * cv);
                d.glow();
                for (int i = 0; i < 40; i++) {
                    float f = ((t * 0.01f + i / 40f) % 1);
                    float ang = f * 12 + i;
                    float rad = 2.6f * (1 - f);
                    d.glowBall(add(add(add(gc, Y, H * 0.55f), right, Mth.cos(ang) * rad), Y, Mth.sin(ang) * rad * 1.5f), 0.18f, primary.mix(secondary, 0.5f), 0.8f * k * cv * (1 - f));
                }
                for (int i = 0; i < 70; i++) {
                    float ang = t * 0.02f + i * Mth.TWO_PI / 70;
                    float rad = 7 + Mth.sin(ang * 3 + t * 0.05f) * 1.2f;
                    float y = 1.2f + Mth.sin(ang * 2 + t * 0.04f) * 0.8f;
                    d.glowBall(add(g, v(Mth.cos(ang) * rad, y, Mth.sin(ang) * rad), 1), 0.4f, secondary, 0.45f * k * c * (0.6f + 0.4f * Mth.sin(i)));
                }
                for (int arm = 0; arm < 5; arm++) {
                    Vector3f prev = s;
                    for (int j = 1; j <= 30; j++) {
                        float f = j / 30f;
                        Vector3f p = on(s, X, Z, f * 24 * cv, arm * Mth.TWO_PI / 5 + f * 4 + t * 0.015f);
                        d.flatLine(prev, p, X, Z, 1.2f * (1 - f) + 0.1f, secondary, 0.7f * k * (1 - f * 0.6f));
                        prev = p;
                    }
                }
                d.softDisk(s, X, Z, 9, secondary, 0.5f * k * cv);
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.SOUL, a.onGround(r, 9), 0, 0.05, 0);
                a.particle(ParticleTypes.SOUL_FIRE_FLAME, a.onGround(r, 5), 0, 0.04, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 4; i++) a.sound(SoundEvents.SOUL_ESCAPE.value(), 4f, 0.5f + i * 0.2f);
                a.sound(SoundEvents.BELL_RESONATE, 4f, 0.5f);
                for (int i = 0; i < 100; i++) a.particle(ParticleTypes.SOUL, around(a, r, 6), 0, 0.1, 0);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.AMBIENT_SOUL_SAND_VALLEY_ADDITIONS.value();
            }
        });

        REGISTRY.put("twilight_giant", () -> new Base(0xFFB35C, 4, 1, NONE, () -> ParticleTypes.ASH) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground();
                Vector3f front = a.facing();
                Vector3f right = new Vector3f(front).cross(Y).normalize();
                Col dusk = secondary.mix(Col.of(0x6A2C8A), 0.5f + 0.5f * Mth.sin(t * 0.01f));
                Vector3f sc = add(g, front, 70);
                float cv = ease(c * 1.3f);
                d.disk(sc, right, Y, 30 * cv, 0.85f, secondary.mix(Col.WHITE, 0.2f), 0.8f * k);
                d.softDisk(sc, right, Y, 70 * cv, dusk, 0.45f * k);
                for (int b = 0; b < 6; b++) d.fillRect(add(sc, Y, b * 5 + 3), right, Y, 160, 1.4f, dusk, 0.18f * k * cv);
                float rise = ease(c * 1.5f - 0.2f);
                Vector3f sw = add(g, front, 4.5f).add(0, (rise - 1) * 20, 0);
                Vector3f guard = add(sw, Y, 15);
                Col steel = Col.WHITE.mix(secondary, 0.3f);
                d.feather(guard, sw, right, 1.5f, 0.05f, steel, 0.55f * k, 0.4f * k);
                d.line(guard, sw, 0.12f, Col.WHITE, 0.9f * k);
                d.fillRect(guard, right, Y, 5, 0.6f, primary.mix(secondary, 0.4f), 0.85f * k);
                d.line(guard, add(guard, Y, 3.6f), 0.4f, primary, 0.85f * k);
                d.glowBall(add(guard, Y, 3.9f), 0.6f, secondary, k);
                d.softRing(add(g, Y, 0.1f), X, Z, 4 + rise * 6, 1.5f, secondary, 0.4f * k * rise);
                Vector3f crown = v(0, a.height() * 0.5f + 0.6f, 0);
                float hv = ease(c * 2) * k;
                Col gold = Col.of(0xFFD34D);
                d.ring(crown, X, Z, 0.55f, 0.08f, gold, 0.9f * hv);
                for (int i = 0; i < 8; i++) {
                    float ang = i * Mth.TWO_PI / 8 + t * 0.01f;
                    d.line(on(crown, X, Z, 0.55f, ang), add(on(crown, X, Z, 0.5f, ang), Y, 0.5f), 0.06f, gold, 0.9f * hv, 0.2f * hv);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 3; i++) {
                    Vec3 p = a.onGround(r, 14);
                    a.particle(a.dust(secondary, 1.2f), new Vec3(p.x, p.y + 8 + r.nextDouble() * 8, p.z), 0, -0.05, 0);
                }
                a.particle(ParticleTypes.ASH, around(a, r, 6), 0, 0, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.ANVIL_LAND, 4f, 0.5f);
                a.sound(SoundEvents.BELL_BLOCK, 4f, 0.5f);
                a.sound(SoundEvents.IRON_GOLEM_DEATH, 3f, 0.5f);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.BELL_RESONATE;
            }
        });

        REGISTRY.put("demoness", () -> new Base(0x2A002E, 5, 2, MEMBRANE, () -> ParticleTypes.SNOWFLAKE) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                Col silk = Col.WHITE.mix(primary, 0.45f);
                float R = 26 * ease(c * 1.3f);
                int spokes = 16;
                for (int i = 0; i < spokes; i++) d.flatLine(s, on(s, X, Z, R, i * Mth.TWO_PI / spokes), X, Z, 0.14f, silk, 0.7f * k);
                for (int j = 0; j < 10; j++) {
                    float rj = R * (j + 1) / 10.5f;
                    for (int i = 0; i < spokes; i++) {
                        Vector3f p0 = on(s, X, Z, rj, i * Mth.TWO_PI / spokes), p1 = on(s, X, Z, rj, (i + 1) * Mth.TWO_PI / spokes);
                        Vector3f mid = new Vector3f(p0).lerp(p1, 0.5f).sub(s).mul(0.9f).add(s);
                        d.flatLine(p0, mid, X, Z, 0.08f, silk, 0.6f * k);
                        d.flatLine(mid, p1, X, Z, 0.08f, silk, 0.6f * k);
                        if ((i + j) % 5 == 0) d.glowBall(mid, 0.3f, primary, 0.8f * k * (0.5f + 0.5f * Mth.sin(t * 0.2f + i + j)));
                    }
                }
                float rad = 1.6f - a.crescendo(t) * 0.7f;
                float top = -g.y + a.height();
                for (int sp = 0; sp < 6; sp++) {
                    Vector3f prev = null;
                    float dir = sp % 2 == 0 ? 1 : -1;
                    for (int j = 0; j <= 24; j++) {
                        float f = j / 24f;
                        float ang = sp * Mth.TWO_PI / 6 + dir * (f * 5 + t * 0.03f);
                        Vector3f p = add(g, v(Mth.cos(ang) * rad, f * top * Math.min(1, c * 1.8f), Mth.sin(ang) * rad), 1);
                        if (prev != null) {
                            d.shade();
                            d.line(prev, p, 0.14f, Col.BLACK, 0.85f * k);
                            d.glow();
                            d.line(prev, p, 0.04f, primary, 0.7f * k);
                            if (j % 3 == 0) d.line(p, add(p, v(Mth.cos(ang), 0.3f, Mth.sin(ang)), 0.35f), 0.04f, primary, 0.8f * k, 0);
                        }
                        prev = p;
                    }
                }
                float cv = ease(c * 2);
                for (int i = 0; i < 10; i++) {
                    float ang = -t * 0.02f + i * Mth.TWO_PI / 10;
                    Vector3f p = v(Mth.cos(ang) * 5, Mth.sin(t * 0.05f + i) * 1.5f + 1, Mth.sin(ang) * 5);
                    d.polygram(p, d.camLeft, d.camUp, 0.5f, 4, 1, t * 0.05f + i, 0.05f, Col.of(0xD8F4FF), 0.9f * k * cv);
                    d.glowBall(p, 0.5f, primary, 0.4f * k * cv);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.SNOWFLAKE, around(a, r, 8), 0, -0.02, 0);
                a.particle(a.dust(primary, 1.5f), around(a, r, 5), 0, 0, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.WITCH_CELEBRATE, 4f, 0.7f);
                a.sound(SoundEvents.GLASS_BREAK, 4f, 0.7f);
                a.sound(SoundEvents.SPIDER_AMBIENT, 4f, 0.5f);
                for (int i = 0; i < 100; i++) a.particle(ParticleTypes.SNOWFLAKE, a.center(), (r.nextDouble() - 0.5) * 1.5, (r.nextDouble() - 0.5) * 1.5, (r.nextDouble() - 0.5) * 1.5);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.WITCH_AMBIENT;
            }
        });

        REGISTRY.put("red_priest", () -> new Base(0xFF9A1F, 3, 1, FLAME, () -> ParticleTypes.FLAME) {
            @Override
            public Col wingColor() {
                return secondary.mix(primary, 0.3f);
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground();
                float cv = ease(c * 1.5f);
                Col yellow = Col.of(0xFFE070);
                for (int sp = 0; sp < 5; sp++) {
                    Vector3f prev = null;
                    for (int j = 0; j <= 30; j++) {
                        float f = j / 30f;
                        float ang = sp * Mth.TWO_PI / 5 + f * 6 + t * 0.25f;
                        float rad = 1.5f + f * 3.5f;
                        Vector3f p = add(g, v(Mth.cos(ang) * rad, f * 12 * cv, Mth.sin(ang) * rad), 1);
                        if (prev != null) d.line(prev, p, 0.4f * (1 - f * 0.5f), yellow.mix(primary, f), 0.6f * k * (1 - f * 0.5f));
                        prev = p;
                    }
                }
                Col iron = new Col(0.6f, 0.6f, 0.65f);
                for (int sp = 0; sp < 7; sp++) {
                    float local = ((t + sp * 1.7f) % 12) / 12f;
                    long cycle = (long) ((t + sp * 1.7f) / 12);
                    RandomSource r = rs(a.seed + cycle * 17 + sp);
                    float ang = r.nextFloat() * Mth.TWO_PI, rad = 4 + r.nextFloat() * 12;
                    Vector3f base = add(g, v(Mth.cos(ang) * rad, 0, Mth.sin(ang) * rad), 1);
                    float fall = Math.min(1, local * 1.25f);
                    Vector3f tip = add(base, Y, 30 * (1 - fall * fall));
                    d.line(tip, add(tip, Y, 3.2f), 0.13f, iron, 0.9f * k * c);
                    d.glowBall(tip, 0.3f, primary, 0.9f * k * c);
                    if (fall >= 1) d.softRing(add(base, Y, 0.1f), X, Z, 0.5f + (local - 0.8f) * 12, 0.5f, secondary, (1 - local) * 4 * k * c);
                }
                for (int i = 0; i < 6; i++) {
                    float ang = i * Mth.TWO_PI / 6 + 0.3f;
                    Vector3f pole = add(g, v(Mth.cos(ang), 0, Mth.sin(ang)), 10);
                    float h = 8 * cv;
                    d.line(pole, add(pole, Y, h), 0.12f, iron, 0.9f * k);
                    Vector3f tan = v(-Mth.sin(ang), 0, Mth.cos(ang));
                    Vector3f out = v(Mth.cos(ang), 0, Mth.sin(ang));
                    d.shade();
                    for (int sg = 0; sg < 6; sg++) {
                        float x0 = sg * 0.5f, x1 = (sg + 1) * 0.5f;
                        float z0 = Mth.sin(t * 0.25f + sg * 0.8f + i) * 0.25f * sg / 6, z1 = Mth.sin(t * 0.25f + (sg + 1) * 0.8f + i) * 0.25f * (sg + 1) / 6;
                        Vector3f a0 = add(add(add(pole, Y, h), tan, x0), out, z0), a1 = add(add(add(pole, Y, h), tan, x1), out, z1);
                        d.quad(a0, a1, add(a1, Y, -2.2f), add(a0, Y, -2.2f), primary.bright(0.8f), 0.85f * k * cv);
                    }
                    d.glow();
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 3; i++) a.particle(ParticleTypes.FLAME, a.onGround(r, 5), 0, 0.15, 0);
                if (r.nextFloat() < 0.3f) a.particle(ParticleTypes.LAVA, a.onGround(r, 8), 0, 0, 0);
                a.particle(ParticleTypes.LARGE_SMOKE, a.onGround(r, 12), 0, 0.1, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.BLAZE_SHOOT, 5f, 0.5f);
                a.sound(SoundEvents.FIRECHARGE_USE, 5f, 0.5f);
                a.sound(SoundEvents.ANVIL_LAND, 3f, 0.7f);
                for (int i = 0; i < 120; i++) a.particle(ParticleTypes.FLAME, a.center(), (r.nextDouble() - 0.5) * 1.5, (r.nextDouble() - 0.3) * 1.2, (r.nextDouble() - 0.5) * 1.5);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.FIRE_AMBIENT;
            }
        });

        REGISTRY.put("hermit", () -> new Base(0xD9C2FF, 11, 4, NONE, () -> ModParticles.STAR.get()) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f s = a.sky();
                float cv = ease(c * 1.8f);
                RandomSource r = rs(a.seed);
                Vector3f[] pts = new Vector3f[45];
                for (int i = 0; i < pts.length; i++) {
                    float z = r.nextFloat() * 2 - 1, ang = r.nextFloat() * Mth.TWO_PI, rr = Mth.sqrt(1 - z * z);
                    pts[i] = v(Mth.cos(ang) * rr, z, Mth.sin(ang) * rr).mul(6.5f * cv).rotateX(0.3f).rotateY(t * 0.006f);
                }
                for (int i = 0; i < pts.length; i++) {
                    d.glowBall(pts[i], 0.14f + 0.1f * Mth.sin(t * 0.2f + i), Col.WHITE, k * cv);
                    if (i % 5 != 4) d.line(pts[i], pts[i + 1], 0.03f, secondary, 0.5f * k * cv);
                }
                float rv = ease(c * 1.4f);
                d.ring(s, X, Z, 22 * rv, 0.4f, primary, 0.9f * k);
                d.ring(s, X, Z, 16 * rv, 0.25f, secondary, 0.8f * k);
                d.softDisk(s, X, Z, 28 * rv, primary, 0.25f * k);
                for (int i = 0; i < 12; i++) {
                    float ang = i * Mth.TWO_PI / 12 + t * 0.003f;
                    d.flatLine(on(s, X, Z, 16 * rv, ang), on(s, X, Z, 22 * rv, ang), X, Z, 0.25f, primary, 0.8f * k);
                    d.glyphCircle(on(s, X, Z, 19 * rv, ang + Mth.PI / 12), X, Z, 2.2f * rv, -t * 0.02f, secondary, 0.8f * k, 3 + i % 5, 1 + i % 2, a.seed + i, rv);
                }
                d.polygram(s, X, Z, 14 * rv, 11, 4, t * 0.006f, 0.3f, Col.WHITE, 0.7f * k);
                for (int i = 0; i < 5; i++) {
                    float ang = t * 0.02f + i * Mth.TWO_PI / 5;
                    Vector3f p = v(Mth.cos(ang) * 2.5f, Mth.sin(t * 0.04f + i) * 0.5f + 0.4f, Mth.sin(ang) * 2.5f);
                    Vector3f tan = v(-Mth.sin(ang), 0, Mth.cos(ang));
                    d.fillRect(p, tan, Y, 0.45f, 1.1f, Col.of(0xFFF4D8), 0.4f * k * cv);
                    for (int l = 0; l < 4; l++) d.flatLine(add(add(p, Y, 0.35f - l * 0.22f), tan, -0.15f), add(add(p, Y, 0.35f - l * 0.22f), tan, 0.15f), tan, Y, 0.03f, primary, 0.9f * k * cv);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ModParticles.STAR.get(), around(a, r, 9), 0, 0, 0);
                for (int i = 0; i < 3; i++) a.particle(ParticleTypes.ENCHANT, a.center(), (r.nextDouble() - 0.5) * 6, (r.nextDouble() - 0.5) * 6, (r.nextDouble() - 0.5) * 6);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 5f, 0.7f);
                a.sound(SoundEvents.ENCHANTMENT_TABLE_USE, 5f, 0.5f);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.BOOK_PAGE_TURN;
            }
        });

        REGISTRY.put("paragon", () -> new Base(0xFFD9A0, 12, 1, NONE, () -> ParticleTypes.WAX_ON) {
            final float[][] gears = {{0, 0, 1.6f, 14, 1}, {2.65f, 0.7f, 1.1f, 10, -1}, {-2.6f, 1.0f, 1.2f, 10, -1}, {1.3f, 2.6f, 0.95f, 8, 1}, {-1.5f, -1.9f, 0.85f, 8, 1}};

            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                Vector3f front = a.facing();
                Vector3f right = new Vector3f(front).cross(Y).normalize();
                Vector3f base = add(v(0, 1.8f, 0), front, 3.2f);
                float cv = ease(c * 2);
                Col brass = secondary.mix(primary, 0.4f);
                for (int i = 0; i < gears.length; i++) {
                    float[] gd = gears[i];
                    float gv = Mth.clamp(cv * 5 - i, 0, 1);
                    Vector3f p = add(add(base, right, gd[0] * gv), Y, gd[1] * gv);
                    d.gear(p, right, Y, gd[2], (int) gd[3], gd[4] * t * 0.06f / gd[2], 0.07f, brass, 0.85f * k * gv);
                    d.softDisk(p, right, Y, gd[2], primary, 0.2f * k * gv);
                }
                d.gear(add(g, Y, 0.1f), X, Z, a.groundRadius() * 1.25f, 32, t * 0.006f, 0.15f, primary, 0.6f * k * c);
                float rv = ease(c * 1.4f);
                d.gear(s, X, Z, 18 * rv, 36, -t * 0.004f, 0.45f, primary, 0.85f * k);
                d.gear(s, X, Z, 8 * rv, 18, t * 0.009f, 0.3f, secondary, 0.85f * k);
                for (int i = 0; i < 16; i++) {
                    float ang = i * Mth.TWO_PI / 16 - t * 0.004f;
                    d.feather(on(s, X, Z, 18 * rv, ang), on(s, X, Z, 42 * rv, ang), v(-Mth.sin(ang), 0, Mth.cos(ang)), 1.5f, 0, Col.WHITE.mix(secondary, 0.5f), 0.5f * k, 0);
                }
                d.softDisk(s, X, Z, 30 * rv, secondary, 0.3f * k);
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.ELECTRIC_SPARK, around(a, r, 3), 0, 0, 0);
                a.particle(ParticleTypes.WAX_ON, around(a, r, 6), 0, 0, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.SMITHING_TABLE_USE, 4f, 0.7f);
                a.sound(SoundEvents.ANVIL_USE, 3f, 1.4f);
                for (int i = 0; i < 80; i++) a.particle(ParticleTypes.ELECTRIC_SPARK, a.center(), (r.nextDouble() - 0.5) * 2, (r.nextDouble() - 0.5) * 2, (r.nextDouble() - 0.5) * 2);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.PISTON_CONTRACT;
            }
        });

        REGISTRY.put("wheel_of_fortune", () -> new Base(0xFFE680, 16, 7, NONE, () -> ParticleTypes.HAPPY_VILLAGER) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            void snake(AscensionDraw d, Vector3f u, Vector3f v, float r, float spin, float k, float wobble, float t) {
                Col silver = new Col(0.85f, 0.88f, 0.95f);
                int segs = 44;
                for (int sg = 0; sg < segs; sg++) {
                    float ang = spin + sg * Mth.TWO_PI * 0.93f / segs;
                    Vector3f p = add(on(v(0, 0, 0), u, v, r, ang), new Vector3f(u).cross(v), Mth.sin(ang * 3 + t * wobble) * 0.15f);
                    float size = sg == 0 ? 0.32f : 0.22f * (1 - sg / (float) segs * 0.7f);
                    d.glowBall(p, size * 1.6f, sg % 2 == 0 ? silver : secondary, 0.7f * k);
                    if (sg == 0) d.glowBall(p, 0.12f, new Col(1, 0.2f, 0.2f), k);
                }
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f s = a.sky();
                Vector3f u = sideToCam(d, s);
                Vector3f wc = add(s, Y, 4);
                float R = 18 * ease(c * 1.4f);
                float rot = t * 0.02f * (1 + c * 2);
                Col gold = secondary;
                d.softDisk(wc, u, Y, R * 1.3f, primary, 0.25f * k);
                d.ring(wc, u, Y, R, 0.55f, gold, 0.9f * k);
                d.ring(wc, u, Y, R * 0.86f, 0.22f, primary, 0.8f * k);
                d.ring(wc, u, Y, R * 0.15f, 0.3f, gold, 0.9f * k);
                for (int i = 0; i < 8; i++) {
                    float ang = rot + i * Mth.TWO_PI / 8;
                    d.flatLine(on(wc, u, Y, R * 0.15f, ang), on(wc, u, Y, R * 0.86f, ang), u, Y, 0.3f, gold, 0.85f * k);
                    d.glyphCircle(on(wc, u, Y, R * 0.93f, ang), u, Y, 1.6f * R / 18, -rot * 2, Col.WHITE, 0.8f * k, 3 + i % 4, 1, a.seed + i, 1);
                }
                float cv = ease(c * 2);
                snake(d, X, Z, 3.3f, t * 0.03f, k * cv, 0.1f, t);
                snake(d, X, Y, 2.6f, -t * 0.025f, k * cv, 0.13f, t);
                long bucket = (long) (t / 3);
                RandomSource r = rs(a.seed + bucket);
                for (int i = 0; i < 10; i++) {
                    Vector3f dir = v(r.nextFloat() - 0.5f, r.nextFloat() - 0.4f, r.nextFloat() - 0.5f).normalize(6 + r.nextFloat() * 8);
                    d.line(v(0, 0, 0), dir, 0.04f, gold, 0.5f * k * c, 0);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.HAPPY_VILLAGER, around(a, r, 6), 0, 0, 0);
                a.particle(a.dust(secondary, 1.3f), around(a, r, 4), 0, 0.02, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.PLAYER_LEVELUP, 3f, 0.6f);
                a.sound(SoundEvents.BELL_BLOCK, 4f, 1.2f);
                for (int i = 0; i < 80; i++) a.particle(ParticleTypes.HAPPY_VILLAGER, around(a, r, 6), 0, 0, 0);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.AMETHYST_BLOCK_RESONATE;
            }
        });

        REGISTRY.put("mother", () -> new Base(0xFFF07A, 5, 1, NONE, () -> ParticleTypes.CHERRY_LEAVES) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                float bloom = ease(c * 1.4f - 0.1f);
                Col pink = Col.of(0xFF9EC8);
                for (int layer = 0; layer < 2; layer++) {
                    int petals = layer == 0 ? 12 : 8;
                    float L = layer == 0 ? 17 : 10;
                    float fold = (1 - bloom) * 1.35f + (layer == 1 ? 0.2f : 0);
                    for (int i = 0; i < petals; i++) {
                        float ang = i * Mth.TWO_PI / petals + t * 0.003f + layer * 0.2f;
                        Vector3f out = v(Mth.cos(ang), 0, Mth.sin(ang));
                        Vector3f dir = new Vector3f(out).mul(Mth.cos(fold)).add(0, -Mth.sin(fold), 0);
                        Vector3f tan = v(-Mth.sin(ang), 0, Mth.cos(ang));
                        Vector3f mid = add(s, dir, L * 0.45f), tip = add(s, dir, L);
                        Col pc = layer == 0 ? Col.of(0xF06CA8) : Col.of(0xFFC0DC);
                        d.shade();
                        d.feather(s, mid, tan, 0.6f, L * 0.35f, pc.bright(0.95f), 0.75f * k, 0.8f * k);
                        d.feather(mid, tip, tan, L * 0.35f, 0, pc, 0.8f * k, 0.3f * k);
                        d.glow();
                        d.line(s, tip, 0.12f, Col.WHITE, 0.4f * k, 0);
                    }
                }
                d.softDisk(s, X, Z, 5, secondary, 0.9f * k * bloom);
                float grow = ease(c * 1.5f);
                Col green = Col.of(0x3FCB5A);
                for (int vn = 0; vn < 8; vn++) {
                    float base = vn * Mth.TWO_PI / 8;
                    Vector3f prev = null;
                    float top = -g.y + a.height() * 0.6f;
                    for (int j = 0; j <= 24; j++) {
                        float f = j / 24f;
                        if (f > grow) break;
                        float ang = base + f * 3 + Mth.sin(t * 0.03f + vn) * 0.2f;
                        float rad = 3.5f * (1 - f * 0.6f);
                        Vector3f p = add(g, v(Mth.cos(ang) * rad, f * top, Mth.sin(ang) * rad), 1);
                        if (prev != null) {
                            d.line(prev, p, 0.13f, green, 0.8f * k);
                            if (j % 4 == 0) d.feather(p, add(p, v(Mth.cos(ang + 1), 0.4f, Mth.sin(ang + 1)), 0.6f), Y, 0.05f, 0.3f, green.mix(primary, 0.5f), 0.7f * k, 0.5f * k);
                            if (j % 8 == 0) d.glowBall(p, 0.25f, pink, 0.9f * k);
                        }
                        prev = p;
                    }
                }
                d.softDisk(add(g, Y, 0.1f), X, Z, 14 * c, primary, 0.25f * k);
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.CHERRY_LEAVES, around(a, r, 8), 0, 0, 0);
                a.particle(ParticleTypes.SPORE_BLOSSOM_AIR, around(a, r, 10), 0, 0, 0);
                a.particle(ParticleTypes.HAPPY_VILLAGER, a.onGround(r, 12), 0, 0.05, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.BONE_MEAL_USE, 4f, 0.6f);
                a.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 4f, 1.3f);
                for (int i = 0; i < 150; i++) a.particle(ParticleTypes.CHERRY_LEAVES, around(a, r, 10), 0, 0, 0);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.BEE_POLLINATE;
            }
        });

        REGISTRY.put("moon", () -> new Base(0x5A0010, 13, 5, MEMBRANE, () -> ModParticles.CRIMSON_LEAF.get()) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f mc = add(a.sky(), Y, 2);
                float R = 14 * ease(c * 1.3f);
                d.softDisk(mc, d.camLeft, d.camUp, R * 2.6f, primary, 0.45f * k);
                RandomSource r = rs(a.seed);
                d.shade();
                d.disk(mc, d.camLeft, d.camUp, R, 0.95f, Col.of(0xB0101C), 0.95f * k);
                for (int i = 0; i < 9; i++) {
                    float ang = r.nextFloat() * Mth.TWO_PI, rad = r.nextFloat() * R * 0.7f;
                    d.disk(add(add(mc, d.camLeft, Mth.cos(ang) * rad), d.camUp, Mth.sin(ang) * rad), d.camLeft, d.camUp, R * (0.07f + r.nextFloat() * 0.13f), 0.6f, new Col(0.35f, 0, 0.03f), 0.55f * k);
                }
                d.glow();
                d.softRing(mc, d.camLeft, d.camUp, R, R * 0.12f, Col.of(0xFF5060), 0.7f * k);
                d.shade();
                for (int b = 0; b < 26; b++) {
                    RandomSource br = rs(a.seed + b * 7L);
                    float ang = t * (0.03f + br.nextFloat() * 0.02f) + br.nextFloat() * Mth.TWO_PI;
                    float rad = 3 + br.nextFloat() * 9;
                    Vector3f p = v(Mth.cos(ang) * rad, 1 + br.nextFloat() * 7 + Mth.sin(t * 0.1f + b) * 0.6f, Mth.sin(ang) * rad);
                    Vector3f fwd = v(-Mth.sin(ang), 0, Mth.cos(ang));
                    Vector3f side = v(Mth.cos(ang), 0, Mth.sin(ang));
                    float flap = Mth.sin(t * 0.9f + b * 1.3f) * 0.35f;
                    float bv = k * Mth.clamp(c * 3 - br.nextFloat(), 0, 1);
                    d.tri(p, add(add(p, side, 0.55f), Y, flap), add(p, fwd, -0.25f), Col.BLACK, 0.9f * bv, 0.9f * bv, 0.9f * bv);
                    d.tri(p, add(add(p, side, -0.55f), Y, flap), add(p, fwd, -0.25f), Col.BLACK, 0.9f * bv, 0.9f * bv, 0.9f * bv);
                }
                d.glow();
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                Vec3 p = a.onGround(r, 14);
                if (r.nextBoolean()) a.particle(ModParticles.CRIMSON_LEAF.get(), new Vec3(p.x, p.y + 6 + r.nextDouble() * 6, p.z), 0, -0.03, 0);
                a.particle(a.dust(primary, 1.6f), around(a, r, 4), 0, 0, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.WOLF_HOWL, 4f, 0.8f);
                a.sound(SoundEvents.BAT_TAKEOFF, 4f, 0.6f);
                for (int i = 0; i < 50; i++) a.particle(ModParticles.CRIMSON_LEAF.get(), around(a, r, 10), 0, -0.02, 0);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.BAT_AMBIENT;
            }
        });

        REGISTRY.put("abyss", () -> new Base(0xFF6A00, 11, 3, MEMBRANE, () -> ModParticles.DARKER_FLAME.get()) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                float R = 2 + 9 * c;
                float flicker = 0.7f + 0.3f * Mth.sin(t * 0.7f) * Mth.sin(t * 0.31f);
                d.shade();
                d.disk(g, X, Z, R, 0.8f, Col.BLACK, 0.92f * k);
                d.glow();
                d.ring(add(g, Y, 0.05f), X, Z, R, 0.3f, secondary, 0.85f * k * flicker);
                d.softRing(add(g, Y, 0.05f), X, Z, R, 1.6f, primary, 0.45f * k);
                for (int i = 0; i < 18; i++) {
                    float ang = i * Mth.TWO_PI / 18 + t * 0.01f;
                    Vector3f base = on(g, X, Z, R * 0.85f, ang);
                    float h = 2 + 2.6f * Math.abs(Mth.sin(t * 0.3f + i * 1.7f));
                    d.feather(base, add(base, Y, h), v(-Mth.sin(ang), 0, Mth.cos(ang)), 0.9f, 0, secondary.mix(primary, 0.5f), 0.6f * k, 0);
                }
                float rv = ease(c * 1.4f);
                d.polygram(s, X, Z, 18 * rv, 5, 2, Mth.PI + t * 0.004f, 0.5f, primary.mix(secondary, 0.3f), 0.9f * k);
                d.ring(s, X, Z, 18.5f * rv, 0.4f, primary, 0.85f * k);
                d.softDisk(s, X, Z, 26 * rv, primary, 0.35f * k);
                d.shade();
                d.softRing(add(s, Y, -2), X, Z, 24 * rv, 6, new Col(0.05f, 0.02f, 0.02f), 0.6f * k);
                d.glow();
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 2; i++) a.particle(ModParticles.DARKER_FLAME.get(), a.onGround(r, 2 + 9 * a.charge(0)), 0, 0.12, 0);
                if (r.nextFloat() < 0.3f) a.particle(ParticleTypes.LAVA, a.onGround(r, 8), 0, 0, 0);
                a.particle(ParticleTypes.SMOKE, a.onGround(r, 10), 0, 0.08, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.GHAST_WARN, 4f, 0.5f);
                a.sound(SoundEvents.BLAZE_AMBIENT, 4f, 0.5f);
                for (int i = 0; i < 100; i++) a.particle(ModParticles.DARKER_FLAME.get(), a.center(), (r.nextDouble() - 0.5) * 1.2, (r.nextDouble() - 0.2) * 1.2, (r.nextDouble() - 0.5) * 1.2);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.LAVA_AMBIENT;
            }
        });

        REGISTRY.put("chained", () -> new Base(0x6B5A73, 9, 3, NONE, () -> ParticleTypes.ASH) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                Col iron = new Col(0.55f, 0.5f, 0.6f).mix(primary, 0.3f);
                float cr = a.crescendo(t);
                boolean snapped = a.state() == Ascension.State.CLIMAX;
                float snap = snapped ? a.stateTime(t) : 0;
                for (int i = 0; i < 12; i++) {
                    float ang = i * Mth.TWO_PI / 12 + 0.2f;
                    float cv = Mth.clamp(c * 4 - i * 0.2f, 0, 1);
                    if (cv <= 0) continue;
                    Vector3f anchor = i % 2 == 0 ? add(g, v(Mth.cos(ang), 0, Mth.sin(ang)), 14) : add(g, v(Mth.cos(ang) * 10, 18, Mth.sin(ang) * 10), 1);
                    Vector3f dir = new Vector3f(anchor).normalize();
                    Vector3f target = new Vector3f(dir).mul(0.7f).add((float) Math.sin(t * 3.1f + i) * 0.08f * cr, 0, (float) Math.cos(t * 2.7f + i) * 0.08f * cr);
                    Vector3f end = new Vector3f(anchor).lerp(target, cv);
                    if (!snapped) {
                        d.chain(anchor, end, 0.6f, iron, 0.9f * k);
                        d.line(anchor, end, 0.05f, primary, 0.3f * k);
                    } else if (snap < 30) {
                        float f = snap / 30f;
                        Vector3f mid = new Vector3f(anchor).lerp(target, 0.5f);
                        d.chain(anchor, new Vector3f(anchor).lerp(mid, 1 - f), 0.6f, iron, (1 - f) * k);
                        Vector3f off = new Vector3f(dir).mul(-f * 4).add(0, -f * f * 6, 0);
                        d.chain(new Vector3f(target).add(new Vector3f(dir).mul(f * 2)), new Vector3f(mid).add(off), 0.6f, iron, (1 - f) * k);
                    }
                }
                float rv = ease(c * 1.4f);
                for (int i = 0; i < 24; i++) {
                    float a0 = i * Mth.TWO_PI / 24 + t * 0.004f, a1 = (i + 1) * Mth.TWO_PI / 24 + t * 0.004f;
                    d.chain(on(s, X, Z, 16 * rv, a0), on(s, X, Z, 16 * rv, a1), 1.4f, iron, 0.9f * k);
                }
                d.softRing(s, X, Z, 16 * rv, 3, primary, 0.4f * k);
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(a.dust(primary, 1.5f), around(a, r, 6), 0, 0, 0);
                a.particle(ParticleTypes.ASH, around(a, r, 10), 0, 0, 0);
                if (r.nextFloat() < 0.04f) a.sound(SoundEvents.CHAIN_STEP, 2f, 0.6f);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                for (int i = 0; i < 4; i++) a.sound(SoundEvents.CHAIN_BREAK, 4f, 0.5f + i * 0.15f);
                a.sound(SoundEvents.ANVIL_BREAK, 3f, 0.6f);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.CHAIN_PLACE;
            }
        });

        REGISTRY.put("black_emperor", () -> new Base(0xD4AF37, 10, 3, NONE, () -> ParticleTypes.WITCH) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                Col gold = secondary;
                float hv = ease(c * 2) * k;
                Vector3f hc = v(0, a.height() * 0.5f + 0.7f, 0);
                d.ring(hc, X, Z, 0.6f, 0.1f, gold, 0.95f * hv);
                for (int i = 0; i < 7; i++) {
                    float ang = i * Mth.TWO_PI / 7 + t * 0.01f;
                    Vector3f tip = add(on(hc, X, Z, 0.5f, ang), Y, 0.6f);
                    d.line(on(hc, X, Z, 0.6f, ang), tip, 0.07f, gold, 0.9f * hv);
                    d.glowBall(tip, 0.12f, primary.mix(Col.WHITE, 0.4f), hv);
                }
                for (int i = 0; i < 5; i++) {
                    RandomSource r = rs(a.seed + i + (long) (t / 9) * 5);
                    float tx = Mth.sin(t * 0.07f + i * 2) * 1.4f + (r.nextFloat() - 0.5f) * 0.3f;
                    float tz = Mth.cos(t * 0.05f + i * 3) * 1.4f;
                    Vector3f[] b = tilted(tx, tz);
                    float sz = 2.4f + i * 0.5f;
                    float brk = (0.5f + 0.5f * Mth.sin(t * 0.06f + i)) * c;
                    for (int e = 0; e < 4; e++) {
                        float ea = e * Mth.HALF_PI;
                        Vector3f n = on(v(0, 0, 0), b[0], b[1], 1, ea + Mth.PI / 4);
                        Vector3f p0 = on(v(0, 0, 0), b[0], b[1], sz * 0.707f, ea), p1 = on(v(0, 0, 0), b[0], b[1], sz * 0.707f, ea + Mth.HALF_PI);
                        d.line(add(p0, n, brk), add(p1, n, brk), 0.06f, e % 2 == 0 ? gold : primary.mix(Col.WHITE, 0.3f), 0.8f * k * c);
                    }
                }
                float rv = ease(c * 1.4f);
                d.shade();
                d.disk(s, X, Z, 10 * rv, 0.9f, Col.BLACK, 0.95f * k);
                d.glow();
                d.ring(s, X, Z, 10 * rv, 0.45f, gold, 0.9f * k);
                d.softRing(s, X, Z, 12 * rv, 3.5f, primary, 0.45f * k);
                Vector3f u = sideToCam(d, s);
                Vector3f pivot = add(s, Y, -6);
                float tilt = 0.55f + Mth.sin(t * 0.03f) * 0.1f;
                Vector3f arm = new Vector3f(u).mul(Mth.cos(tilt)).add(0, Mth.sin(tilt), 0);
                Vector3f l = add(pivot, arm, -11 * rv), r2 = add(pivot, arm, 11 * rv);
                d.line(l, r2, 0.4f, gold, 0.9f * k);
                d.line(pivot, add(pivot, Y, -5), 0.4f, gold, 0.9f * k);
                for (int side = 0; side < 2; side++) {
                    Vector3f end = side == 0 ? l : r2;
                    Vector3f dish = add(end, Y, -4);
                    for (int q = 0; q < 3; q++) d.line(end, on(dish, X, Z, 2.2f, q * Mth.TWO_PI / 3), 0.08f, gold, 0.7f * k);
                    d.ring(dish, X, Z, 2.2f, 0.25f, gold, 0.9f * k, side * 1.3f, side == 0 ? Mth.TWO_PI : Mth.TWO_PI * 0.62f, 24);
                }
                d.shade();
                for (int i = 0; i < 10; i++) {
                    float ang = i * Mth.TWO_PI / 10 + rs(a.seed + i).nextFloat();
                    d.bolt(add(g, Y, 0.1f), on(add(g, Y, 0.1f), X, Z, 4 + 12 * c, ang), a.seed + i * 3, 1.5f, 0.2f, new Col(0.08f, 0.02f, 0.12f), 0.7f * k);
                }
                d.glow();
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.WITCH, around(a, r, 5), 0, 0, 0);
                a.particle(a.dust(secondary, 1.2f), around(a, r, 3), 0, 0.02, 0);
                a.particle(ModParticles.BLACK.get(), a.onGround(r, 10), 0, 0.05, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.WITHER_AMBIENT, 4f, 0.5f);
                a.sound(SoundEvents.ANVIL_LAND, 3f, 0.5f);
                a.sound(SoundEvents.GLASS_BREAK, 3f, 0.6f);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.SCULK_CATALYST_BLOOM;
            }
        });

        REGISTRY.put("justiciar", () -> new Base(0xFFFFFF, 8, 1, BLADES, () -> ParticleTypes.END_ROD) {
            @Override
            public boolean replacesHalo() {
                return true;
            }

            @Override
            public void render(Ascension a, AscensionDraw d, float t, float k) {
                float c = a.c(t);
                Vector3f g = a.ground(), s = a.sky();
                Col gold = primary;
                float st = t / 20f;
                float base = Mth.floor(st), frac = ease((st - base) * 4);
                for (int i = 0; i < 5; i++) {
                    float rot = (base + frac) * Mth.PI / 4 * (i % 2 == 0 ? 1 : -1);
                    Vector3f u = v(Mth.cos(rot), 0, Mth.sin(rot)), w = v(-Mth.sin(rot), 0, Mth.cos(rot));
                    d.rect(add(g, Y, 0.12f), u, w, 2 + i * 2.4f, 2 + i * 2.4f, 0.1f, i % 2 == 0 ? gold : Col.WHITE, 0.8f * k * Mth.clamp(c * 5 - i, 0, 1));
                }
                Vector3f right = new Vector3f(a.facing()).cross(Y).normalize();
                Vector3f pivot = v(0, a.height() * 0.5f + 2.4f, 0);
                float swing = Mth.sin(t * 0.08f) * 0.35f * (1 - c);
                Vector3f arm = new Vector3f(right).mul(Mth.cos(swing)).add(0, Mth.sin(swing), 0);
                float hv = ease(c * 2) * k;
                Vector3f l = add(pivot, arm, -2.2f), r = add(pivot, arm, 2.2f);
                d.line(l, r, 0.08f, gold, 0.9f * hv);
                d.line(pivot, add(pivot, Y, -1.6f), 0.08f, gold, 0.9f * hv);
                d.glowBall(pivot, 0.2f, Col.WHITE, hv);
                for (Vector3f end : new Vector3f[]{l, r}) {
                    Vector3f dish = add(end, Y, -1.3f);
                    for (int q = 0; q < 3; q++) d.line(end, on(dish, X, Z, 0.6f, q * Mth.TWO_PI / 3), 0.03f, gold, 0.7f * hv);
                    d.ring(dish, X, Z, 0.6f, 0.08f, gold, 0.9f * hv);
                }
                float rv = ease(c * 1.4f);
                float size = 44 * rv;
                int n = 11;
                for (int i = 0; i <= n; i++) {
                    float o = -size / 2 + size * i / n;
                    d.flatLine(add(s, v(o, 0, -size / 2), 1), add(s, v(o, 0, size / 2), 1), X, Z, 0.2f, gold, 0.6f * k);
                    d.flatLine(add(s, v(-size / 2, 0, o), 1), add(s, v(size / 2, 0, o), 1), X, Z, 0.2f, gold, 0.6f * k);
                    for (int j = 0; j <= n; j++) {
                        if ((i + j) % 2 != 0) continue;
                        d.glowBall(add(s, v(o, 0, -size / 2 + size * j / n), 1), 0.5f, Col.WHITE, 0.6f * k * (0.6f + 0.4f * Mth.sin(t * 0.1f + i + j)));
                    }
                }
                d.softDisk(s, X, Z, size * 0.7f, gold, 0.2f * k);
                for (int q = 0; q < 4; q++) {
                    Vector3f dir = q == 0 ? X : q == 1 ? Z : q == 2 ? v(-1, 0, 0) : v(0, 0, -1);
                    d.line(add(g, Y, 0.25f), add(add(g, Y, 0.25f), dir, 90 * c), 0.2f, gold, 0.8f * k, 0);
                }
            }

            @Override
            public void channel(Ascension a, ClientLevel level, RandomSource r) {
                a.particle(ParticleTypes.END_ROD, around(a, r, 6), 0, 0, 0);
                a.particle(a.dust(primary, 1.3f), a.onGround(r, 10), 0, 0.05, 0);
            }

            @Override
            public void climax(Ascension a, ClientLevel level, RandomSource r) {
                a.sound(SoundEvents.BELL_BLOCK, 5f, 1.0f);
                a.sound(SoundEvents.ANVIL_LAND, 3f, 1.6f);
            }

            @Override
            public SoundEvent ambient() {
                return SoundEvents.BELL_RESONATE;
            }
        });
    }
}
