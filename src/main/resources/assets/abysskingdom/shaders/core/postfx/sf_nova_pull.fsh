#version 150
// SUPERNOVA: THE PULL (the build-up). As Strength rises the world is dragged toward the centre of the frame (a radial blur pointing
// inward), the colour drains, the edges close in and darken, and the colour fringes split inward. Strength 0..1; the generator pulses
// it on every heartbeat of the star.
uniform sampler2D DiffuseSampler;
uniform float Strength;
uniform float GameTime;
in vec2 texCoord;
out vec4 fragColor;
vec3 tex(vec2 uv) { return texture(DiffuseSampler, clamp(uv, 0.001, 0.999)).rgb; }
void main() {
    vec2 uv = texCoord;
    float s = clamp(Strength, 0.0, 1.0);
    vec3 src = tex(uv);
    if (s < 0.001) { fragColor = vec4(src, 1.0); return; }
    vec2 size = vec2(textureSize(DiffuseSampler, 0));
    vec2 toC = vec2(0.5) - uv;
    float jit = fract(sin(dot(uv * size, vec2(12.9898, 78.233))) * 43758.5453);
    vec3 acc = vec3(0.0); float wsum = 0.0;
    for (int i = 0; i < 12; i++) {
        float f = (float(i) + jit) / 12.0;
        vec2 q = uv + toC * f * 0.09 * s;
        float w = 1.0 - f * 0.6;
        vec2 ch = toC * 0.012 * s;
        acc += vec3(tex(q - ch).r, tex(q).g, tex(q + ch).b) * w; wsum += w;
    }
    vec3 col = acc / wsum;
    float L = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(col, vec3(L) * vec3(1.02, 0.97, 0.92), 0.55 * s);
    float r = length((uv - 0.5) * vec2(size.x / size.y, 1.0));
    float vig = smoothstep(0.25, 0.95, r);
    col *= 1.0 - (0.25 * s + 0.6 * s * vig);
    fragColor = vec4(col, 1.0);
}
