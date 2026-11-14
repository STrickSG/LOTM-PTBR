#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Time;

in vec2 texCoord;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

void main() {
    vec2 uv = texCoord;
    vec2 centered = uv - 0.5;
    float dist = length(centered * vec2(OutSize.x / OutSize.y, 1.0));

    float blur = smoothstep(0.25, 0.85, dist) * 3.5;
    vec2 px = blur / OutSize;
    vec3 col = texture(DiffuseSampler, uv).rgb * 0.36;
    col += texture(DiffuseSampler, uv + vec2(px.x, 0.0)).rgb * 0.16;
    col += texture(DiffuseSampler, uv - vec2(px.x, 0.0)).rgb * 0.16;
    col += texture(DiffuseSampler, uv + vec2(0.0, px.y)).rgb * 0.16;
    col += texture(DiffuseSampler, uv - vec2(0.0, px.y)).rgb * 0.16;

    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    vec3 grey = vec3(luma);
    vec3 tinted = mix(grey, grey * vec3(0.78, 0.74, 0.92), 0.6);
    tinted = pow(tinted, vec3(1.15)) * 0.92;

    float vignette = smoothstep(1.05, 0.28, dist);
    tinted *= mix(0.18, 1.0, vignette);

    float stars = step(0.9975, hash(floor(uv * OutSize / 3.0) + floor(Time * 6.0)));
    tinted += stars * (1.0 - vignette) * vec3(0.55, 0.45, 0.8) * 0.6;

    fragColor = vec4(tinted, 1.0);
}
