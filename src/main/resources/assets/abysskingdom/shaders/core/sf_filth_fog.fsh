#version 150
// THE FILTH'S FOG (Abyss abilities, billboards). Thick black fog with weight: a soft blob eaten into by slowly churning noise, denser
// at the bottom (it hangs low, it does not float like smoke), nearly black with a cold violet in its thin parts. Alpha blended: it
// darkens what is behind it. vertexColor.g = a per-particle seed (random start colour), .b = a crimson underglow (0..1), .a = fade.
uniform float GameTime;
uniform float Density;
uniform vec4 FogColor;
uniform vec4 GlowColor;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
float h31(vec3 p) { return fract(sin(dot(mod(p, 289.0), vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float vn3(vec3 p) { vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h31(i), h31(i + vec3(1, 0, 0)), f.x), mix(h31(i + vec3(0, 1, 0)), h31(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h31(i + vec3(0, 0, 1)), h31(i + vec3(1, 0, 1)), f.x), mix(h31(i + vec3(0, 1, 1)), h31(i + vec3(1, 1, 1)), f.x), f.y), f.z); }
void main() {
    float fade = clamp(vertexColor.a, 0.0, 1.0);
    if (fade < 0.003) discard;
    vec2 p = texCoord0 * 2.0 - 1.0;
    float seed = vertexColor.g * 41.0;
    float t = GameTime * 1200.0;
    vec3 q = vec3(p * 1.4 + seed, t * 0.12 + seed);
    float n = vn3(q) * 0.55 + vn3(q * 2.1 + 3.3) * 0.3 + vn3(q * 4.3 - 1.7) * 0.15;
    float r = length(p * vec2(1.0, 1.15));
    float m = 1.0 - smoothstep(0.25, 1.0, r + (n - 0.5) * 0.85);
    m *= 0.65 + 0.35 * smoothstep(0.7, -0.7, p.y);
    float a = m * Density * fade;
    if (a < 0.004) discard;
    vec3 col = FogColor.rgb * (0.6 + 0.8 * n) + mix(vec3(0.0), vec3(0.05, 0.03, 0.08), 1.0 - m);
    col += GlowColor.rgb * clamp(vertexColor.b, 0.0, 1.0) * smoothstep(0.55, 0.85, n) * smoothstep(0.0, 0.8, p.y * -1.0 + 0.2);
    fragColor = vec4(col, a);
}
