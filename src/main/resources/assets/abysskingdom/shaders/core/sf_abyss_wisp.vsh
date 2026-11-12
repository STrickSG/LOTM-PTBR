#version 330 core
#moj_import <photon:particle.glsl>
// DIVINE KINGDOM: ABYSS, smoke tendrils (meshes abyss_wisp / abyss_wisp2 / abyss_tendril): the surface billows along its normal with
// noise that rises up the tendril, more toward the tip, so it churns like smoke instead of standing like a pipe. Billow = blocks.
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float GameTime;
uniform float Billow;

out vec3 vObj;
out vec3 vN;
out vec3 vPos;
out vec2 uv;
out vec4 vColor;

float h31(vec3 p) { return fract(sin(dot(mod(p, 289.0), vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float vn3(vec3 p) { vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h31(i), h31(i + vec3(1, 0, 0)), f.x), mix(h31(i + vec3(0, 1, 0)), h31(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h31(i + vec3(0, 0, 1)), h31(i + vec3(1, 0, 1)), f.x), mix(h31(i + vec3(0, 1, 1)), h31(i + vec3(1, 1, 1)), f.x), f.y), f.z); }

void main() {
    ParticleData data = getParticleData();
    float t = GameTime * 1200.0;
    vec3 o = data.ObjectPosition;
    float u = clamp(data.UV.x, 0.0, 1.0);
    float n = (vn3(o * 9.0 + vec3(0.0, -t * 1.4, 0.0)) - 0.5) + 0.5 * (vn3(o * 22.0 - vec3(t * 0.9, t * 2.2, 0.0)) - 0.5);
    vec3 pos = data.Position + data.Normal * Billow * n * (0.35 + 1.3 * u) * (1.0 + clamp(data.Color.r, 0.0, 1.0));
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    vObj = o;
    vN = data.Normal;
    vPos = pos;
    uv = data.UV;
    vColor = data.Color;
}
