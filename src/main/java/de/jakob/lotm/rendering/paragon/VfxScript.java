package de.jakob.lotm.rendering.paragon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static de.jakob.lotm.rendering.paragon.VfxGeo.rnd;
import static de.jakob.lotm.rendering.paragon.VfxText.argb;

/**
 * Word effects written in thin calligraphic script in the spirit of Bickham Script: slanted letters, long ascenders,
 * connecting hairlines between letters, the pen presses on downstrokes (thick-thin contrast).
 * The letters are drawn with geometry (no font or files needed). A word is drawn letter by letter: each letter can have its offset,
 * rotation, width, height, opacity and the letter itself changed. A word is drawn in two passes: a dark underlay (alpha)
 * and a glowing line with a halo (additive) - see VfxCtx.addPass and Effect.renderScript.
 */
final class VfxScript {
    /** A common knob for word size relative to the effect's "unit". */
    static final float K = 0.46f;

    private static final float SLANT = 0.30f;   // slant of the script
    private static final int SUB = 3;           // smoothing points per segment
    private static final float X_H = 0.42f;     // lowercase height
    private static final float CAP = 1.6f;      // how many times a capital is larger than a lowercase letter

    private VfxScript() {}

    // ------------------------------------------------------------------ letters
    private static final class Glyph {
        float adv;
        boolean conn;                                      // connects with a hairline to neighboring letters (only script letters)
        final List<float[]> strokes = new ArrayList<>();   // x,y,x,y... (already smoothed, em)
        final List<float[]> widths = new ArrayList<>();    // pen weight for each stroke segment
    }

    private static final Map<Character, Glyph> GLYPHS = new HashMap<>();

