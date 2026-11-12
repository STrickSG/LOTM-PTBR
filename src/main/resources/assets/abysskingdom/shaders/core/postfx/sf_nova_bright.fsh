#version 150
// SUPERNOVA BLOOM, pass 1 (half screen): bright-pass with a 4-tap downsample. Only light above the threshold blooms, so the bloom
// lives on the nova and not on the whole sky (with a shaderpack, a bright day sky can reach the threshold too).
uniform sampler2D DiffuseSampler;
uniform float Strength;
uniform float GameTime;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 px = 1.0 / vec2(textureSize(DiffuseSampler, 0));
    vec3 c = (texture(DiffuseSampler, texCoord + px * vec2(-0.5, -0.5)).rgb + texture(DiffuseSampler, texCoord + px * vec2(0.5, -0.5)).rgb
            + texture(DiffuseSampler, texCoord + px * vec2(-0.5, 0.5)).rgb + texture(DiffuseSampler, texCoord + px * vec2(0.5, 0.5)).rgb) * 0.25;
    float L = max(c.r, max(c.g, c.b));
    float sat = L - min(c.r, min(c.g, c.b));
    float k = smoothstep(0.8, 1.0, L) * mix(0.2, 1.0, smoothstep(0.05, 0.35, sat));   // pale daylight sky blooms less than the coloured nova
    fragColor = vec4(c * k, 1.0);
}
