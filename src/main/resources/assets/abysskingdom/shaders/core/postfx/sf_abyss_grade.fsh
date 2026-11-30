#version 150
// ABYSS screen grade (kingdom, dome, rift). The world sinks into the Abyss: darker, its own colour drained, shadows pushed into violet-
// black and the mids washed with a magenta-violet haze, while anything strongly coloured - the magenta fissures, the crimson of the
// Filth - keeps its colour, so the glow carries the frame; the edges of the frame close in. Strength 0..1.
uniform sampler2D DiffuseSampler;
uniform float Strength;
uniform float GameTime;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec3 src = texture(DiffuseSampler, texCoord).rgb;
    float s = clamp(Strength, 0.0, 1.0);
    if (s < 0.001) { fragColor = vec4(src, 1.0); return; }
    float L = dot(src, vec3(0.299, 0.587, 0.114));
    vec3 c = mix(src, vec3(L), 0.65 * s);                                             // drained
    vec3 shadow = vec3(0.32, 0.18, 0.42);
    c *= mix(vec3(1.0), mix(shadow, vec3(1.0), smoothstep(0.05, 0.75, L)), s);       // shadows to violet-black
    c *= 1.0 - 0.38 * s * (1.0 - smoothstep(0.6, 1.0, L));                          // darker, highlights spared
    c += vec3(0.05, 0.008, 0.06) * s * smoothstep(0.0, 0.25, L) * (1.0 - smoothstep(0.35, 0.8, L));   // magenta-violet haze in the mids
    float sat = max(src.r, max(src.g, src.b)) - min(src.r, min(src.g, src.b));
    float warm = smoothstep(0.2, 0.55, src.r - src.g) * smoothstep(0.15, 0.5, sat);   // magenta and crimson keep their colour
    c = mix(c, src, warm * 0.85);
    vec2 size = vec2(textureSize(DiffuseSampler, 0));
    float r = length((texCoord - 0.5) * vec2(size.x / size.y, 1.0));
    c *= 1.0 - 0.45 * s * smoothstep(0.35, 1.0, r);
    fragColor = vec4(c, 1.0);
}