    /** Letter: width | main stroke (points separated by spaces) ; extra strokes (crossbars, dots). Lowercase height 0.42, ascenders up to 1. */
    private static final String[] SPEC = {
            "a|.55|0,0 .08,.22 .24,.40 .12,.40 .03,.24 .10,.05 .26,.08 .35,.40 .37,.12 .42,.02 .55,0",
            "b|.52|0,0 .10,.35 .22,.75 .26,1 .16,.98 .10,.60 .09,.15 .12,.02 .24,.34 .38,.40 .44,.22 .32,.04 .18,.06 .30,.03 .52,0",
            "c|.42|0,0 .10,.26 .30,.42 .14,.38 .04,.22 .10,.06 .26,.05 .42,0",
            "d|.55|0,0 .08,.22 .24,.40 .12,.40 .03,.24 .10,.05 .26,.08 .34,.40 .42,.80 .48,1 .38,.98 .36,.60 .36,.12 .42,.02 .55,0",
            "e|.42|0,0 .12,.22 .26,.42 .24,.30 .08,.22 .04,.10 .12,.03 .28,.05 .42,0",
            "f|.38|0,0 .10,.40 .22,.85 .32,1 .20,1.04 .12,.75 .08,.20 0,-.30 -.06,-.48 -.12,-.38 0,-.12 .12,.10 .20,.16 .30,.02 .38,0;-.02,.42 .36,.44",
            "g|.50|0,0 .08,.22 .24,.40 .12,.40 .03,.24 .10,.05 .26,.08 .35,.40 .34,0 .30,-.35 .14,-.50 0,-.38 .08,-.28 .24,-.20 .50,0",
            "h|.55|0,0 .10,.35 .22,.75 .26,1 .16,1 .10,.60 .08,.10 .08,.02 .12,.28 .26,.42 .38,.32 .38,.10 .44,.02 .55,0",
            "i|.28|0,0 .08,.20 .14,.40 .12,.10 .18,.02 .28,0;.12,.64 .20,.68",
            "j|.28|0,0 .10,.25 .16,.40 .14,0 .06,-.36 -.06,-.50 -.14,-.38 -.02,-.28 .12,-.05 .28,0;.14,.64 .22,.68",
            "k|.50|0,0 .10,.35 .22,.75 .26,1 .16,1 .10,.60 .08,.05 .10,.30 .26,.42 .30,.30 .12,.18 .30,.10 .38,.02 .50,0",
            "l|.30|0,0 .10,.35 .22,.75 .26,1 .16,1 .10,.60 .10,.10 .16,.02 .30,0",
            "m|.80|0,0 .06,.25 .10,.42 .14,.20 .14,.04 .16,.30 .26,.42 .36,.32 .36,.04 .40,.30 .50,.42 .60,.32 .60,.12 .66,.02 .80,0",
            "n|.55|0,0 .06,.25 .10,.42 .12,.15 .12,.03 .16,.30 .28,.42 .40,.32 .40,.10 .46,.02 .55,0",
            "o|.50|0,0 .08,.22 .22,.42 .08,.38 .02,.22 .10,.04 .26,.08 .30,.30 .24,.42 .40,.44 .50,.42",
            "p|.50|0,0 .08,.22 .16,.42 .10,.10 .04,-.30 .02,-.50 .10,-.10 .12,.30 .30,.42 .44,.34 .38,.08 .20,0 .50,0",
            "q|.50|0,0 .08,.22 .24,.40 .12,.40 .03,.24 .10,.05 .26,.08 .35,.40 .34,-.10 .34,-.50 .46,-.42 .50,0",
            "r|.36|0,0 .06,.25 .10,.42 .12,.15 .12,.03 .14,.28 .24,.42 .36,.44",
            "s|.40|0,0 .10,.22 .24,.42 .30,.36 .12,.26 .08,.14 .18,.02 .30,.04 .40,0",
            "t|.36|0,0 .08,.20 .14,.60 .16,.64 .12,.20 .14,.04 .22,.02 .36,0;-.02,.42 .32,.44",
            "u|.55|0,0 .06,.25 .10,.42 .08,.12 .16,.03 .28,.12 .38,.42 .38,.10 .42,.02 .55,0",
            "v|.46|0,0 .06,.25 .10,.42 .16,.10 .24,.02 .30,.20 .36,.42 .46,.44",
            "w|.72|0,0 .06,.25 .10,.42 .16,.10 .24,.02 .30,.25 .34,.42 .40,.12 .48,.02 .54,.22 .60,.42 .72,.44",
            "x|.50|0,0 .10,.26 .24,.42 .34,.30 .44,.04 .50,0;.36,.42 .22,.22 .06,-.02",
            "y|.50|0,0 .06,.25 .10,.42 .14,.12 .24,.04 .32,.20 .38,.42 .36,0 .28,-.35 .14,-.50 .02,-.38 .12,-.28 .30,-.18 .50,0",
            "z|.45|0,0 .08,.30 .28,.42 .12,.12 .04,.02 .18,0 .34,.04 .45,0"};

