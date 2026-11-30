#version 150
// DIVINE KINGDOM: ABYSS, the burst on screen. A ring of refraction races out from the middle of the frame and off its edges, the
// colour fringing magenta / violet along it, a magenta flash at the start; behind the ring the frame settles. Strength = how far the
// wave has gone (0 .. 1: the generator drives it linearly over the burst), so its strength fades as it travels.
uniform sampler2D DiffuseSampler;
uniform float Strength;
uniform float GameTime;
in vec2 texCoord;
out vec4 fragColor;
vec3 tex(vec2 uv) { return texture(DiffuseSampler, clamp(uv, 0.001, 0.999)).rgb; }
void main() {
    float s = clamp(Strength, 0.0, 1.0);
    vec3 src = tex(texCoord);
    if (s < 0.001 || s > 0.999) { fragColor = vec4(src, 1.0); return; }
    vec2 size = vec2(textureSize(DiffuseSampler, 0));
    float aspect = size.x / size.y;
    vec2 d = (texCoord - 0.5) * vec2(aspect, 1.0);
    float r = length(d);
    vec2 n = d / max(r, 1e-4);
    float R = s * 1.25;                                                     // the ring's radius (screen heights)
    float w = 0.05 + 0.12 * s;
    float x = (r - R) / w;
    float ring = exp(-x * x);
    float amp = 1.0 - s;
    vec2 off = n * ring * 0.045 * amp / vec2(aspect, 1.0);
    vec3 col = vec3(tex(texCoord - off * 1.35).r, tex(texCoord - off).g, tex(texCoord - off * 0.65).b);
    col += vec3(1.0, 0.1, 0.42) * ring * 0.28 * amp;                       // the wave front glows
    col *= 1.0 + 0.25 * amp * smoothstep(R, R - 0.4, r);                    // the frame inside it is blown out a little
    col = mix(col, vec3(1.0, 0.72, 0.9), exp(-s * 12.0) * 0.5);             // the flash
    fragColor = vec4(col, 1.0);
}
