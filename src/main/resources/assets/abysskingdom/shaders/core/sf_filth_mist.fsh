#version 150
// THE FILTH'S MIST (mesh abyss_mist: 12 thin ragged sheets, 0.25 .. 8 blocks up; the technique of the Tyrant ground fog). Heavy black
// fog lying low: drifting banks of density in every sheet, thick at the bottom and thin upward, slowly turning round the centre.
// It never looks like a screen filter or a stack of cards:
//   * near the lens every sheet fades out (6 -> 22 blocks), so the fog sits on what is farther away, never on your face;
//   * edge-on a sheet would draw a line, so its alpha falls away as the view grazes it; far sheets still crowd into a bank.
// Radius = the sheet's radius in blocks (the particle's x/z size); Inner = the fraction left clear in the middle (the dome's foot).
// vertexColor: g = how far out it has spread (0..1 of the radius), b = the rolling bank at that edge (the advancing front),
//              r = a crimson glow from underneath, a = overall amount.
uniform float GameTime;
uniform float Radius;
uniform float Inner;
uniform float Density;
uniform vec4 FogColor;
uniform vec4 GlowColor;
in vec3 mLocal;
in vec3 mCam;
in vec2 mUV;
in vec4 vertexColor;
out vec4 fragColor;
float h21(vec2 p) { vec3 q = fract(vec3(p.xyx) * .1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float n2(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(h21(i), h21(i + vec2(1, 0)), f.x), mix(h21(i + vec2(0, 1)), h21(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) { float s = 0.0, a = 0.55; for (int i = 0; i < 4; i++) { s += a * n2(p); p = mat2(1.6, 1.2, -1.2, 1.6) * p + vec2(3.1, 7.7); a *= 0.5; } return s; }
void main() {
    float tick = mod(GameTime * 24000.0, 6000.0);
    float layer = mUV.y;
    float r = mUV.x;
    float reach = clamp(vertexColor.g, 0.0, 1.0);
    if (r > reach + 0.02) discard;
    // the fog turns slowly round the centre and drifts outward
    float ang = 0.0006 * tick * (0.6 + 0.8 * layer);
    mat2 rot = mat2(cos(ang), -sin(ang), sin(ang), cos(ang));
    vec2 w = rot * mLocal.xz * Radius - normalize(mLocal.xz + 1e-4) * tick * 0.012;
    float banks = fbm(w * 0.03 + layer * 3.7);
    float wisps = n2(w * 0.12 + layer * 9.1 + tick * 0.004);
    float dens = smoothstep(0.15, 0.55, banks * 0.85 + wisps * 0.22);
    float low = mix(1.0, 0.3, layer);
    float ring = smoothstep(Inner, Inner + 0.06, r) * (1.0 - smoothstep(reach - 0.08, reach + 0.02, r));
    float front = clamp(vertexColor.b, 0.0, 1.0) * exp(-abs(reach - r) * Radius / 7.0);   // the rolling bank at the advancing edge
    float dist = length(mCam);
    float near = smoothstep(6.0, 22.0, dist);
    float graze = abs(mCam.y) / max(dist, 0.001);
    float edgeOn = mix(0.25, 1.0, smoothstep(0.004, 0.06, graze));
    float fromAbove = 1.0 - 0.4 * smoothstep(0.15, 0.55, graze);
    float a = (dens * low + front * (1.0 - layer) * 1.4) * ring * near * edgeOn * fromAbove * Density * clamp(vertexColor.a, 0.0, 1.0);
    if (a < 0.003) discard;
    vec3 col = FogColor.rgb * (0.7 + 0.5 * banks) + GlowColor.rgb * clamp(vertexColor.r, 0.0, 1.0) * smoothstep(0.45, 0.8, banks) * (1.0 - layer);
    fragColor = vec4(col, clamp(a * 0.6, 0.0, 0.45));
}