    /** Digits and signs for formulas (digit height 0.75). They are not connected by hairlines. */
    private static final String[] SPEC2 = {
            "0|.5|.25,.7 .12,.55 .08,.3 .2,.05 .35,.1 .42,.4 .38,.65 .25,.72",
            "1|.3|.05,.55 .18,.75 .18,.4 .17,0",
            "2|.5|.05,.6 .2,.75 .4,.68 .38,.45 .05,0 .45,0",
            "3|.5|.05,.65 .25,.76 .4,.62 .2,.42 .42,.28 .35,.05 .05,.05",
            "4|.5|.35,0 .35,.75 .05,.25 .48,.25",
            "5|.5|.42,.75 .12,.75 .08,.45 .3,.5 .42,.3 .32,.05 .05,.08",
            "6|.5|.4,.75 .15,.55 .06,.25 .2,.03 .4,.15 .4,.38 .2,.45 .08,.3",
            "7|.5|.05,.75 .45,.75 .2,0",
            "8|.5|.25,.4 .1,.58 .25,.75 .4,.58 .25,.4 .08,.2 .25,0 .42,.2 .25,.4",
            "9|.5|.4,.45 .2,.35 .08,.55 .22,.75 .4,.6 .38,.3 .2,0",
            "+|.5|.25,.1 .25,.55;.05,.33 .45,.33",
            "-|.4|.05,.33 .35,.33",
            "=|.5|.05,.42 .45,.42;.05,.22 .45,.22",
            "\u00d7|.5|.08,.5 .4,.12;.08,.12 .4,.5",
            "/|.35|.05,0 .3,.75",
            "(|.3|.25,.78 .1,.5 .1,.2 .25,-.05",
            ")|.3|.05,.78 .2,.5 .2,.2 .05,-.05",
            "^|.4|.05,.5 .2,.75 .35,.5",
            ".|.2|.08,0 .12,.04",
            ",|.2|.1,.05 .06,-.12",
            "?|.45|.08,.6 .22,.76 .38,.6 .25,.4 .22,.2;.22,0 .23,.02",
            "!|.2|.1,.75 .1,.25;.1,0 .1,.03",
            "\u2223|.2|.1,.85 .1,-.1",
            "'|.15|.08,.78 .12,.58",
            "\u00b7|.25|.1,.35 .13,.37",
            "<|.4|.35,.6 .08,.35 .35,.1",
            ">|.4|.05,.6 .32,.35 .05,.1",
            "\u222b|.4|.38,.95 .3,.98 .22,.85 .18,.4 .14,-.1 .05,-.22 -.02,-.1",
            "\u222e|.4|.38,.95 .3,.98 .22,.85 .18,.4 .14,-.1 .05,-.22 -.02,-.1;.05,.4 .15,.55 .27,.4 .15,.25 .05,.4",
            "\u03a3|.6|.5,.72 .08,.72 .3,.35 .06,0 .52,0",
            "\u03c0|.55|.02,.55 .5,.55;.14,.55 .1,0;.38,.55 .4,.05",
            "\u221a|.75|.02,.4 .1,.35 .2,0 .4,.8 .75,.8",
            "\u0394|.6|.3,.75 .05,0 .55,0 .3,.75",
            "\u2207|.6|.3,0 .05,.75 .55,.75 .3,0",
            "\u2202|.5|.35,.55 .2,.72 .08,.55 .08,.2 .2,.02 .38,.1 .4,.4 .3,.55 .35,.75",
            "\u221e|.7|.35,.35 .5,.5 .65,.35 .5,.2 .35,.35 .2,.5 .05,.35 .2,.2 .35,.35",
            "\u03b8|.45|.22,.75 .08,.55 .1,.2 .22,0 .36,.2 .38,.55 .22,.75;.1,.38 .36,.38"};

    private static Glyph parse(String sp, boolean conn) {
        String[] part = sp.split("\\|", 3);
        Glyph g = new Glyph();
        g.conn = conn;
        g.adv = Float.parseFloat(part[1]);
        for (String stroke : part[2].split(";")) {
            String[] tk = stroke.trim().split(" ");
            float[] ctrl = new float[tk.length * 2];
            for (int i = 0; i < tk.length; i++) {
                String[] xy = tk[i].split(",");
                float x = Float.parseFloat(xy[0]), y = Float.parseFloat(xy[1]);
                ctrl[i * 2] = x + y * SLANT;
                ctrl[i * 2 + 1] = y;
            }
            smooth(g, ctrl);
        }
        return g;
    }

    /** A copy of a digit, scaled down and shifted up (superscript) or down (subscript). */
    private static Glyph shrunk(String spec, float dy) {
        String[] part = spec.split("\\|", 3);
        StringBuilder sb = new StringBuilder(part[0]).append('|').append(Float.parseFloat(part[1]) * 0.6f).append('|');
        String[] strokes = part[2].split(";");
        for (int a = 0; a < strokes.length; a++) {
            if (a > 0) {
                sb.append(';');
            }
            String[] tk = strokes[a].trim().split(" ");
            for (int i = 0; i < tk.length; i++) {
                String[] xy = tk[i].split(",");
                sb.append(i > 0 ? " " : "").append(Float.parseFloat(xy[0]) * 0.6f).append(',')
                        .append(Float.parseFloat(xy[1]) * 0.6f + dy);
            }
        }
        return parse(sb.toString(), false);
    }

