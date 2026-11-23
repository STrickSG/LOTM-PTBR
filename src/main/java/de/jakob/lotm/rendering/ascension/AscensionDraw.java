package de.jakob.lotm.rendering.ascension;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class AscensionDraw {

    public record Col(float r, float g, float b) {
        public static Col of(int rgb) {
            return new Col(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
        }

        public Col mix(Col o, float t) {
            return new Col(Mth.lerp(t, r, o.r), Mth.lerp(t, g, o.g), Mth.lerp(t, b, o.b));
        }

        public Col bright(float f) {
            return new Col(Math.min(1, r * f), Math.min(1, g * f), Math.min(1, b * f));
        }

        public static final Col WHITE = new Col(1, 1, 1);
        public static final Col BLACK = new Col(0, 0, 0);
    }

    public static final Vector3f X = new Vector3f(1, 0, 0);
    public static final Vector3f Y = new Vector3f(0, 1, 0);
    public static final Vector3f Z = new Vector3f(0, 0, 1);

    private final VertexConsumer glow;
    private final VertexConsumer shade;
    private final Matrix4f m;
    public final Vector3f cam;
    public final Vector3f camLeft;
    public final Vector3f camUp;
    private VertexConsumer target;

    public AscensionDraw(VertexConsumer glow, VertexConsumer shade, Matrix4f m, Vector3f cam, Vector3f camLeft, Vector3f camUp) {
        this.glow = glow;
        this.shade = shade;
        this.m = m;
        this.cam = cam;
        this.camLeft = camLeft;
        this.camUp = camUp;
        this.target = glow;
    }

    public AscensionDraw glow() {
        target = glow;
        return this;
    }

    public AscensionDraw shade() {
        target = shade;
        return this;
    }

    public static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    public static Vector3f on(Vector3f c, Vector3f u, Vector3f v, float r, float angle) {
        float cs = Mth.cos(angle) * r, sn = Mth.sin(angle) * r;
        return new Vector3f(c.x + u.x * cs + v.x * sn, c.y + u.y * cs + v.y * sn, c.z + u.z * cs + v.z * sn);
    }

    public static Vector3f add(Vector3f a, Vector3f b, float s) {
        return new Vector3f(a.x + b.x * s, a.y + b.y * s, a.z + b.z * s);
    }

    public static Vector3f[] planeOf(Vector3f n) {
        Vector3f nn = new Vector3f(n).normalize();
        Vector3f ref = Math.abs(nn.y) < 0.95f ? Y : X;
        Vector3f u = new Vector3f(ref).cross(nn).normalize();
        Vector3f w = new Vector3f(nn).cross(u).normalize();
        return new Vector3f[]{u, w};
    }

    // pitch about X, then roll about Z
    public static Vector3f[] tilted(float tiltX, float tiltZ) {
        Vector3f n = new Vector3f(0, 1, 0).rotateX(tiltX).rotateZ(tiltZ);
        return planeOf(n);
    }

    private void vtx(Vector3f p, Col c, float a) {
        // fade geometry that comes right up to the camera, so a close (third-person) view never blows out
        float dx = p.x - cam.x, dy = p.y - cam.y, dz = p.z - cam.z;
        float d2 = dx * dx + dy * dy + dz * dz;
        if (d2 < 16) a *= Mth.clamp((Mth.sqrt(d2) - 1.2f) / 2.8f, 0, 1);
        target.addVertex(m, p.x, p.y, p.z).setColor(c.r, c.g, c.b, Mth.clamp(a, 0, 1));
    }

    public void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Col col, float aa, float ab, float ac, float ad) {
        if (aa <= 0.002f && ab <= 0.002f && ac <= 0.002f && ad <= 0.002f) return;
        vtx(a, col, aa);
        vtx(b, col, ab);
        vtx(c, col, ac);
        vtx(d, col, ad);
    }

    public void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Col col, float alpha) {
        quad(a, b, c, d, col, alpha, alpha, alpha, alpha);
    }

    public void tri(Vector3f a, Vector3f b, Vector3f c, Col col, float aa, float ab, float ac) {
        quad(a, b, c, c, col, aa, ab, ac, ac);
    }

    public void ring(Vector3f c, Vector3f u, Vector3f v, float r, float w, Col col, float a, float start, float len, int seg) {
        if (a <= 0.002f || r <= 0) return;
        float r0 = Math.max(0, r - w * 0.5f), r1 = r + w * 0.5f;
        for (int i = 0; i < seg; i++) {
            float a0 = start + len * i / seg, a1 = start + len * (i + 1) / seg;
            quad(on(c, u, v, r0, a0), on(c, u, v, r1, a0), on(c, u, v, r1, a1), on(c, u, v, r0, a1), col, a);
        }
    }

    public void ring(Vector3f c, Vector3f u, Vector3f v, float r, float w, Col col, float a) {
        ring(c, u, v, r, w, col, a, 0, Mth.TWO_PI, Math.max(24, (int) (r * 10)));
    }

    public void softRing(Vector3f c, Vector3f u, Vector3f v, float r, float w, Col col, float a) {
        if (a <= 0.002f) return;
        int seg = Math.max(32, (int) (r * 8));
        float r0 = Math.max(0, r - w), r1 = r + w;
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg, a1 = Mth.TWO_PI * (i + 1) / seg;
            quad(on(c, u, v, r0, a0), on(c, u, v, r, a0), on(c, u, v, r, a1), on(c, u, v, r0, a1), col, 0, a, a, 0);
            quad(on(c, u, v, r, a0), on(c, u, v, r1, a0), on(c, u, v, r1, a1), on(c, u, v, r, a1), col, a, 0, 0, a);
        }
    }

    public void softDisk(Vector3f c, Vector3f u, Vector3f v, float r, Col col, float a) {
        if (a <= 0.002f || r <= 0) return;
        int seg = 28;
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg, a1 = Mth.TWO_PI * (i + 1) / seg;
            quad(c, c, on(c, u, v, r, a0), on(c, u, v, r, a1), col, a, a, 0, 0);
        }
    }

    public void disk(Vector3f c, Vector3f u, Vector3f v, float r, float core, Col col, float a) {
        if (a <= 0.002f) return;
        int seg = 36;
        float rc = r * core;
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg, a1 = Mth.TWO_PI * (i + 1) / seg;
            quad(c, c, on(c, u, v, rc, a0), on(c, u, v, rc, a1), col, a);
            quad(on(c, u, v, rc, a0), on(c, u, v, r, a0), on(c, u, v, r, a1), on(c, u, v, rc, a1), col, a, 0, 0, a);
        }
    }

    public void glowBall(Vector3f c, float r, Col col, float a) {
        softDisk(c, camLeft, camUp, r, col, a);
    }

    public void line(Vector3f a, Vector3f b, float w, Col col, float alphaA, float alphaB) {
        Vector3f dir = new Vector3f(b).sub(a);
        Vector3f toCam = new Vector3f(cam).sub(a);
        Vector3f side = dir.cross(toCam, new Vector3f());
        if (side.lengthSquared() < 1e-8f) side.set(camLeft);
        side.normalize(w * 0.5f);
        quad(new Vector3f(a).add(side), new Vector3f(a).sub(side), new Vector3f(b).sub(side), new Vector3f(b).add(side),
                col, alphaA, alphaA, alphaB, alphaB);
    }

    public void line(Vector3f a, Vector3f b, float w, Col col, float alpha) {
        line(a, b, w, col, alpha, alpha);
    }

    public void beam(Vector3f base, float height, float r, Col col, float aBottom, float aTop) {
        int sides = 14;
        Vector3f top = add(base, Y, height);
        for (int i = 0; i < sides; i++) {
            float a0 = Mth.TWO_PI * i / sides, a1 = Mth.TWO_PI * (i + 1) / sides;
            quad(on(base, X, Z, r, a0), on(base, X, Z, r, a1), on(top, X, Z, r, a1), on(top, X, Z, r, a0),
                    col, aBottom, aBottom, aTop, aTop);
        }
    }

    // star polygon {points/step}
    public void polygram(Vector3f c, Vector3f u, Vector3f v, float r, int points, int step, float rot, float w, Col col, float a) {
        for (int i = 0; i < points; i++) {
            Vector3f p0 = on(c, u, v, r, rot + Mth.TWO_PI * i / points);
            Vector3f p1 = on(c, u, v, r, rot + Mth.TWO_PI * ((i + step) % points) / points);
            flatLine(p0, p1, u, v, w, col, a);
        }
    }

    public void flatLine(Vector3f a, Vector3f b, Vector3f u, Vector3f v, float w, Col col, float alpha) {
        Vector3f dir = new Vector3f(b).sub(a);
        Vector3f n = new Vector3f(u).cross(v);
        Vector3f side = dir.cross(n, new Vector3f());
        if (side.lengthSquared() < 1e-8f) return;
        side.normalize(w * 0.5f);
        quad(new Vector3f(a).add(side), new Vector3f(a).sub(side), new Vector3f(b).sub(side), new Vector3f(b).add(side), col, alpha);
    }

    public void glyphCircle(Vector3f c, Vector3f u, Vector3f v, float r, float rot, Col col, float a,
                            int points, int step, long seed, float reveal) {
        if (a <= 0.002f) return;
        float len = Mth.TWO_PI * Mth.clamp(reveal, 0, 1);
        float lw = Math.max(0.035f, r * 0.018f);
        ring(c, u, v, r, lw, col, a, rot, len, 64);
        ring(c, u, v, r * 0.92f, lw * 0.6f, col, a * 0.8f, -rot, len, 64);
        ring(c, u, v, r * 0.62f, lw * 0.7f, col, a * 0.7f, rot * 1.5f, len, 48);
        softRing(c, u, v, r, r * 0.08f, col, a * 0.35f);
        if (reveal > 0.35f) {
            float pa = a * Mth.clamp((reveal - 0.35f) / 0.4f, 0, 1);
            polygram(c, u, v, r * 0.9f, points, step, rot, lw * 0.8f, col, pa);
            polygram(c, u, v, r * 0.6f, points, Math.max(1, step - 1), -rot * 1.5f, lw * 0.6f, col, pa * 0.7f);
        }
        int ticks = 36;
        for (int i = 0; i < ticks; i++) {
            float ang = rot + Mth.TWO_PI * i / ticks;
            if (ang - rot > len) break;
            float inner = i % 3 == 0 ? 0.80f : 0.86f;
            flatLine(on(c, u, v, r * inner, ang), on(c, u, v, r * 0.92f, ang), u, v, lw * 0.7f, col, a * 0.8f);
        }
        long s = seed;
        int runes = 12;
        for (int i = 0; i < runes; i++) {
            float base = -rot * 0.5f + Mth.TWO_PI * (i + 0.5f) / runes;
            if (base + rot * 0.5f > len) break;
            for (int k = 0; k < 3; k++) {
                s = s * 6364136223846793005L + 1442695040888963407L;
                float a0 = base + ((s >>> 33) % 100 / 100f - 0.5f) * 0.18f;
                float r0 = r * (0.65f + ((s >>> 20) % 100) / 100f * 0.13f);
                float a1 = base + ((s >>> 40) % 100 / 100f - 0.5f) * 0.18f;
                float r1 = r * (0.65f + ((s >>> 13) % 100) / 100f * 0.13f);
                flatLine(on(c, u, v, r0, a0), on(c, u, v, r1, a1), u, v, lw * 0.6f, col, a * 0.85f);
            }
        }
    }

    public void feather(Vector3f root, Vector3f tip, Vector3f side, float rootW, float tipW, Col col, float a, float tipAlpha) {
        Vector3f s0 = new Vector3f(side).normalize(rootW * 0.5f);
        Vector3f s1 = new Vector3f(side).normalize(tipW * 0.5f);
        quad(new Vector3f(root).add(s0), new Vector3f(root).sub(s0), new Vector3f(tip).sub(s1), new Vector3f(tip).add(s1),
                col, a, a, tipAlpha, tipAlpha);
    }

    public void bolt(Vector3f a, Vector3f b, long seed, float jitter, float w, Col col, float alpha) {
        int segs = 10;
        Vector3f prev = a;
        long s = seed;
        for (int i = 1; i <= segs; i++) {
            float t = i / (float) segs;
            Vector3f p = new Vector3f(a).lerp(b, t);
            if (i < segs) {
                s = s * 6364136223846793005L + 1442695040888963407L;
                p.add(((s >>> 33) % 1000 / 1000f - 0.5f) * jitter, ((s >>> 23) % 1000 / 1000f - 0.5f) * jitter * 0.5f,
                        ((s >>> 13) % 1000 / 1000f - 0.5f) * jitter);
            }
            line(prev, p, w * 3f, col, alpha * 0.25f);
            line(prev, p, w, Col.WHITE.mix(col, 0.3f), alpha);
            prev = p;
        }
    }

    public void gear(Vector3f c, Vector3f u, Vector3f v, float r, int teeth, float rot, float w, Col col, float a) {
        ring(c, u, v, r * 0.82f, w, col, a, 0, Mth.TWO_PI, teeth * 4);
        ring(c, u, v, r * 0.3f, w, col, a, 0, Mth.TWO_PI, 24);
        for (int i = 0; i < teeth; i++) {
            float a0 = rot + Mth.TWO_PI * i / teeth, half = Mth.PI / teeth * 0.5f;
            Vector3f p0 = on(c, u, v, r * 0.82f, a0 - half), p1 = on(c, u, v, r, a0 - half * 0.6f);
            Vector3f p2 = on(c, u, v, r, a0 + half * 0.6f), p3 = on(c, u, v, r * 0.82f, a0 + half);
            flatLine(p0, p1, u, v, w, col, a);
            flatLine(p1, p2, u, v, w, col, a);
            flatLine(p2, p3, u, v, w, col, a);
        }
        for (int i = 0; i < 5; i++) {
            float a0 = rot + Mth.TWO_PI * i / 5;
            flatLine(on(c, u, v, r * 0.3f, a0), on(c, u, v, r * 0.82f, a0), u, v, w, col, a * 0.8f);
        }
    }

    public void eye(Vector3f c, Vector3f u, Vector3f v, float size, float open, float lookU, float lookV, Col col, Col iris, float a) {
        int seg = 24;
        float h = size * 0.45f * open;
        Vector3f prevTop = null, prevBot = null;
        for (int i = 0; i <= seg; i++) {
            float t = i / (float) seg;
            float x = (t - 0.5f) * 2 * size;
            float y = h * Mth.sin(t * Mth.PI);
            Vector3f top = add(add(c, u, x), v, y), bot = add(add(c, u, x), v, -y);
            if (prevTop != null) {
                flatLine(prevTop, top, u, v, size * 0.05f, col, a);
                flatLine(prevBot, bot, u, v, size * 0.05f, col, a);
                quad(prevTop, top, bot, prevBot, col, a * 0.18f);
            }
            prevTop = top;
            prevBot = bot;
        }
        if (open < 0.08f) return;
        Vector3f ic = add(add(c, u, lookU * size * 0.3f), v, lookV * h * 0.3f);
        float ir = Math.min(size * 0.38f, h * 0.95f);
        disk(ic, u, v, ir, 0.75f, iris, a * 0.9f);
        ring(ic, u, v, ir, size * 0.03f, Col.WHITE, a * 0.7f);
        shade();
        disk(ic, u, v, ir * 0.42f, 0.8f, Col.BLACK, a * 0.95f);
        glow();
    }

    public void rect(Vector3f c, Vector3f u, Vector3f v, float w, float h, float lw, Col col, float a) {
        Vector3f p0 = add(add(c, u, -w / 2), v, -h / 2), p1 = add(add(c, u, w / 2), v, -h / 2);
        Vector3f p2 = add(add(c, u, w / 2), v, h / 2), p3 = add(add(c, u, -w / 2), v, h / 2);
        flatLine(p0, p1, u, v, lw, col, a);
        flatLine(p1, p2, u, v, lw, col, a);
        flatLine(p2, p3, u, v, lw, col, a);
        flatLine(p3, p0, u, v, lw, col, a);
    }

    public void fillRect(Vector3f c, Vector3f u, Vector3f v, float w, float h, Col col, float a) {
        quad(add(add(c, u, -w / 2), v, -h / 2), add(add(c, u, w / 2), v, -h / 2),
                add(add(c, u, w / 2), v, h / 2), add(add(c, u, -w / 2), v, h / 2), col, a);
    }

    public void chain(Vector3f a, Vector3f b, float link, Col col, float alpha) {
        Vector3f dir = new Vector3f(b).sub(a);
        float len = dir.length();
        if (len < 1e-3f) return;
        dir.div(len);
        Vector3f[] pl = planeOf(dir);
        int n = Math.max(1, (int) (len / (link * 0.8f)));
        for (int i = 0; i < n; i++) {
            Vector3f c = add(a, dir, (i + 0.5f) * len / n);
            Vector3f side = i % 2 == 0 ? pl[0] : pl[1];
            ellipse(c, dir, side, link * 0.55f, link * 0.28f, link * 0.09f, col, alpha);
        }
    }

    public void ellipse(Vector3f c, Vector3f u, Vector3f v, float ru, float rv, float w, Col col, float a) {
        int seg = 14;
        for (int i = 0; i < seg; i++) {
            float a0 = Mth.TWO_PI * i / seg, a1 = Mth.TWO_PI * (i + 1) / seg;
            Vector3f p0 = add(add(c, u, Mth.cos(a0) * ru), v, Mth.sin(a0) * rv);
            Vector3f p1 = add(add(c, u, Mth.cos(a1) * ru), v, Mth.sin(a1) * rv);
            line(p0, p1, w, col, a);
        }
    }

    public void wire(Vector3f c, float[][] verts, int[][] edges, float scale, float yaw, float pitch, float w, Col col, float a) {
        Vector3f[] p = new Vector3f[verts.length];
        for (int i = 0; i < verts.length; i++) {
            p[i] = new Vector3f(verts[i][0], verts[i][1], verts[i][2]).mul(scale).rotateX(pitch).rotateY(yaw).add(c);
        }
        for (int[] e : edges) {
            line(p[e[0]], p[e[1]], w, col, a);
        }
        for (Vector3f q : p) glowBall(q, w * 4, col, a * 0.8f);
    }
}
