#version 150

// Seen from inside a sun (Solar Envoy, the Sun, Sun Embodiment; also the Sun Kingdom shader).
// Restrained on purpose: a warm grade, highlights blooming softly, golden light creeping in at the screen edges and a
// faint heat shimmer there. The world stays readable; nothing blows out to white.

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
// PostChain passes Time as 0..1, wrapping every second: only use whole multiples of TAU so it loops seamlessly
uniform float Time;

in vec2 texCoord;

out vec4 fragColor;

const float TAU = 6.2831853;

void main() {
    vec2 uv = texCoord;
    vec2 fromCentre = uv - 0.5;
    float edge = smoothstep(0.32, 0.78, length(fromCentre * vec2(OutSize.x / OutSize.y, 1.0)) * 1.05);

    // heat shimmer, only towards the edges and only a pixel or two
    vec2 px = 1.0 / OutSize;
    vec2 wobble = vec2(sin(uv.y * 48.0 + Time * TAU * 2.0), cos(uv.x * 40.0 - Time * TAU * 3.0)) * px * 1.6 * edge;
    vec3 colour = texture(DiffuseSampler, uv + wobble).rgb;

    // soft bloom of bright areas (only what is above 0.72 glows)
    vec3 glow = vec3(0.0);
    for (int i = 0; i < 12; i++) {
        float a = float(i) * (TAU / 12.0);
        vec2 dir = vec2(cos(a), sin(a)) * px;
        glow += max(texture(DiffuseSampler, uv + dir * 5.0).rgb - 0.72, 0.0);
        glow += max(texture(DiffuseSampler, uv + dir * 11.0).rgb - 0.72, 0.0) * 0.6;
    }
    glow /= 12.0 * 1.6;

    // warm grade: a little gold in the midtones, cooler blues pulled down slightly
    float lum = dot(colour, vec3(0.299, 0.587, 0.114));
    vec3 graded = colour * vec3(1.05, 1.0, 0.9);
    graded = mix(graded, lum * vec3(1.12, 0.98, 0.72), 0.1);
    graded += glow * vec3(1.0, 0.82, 0.5) * 1.2;

    // golden light at the rim of the view, breathing slowly
    float breathe = 0.9 + 0.1 * sin(Time * TAU);
    graded = mix(graded, graded + vec3(0.55, 0.38, 0.12) * 0.22, edge * breathe);

    fragColor = vec4(clamp(graded, 0.0, 1.0), 1.0);
}
