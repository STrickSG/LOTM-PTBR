package de.jakob.lotm.entity.client.uniqueness;

import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public final class RelicAnimator {

    public record Look(float alpha, float glow) {
        static final Look DEFAULT = new Look(1, 1);
    }

    // Relative to the rest pose; rotations in radians, applied Z, Y, X
    public static final class Pose {
        public float tx, ty, tz, rx, ry, rz;
        public float sx = 1, sy = 1, sz = 1;
        public float alpha = 1, glow = 1;
        public boolean hidden;

        void reset() {
            tx = ty = tz = rx = ry = rz = 0;
            sx = sy = sz = 1;
            alpha = glow = 1;
            hidden = false;
        }

        void scale(float s) {
            sx = sy = sz = s;
        }
    }

    public static final class Rig {
        final RelicMesh mesh;
        final Pose[] poses;
        private final Map<String, Pose> byName = new HashMap<>();
        private static final Pose SCRATCH = new Pose();

        Rig(RelicMesh mesh) {
            this.mesh = mesh;
            this.poses = new Pose[mesh.parts.size()];
            for (int i = 0; i < poses.length; i++) poses[i] = new Pose();
        }

        void reset() {
            for (Pose p : poses) p.reset();
        }

        Pose p(String name) {
            Pose pose = byName.get(name);
            if (pose == null) {
                int i = mesh.index(name);
                if (i < 0) {
                    SCRATCH.reset();
                    return SCRATCH;
                }
                pose = poses[i];
                byName.put(name, pose);
            }
            return pose;
        }
    }

    private RelicAnimator() {
    }

    static float hash(long key, long salt) {
        long h = key * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static float wander(float t, float period, long seed, long salt) {
        float k = t / period;
        long i = (long) Math.floor(k);
        float f = smooth((k - i) * 3f);
        return Mth.lerp(f, hash(i + seed, salt) * 2 - 1, hash(i + 1 + seed, salt) * 2 - 1);
    }

    static final float STRIKE_PERIOD = 46f;

    static boolean striking(float t, long seed) {
        float k = (t + (seed % 97)) / STRIKE_PERIOD;
        long i = (long) Math.floor(k);
        float local = (k - i) * STRIKE_PERIOD;
        return hash(i, 5) > 0.25f && local < 6 && ((int) local) % 3 != 2;
    }

    public static Look animate(String pathway, Rig rig, float t, long seed) {
        rig.reset();
        float ts = t + (seed % 1000);
        return switch (pathway) {
            case "fool" -> fool(rig, ts);
            case "door" -> door(rig, ts, seed);
            case "error" -> error(rig, ts, seed);
            case "visionary" -> visionary(rig, ts);
            case "hanged_man" -> hangedMan(rig, ts);
            case "sun" -> sun(rig, ts);
            case "tyrant" -> tyrant(rig, t, ts, seed);
            case "white_tower" -> whiteTower(rig, ts);
            case "darkness" -> darkness(rig, ts);
            case "death" -> death(rig, ts);
            case "twilight_giant" -> twilightGiant(rig, ts);
            case "demoness" -> demoness(rig, ts);
            case "red_priest" -> redPriest(rig, ts);
            case "hermit" -> hermit(rig, ts, seed);
            case "paragon" -> paragon(rig, ts);
            case "wheel_of_fortune" -> die(rig, ts, seed);
            case "mother" -> mother(rig, ts);
            case "abyss" -> abyss(rig, ts);
            case "black_emperor" -> blackEmperor(rig, ts);
            case "justiciar" -> justiciar(rig, ts);
            default -> Look.DEFAULT;
        };
    }

    private static Look fool(Rig r, float t) {
        Pose mask = r.p("mask");
        mask.ry = 0.5F * Mth.sin(t * 0.02F) + 0.2F * Mth.sin(t * 0.051F);
        mask.rx = 0.12F * Mth.sin(t * 0.03F);
        mask.rz = 0.07F * Mth.sin(t * 0.017F);
        mask.ty = 0.35F * Mth.sin(t * 0.045F);
        r.p("sigil").glow = 0.6F + 0.4F * Mth.sin(t * 0.08F);
        r.p("sigil_glow").glow = 0.5F + 0.5F * Mth.sin(t * 0.08F);
        r.p("mask_lines").glow = 0.7F + 0.3F * Mth.sin(t * 0.08F + 1);
        r.p("fog").ry = t * 0.006F;
        r.p("motes").ry = t * 0.015F;
        return new Look(0.9F + 0.08F * Mth.sin(t * 0.05F), 1);
    }

    private static Look door(Rig r, float t, long seed) {
        float yaw = 0.55F * wander(t, 55, seed, 1);
        float pitch = 0.3F * wander(t, 47, seed, 2);
        float blinkPhase = (t + hash(seed, 9) * 100) % 110;
        float lid = blinkPhase < 6 ? Math.abs(blinkPhase - 3) / 3F : 1;
        for (String eye : new String[]{"eye_l", "eye_r"}) {
            Pose p = r.p(eye);
            p.ry = yaw;
            p.rx = pitch;
            p.sy = 0.12F + 0.88F * lid;
        }
        r.p("pair").ty = 0.3F * Mth.sin(t * 0.05F);
        r.p("motes").ry = t * 0.02F;
        r.p("eye_l_halo").glow = r.p("eye_r_halo").glow = 0.75F + 0.25F * Mth.sin(t * 0.07F);
        r.p("deep").glow = 0.8F + 0.2F * Mth.sin(t * 0.03F);
        return Look.DEFAULT;
    }

    private static Look error(Rig r, float t, long seed) {
        Pose mono = r.p("monocle");
        mono.rz = 0.16F * Mth.sin(t * 0.05F);
        mono.ry = 0.5F * Mth.sin(t * 0.017F);
        Pose chain = r.p("chain");
        chain.rz = mono.rz * 0.5F;
        chain.ry = mono.ry;
        long window = (long) Math.floor(t / 23F);
        boolean glitch = hash(window + seed, 3) > 0.72F && (t % 23F) < 3F;
        if (glitch) {
            mono.tx = (hash((long) t, 4) - 0.5F) * 1.4F;
            mono.ty = (hash((long) t, 5) - 0.5F) * 0.8F;
            r.p("lens_ring_glow").glow = 2.2F;
        }
        Pose eye = r.p("lens_eye");
        eye.alpha = glitch ? 1 : 0.15F;
        r.p("glint").glow = 0.6F + 0.4F * Mth.sin(t * 0.06F);
        r.p("glitter").ry = t * 0.02F;
        return new Look(1, glitch ? 1.4F : 1);
    }

    private static Look visionary(Rig r, float t) {
        Pose brain = r.p("brain");
        brain.ry = 0.4F * Mth.sin(t * 0.015F);
        brain.ty = 0.3F * Mth.sin(t * 0.04F);
        Pose mind = r.p("mind");
        mind.ry = t * 0.035F;
        mind.glow = 0.35F + 0.65F * Math.max(0, Mth.sin(t * 0.21F)) * Math.max(0, Mth.sin(t * 0.073F + 1));
        r.p("sparks").ry = -t * 0.02F;
        r.p("brain_rim").glow = 0.8F + 0.2F * Mth.sin(t * 0.09F);
        return Look.DEFAULT;
    }

    private static Look hangedMan(Rig r, float t) {
        Pose shadow = r.p("shadow");
        shadow.scale(1 + 0.04F * Mth.sin(t * 0.07F));
        shadow.ty = 0.4F * Mth.sin(t * 0.035F);
        for (int i = 0; i < 7; i++) {
            Pose ten = r.p("tendril_" + i);
            ten.rx = 0.18F * Mth.sin(t * 0.06F + i * 1.3F);
            ten.rz = 0.18F * Mth.sin(t * 0.05F + i * 2.1F);
        }
        float flicker = 0.7F + 0.3F * Mth.sin(t * 0.3F) * Mth.sin(t * 0.11F);
        r.p("eyes").glow = flicker;
        r.p("eye_glow").glow = flicker;
        r.p("halo").glow = 0.8F + 0.2F * Mth.sin(t * 0.04F);
        return Look.DEFAULT;
    }

    private static Look sun(Rig r, float t) {
        r.p("sun").ry = t * 0.01F;
        Pose a = r.p("rays_0");
        a.rz = t * 0.008F;
        a.scale(1 + 0.07F * Mth.sin(t * 0.09F));
        Pose b = r.p("rays_1");
        b.rz = -t * 0.013F;
        b.scale(1 + 0.08F * Mth.sin(t * 0.11F + 1.5F));
        r.p("prominence").rz = t * 0.012F;
        r.p("prominence").ry = t * 0.02F;
        r.p("embers").ry = t * 0.02F;
        r.p("halo").glow = 0.85F + 0.15F * Mth.sin(t * 0.06F);
        return Look.DEFAULT;
    }

    private static Look tyrant(Rig r, float rawT, float t, long seed) {
        for (int i = 0; i < 4; i++) {
            Pose c = r.p("cloud_" + i);
            c.ry = t * (0.008F + 0.004F * i) * (i % 2 == 0 ? 1 : -1);
            c.ty = 0.25F * Mth.sin(t * 0.04F + i);
        }
        r.p("wind").ry = t * 0.07F;
        Pose rain = r.p("rain");
        float fall = (t * 0.45F) % 3F;
        rain.ty = -fall;
        rain.alpha = 1 - fall / 3F * 0.6F;
        boolean strike = striking(rawT, seed);
        float flash = strike ? 2.6F : 1F;
        for (int i = 0; i < 4; i++) r.p("cloud_" + i + "_rim").glow = flash;
        r.p("storm_eye").glow = strike ? 2.2F : 0.8F + 0.2F * Mth.sin(t * 0.1F);
        r.p("halo").glow = strike ? 1.8F : 1F;
        return Look.DEFAULT;
    }

    private static Look whiteTower(Rig r, float t) {
        for (int i = 0; i < 9; i++) {
            Pose b = r.p("book_" + i);
            b.ry = 0.08F * Mth.sin(t * 0.025F + i * 0.7F);
            b.tx = 0.12F * Mth.sin(t * 0.03F + i);
        }
        Pose pages = r.p("pages");
        pages.ry = t * 0.025F;
        for (int i = 0; i < 6; i++) {
            Pose pg = r.p("page_" + i);
            pg.ty = 0.6F * Mth.sin(t * 0.05F + i * 1.1F);
            pg.rz = 0.3F * Mth.sin(t * 0.07F + i);
        }
        Pose crown = r.p("crown");
        crown.ry = t * 0.05F;
        crown.ty = 0.3F * Mth.sin(t * 0.06F);
        r.p("crown_glow").glow = 0.75F + 0.25F * Mth.sin(t * 0.08F);
        r.p("crown_glow").ty = crown.ty;
        return new Look(0.95F, 1);
    }

    private static Look darkness(Rig r, float t) {
        Pose s = r.p("scythe");
        s.ry = 0.45F * Mth.sin(t * 0.014F);
        s.rz = 0.08F * Mth.sin(t * 0.023F);
        s.ty = 0.3F * Mth.sin(t * 0.04F);
        r.p("edge").glow = 0.7F + 0.3F * Mth.sin(t * 0.06F);
        r.p("moon").glow = 0.7F + 0.3F * Mth.sin(t * 0.025F);
        return Look.DEFAULT;
    }

    private static Look death(Rig r, float t) {
        r.p("book").ty = 0.3F * Mth.sin(t * 0.035F);
        r.p("serpents").ty = r.p("book").ty;
        Pose hl = r.p("head_l");
        hl.rz = 0.12F * Mth.sin(t * 0.05F);
        hl.ry = 0.2F * Mth.sin(t * 0.031F);
        Pose hr = r.p("head_r");
        hr.rz = -0.12F * Mth.sin(t * 0.05F + 1.3F);
        hr.ry = -0.2F * Mth.sin(t * 0.029F + 0.6F);
        hl.ty = hr.ty = r.p("book").ty;
        r.p("script").glow = 0.55F + 0.45F * Mth.sin(t * 0.07F);
        r.p("wisps").ry = t * 0.018F;
        return new Look(0.92F + 0.06F * Mth.sin(t * 0.05F), 1);
    }

    private static Look twilightGiant(Rig r, float t) {
        Pose s = r.p("sword");
        s.ry = t * 0.012F;
        s.ty = 0.35F * Mth.sin(t * 0.04F);
        r.p("blade_glow").glow = 0.7F + 0.3F * Mth.sin(t * 0.07F);
        r.p("fuller").glow = 0.6F + 0.4F * Mth.sin(t * 0.07F + 0.8F);
        Pose embers = r.p("embers");
        float rise = (t * 0.08F) % 4F;
        embers.ty = rise;
        embers.alpha = 1 - rise / 4F;
        return Look.DEFAULT;
    }

    private static Look demoness(Rig r, float t) {
        Pose fig = r.p("figure");
        fig.ry = 0.3F * Mth.sin(t * 0.012F);
        Pose head = r.p("head");
        head.rz = 0.1F * Mth.sin(t * 0.03F);
        head.rx = 0.06F * Mth.sin(t * 0.021F);
        r.p("veil").ry = fig.ry;
        r.p("petals").ry = t * 0.012F;
        r.p("eyes").glow = 0.7F + 0.3F * Mth.sin(t * 0.09F);
        r.p("eye_glow").glow = r.p("eyes").glow;
        r.p("eye_glow").ry = fig.ry;
        return Look.DEFAULT;
    }

    private static Look redPriest(Rig r, float t) {
        r.p("root").ry = 0.25F * Mth.sin(t * 0.012F);
        r.p("smoulder").glow = 0.7F + 0.3F * Mth.sin(t * 0.13F) * Mth.sin(t * 0.07F);
        Pose embers = r.p("embers");
        float rise = (t * 0.07F) % 5F;
        embers.ty = rise;
        embers.alpha = 1 - rise / 5F;
        return Look.DEFAULT;
    }

    private static Look hermit(Rig r, float t, long seed) {
        Pose eye = r.p("eye");
        eye.ry = 0.25F * Mth.sin(t * 0.007F) + 0.15F * wander(t, 140, seed, 3);
        eye.rx = 0.1F * Mth.sin(t * 0.005F);
        Pose rim = r.p("eye_rim");
        rim.ry = eye.ry;
        float droop = smooth((Mth.sin(t * 0.011F) - 0.4F) / 0.6F);
        r.p("lid_upper").rx = -0.32F * droop;
        r.p("lids").ty = 0.15F * Mth.sin(t * 0.03F);
        eye.ty = rim.ty = r.p("lids").ty;
        r.p("mist").ry = t * 0.005F;
        r.p("glyphs").ry = -t * 0.012F;
        return new Look(0.9F, 0.9F + 0.1F * Mth.sin(t * 0.04F));
    }

    private static Look paragon(Rig r, float t) {
        Pose core = r.p("core");
        core.rx = t * 0.017F;
        core.ry = t * 0.023F;
        r.p("ring_0").ry = t * 0.03F;
        r.p("ring_1").rx = t * 0.022F;
        r.p("ring_2").rz = t * 0.018F;
        r.p("haze").glow = 0.8F + 0.2F * Mth.sin(t * 0.05F);
        for (int i = 0; i < 3; i++) r.p("data_" + i).glow = 0.6F + 0.4F * Mth.sin(t * 0.12F + i * 2);
        r.p("motes").ry = -t * 0.015F;
        return Look.DEFAULT;
    }

    private static Look die(Rig r, float t, long seed) {
        Pose die = r.p("die");
        float period = 140;
        float k = (t + hash(seed, 1) * period) / period;
        long i = (long) Math.floor(k);
        float local = (k - i) * period;
        float roll = local < 18 ? smooth(local / 18) : 1;
        float base = i * Mth.HALF_PI;
        die.rx = base + roll * Mth.HALF_PI * (hash(i, 2) > 0.5F ? 1 : -1) + 0.25F * Mth.sin(t * 0.02F);
        die.ry = t * 0.012F + hash(i, 3) * Mth.TWO_PI * 0;
        die.rz = 0.2F * Mth.sin(t * 0.017F);
        die.ty = 0.4F * Mth.sin(t * 0.05F) + (local < 18 ? Mth.sin(local / 18 * Mth.PI) * 1.2F : 0);
        r.p("luck").ry = t * 0.02F;
        return Look.DEFAULT;
    }

    private static Look mother(Rig r, float t) {
        Pose soil = r.p("soil");
        soil.ry = t * 0.01F;
        soil.ty = 0.3F * Mth.sin(t * 0.035F);
        Pose life = r.p("life");
        life.ry = soil.ry;
        life.ty = soil.ty;
        Pose rim = r.p("life_rim");
        rim.ry = soil.ry;
        rim.ty = soil.ty;
        rim.glow = 0.6F + 0.4F * Mth.sin(t * 0.05F);
        r.p("tree").rz = 0.05F * Mth.sin(t * 0.04F);
        Pose motes = r.p("motes");
        float rise = (t * 0.05F) % 4F;
        motes.ty = rise;
        motes.alpha = 1 - rise / 4F;
        motes.ry = t * 0.01F;
        return Look.DEFAULT;
    }

    private static Look abyss(Rig r, float t) {
        for (int i = 0; i < 9; i++) {
            Pose layer = r.p("layer_" + i);
            layer.ry = t * 0.012F * (1 + i * 0.4F) * (i % 2 == 0 ? 1 : -1);
        }
        r.p("shards").ry = t * 0.015F;
        Pose embers = r.p("embers");
        embers.ry = -t * 0.04F;
        float fall = (t * 0.06F) % 4F;
        embers.ty = -fall;
        embers.sx = embers.sz = 1 - fall / 4F * 0.6F;
        r.p("depth").glow = 0.75F + 0.25F * Mth.sin(t * 0.05F);
        return Look.DEFAULT;
    }

    private static Look blackEmperor(Rig r, float t) {
        Pose crown = r.p("crown");
        crown.ry = t * 0.01F;
        crown.ty = 0.3F * Mth.sin(t * 0.035F);
        crown.rx = 0.06F * Mth.sin(t * 0.02F);
        Pose glints = r.p("glints");
        glints.ry = crown.ry;
        glints.ty = crown.ty;
        r.p("crown_rim").glow = 0.6F + 0.4F * Mth.sin(t * 0.06F);
        return Look.DEFAULT;
    }

    private static Look justiciar(Rig r, float t) {
        Pose book = r.p("book");
        book.ry = 0.4F * Mth.sin(t * 0.012F);
        book.ty = 0.3F * Mth.sin(t * 0.035F);
        book.rx = 0.05F * Mth.sin(t * 0.02F);
        r.p("emblem_glow").glow = 0.6F + 0.4F * Mth.sin(t * 0.06F);
        r.p("motes").ry = t * 0.015F;
        return Look.DEFAULT;
    }
}
