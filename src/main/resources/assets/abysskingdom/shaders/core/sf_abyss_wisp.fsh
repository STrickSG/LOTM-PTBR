#version 150
// DIVINE KINGDOM: ABYSS, smoke tendrils: black smoke that holds a shape. Smoke rises through it (noise flowing up the tendril, seamless
// round it); a solid black shape at the foot, holes opening up it, torn into wisps at the tip; where it tears and at its silhouette it burns hot magenta,
// embers glow in the folds near the foot, and the foot is lit from the fissure it rises out of. Alpha blended, depth written (pixels
// torn away are discarded). Glow = how strongly it burns. vColor: r = heartbeat flare, a = fade.
uniform float GameTime;
uniform float Seed;
uniform float Glow;
uniform vec4 GlowColor;
uniform vec4 HotColor;
in vec3 vObj;
in vec3 vN;
in vec3 vPos;
in vec2 uv;
in vec4 vColor;
out vec4 fragColor;
float h31(vec3 p) { return fract(sin(dot(mod(p, 289.0), vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float vn3(vec3 p) { vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h31(i), h31(i + vec3(1, 0, 0)), f.x), mix(h31(i + vec3(0, 1, 0)), h31(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h31(i + vec3(0, 0, 1)), h31(i + vec3(1, 0, 1)), f.x), mix(h31(i + vec3(0, 1, 1)), h31(i + vec3(1, 1, 1)), f.x), f.y), f.z); }
float fbm(vec3 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * vn3(p); p = p * 2.03 + vec3(1.7, 9.2, 3.1); a *= 0.5; } return s; }
void main() {
    float fade = clamp(vColor.a, 0.0, 1.0);
    if (fade < 0.003) discard;
    float t = GameTime * 1200.0;
    float u = clamp(uv.x, 0.0, 1.0);
    float ang = uv.y * 6.2831853;
    vec3 V = normalize(-vPos);
    vec3 N = normalize(vN);
    float facing = abs(dot(N, V));
    float rim = pow(1.0 - facing, 2.0);
    vec3 q = vec3(cos(ang) * 1.2, sin(ang) * 1.2, u * 7.5 - t * 0.9) + Seed * 3.7;
    float n = fbm(q);
    float m = fbm(q * 2.3 + vec3(3.1, -1.7, -t * 0.7));
    // whole at the foot, holes opening from a third of the way up, torn into wisps at the tip
    float tear = mix(-0.45, 0.78, smoothstep(0.12, 1.0, u));
    float v = n * 0.7 + m * 0.4;
    float body = smoothstep(tear - 0.04, tear + 0.14, v);
    // density varies like smoke's, thinner still at the silhouette; solid at the foot
    float dens = mix(0.8, 1.0, smoothstep(0.3, 0.75, m));
    dens = mix(dens, 1.0, 1.0 - smoothstep(0.0, 0.3, u));
    body *= dens;
    float flare = clamp(vColor.r, 0.0, 1.0);
    float burn = Glow * (1.0 + 1.2 * flare);
    vec3 col = vec3(0.004, 0.002, 0.007) + vec3(0.025, 0.01, 0.04) * smoothstep(0.4, 0.9, m) * max(N.y, 0.0);
    col += mix(GlowColor.rgb, HotColor.rgb, 0.25) * pow(1.0 - facing, 4.0) * smoothstep(0.25, 0.65, m) * 1.9 * burn;   // the silhouette burns in places
    float edge = 1.0 - smoothstep(0.0, 0.05, v - tear);                                          // where the smoke tears
    col += mix(GlowColor.rgb, HotColor.rgb, 0.35) * edge * smoothstep(0.1, 0.4, u) * burn;
    col += GlowColor.rgb * exp(-u * 22.0) * 0.8 * (0.6 + 0.4 * n) * burn;                      // lit by the fissure it rises out of
    float ridge = 1.0 - abs(2.0 * m - 1.0);
    col += HotColor.rgb * pow(ridge, 40.0) * (1.0 - smoothstep(0.0, 0.2, u)) * 0.7 * burn;     // embers in the folds of the foot
    float a = body * fade;
    if (a < 0.06) discard;
    fragColor = vec4(col, a);
}