    static {
        for (String sp : SPEC) {
            GLYPHS.put(sp.charAt(0), parse(sp, true));
        }
        for (String sp : SPEC2) {
            GLYPHS.put(sp.charAt(0), parse(sp, false));
        }
        GLYPHS.put('|', GLYPHS.get('\u2223'));
        String sup = "\u2070\u00b9\u00b2\u00b3\u2074\u2075\u2076\u2077\u2078\u2079", sub = "\u2080\u2081\u2082\u2083\u2084\u2085\u2086\u2087\u2088\u2089";
        for (String sp : SPEC2) {
            char ch = sp.charAt(0);
            if (ch >= '0' && ch <= '9') {
                GLYPHS.put(sup.charAt(ch - '0'), shrunk(sp, 0.42f));
                GLYPHS.put(sub.charAt(ch - '0'), shrunk(sp, -0.18f));
            }
        }
    }

    /** A Catmull-Rom spline through the control points + pen weight: thick on downstrokes, thin on hairlines. */
    private static void smooth(Glyph g, float[] ctrl) {
        int n = ctrl.length / 2;
        float[] pts = new float[((n - 1) * SUB + 1) * 2];
        pts[0] = ctrl[0];
        pts[1] = ctrl[1];
        int o = 2;
        for (int i = 0; i < n - 1; i++) {
            int a = Math.max(i - 1, 0), b = i, c = i + 1, d = Math.min(i + 2, n - 1);
            for (int k = 1; k <= SUB; k++) {
                float t = k / (float) SUB, t2 = t * t, t3 = t2 * t;
                for (int ax = 0; ax < 2; ax++) {
                    float p0 = ctrl[a * 2 + ax], p1 = ctrl[b * 2 + ax], p2 = ctrl[c * 2 + ax], p3 = ctrl[d * 2 + ax];
                    pts[o + ax] = 0.5f * (2f * p1 + (-p0 + p2) * t + (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2
                            + (-p0 + 3f * p1 - 3f * p2 + p3) * t3);
                }
                o += 2;
            }
        }
        int segs = pts.length / 2 - 1;
        float[] w = new float[segs];
        for (int i = 0; i < segs; i++) {
            float dx = pts[i * 2 + 2] - pts[i * 2], dy = pts[i * 2 + 3] - pts[i * 2 + 1];
            float len = Mth.sqrt(dx * dx + dy * dy);
            float down = len < 1.0E-5f ? 0f : Mth.clamp(-dy / len, 0f, 1f);
            w[i] = 0.55f + 0.45f * (float) Math.pow(down, 1.3);
        }
        g.strokes.add(pts);
        g.widths.add(w);
    }

    private static Glyph glyph(char c) {
        Glyph g = GLYPHS.get(c);
        if (g == null) {
            char m = switch (c) { // similar letters of other alphabets and signs
                case '\u2212' -> '-';
                case '\u03c1' -> 'p';
                case '\u03b5' -> 'e';
                case '\u03bc' -> 'u';
                case '\u03b1' -> 'a';
                case '\u03bb' -> 'l';
                case '\u03c3' -> 's';
                case '\u03c9' -> 'w';
                default -> Character.toLowerCase(c);
            };
            g = GLYPHS.get(m);
        }
        return g != null ? g : GLYPHS.get('o');
    }

    /** For formulas: long lines are shrunk more so they do not exceed a reasonable width. */
    static float fitFormula(String w, float scale) {
        return scale * Math.min(1f, 14f / Math.max(1, w.length()));
    }

    /** Width of a word in blocks at a given scale (as in draw). */
    static float width(String text, float scale) {
        float total = 0f;
        for (int j = 0; j < text.length(); j++) {
            char ch = text.charAt(j);
            total += (ch == ' ' ? 0.3f : glyph(ch).adv) * (Character.isUpperCase(ch) ? CAP : 1f);
        }
        return total * scale * 8f;
    }

    // ------------------------------------------------------------------ letter distortions
    /** State of one letter. dx, dy - offset in blocks (dy up), roll - radians. */
    static final class L {
        float dx, dy, roll, sx, sy, alpha;
        char ch;

        void reset(char c) {
            dx = 0f; dy = 0f; roll = 0f; sx = 1f; sy = 1f; alpha = 1f; ch = c;
        }
    }

    interface LetterFx {
        void at(int j, int n, L l);
    }

    /** Shrinks words that are too long so they do not exceed a reasonable size. */
    static float fit(String w, float scale) {
        return scale * Math.min(1f, 9f / Math.max(1, w.length()));
    }

    private static final float[] TMP = new float[256];
    private static float prevX, prevY, prevAlpha;
    private static boolean havePrev, prevConn;

    /**
     * Draws a word centered at pos (world) facing the camera. Call from Effect.renderScript: it draws into the current pass
     * (c.addPass=false - dark underlay from shade, true - glowing line from argb and halo from halo).
     * scale - size as before (unit*K), the height of a lowercase letter is about 3.4*scale blocks.
     */
    static void draw(VfxCtx c, String text, Vec3 pos, float scale, float rollDeg, int argb, int shade, int halo, LetterFx fx) {
        boolean add = c.addPass;
        if (text.isEmpty() || scale < 1.0E-4f) {
            return;
        }
        if (add ? ((argb >>> 24) < 10 && halo < 10) : (shade >>> 24) < 10) {
            return;
        }
        float em = scale * 8f;
        int n = text.length();
        float[] x0 = new float[n], cs = new float[n];
        float total = 0f;
        for (int j = 0; j < n; j++) {
            char ch = text.charAt(j);
            cs[j] = Character.isUpperCase(ch) ? CAP : 1f;
            x0[j] = total;
            total += (ch == ' ' ? 0.3f : glyph(ch).adv) * cs[j];
        }
        float wr = (float) Math.toRadians(rollDeg), wc = Mth.cos(wr), ws = Mth.sin(wr);
        Matrix4f m = c.begin(pos);
        VertexConsumer vc = c.vc;
        L l = new L();
        havePrev = false;
        for (int j = 0; j < n; j++) {
            char src = text.charAt(j);
            l.reset(src);
            if (fx != null) {
                fx.at(j, n, l);
            }
            if (src == ' ') {
                havePrev = false;
                continue;
            }
            float al = Mth.clamp(l.alpha, 0f, 1f);
            Glyph g = glyph(l.ch);
            float k = cs[j];
            float pivX = g.adv * k / 2f;
            float lc = Mth.cos(l.roll), ls = Mth.sin(l.roll);
            for (int si = 0; si < g.strokes.size(); si++) {
                float[] pts = g.strokes.get(si);
                float[] wt = g.widths.get(si);
                int np = pts.length / 2;
                if (np * 2 > TMP.length) {
                    continue;
                }
                for (int i = 0; i < np; i++) {
                    float u = (pts[i * 2] * k - pivX) * l.sx, v = (pts[i * 2 + 1] * k - 0.2f) * l.sy;
                    float X = x0[j] + pivX + u * lc - v * ls + l.dx / em - total / 2f;
                    float Y = 0.2f + u * ls + v * lc + l.dy / em - 0.3f;
                    TMP[i * 2] = -(X * wc - Y * ws) * em;       // right on the screen = against the camera's "left" vector
                    TMP[i * 2 + 1] = (X * ws + Y * wc) * em;
                }
                if (si == 0) { // connecting hairline from the previous letter
                    if (havePrev && prevConn && g.conn) {
                        float ddx = TMP[0] - prevX, ddy = TMP[1] - prevY;
                        if (ddx * ddx + ddy * ddy < em * em * 0.8f) {
                            seg(vc, m, add, prevX, prevY, TMP[0], TMP[1], em * 0.05f * 0.55f, argb, shade, halo,
                                    Math.min(al, prevAlpha));
                        }
                    }
                    havePrev = true;
                    prevConn = g.conn;
                    prevX = TMP[(np - 1) * 2];
                    prevY = TMP[(np - 1) * 2 + 1];
                    prevAlpha = al;
                }
                for (int i = 0; i < np - 1; i++) {
                    seg(vc, m, add, TMP[i * 2], TMP[i * 2 + 1], TMP[i * 2 + 2], TMP[i * 2 + 3], em * 0.05f * wt[i],
                            argb, shade, halo, al);
                }
            }
        }
        c.end();
    }

    private static void seg(VertexConsumer vc, Matrix4f m, boolean add, float a0, float b0, float a1, float b1, float w,
                            int argb, int shade, int halo, float al) {
        if (!add) {
            int sa = (int) ((shade >>> 24) * al);
            if (sa >= 3) {
                VfxGeo.lineBB(vc, m, 0, 0, 0, a0, b0, a1, b1, w * 2.2f + 0.006f, (shade >> 16) & 255, (shade >> 8) & 255, shade & 255, sa);
            }
            return;
        }
        int ha = (int) (halo * al);
        if (ha >= 3) {
            VfxGeo.lineBB(vc, m, 0, 0, 0, a0, b0, a1, b1, w * 4f + 0.008f, (argb >> 16) & 255, (argb >> 8) & 255, argb & 255, ha);
        }
        int ca = (int) ((argb >>> 24) * al);
        if (ca >= 3) {
            VfxGeo.lineBB(vc, m, 0, 0, 0, a0, b0, a1, b1, w, (argb >> 16) & 255, (argb >> 8) & 255, argb & 255, ca);
        }
    }

    /**
     * Distortions: each letter has its own baseline, slant, width and height, small tremor, and at moments of interference a letter
     * shifts, stretches, is replaced by a random one or disappears. amount: 0 - even, 1 - noticeable, 1.5 - strong.
     */
    static LetterFx glitch(int seed, float s, float amount, float scale) {
        int tick = (int) (s * 11f);
        return (j, n, l) -> {
            int b = seed * 7 + j * 5;
            l.dy = (rnd(b + 1) - 0.5f) * 4f * scale * amount;
            l.roll = (rnd(b + 2) - 0.5f) * 0.9f * amount;
            l.sx = Mth.lerp(Math.min(1f, amount), 1f, 0.7f + 0.9f * rnd(b + 3));
            l.sy = Mth.lerp(Math.min(1f, amount), 1f, 0.75f + 1.0f * rnd(b + 4));
            l.dx = Mth.sin(s * 40f + j * 2.1f + seed) * 0.35f * scale * amount;
            float g = rnd(seed * 31 + j * 7 + tick * 17);
            if (g < 0.11f * amount) {
                l.dx += (rnd(b + tick * 3 + 5) - 0.5f) * 7f * scale;
                l.ch = (char) ('a' + (int) (rnd(seed * 17 + j * 3 + tick * 13) * 26f));
                l.sy *= 1.5f;
                l.roll += (rnd(b + tick + 6) - 0.5f) * 0.8f;
            } else if (g > 1f - 0.07f * amount) {
                l.alpha = 0.2f;
            }
        };
    }

    /** A word for ominous effects: an invented language, sometimes a fragment of a real word. */
    static String evilWord(int seed) {
        String[] dark = VfxWords.DARK;
        String w = rnd(seed * 5 + 1) < 0.28f ? dark[(int) (rnd(seed * 5 + 2) * dark.length) % dark.length] : VfxWords.pseudo(seed);
        if (rnd(seed * 5 + 3) < 0.5f) {
            w = Character.toUpperCase(w.charAt(0)) + w.substring(1);
        }
        return w;
    }

    /**
     * An ominous distorted word (corrupt_tome, cor_know): broken letters, a double outline of another color, a dark
     * underlay and a faint halo. a - overall opacity 0..1.
     */
    static void evil(VfxCtx c, int seed, Vec3 p, float unit, float rollRad, float a, int[] col, float s, float amount) {
        String w = evilWord(seed);
        float scale = fit(w, unit * K);
        float deg = (float) Math.toDegrees(rollRad);
        LetterFx fx = glitch(seed, s, amount, scale);
        float gs = (((int) (s * 9f)) + seed) % 2 == 0 ? 1f : -1f;
        boolean warm = col[0] > 150;
        int gr = warm ? 130 : 210, gg = warm ? 40 : 30, gb = warm ? 200 : 40;
        LetterFx ghost = (j, n, l) -> {
            fx.at(j, n, l);
            l.dx += 1.1f * scale * gs;
            l.dy -= 0.7f * scale;
            l.alpha *= 0.4f;
        };
        draw(c, w, p, scale, deg, argb((int) (150 * a), gr, gg, gb), 0, 0, ghost);
        draw(c, w, p, scale, deg, argb((int) (255 * a), col[0], col[1], col[2]), argb((int) (150 * a), 8, 0, 12), (int) (50 * a), fx);
    }
}
