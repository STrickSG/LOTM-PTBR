#version 150

// Losing your mind. Everything scales with Intensity (0 = sane, 1 = gone).
// Clock: seconds (driven from Java, does not wrap). Heart: heartbeat pulse 0..1. Flash: hallucination flash 0..1.

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Intensity;
uniform float Clock;
uniform float Heart;
uniform float Flash;

in vec2 texCoord;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p *= 2.03;
        a *= 0.5;
    }
    return v;
}

vec3 sampleRGB(vec2 uv, vec2 dir, float split) {
    float r = texture(DiffuseSampler, clamp(uv + dir * split, 0.0, 1.0)).r;
    float g = texture(DiffuseSampler, clamp(uv, 0.0, 1.0)).g;
    float b = texture(DiffuseSampler, clamp(uv - dir * split, 0.0, 1.0)).b;
    return vec3(r, g, b);
}

void main() {
    float I = clamp(Intensity, 0.0, 1.0);
    float I2 = I * I;
    vec2 uv = texCoord;
    vec2 aspect = vec2(OutSize.x / OutSize.y, 1.0);
    vec2 c = uv - 0.5;
    float dist = length(c * aspect);

    // the world breathes with your heartbeat
    uv = 0.5 + c * (1.0 - 0.025 * I * Heart - 0.01 * I * sin(Clock * 0.9));

    // slow liquid warping, stronger towards the edges of vision
    float edge = smoothstep(0.15, 0.85, dist);
    vec2 warp = vec2(fbm(uv * 3.0 + vec2(Clock * 0.11, -Clock * 0.07)), fbm(uv * 3.0 + vec2(-Clock * 0.09, Clock * 0.13))) - 0.5;
    uv += warp * (0.004 + 0.03 * edge) * I;

    // the periphery twists around you
    float ang = I2 * 0.35 * edge * sin(Clock * 0.35);
    vec2 cc = (uv - 0.5) * aspect;
    cc = mat2(cos(ang), -sin(ang), sin(ang), cos(ang)) * cc;
    uv = 0.5 + cc / aspect;

    // tearing: horizontal bands slip when it gets bad
    if (I > 0.55) {
        float band = floor(uv.y * 48.0);
        float tick = floor(Clock * 14.0);
        float h = hash(vec2(band, tick));
        if (h > 1.0 - 0.09 * (I - 0.55)) {
            uv.x += (hash(vec2(tick, band)) - 0.5) * 0.08 * I;
        }
    }

    // chromatic split along the radius, pulsing with the heart
    vec2 dir = normalize(c + 1e-5) * (0.6 + 0.4 * Heart);
    float split = (0.0015 + 0.011 * I) * (0.4 + dist);
    vec3 col = sampleRGB(uv, dir, split);

    // double vision: a second, drifting image of the world
    vec2 ghostOff = vec2(sin(Clock * 0.71), cos(Clock * 0.53)) * 0.018 * I;
    vec3 ghost = sampleRGB(uv + ghostOff, dir, split * 1.5);
    col = mix(col, max(col, ghost), 0.35 * I);

    // colour drains away, what is left turns sickly
    float gray = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(col, vec3(gray), 0.55 * I);
    col = mix(col, col * vec3(1.12, 0.86, 0.80), I);
    col = mix(col, (col - 0.5) * (1.0 + 0.35 * I) + 0.5, I);

    // the dark closes in; veins of shadow crawl out of the corners
    float tendrils = fbm(vec2(atan(c.y, c.x) * 3.0, dist * 4.0 - Clock * 0.25));
    float reach = mix(1.2, 0.42, I) - 0.06 * Heart * I;
    float dark = smoothstep(reach - 0.25, reach + 0.1, dist + (tendrils - 0.5) * 0.35 * I);
    vec3 bloodEdge = vec3(0.22, 0.0, 0.015) * (0.5 + 0.5 * Heart);
    col = mix(col, bloodEdge, dark * (0.55 + 0.4 * I));
    col *= 1.0 - dark * 0.6 * I;

    // grain and flicker
    float grain = hash(texCoord * OutSize + fract(Clock * 7.13) * 100.0) - 0.5;
    col += grain * (0.03 + 0.09 * I);
    col *= 1.0 - 0.12 * I * step(0.93, hash(vec2(floor(Clock * 9.0), 3.0)));

    // hallucination flash: an inverted, red-shifted instant
    vec3 inverted = vec3(1.0) - col;
    col = mix(col, inverted * vec3(1.0, 0.35, 0.35), Flash);

    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
