#version 150
// DIVINE KINGDOM: letterbox. Black bars slide in from the top and bottom of the frame (11% each at Strength 1) with a soft inner edge:
// while the kingdom stands, it plays like a film. Strength 0..1.
uniform sampler2D DiffuseSampler;
uniform float Strength;
uniform float GameTime;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec3 src = texture(DiffuseSampler, texCoord).rgb;
    float s = clamp(Strength, 0.0, 1.0);
    float h = 0.11 * s;
    float e = min(texCoord.y, 1.0 - texCoord.y);
    float bar = 1.0 - smoothstep(h - 0.004, h + 0.004, e);
    fragColor = vec4(src * (1.0 - bar), 1.0);
}