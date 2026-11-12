#version 150
// DIVINE KINGDOM: ABYSS, the corrupted ground (mesh abyss_disc lying flat, vertex abysskingdom:sf_model). The ground the kingdom takes:
// blocks darkened to violet-black (per-block and per-pixel variation, the Darkened Block reference), split by a network of fissures
// burning hot magenta - wide fissures between big plates, finer cracks branching off them in places - wandering and jagged,
// on the darkened blocks. Light flows along them like lava, a pulse runs out from the centre, the stone round them is
// lit violet. The disc spreads with the kingdom: its jagged edge burns, and thin cracks race a few blocks ahead of it.
// Span = the disc's diameter in blocks. vColor: r = heartbeat flare, g = how far it has spread (0..1 of the radius), b = how brightly the
// cracks burn, a = fade.
uniform float GameTime;
uniform float Span;
uniform float Seed;
uniform float Opacity;
uniform vec4 CrackA;
uniform vec4 CrackB;
uniform vec4 Haze;
in vec3 vObj;
in vec3 vN;
in vec3 vPos;
in vec2 uv;
in vec4 vColor;
out vec4 fragColor;
float h21(vec2 p) { vec3 q = fract(vec3(p.xyx) * .1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
vec2 h22(vec2 p) { vec3 q = fract(vec3(p.xyx) * vec3(.1031, .1030, .0973)); q += dot(q, q.yzx + 33.33); return fract((q.xx + q.yz) * q.zy); }
float n2(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(h21(i), h21(i + vec2(1, 0)), f.x), mix(h21(i + vec2(0, 1)), h21(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * n2(p); p = mat2(1.6, 1.2, -1.2, 1.6) * p + vec2(3.1, 7.7); a *= 0.5; } return s; }
// distance to the nearest edge of a Voronoi cell (cells of size 1)
float vedge(vec2 p) {
    vec2 i = floor(p), f = fract(p), mr = vec2(0.0), mg = vec2(0.0);
    float md = 8.0;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 g = vec2(float(x), float(y)); vec2 r = g + h22(i + g) - f; float d = dot(r, r);
        if (d < md) { md = d; mr = r; mg = g; }
    }
    md = 8.0;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 g = mg + vec2(float(x), float(y)); vec2 r = g + h22(i + g) - f;
        if (dot(mr - r, mr - r) > 1e-5) md = min(md, dot(0.5 * (mr + r), normalize(r - mr)));
    }
    return md;
}
void main() {
    float fade = clamp(vColor.a, 0.0, 1.0);
    float reach = clamp(vColor.g, 0.0, 1.0);
    if (fade < 0.003 || uv.x > reach + 0.1) discard;
    float t = GameTime * 1200.0;
    vec2 p = vObj.xz * Span;                                                        // blocks from the centre
    vec2 w = vec2(fbm(p * 0.06 + Seed), fbm(p * 0.06 + Seed + 5.2)) - 0.5;          // warps: the fissures wander and jag,
    vec2 w2 = vec2(n2(p * 0.45 + 3.0), n2(p * 0.45 - 7.0)) - 0.5;                   // never cell-straight
    float big = vedge((p + w * 11.0 + w2 * 1.2) / 10.0 + Seed) * 10.0;              // blocks to the nearest fissure
    float fine = vedge((p + w * 5.0 + w2 * 0.8) / 3.6 + Seed * 2.0) * 3.6;          // blocks to the nearest fine crack
    float fineMask = smoothstep(0.42, 0.62, fbm(p * 0.045 - Seed));
    float thick = n2(p * 0.12 + Seed);
    float wBig = 0.07 + 0.3 * thick * thick;                                         // mostly thin, here and there a wide lava fissure
    float fw = fwidth(p.x) * 1.2;                                                   // a screen pixel in blocks
    float wEff = max(wBig, fw);
    float coreB = (1.0 - smoothstep(wEff * 0.5, wEff, big)) * min(1.0, wBig / wEff + 0.25);
    float coreF = (1.0 - smoothstep(0.02, 0.055, fine)) * fineMask;
    float core = max(coreB, coreF * 0.7);
    float glow = exp(-big / (0.35 + 1.4 * wBig)) * 0.85 + 0.3 * exp(-fine / 0.22) * fineMask;    // light flowing along the fissures, a pulse running out from the centre, the heartbeat
    float R = length(p);
    float flow = 0.5 + 0.5 * n2(p * 0.45 + vec2(t * 0.8, -t * 0.5));
    float wave = pow(0.5 + 0.5 * sin(R * 0.11 - t * 2.2), 10.0);
    float lit = clamp(vColor.b, 0.0, 1.0) * (0.55 + 0.45 * flow) * (0.8 + 0.7 * wave + 0.9 * clamp(vColor.r, 0.0, 1.0));
    // the darkened ground
    float bv = h21(floor(p) + Seed) * 0.5 + h21(floor(p * 4.0)) * 0.25 + h21(floor(p * 16.0)) * 0.25;
    vec3 col = mix(vec3(0.010, 0.006, 0.015), vec3(0.042, 0.026, 0.052), bv);
    col += Haze.rgb * glow * 0.14 * lit;
    col += CrackA.rgb * glow * 0.3 * lit;
    col = mix(col, mix(CrackA.rgb, CrackB.rgb, coreB * flow * 0.8) * min(1.6, lit * 1.5), clamp(core * min(1.0, lit * 1.4), 0.0, 1.0));
    // the advancing edge: jagged, burning; cracks run ahead of it
    float Rr = Span * 0.5;
    float jag = (fbm(vec2(atan(p.y, p.x) * 9.0 + Seed, t * 0.4)) - 0.5) * 6.0;
    float dEdge = reach * Rr + jag - R;                                             // > 0 inside
    float inside = smoothstep(-0.4, 0.4, dEdge);
    float spreading = 1.0 - smoothstep(0.95, 1.0, reach);
    float rim = exp(-abs(dEdge) / 1.3) * spreading;
    float ahead = (1.0 - inside) * core * smoothstep(-9.0, 0.0, dEdge) * spreading;
    col += CrackA.rgb * rim * 1.1 + CrackB.rgb * pow(rim, 4.0) * 0.6;
    float a = max(Opacity, clamp((core + glow * 0.35) * lit, 0.0, 1.0)) * inside + ahead + rim * 0.7;   // the fissures show even over a see-through sheet
    a = clamp(a, 0.0, 1.0) * fade;
    if (a < 0.004) discard;
    fragColor = vec4(col, a);
}
