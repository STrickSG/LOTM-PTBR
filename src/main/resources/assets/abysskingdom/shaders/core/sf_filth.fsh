#version 150
// THE FILTH (Abyss abilities): living, heavy, glossy black liquid. One shader for every Abyss mesh.
//   Body: near-black, slowly flowing domain-warped noise (it deforms, it never scrolls). What sells "liquid" is the gloss: a sharp
//   highlight and a cold rim, on a normal bent by the flow, so the highlights crawl over the surface.
//   Breakthroughs: thin crimson / violet veins that show only where a slow mask rises past a threshold, so colour breaks through in
//   rare patches and sinks again. Accent = how often (0 never .. 1 often). vColor.r adds a flash on top.
// Modes:
//   0 surface (sphere, bands, tendrils, wall). Opacity < 1 lets you see into it face-on; the edges stay solid.
//   1 the AoE dome: a sphere centred on the ground, only its upper half drawn, revealed from the base up by vColor.g (it pours up),
//     covered in red eyes that open in a wave (vColor.b) and blink each on its own clock, and mouths that whisper.
//   2 a flat ground sheet (abyss_disc): revealed outward from the centre by vColor.g, with a thick wet lip at its edge. With Span (its
//     size in blocks) > 0 the ground is alive: still black pools with a mirror sheen, some lit blood-crimson from under; eyes that open
//     in the floor and look about; mouths that whisper (the Blatherer's corrupting words).
//   3 ORGANIC (tentacles, tendrils, roots, desire trees, the wall): detail on the mesh uv (x along the limb, y round it): wrinkle
//     rings (Rings), a row of suckers on y = 0.5 (Suckers = how many), veins running along it, the base sunk in shadow, and a crimson
//     rim of light from the abyss below (RimGlow) so the silhouette reads against the black ground.
//   6 CRUST (the torn plates round a rift): matte black basalt, lit crimson from underneath, fine glowing fissures.
// vColor: r = flash, g = reveal, b = eyes open, a = fade.
uniform float GameTime;
uniform float Mode;
uniform float Scale;
uniform float Seed;
uniform float Bump;
uniform float Gloss;
uniform float Opacity;
uniform float Accent;
uniform float Glow;
uniform vec3 LightDir;
uniform vec4 VeinA;
uniform vec4 VeinB;
uniform vec4 EyeColor;
uniform float EyeDensity;
uniform float MouthDensity;
uniform float Span;
uniform float Rings;
uniform float Suckers;
uniform float RimGlow;
in vec3 vObj;
in vec3 vN;
in vec3 vPos;
in vec2 uv;
in vec4 vColor;
out vec4 fragColor;
const float PI = 3.14159265;
float h31(vec3 p) { return fract(sin(dot(mod(p, 289.0), vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float h21(vec2 p) { return fract(sin(dot(mod(p, 289.0), vec2(41.3, 289.1))) * 43758.5453); }
float vn3(vec3 p) { vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h31(i), h31(i + vec3(1, 0, 0)), f.x), mix(h31(i + vec3(0, 1, 0)), h31(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h31(i + vec3(0, 0, 1)), h31(i + vec3(1, 0, 1)), f.x), mix(h31(i + vec3(0, 1, 1)), h31(i + vec3(1, 1, 1)), f.x), f.y), f.z); }
float fbm(vec3 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * vn3(p); p = p * 2.03 + vec3(1.7, 9.2, 3.1); a *= 0.5; } return s; }

// one cell of a grid laid over the upper hemisphere with near-square cells: local coords in units of the cell height, and the cell id
vec4 cell(vec3 d, float elMin, float elMax, float rows, float salt) {
    float el = asin(clamp(d.y, 0.0, 1.0));
    float rowH = (elMax - elMin) / rows;
    float rf = (el - elMin) / rowH;
    float ri = floor(rf);
    if (ri < 0.0 || ri >= rows) return vec4(9.0, 9.0, -1.0, -1.0);
    float elc = elMin + (ri + 0.5) * rowH;
    float cols = max(3.0, floor(2.0 * PI * cos(elc) / rowH));
    float az = atan(d.z, d.x) / (2.0 * PI) + 0.5 + h21(vec2(ri, salt)) ;            // each row turned a little, so columns don't line up
    float cf = az * cols;
    float ci = mod(floor(cf), cols);
    float lx = (fract(cf) - 0.5) * (2.0 * PI * cos(el) / cols) / rowH;
    float ly = fract(rf) - 0.5;
    return vec4(lx, ly, ci, ri);
}

void main() {
    float fade = clamp(vColor.a, 0.0, 1.0);
    if (fade < 0.003) discard;
    float t = GameTime * 1200.0;
    int md = int(Mode + 0.5);
    float reveal = clamp(vColor.g, 0.0, 1.0);
    float lip = 0.0;                                           // 1 at a revealing edge: thicker, wetter
    if (md == 1) {
        if (vObj.y < -0.004) discard;
        float hgt = vObj.y / 0.5 + (vn3(vObj * 14.0 + vec3(0.0, t * 0.5, 0.0)) - 0.5) * 0.16;
        float edge = reveal * 1.12 - hgt;
        if (edge < 0.0) discard;
        lip = 1.0 - smoothstep(0.0, 0.07, edge);
    } else if (md == 2) {
        float r = length(vObj.xz) / 0.5;
        float ang = atan(vObj.z, vObj.x);
        float wav = vn3(vec3(cos(ang) * 5.0, sin(ang) * 5.0, t * 0.25 + Seed)) * 0.7 + vn3(vec3(cos(ang) * 17.0, sin(ang) * 17.0, t * 0.4)) * 0.3;
        float edge = reveal * (0.9 + 0.1 * wav) - r;
        if (edge < 0.0) discard;
        lip = 1.0 - smoothstep(0.0, 0.04, edge);
    }
    vec3 N = normalize(vN);
    vec3 V = normalize(-vPos);
    if (dot(N, V) < 0.0) N = -N;
    // the flow: warped noise, the "height" of the liquid surface
    vec3 p = vObj * Scale + vec3(Seed * 7.13, Seed * 3.71, Seed * 5.29);
    vec3 w = vec3(fbm(p + vec3(0.0, t * 0.10, 0.0)), fbm(p + vec3(5.2, 1.3, t * 0.08)), fbm(p + vec3(2.1, t * 0.07, 7.7)));
    vec3 q = p + 1.9 * w;
    float h = fbm(q * 1.2);
    float hs = vn3(q * 1.2) * 0.65 + vn3(q * 2.4 + 1.7) * 0.35;             // the smooth part of the surface: what the light sees
    // bump: bend the normal by the height field (surface gradient from screen derivatives)
    vec3 dpx = dFdx(vPos), dpy = dFdy(vPos);
    vec3 r1 = cross(dpy, N), r2 = cross(N, dpx);
    float det = dot(dpx, r1);
    vec3 grad = sign(det) * (dFdx(hs) * r1 + dFdy(hs) * r2);
    vec3 Nb = normalize(abs(det) * N - Bump * (1.0 + lip) * grad);
    float ndv = clamp(dot(Nb, V), 0.0, 1.0);
    // body and light
    vec3 L = normalize(LightDir);
    vec3 H = normalize(L + V);
    vec3 body = mix(vec3(0.010, 0.007, 0.014), vec3(0.045, 0.030, 0.055), smoothstep(0.3, 0.8, h));
    float diff = max(dot(Nb, L), 0.0);
    vec3 col = body * (0.35 + 0.65 * diff);
    float spec = pow(max(dot(Nb, H), 0.0), 60.0) * 0.75 + pow(max(dot(Nb, H), 0.0), 10.0) * 0.05;
    float fres = pow(1.0 - ndv, 4.0);
    spec *= smoothstep(0.4, 0.62, h) + lip;                                      // the light runs along the raised flow, in wet streaks
    col += vec3(0.62, 0.58, 0.72) * spec * Gloss * (1.0 + 0.6 * lip);
    col += vec3(0.20, 0.16, 0.28) * fres * 0.6 * Gloss;
    // breakthroughs: veins of colour in rare, slowly moving patches
    float ridge = pow(1.0 - abs(2.0 * fbm(q * 2.6 + 3.0) - 1.0), 9.0);
    float pmask = smoothstep(0.86 - 0.3 * Accent, 0.98 - 0.3 * Accent, fbm(p * 0.55 + vec3(t * 0.045, 11.0, -t * 0.03)));
    vec3 vein = mix(VeinA.rgb, VeinB.rgb, smoothstep(0.35, 0.7, w.x));
    col += vein * ridge * (pmask + 0.6 * clamp(vColor.r, 0.0, 1.0)) * Glow;
    float alpha = md == 2 ? Opacity : mix(Opacity, 1.0, smoothstep(0.0, 0.7, fres + lip));
    float beat = clamp(vColor.r, 0.0, 1.0);
    if (md == 3) {
        float al = uv.x, ar = uv.y;
        float wr = sin(al * Rings * 6.2832 + 2.0 * vn3(vec3(al * 9.0, ar * 6.0, Seed)));
        col *= 0.8 + 0.2 * wr;
        col += vec3(0.62, 0.58, 0.72) * pow(max(dot(Nb, H), 0.0), 40.0) * smoothstep(0.6, 1.0, wr) * 0.12 * Gloss;   // light catching the ring folds
        if (Suckers > 0.5) {
            float s = al * Suckers;
            float ci = floor(s);
            float co = mod(ci, 2.0) < 1.0 ? -0.55 : 0.55;
            float lc = (ar - 0.5) / 0.09 - co;
            float sz = 0.44 * (1.0 - 0.55 * al);
            float dd = length(vec2(fract(s) - 0.5, lc * 0.9)) / sz;
            float aa = fwidth(dd) * 1.5;
            float cupIn = 1.0 - smoothstep(0.72 - aa, 0.72 + aa, dd);
            float rim = smoothstep(0.62, 0.8, dd) * (1.0 - smoothstep(0.92, 1.08, dd));
            float side = 1.0 - smoothstep(1.2, 1.6, abs((ar - 0.5) / 0.09));
            col = mix(col, vec3(0.09, 0.035, 0.05) + VeinA.rgb * 0.45 * (1.0 - dd) * (0.55 + 0.45 * sin(t * 2.0 + ci * 1.7) + beat), cupIn * side);
            col += vec3(0.42, 0.28, 0.34) * rim * side * 0.7;
        }
        float vr = pow(1.0 - abs(2.0 * fbm(vObj * 9.0 + vec3(Seed, -t * 0.04, 0.0)) - 1.0), 34.0) * (1.0 - 0.6 * al);
        vec3 Ns = normalize(N);
        col += vec3(0.7, 0.66, 0.8) * (pow(max(dot(Ns, H), 0.0), 70.0) * 0.55 + pow(max(dot(Ns, H), 0.0), 12.0) * 0.04) * Gloss;   // wet flesh
        col += VeinA.rgb * vr * (0.14 + 0.45 * beat) * Glow;
        col *= mix(0.3, 1.0, smoothstep(0.0, 0.12, al));                             // the base, sunk in the ground, in shadow
        col += mix(VeinA.rgb, VeinB.rgb, 0.35) * pow(1.0 - ndv, 3.0) * RimGlow * (0.6 + 0.6 * beat);
        col += VeinA.rgb * smoothstep(0.94, 1.0, al) * 0.25 * Glow;
        alpha = Opacity;
    }
    if (md == 6) {
        float fiss = pow(1.0 - abs(2.0 * fbm(vObj * Scale * 3.0 + 4.0) - 1.0), 18.0);
        vec3 rock = vec3(0.034, 0.03, 0.034) * (0.55 + 0.9 * h);
        col = rock * (0.3 + 0.7 * diff) + vec3(0.25, 0.22, 0.3) * pow(max(dot(Nb, H), 0.0), 20.0) * 0.08;
        col += VeinA.rgb * 0.4 * smoothstep(0.1, -0.9, Nb.y);                         // lit from the abyss underneath
        col += VeinA.rgb * fiss * (0.5 + 0.5 * beat) * Glow;
        col *= mix(0.45, 1.0, uv.x);
        alpha = 1.0;
    }
    if (md == 2 && Span > 0.0) {
        vec2 pb = vObj.xz * Span;                                                       // blocks
        float awakeG = clamp(vColor.b, 0.0, 1.0);
        vec3 Rf = reflect(-V, N);
        // still pools: a mirror of the dark sky and the crimson light; some are blood
        float pool = smoothstep(0.56, 0.62, vn3(vec3(pb * 0.045, Seed * 3.1)));
        float blood = pool * smoothstep(0.72, 0.82, vn3(vec3(pb * 0.03 + 7.0, 2.0)));
        vec3 env = mix(vec3(0.03, 0.012, 0.02), vec3(0.06, 0.05, 0.09), smoothstep(0.0, 0.8, Rf.y));
        vec3 poolCol = vec3(0.003, 0.002, 0.005) + env * (0.3 + 0.7 * fres) + vec3(0.7, 0.66, 0.8) * pow(max(dot(Rf, L), 0.0), 120.0) * 0.6;
        poolCol += VeinA.rgb * blood * (0.07 + 0.03 * sin(t * 0.8 + pb.x * 0.1) + 0.1 * beat);
        col = mix(col, poolCol, pool);
        // eyes in the floor: rare, large, each opening for a while, looking about, closing again
        vec2 ce = floor(pb / 8.0); vec2 le = (fract(pb / 8.0) - 0.5) * 8.0;
        float he = h21(ce + 31.0);
        if (he < EyeDensity * 0.22 && pool < 0.5) {
            float ang = h21(ce + 3.7) * 3.1416; mat2 ro = mat2(cos(ang), -sin(ang), sin(ang), cos(ang));
            vec2 e = ro * (le - (vec2(h21(ce + 5.1), h21(ce + 6.3)) - 0.5) * 3.0);
            float ew = 1.3 + 1.5 * h21(ce + 8.9);
            float per = 7.0 + 8.0 * h21(ce + 2.2);
            float cyc = fract(t / per + h21(ce + 4.4));
            float openE = smoothstep(0.0, 0.08, cyc) * (1.0 - smoothstep(0.55, 0.65, cyc)) * awakeG;
            openE *= smoothstep(0.02, 0.07, abs(fract(t / 3.7 + he * 9.0) * 3.7 - 0.05));   // blinks
            float nx = e.x / ew; float sE = 1.0 - nx * nx;
            float halfH = ew * 0.4 * pow(max(sE, 0.0), 0.75) * openE;
            float aaE = fwidth(e.y) * 1.5;
            float insE = sE > 0.0 ? 1.0 - smoothstep(halfH - aaE, halfH + aaE, abs(e.y)) : 0.0;
            float px = sin(t * 0.4 + he * 30.0) * ew * 0.35;
            float ir = length(vec2((e.x - px) / (ew * 0.4), e.y / (ew * 0.4)));
            vec3 eye = mix(EyeColor.rgb * 1.7, EyeColor.rgb * 0.3, smoothstep(0.15, 1.1, ir));
            eye *= 1.0 - (1.0 - smoothstep(0.06, 0.12, abs(e.x - px) / ew)) * 0.97;
            col = mix(col, eye, insE);
            col += EyeColor.rgb * exp(-length(vec2(nx, e.y / (ew * 0.5))) * 2.0) * openE * (1.0 - insE) * 0.25;
            alpha = max(alpha, insE);
        }
        // mouths in the floor: rarer, whispering
        vec2 cm = floor(pb / 13.0); vec2 lm = (fract(pb / 13.0) - 0.5) * 13.0;
        float hm = h21(cm + 77.0);
        if (hm < MouthDensity * 0.18 && pool < 0.5) {
            float ang = h21(cm + 1.3) * 3.1416; mat2 ro = mat2(cos(ang), -sin(ang), sin(ang), cos(ang));
            vec2 e = ro * (lm - (vec2(h21(cm + 2.1), h21(cm + 3.9)) - 0.5) * 4.0);
            float mw = 2.0 + 1.2 * h21(cm + 5.5);
            float sM = 1.0 - (e.x / mw) * (e.x / mw);
            float talk = pow(abs(sin(t * (5.0 + 3.0 * hm) + hm * 20.0)), 1.5) * smoothstep(0.3, 0.6, vn3(vec3(t * 0.8 + hm * 13.0, hm * 7.0, 1.0)));
            float open = (0.12 + 0.45 * talk) * awakeG * pow(max(sM, 0.0), 0.6);
            float aaM = fwidth(e.y) * 1.5;
            float insM = sM > 0.0 ? 1.0 - smoothstep(open - aaM, open + aaM, abs(e.y)) : 0.0;
            float teeth = step(abs(e.y), open) * step(open - abs(e.y), 0.08 * pow(abs(fract(e.x * 4.5) - 0.5) * 2.0, 2.0) + 0.01) * step(abs(e.x), mw * 0.7);
            vec3 throat = EyeColor.rgb * 0.3 * (1.0 - abs(e.y) / max(open, 1e-3)) * max(sM, 0.0);
            col = mix(col, throat, insM);
            col = mix(col, vec3(0.26, 0.22, 0.2) * (0.5 + 0.5 * diff), teeth * insM);
            col += vec3(0.35, 0.03, 0.05) * (1.0 - smoothstep(0.0, 0.12, abs(abs(e.y) - open))) * step(0.0, sM) * awakeG * 0.5;
            alpha = max(alpha, insM);
        }
    }
    if (md == 1) {
        // rivulets: Filth running down the dome, long streaks sliding toward the ground, wet where they run
        vec3 dd = normalize(vObj + vec3(0.0, 1e-5, 0.0));
        float az = atan(dd.z, dd.x);
        float run = vn3(vec3(cos(az) * 9.0, sin(az) * 9.0, vObj.y * 5.0 + t * 0.45 + Seed));
        float riv = smoothstep(0.62, 0.8, run) * smoothstep(0.02, 0.2, vObj.y);
        col = mix(col, col * 0.4, riv * 0.6);
        col += vec3(0.62, 0.58, 0.72) * pow(max(dot(Nb, H), 0.0), 24.0) * riv * 0.5 * Gloss;
        col += vein * riv * clamp(vColor.r, 0.0, 1.0) * 0.6 * Glow;                                 // the heartbeat runs down them
    }
    // the dome: eyes and mouths
    if (Mode > 0.5 && Mode < 1.5) {
        vec3 d = normalize(vObj + vec3(0.0, 1e-5, 0.0));
        float awake = clamp(vColor.b, 0.0, 1.0);
        float inMouth = 0.0;
        // mouths: a low band, few and large
        vec4 mc = cell(d, 0.05, 0.62, 2.0, 3.0);
        if (mc.z >= 0.0) {
            vec2 id = mc.zw + vec2(17.0, 3.0);
            if (h21(id) < MouthDensity) {
                float mw = 0.4 + 0.06 * h21(id + 1.3);
                float ex = mc.x - (h21(id + 2.1) - 0.5) * 0.12, ey = mc.y - (h21(id + 4.7) - 0.5) * 0.1;
                float s = 1.0 - (ex / mw) * (ex / mw);
                if (s > 0.0 && abs(ey) < 0.26) {
                    inMouth = 1.0;
                    float hm = h21(id + 9.1);
                    float talk = pow(abs(sin(t * (5.0 + 3.0 * hm) + hm * 20.0)), 1.5) * smoothstep(0.35, 0.6, vn3(vec3(t * 0.8 + hm * 13.0, hm * 7.0, 1.0)));
                    float open = (0.05 + 0.15 * talk) * awake * pow(s, 0.6);
                    float aa = fwidth(ey) * 1.5;
                    float inside = 1.0 - smoothstep(open - aa, open + aa, abs(ey));
                    float teeth = step(abs(ey), open) * step(open - abs(ey), 0.045 * abs(fract(ex * 13.0) - 0.5) * 2.0 + 0.008);
                    vec3 throat = mix(vec3(0.0), EyeColor.rgb * 0.35, (1.0 - abs(ey) / max(open, 1e-3)) * s);
                    col = mix(col, throat, inside);
                    col = mix(col, vec3(0.55, 0.5, 0.47) * (0.6 + 0.4 * diff), teeth * inside);
                    float lips = (1.0 - smoothstep(0.0, 0.03, abs(abs(ey) - open))) * step(0.0, s);
                    col += vec3(0.35, 0.03, 0.05) * lips * 0.6 * awake;
                    alpha = max(alpha, inside);
                }
            }
        }
        // eyes: everywhere above the ground band, each blinking on its own clock
        vec4 ec = cell(d, 0.14, 1.28, 5.0, 7.0);
        if (ec.z >= 0.0 && inMouth < 0.5) {
            vec2 id = ec.zw;
            if (h21(id) < EyeDensity) {
                float ew = 0.2 + 0.26 * h21(id + 0.7) * h21(id + 0.7);
                vec2 c = vec2(h21(id + 1.9) - 0.5, h21(id + 2.9) - 0.5) * vec2(0.3, 0.22);
                float ex = ec.x - c.x, ey = ec.y - c.y;
                float nx = ex / ew;
                float s = 1.0 - nx * nx;
                // its blink: period 2..6 s, closed for about 0.15 s; sometimes half-closed (a squint); opens in a wave as the dome wakes
                float per = 2.0 + 4.0 * h21(id + 5.3);
                float b = fract(t / per + h21(id + 6.1)) * per;
                float blink = smoothstep(0.03, 0.1, abs(b - 0.1));
                float squint = 0.65 + 0.35 * smoothstep(0.3, 0.6, vn3(vec3(t * 0.25 + h21(id + 8.8) * 30.0, 2.0, 5.0)));
                float wake = smoothstep(h21(id + 3.3) * 0.75, h21(id + 3.3) * 0.75 + 0.2, awake);
                float o = blink * squint * wake;
                float halfH = ew * 0.42 * pow(max(s, 0.0), 0.75) * o;
                float aa = fwidth(ey) * 1.5;
                float inside = s > 0.0 ? 1.0 - smoothstep(halfH - aa, halfH + aa, abs(ey)) : 0.0;
                // where it looks: the pupil drifts, and now and then snaps to a new spot
                float look = floor(t / (1.2 + h21(id + 4.4)) + h21(id + 7.7) * 10.0);
                float px = (h21(vec2(look, id.x + id.y * 31.0)) - 0.5) * ew * 0.9;
                float ir = length(vec2((ex - px) / (ew * 0.42), ey / (ew * 0.42)));
                vec3 eye = mix(EyeColor.rgb * 1.8, EyeColor.rgb * 0.35, smoothstep(0.2, 1.1, ir));
                eye = mix(eye, vec3(0.0), 1.0 - smoothstep(0.06, 0.12, abs(ex - px) / ew));   // the slit pupil
                col = mix(col, eye, inside);
                alpha = max(alpha, inside);
                // a red glow on the wet liquid round an open eye, and a glossy lid
                float gl = exp(-length(vec2(nx * 1.1, ey / (ew * 0.5))) * 2.2) * o * (1.0 - inside);
                col += EyeColor.rgb * gl * 0.35;
                float lid = (1.0 - smoothstep(0.0, 0.03, abs(abs(ey) - halfH))) * step(0.0, s) * (1.0 - inside);
                col += vec3(0.4, 0.05, 0.06) * lid * 0.5;
            }
        }
    }
    fragColor = vec4(col, clamp(alpha, 0.0, 1.0) * fade);
}
