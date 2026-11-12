#version 150
// ABYSSAL RIFT (vertex abysskingdom:sf_model, mesh abyss_rift): a flat jagged decal lying on the ground that looks like a hole with no
// bottom. Nothing in the world is removed. Each pixel marches a ray down into a virtual pit with the decal's own outline (the same
// outline function as the mesh generator: RiftR below = RiftR in gen_abyss.ps1): where the ray leaves the outline it has hit the
// pit wall (dark blocky stone, crimson Filth running down it); where it reaches the bottom it sees the vortex (slow violet / crimson
// swirl, a faint crimson heart). Haze between thickens with depth.
// SOMETHING IS DOWN THERE: a giant red eye hangs in the haze about 4 blocks down (it opens with vColor.b, blinks, its slit pupil
// looks around; parallax places it deep in the pit), and dark shapes writhe across the glow of the vortex below it.
// Size = the particle size in blocks (the mesh is 1 unit), Depth = how deep the pit looks in blocks. The decal must not be rotated
// (the ray is taken in world axes). vColor.a = fade, vColor.r = rim flare.
uniform float GameTime;
uniform float Size;
uniform float Depth;
uniform float Seed;
uniform vec4 VeinA;
uniform vec4 VeinB;
in vec3 vObj;
in vec3 vN;
in vec3 vPos;
in vec2 uv;
in vec4 vColor;
out vec4 fragColor;
const float PI = 3.14159265;
const float ZS = 0.45;                                       // the outline is squashed along z: a tear, not a crater
float h31(vec3 p) { return fract(sin(dot(mod(p, 289.0), vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float vn3(vec3 p) { vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h31(i), h31(i + vec3(1, 0, 0)), f.x), mix(h31(i + vec3(0, 1, 0)), h31(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h31(i + vec3(0, 0, 1)), h31(i + vec3(1, 0, 1)), f.x), mix(h31(i + vec3(0, 1, 1)), h31(i + vec3(1, 1, 1)), f.x), f.y), f.z); }
float fbm(vec3 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * vn3(p); p = p * 2.03 + vec3(1.7, 9.2, 3.1); a *= 0.5; } return s; }
float RiftR(float a) {
    float r = 1.0 + 0.2 * sin(3.0 * a + 1.1) + 0.1 * sin(5.0 * a + 2.3) + 0.06 * sin(11.0 * a + 0.7) + 0.05 * abs(fract(a * 12.0 / PI) - 0.5);
    return 0.5 * r / 1.41;
}
// how far inside the outline (object units, > 0 inside)
float inside(vec2 xz) { vec2 s = vec2(xz.x, xz.y / ZS); float a = atan(s.y, s.x); return RiftR(a) - length(s); }
void main() {
    float fade = clamp(vColor.a, 0.0, 1.0);
    if (fade < 0.003) discard;
    float t = GameTime * 1200.0;
    vec3 rd = normalize(vPos);                               // camera -> this point, world axes (= object axes, unrotated decal)
    float down = max(-rd.y, 0.06);
    vec2 p0 = vObj.xz;
    float dmax = Depth / Size;
    float jit = h31(vec3(gl_FragCoord.xy, 1.0));
    vec3 acc = vec3(0.0);
    float T = 1.0;
    vec3 hit = vec3(0.0);
    bool wall = false;
    bool eyeSeen = false;
    float prev = 0.0;
    float dEye = min(dmax * 0.4, 4.0 / Size);                    // ~4 blocks down: deep enough to read as down there, shallow enough that the walls don't hide it
    float awake = clamp(vColor.b, 0.0, 1.0);
    const int N = 28;
    for (int i = 0; i < N; i++) {
        float d = dmax * pow((float(i) + jit) / float(N), 1.6);
        vec2 p = p0 + rd.xz / down * d;
        if (inside(p) < 0.0) {
            // the wall: Minecraft-sized blocks (in blocks of the world), darker with depth, crimson Filth streaming down some columns
            float ang = atan(p.y / ZS, p.x);
            vec2 b = floor(vec2(ang * RiftR(ang) * Size * 1.4, d * Size));
            float stone = (0.028 + 0.035 * h31(vec3(b, Seed))) * (d * Size < 1.0 ? 0.6 : 1.0);    // dark basalt; the broken top row darker still
            float across = ang * RiftR(ang) * Size * 1.4;
            float col = floor(across);
            float fall = step(0.88, h31(vec3(col, 7.0, Seed))) * step(abs(fract(across) - 0.5), 0.18) * (0.6 + 0.4 * sin(d * Size * 1.7 - t * 4.0 + col));
            float seam = smoothstep(0.0, 0.06, min(fract(across), fract(d * Size)));                // the joints between blocks
            vec3 c = vec3(stone * (0.7 + 0.3 * seam)) * vec3(0.85, 0.8, 0.95) * exp(-d * Size / 10.0);
            float ooze = smoothstep(0.55, 0.8, vn3(vec3(across * 0.7, d * Size * 0.15 - t * 0.4, Seed)));            // Filth sliding down the wall
            c = mix(c, vec3(0.006, 0.004, 0.008) + vec3(0.3, 0.26, 0.36) * 0.05, ooze * 0.8);
            c += VeinA.rgb * fall * (0.5 + 0.5 * exp(-d * Size / 12.0));
            c += mix(VeinB.rgb, VeinA.rgb, 0.5) * 0.16 * pow(smoothstep(0.05, 1.0, d / dmax), 1.5);         // lit from below by the abyss
            hit = c;
            wall = true;
            break;
        }
        // the eye, a layer in the pit
        if (!eyeSeen && d >= dEye) {
            eyeSeen = true;
            vec2 e = vec2(p.x / 0.17, p.y / 0.075);
            float per = 5.5;
            float bk = fract(t / per) * per;
            float o = awake * smoothstep(0.03, 0.12, abs(bk - 0.12)) * (0.8 + 0.2 * sin(t * 0.7));
            float sh = 1.0 - e.x * e.x;
            float halfH = sqrt(max(sh, 0.0)) * o;
            float glowE = exp(-length(vec2(e.x, e.y * 0.5)) * 1.6) * awake;
            acc += T * VeinA.rgb * glowE * 0.18;
            if (sh > 0.0 && abs(e.y) < halfH) {
                float px = 0.35 * sin(t * 0.35) + 0.15 * sin(t * 1.3);
                float ir = length(vec2((e.x - px) * 1.4, e.y));
                vec3 eye = mix(VeinA.rgb * 2.2, VeinA.rgb * 0.5, smoothstep(0.1, 1.0, ir));
                eye *= 1.0 - (1.0 - smoothstep(0.05, 0.11, abs(e.x - px))) * 0.97;                     // the slit pupil
                hit = eye;
                wall = true;
                break;
            }
        }
        // haze between here and the last step
        float seg = (d - prev) * Size;
        prev = d;
        float rr = length(vec2(p.x, p.y / ZS)) / 0.5;
        float mote = step(0.996, h31(vec3(floor(p * Size * 1.5), floor(d * Size)))) * smoothstep(0.2, 0.5, d / dmax) * (0.5 + 0.5 * sin(t * 3.0 + d * 40.0));
        vec3 haze = vec3(0.006, 0.003, 0.01) + VeinB.rgb * 0.025 * exp(-rr * 2.5) + VeinA.rgb * mote * 0.4;
        float k = 1.0 - exp(-seg * 0.07);
        acc += T * haze * k * 3.0;
        T *= 1.0 - k;
    }
    if (!wall) {
        // the bottom: a slow vortex
        vec2 p = p0 + rd.xz / down * dmax;
        vec2 s = vec2(p.x, p.y / ZS) / 0.5;
        float rr = length(s);
        float a = atan(s.y, s.x);
        float sw = fbm(vec3(cos(a + rr * 5.0 - t * 0.35) * 2.0, sin(a + rr * 5.0 - t * 0.35) * 2.0, rr * 3.0 - t * 0.2));
        float arms = pow(0.5 + 0.5 * sin(a * 3.0 + rr * 9.0 - t * 0.8), 6.0);                 // three spiral arms
        hit = VeinB.rgb * (pow(sw, 2.0) * 0.8 + arms * 0.5 * exp(-rr * 1.5)) + VeinA.rgb * exp(-rr * 6.0) * (0.55 + 0.2 * sin(t * 1.3));
        // dark shapes writhing across the glow: tentacles in the abyss
        float writhe = 0.0;
        for (int k = 0; k < 3; k++) {
            float fk = float(k);
            float v = s.y * cos(fk * 2.1) + s.x * sin(fk * 2.1);
            float u = s.x * cos(fk * 2.1) - s.y * sin(fk * 2.1);
            float c = 0.45 * sin(u * 2.4 + t * (0.35 + 0.1 * fk) + fk * 1.7) + 0.2 * sin(u * 5.1 - t * 0.6 + fk);
            writhe = max(writhe, 1.0 - smoothstep(0.04, 0.16 * (1.0 - 0.5 * abs(u)), abs(v - c)));
        }
        hit *= 1.0 - 0.85 * writhe;
    }
    vec3 col = acc + T * hit;
    // the torn rim: a thin crimson crack round the lip of the tear
    float rim = smoothstep(0.88, 1.0, uv.x);
    col += VeinA.rgb * rim * (0.35 + 0.25 * sin(t * 2.0 + uv.y * 40.0) + clamp(vColor.r, 0.0, 1.0));
    col = mix(col, vec3(0.01, 0.008, 0.012), smoothstep(0.97, 1.0, uv.x) * 0.6);
    fragColor = vec4(col, fade);
}
