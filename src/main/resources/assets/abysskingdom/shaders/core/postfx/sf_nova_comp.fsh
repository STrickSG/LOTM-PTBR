#version 150
// SUPERNOVA BLOOM, final pass: the scene plus a tight bloom (BloomA, quarter screen) and a wide one (BloomB, eighth screen), warmed
// slightly, combined as a screen blend: it can never push past white, so a bright day sky stays a sky instead of a white-out,
// while dark space around the nova takes the glow at full strength. Auto-exposure: the wide bloom is sampled over a coarse grid, and
// when much of the frame is blooming (a bright day sky, the whole screen lit) the bloom backs off, so it stays a glow round the light
// instead of a haze over everything. Strength 0..1.
uniform sampler2D DiffuseSampler;
uniform sampler2D BloomA;
uniform sampler2D BloomB;
uniform float Strength;
uniform float GameTime;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec3 src = texture(DiffuseSampler, texCoord).rgb;
    float s = clamp(Strength, 0.0, 1.0);
    if (s < 0.001) { fragColor = vec4(src, 1.0); return; }
    vec3 b = texture(BloomA, texCoord).rgb * 1.1 + texture(BloomB, texCoord).rgb * 1.6;
    b *= vec3(1.0, 0.95, 0.88);
    float cover = 0.0;
    for (int j = 0; j < 5; j++) for (int i = 0; i < 8; i++) cover += dot(texture(BloomB, (vec2(float(i), float(j)) + 0.5) / vec2(8.0, 5.0)).rgb, vec3(0.333));
    cover /= 40.0;
    b /= 1.0 + cover * 10.0;
    vec3 g = clamp(b * s * 1.3, 0.0, 1.0);
    vec3 col = 1.0 - (1.0 - src) * (1.0 - g);
    fragColor = vec4(col, 1.0);
}
