package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodClawEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Claw slash geometry. The slash lies in a plane with centre c, normal n (away from the surface),
 * "up" axis u (in the plane) and "right" axis r = u x n. Coordinates (px, py) are in the plane, the origin is the slash centre.
 * Three claws - three slanted curved arcs (quadratic Bezier curves) from top-left to bottom-right, slightly fanned.
 *
 * Slash modes (BloodClawEntity.getHitMode):
 *   0 - miss: a short flash in the air, no marks;
 *   1 - hit a block: wounds remain on the block face;
 *   2 - hit a creature: wounds remain on the body and travel with it.
 */
public final class BloodClawGeometry {
    private BloodClawGeometry() {}

    public static final int CLAWS = 3;
    /** Overall slash scale. */
    static final float SCALE = 0.9F;
    /** Maximum half-width of an open wound, in blocks. */
    static final float WMAX = 0.13F;

    /** Position and orientation of the slash plane at the moment. */
    public record Frame(Vec3 c, Vec3 n, Vec3 u, Vec3 r, float scale) {}

    // swipe direction (down-right) and the perpendicular to it
    private static final float DX = 0.53F;
    private static final float DY = -0.85F;
    private static final float PX = 0.85F;
    private static final float PY = 0.53F;
    private static final float[] LEN = {2.45F, 2.75F, 2.45F};
    private static final float[] BOW = {0.38F, 0.46F, 0.38F};

    /** Curve control points: S - start, C - control, E - end. */
    private static void ctrl(int k, float[] s, float[] c, float[] e) {
        float off = (k - 1) * 0.55F;
        float mx = PX * off;
        float my = PY * off;
        float half = LEN[k] * 0.5F;
        float fan = (k - 1) * 0.10F;                      // fan: toward the end the claws spread a little wider
        s[0] = mx - DX * half;
        s[1] = my - DY * half;
        e[0] = mx + DX * half + PX * fan;
        e[1] = my + DY * half + PY * fan;
        c[0] = mx - PX * BOW[k];                          // arc bend
        c[1] = my - PY * BOW[k];
    }

    /** Point of claw k at parameter t (0..1) in the slash plane (before frame scale). */
    public static void point(int k, float t, float[] out) {
        float[] s = new float[2];
        float[] c = new float[2];
        float[] e = new float[2];
        ctrl(k, s, c, e);
        float a = (1 - t) * (1 - t);
        float b = 2 * (1 - t) * t;
        float d = t * t;
        out[0] = (a * s[0] + b * c[0] + d * e[0]) * SCALE;
        out[1] = (a * s[1] + b * c[1] + d * e[1]) * SCALE;
    }

    /** Unit tangent of claw k at t. */
    public static void tangent(int k, float t, float[] out) {
        float[] s = new float[2];
        float[] c = new float[2];
        float[] e = new float[2];
        ctrl(k, s, c, e);
        float x = 2 * (1 - t) * (c[0] - s[0]) + 2 * t * (e[0] - c[0]);
        float y = 2 * (1 - t) * (c[1] - s[1]) + 2 * t * (e[1] - c[1]);
        float l = Mth.sqrt(x * x + y * y);
        out[0] = l < 1.0E-6F ? 0.0F : x / l;
        out[1] = l < 1.0E-6F ? -1.0F : y / l;
    }

    /** Wound width profile along the claw: pointed ends, slightly thicker at the start (the claw goes in deeper). */
    static float profile(float t) {
        float tt = Mth.clamp(t, 0.0F, 1.0F);
        return (float) Math.pow(Mth.sin(Mth.PI * tt), 0.8) * (1.0F - 0.3F * tt);
    }

    /** Swipe progress of claw k: 0..1 (the claws cut one after another, each in 3 ticks). */
    public static float strike(int k, float age) {
        return Mth.clamp((age - (1.0F + 1.5F * k)) / 3.0F, 0.0F, 1.0F);
    }

    /** How many ticks a slash of the given mode lives. */
    public static int lifetime(int mode) {
        return mode == 0 ? BloodClawEntity.MISS_LIFE : BloodClawEntity.LIFETIME;
    }

    /**
     * How open the wound is. Hit: opens quickly after the swipe, breathes, closes at the end of life.
     * Miss: a thin flash that fades quickly (no marks remain).
     */
    public static float openness(float age, int mode) {
        if (mode == 0) {
            return 0.7F * Mth.clamp((BloodClawEntity.MISS_LIFE - age) / 8.0F, 0.0F, 1.0F);
        }
        float r = Mth.clamp((age - 3.0F) / 10.0F, 0.0F, 1.0F);
        float ease = 1.0F - (1.0F - r) * (1.0F - r) * (1.0F - r);
        float rise = 0.25F + 0.75F * ease;
        float close = Mth.clamp((BloodClawEntity.LIFETIME - age) / BloodClawEntity.CLOSE_TICKS, 0.0F, 1.0F);
        float pulse = 1.0F + 0.06F * Mth.sin(age * 0.3F);
        return rise * close * pulse;
    }

    static float hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0F;
    }

    // ------------------------------------------------------------------ frame and attachment to the creature

    /** Rotation angle of the creature's body (radians), interpolated. */
    public static float bodyYawRad(Entity t, float pt) {
        float deg = t instanceof LivingEntity le ? Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot) : t.getYRot();
        return deg * Mth.DEG_TO_RAD;
    }

    /** World vector -> local vector of the creature's body (rotation about Y). */
    public static Vec3 encode(Vec3 w, float yawRad) {
        double s = Mth.sin(yawRad);
        double c = Mth.cos(yawRad);
        // fwd = (-s, 0, c), side = (c, 0, s)
        return new Vec3(w.x * c + w.z * s, w.y, -w.x * s + w.z * c);
    }

    /** Local vector of the creature's body -> world. */
    static Vec3 decode(Vec3 l, float yawRad) {
        double s = Mth.sin(yawRad);
        double c = Mth.cos(yawRad);
        return new Vec3(l.x * c - l.z * s, l.y, l.x * s + l.z * c);
    }

    /** Current slash frame (for a slash on a creature - accounting for its movement and rotation). */
    public static Frame frame(BloodClawEntity e, float pt) {
        Vec3 c = e.position();
        Vec3 n = e.normalVec();
        Vec3 u = e.upVec();
        if (e.getHitMode() == 2) {
            Entity t = e.attached();
            if (t != null) {
                float yaw = bodyYawRad(t, pt);
                Vec3 base = new Vec3(Mth.lerp(pt, t.xo, t.getX()), Mth.lerp(pt, t.yo, t.getY()),
                        Mth.lerp(pt, t.zo, t.getZ()));
                c = base.add(decode(e.offsetVec(), yaw));
                n = decode(n, yaw);
                u = decode(u, yaw);
            }
        }
        Vec3 r = u.cross(n);
        return new Frame(c, n, u, r, e.getScaleFactor());
    }

    /** World point: centre + right * px + up * py (both scaled) + normal * off. */
    public static Vec3 world(Frame f, float px, float py, float off) {
        return f.c().add(f.r().scale(px * f.scale())).add(f.u().scale(py * f.scale())).add(f.n().scale(off));
    }

    /** World direction from flat components (tx, ty). */
    public static Vec3 worldDir(Frame f, float tx, float ty) {
        return f.r().scale(tx).add(f.u().scale(ty));
    }
}
