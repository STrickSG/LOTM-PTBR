#version 150
// SUPERNOVA BLOOM, blur pass: a 9-tap gaussian along Dir (sf_nova_blur_h = (1,0), sf_nova_blur_v = (0,1)), taps two texels apart
// on its own (downsampled) buffer, so each level spreads wide for little cost.
uniform sampler2D DiffuseSampler;
uniform float Strength;
uniform float GameTime;
uniform vec2 Dir;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 st = Dir * 2.0 / vec2(textureSize(DiffuseSampler, 0));
    vec3 c = texture(DiffuseSampler, texCoord).rgb * 0.2270;
    c += (texture(DiffuseSampler, texCoord + st * 1.0).rgb + texture(DiffuseSampler, texCoord - st * 1.0).rgb) * 0.1945;
    c += (texture(DiffuseSampler, texCoord + st * 2.0).rgb + texture(DiffuseSampler, texCoord - st * 2.0).rgb) * 0.1216;
    c += (texture(DiffuseSampler, texCoord + st * 3.0).rgb + texture(DiffuseSampler, texCoord - st * 3.0).rgb) * 0.0540;
    c += (texture(DiffuseSampler, texCoord + st * 4.0).rgb + texture(DiffuseSampler, texCoord - st * 4.0).rgb) * 0.0162;
    fragColor = vec4(c, 1.0);
}
