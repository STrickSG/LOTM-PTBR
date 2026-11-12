#version 150
// DIVINE KINGDOM: ABYSS, lightning striking the ground (mesh abyss_bolt, vertex abysskingdom:sf_model, blended additively): a white-hot
// core where the bolt faces you, burning magenta toward its edges. The flicker comes from the generator (vColor.a).
uniform float Intensity;
uniform vec4 Color;
uniform vec4 HotColor;
in vec3 vObj;
in vec3 vN;
in vec3 vPos;
in vec2 uv;
in vec4 vColor;
out vec4 fragColor;
void main() {
    float fade = clamp(vColor.a, 0.0, 1.0);
    if (fade < 0.003) discard;
    float facing = abs(dot(normalize(vN), normalize(-vPos)));
    vec3 col = (mix(HotColor.rgb, vec3(1.0, 0.92, 0.97), 0.5) * pow(facing, 0.7) * 1.3 + Color.rgb * (1.0 - facing)) * Intensity * fade;
    fragColor = vec4(col, 1.0);
}
