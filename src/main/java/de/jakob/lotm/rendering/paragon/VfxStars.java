package de.jakob.lotm.rendering.paragon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Star effect: only four-ray glints and star dust that circle and rise
 * around an axis. No column/cone - only stars are drawn.
 */
final class VfxStars {
    static final float TAU = HoloShapes.TAU;
    static final float PI = (float) Math.PI;

    /** Palette: star/glow = {r,g,b,a}; a = 0 means "do not draw". */
    static final class Pal {
        final int[] star, glow;
        final float starScale;

        Pal(int[] star, int[] glow, float starScale) {
            this.star = star;
            this.glow = glow;
            this.starScale = starScale;
        }
    }

    /** Light bluish-white stars (blessing_star), additive. */
    static final Pal LIGHT = new Pal(new int[]{255, 255, 255, 230}, new int[]{140, 160, 255, 70}, 1.0f);

    /** Dark stars (star_curse): the base is drawn with normal blending - it darkens. */
    static final Pal DARK_BASE = new Pal(new int[]{64, 18, 118, 235}, new int[]{0, 0, 0, 0}, 1.0f);

    /** Dark stars: violet glow inside (additive). */
    static final Pal DARK_ACCENT = new Pal(new int[]{226, 170, 255, 210}, new int[]{120, 50, 220, 70}, 0.55f);

    private VfxStars() {}

    /** A field of stars around a vertical axis from y=0 to y=h. rad - orbit radius, fade 0..1. */
    static void starField(VertexConsumer vc, Matrix4f m, float s, float fade, float h, float rad, Pal p) {
        if (h < 0.05f || fade <= 0.01f) {
            return;
        }
        for (int i = 0; i < 46; i++) {
            float ph = VfxGeo.rnd(i * 7 + 1);
            float y = ((s * (0.12f + 0.22f * VfxGeo.rnd(i * 7 + 2)) + ph) % 1f) * h * 1.08f;
            float ang = s * (1.1f + 1.8f * VfxGeo.rnd(i * 7 + 3)) + VfxGeo.rnd(i * 7 + 4) * TAU;
            float rr = rad * (1.0f + 0.6f * VfxGeo.rnd(i * 7 + 5));
            float size = (0.08f + 0.17f * VfxGeo.rnd(i * 7 + 6)) * p.starScale;
            float tw = 0.55f + 0.45f * Mth.sin(s * 7f + i * 1.9f);
            float env = Mth.sin(PI * Mth.clamp(y / (h * 1.08f), 0f, 1f));
            int a = (int) (p.star[3] * fade * tw * (0.4f + 0.6f * env));
            if (a <= 2) {
                continue;
            }
            float x = Mth.cos(ang) * rr, z = Mth.sin(ang) * rr;
            VfxGeo.sparkle(vc, m, x, y, z, size, s * 0.8f + i, p.star[0], p.star[1], p.star[2], a);
            if (p.glow[3] > 0) {
                VfxGeo.glow(vc, m, x, y, z, size * 1.8f, p.glow[0], p.glow[1], p.glow[2], (int) (p.glow[3] * fade * tw));
            }
        }
        // fine star dust
        for (int i = 0; i < 70; i++) {
            float ph = VfxGeo.rnd(i * 5 + 311);
            float y = ((s * (0.1f + 0.2f * VfxGeo.rnd(i * 5 + 312)) + ph) % 1f) * h;
            float ang = s * (0.8f + 1.4f * VfxGeo.rnd(i * 5 + 313)) + VfxGeo.rnd(i * 5 + 314) * TAU;
            float rr = rad * (0.9f + 0.8f * VfxGeo.rnd(i * 5 + 315));
            float tw = 0.5f + 0.5f * Mth.sin(s * 9f + i * 2.3f);
            int a = (int) (p.star[3] * 0.6f * fade * tw);
            if (a > 2) {
                VfxGeo.sparkle(vc, m, Mth.cos(ang) * rr, y, Mth.sin(ang) * rr,
                        (0.025f + 0.03f * VfxGeo.rnd(i * 5 + 316)) * p.starScale, 0f, p.star[0], p.star[1], p.star[2], a);
            }
        }
    }
}
