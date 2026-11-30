#version 330 core
#moj_import <photon:particle.glsl>
// THE FILTH (Abyss abilities): the shared vertex stage. Any mesh (sphere, bands, dome, tendrils, wall, ground sheet) is pushed in and
// out along its normal by slow noise, so the surface heaves like a heavy liquid instead of sitting still. Wobble = amplitude in blocks.
// Mode 2 (a flat ground sheet) only ripples a little so it stays on the ground. Lump = big, slow swellings (blocks): the dome is not a
// clean hemisphere but a heaving mass. vColor.r (the heartbeat / flash) swells the surface outward too.
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float GameTime;
uniform float Wobble;
uniform float Mode;
uniform float Scale;
uniform float Lump;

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
    float k = max(Scale, 0.5) * 0.5;
    float n = vn3(o * k + vec3(0.0, t * 0.35, t * 0.21)) + 0.5 * vn3(o * k * 2.3 - vec3(t * 0.5, 0.0, t * 0.3)) - 0.75;
    float d = Wobble * n * (abs(Mode - 2.0) < 0.5 ? 0.25 : 1.0);
    if (Mode > 0.5 && Mode < 1.5) {
        float foot = smoothstep(0.0, 0.12, o.y);
        d += Wobble * 0.5 * sin(t * 1.7) * foot;                                                   // it breathes
        d += Lump * ((vn3(o * 2.6 + vec3(t * 0.11, 0.0, t * 0.08)) - 0.5) * 2.0 + 0.6 * (vn3(o * 5.5 - vec3(0.0, t * 0.2, 0.0)) - 0.5)) * foot;
    }
    d += Wobble * 2.0 * clamp(data.Color.r, 0.0, 1.0);                                           // the heartbeat swells it
    vec3 pos = data.Position + data.Normal * d;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    vObj = o;
    vN = data.Normal;
    vPos = pos;
    uv = data.UV;
    vColor = data.Color;
}
