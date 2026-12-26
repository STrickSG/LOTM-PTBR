#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Time;
uniform float Grey;
uniform float Invert;
uniform float Impact;
uniform float Lines;
uniform float Zoom;
uniform float Warp;
uniform float Shock;
uniform float ShockAmt;
uniform float Chroma;
uniform float Cracks;
uniform float CenterX;
uniform float CenterY;

in vec2 texCoord;

out vec4 fragColor;

const vec3 LUMA = vec3(0.299, 0.587, 0.114);

float hash1(float n) {
    return fract(sin(n * 127.1 + 11.3) * 43758.5453);
}

vec2 hash2(vec2 p) {
    return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

vec3 split(vec2 uv, vec2 off) {
    return vec3(texture(DiffuseSampler, uv + off).r, texture(DiffuseSampler, uv).g, texture(DiffuseSampler, uv - off).b);
}

void main() {
    float aspect = OutSize.x / OutSize.y;
    vec2 center = vec2(CenterX, CenterY);
    vec2 uv = texCoord;
    vec2 d = (uv - center) * vec2(aspect, 1.0);
    float r = length(d);
    vec2 dir = r > 0.0001 ? d / r : vec2(0.0, 1.0);
    vec2 back = dir / vec2(aspect, 1.0);

    if (Warp > 0.0) {
        uv += Warp * 0.012 * vec2(sin(uv.y * 23.0 + Time * 0.31) + sin(uv.y * 7.0 - Time * 0.17),
                cos(uv.x * 19.0 + Time * 0.27) + sin(uv.x * 5.0 + Time * 0.13));
    }

    if (ShockAmt > 0.0) {
        float k = (r - Shock) / 0.07;
        uv -= back * ShockAmt * 0.06 * k * exp(-k * k);
    }

    float crack = 0.0;
    if (Cracks > 0.0) {
        float spread = Cracks * 1.8;
        vec2 p = d * 2.8;
        vec2 cell = floor(p);
        float f1 = 9.0;
        float f2 = 9.0;
        vec2 near = cell;
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                vec2 c = cell + vec2(float(x), float(y));
                vec2 q = c + hash2(c);
                float dist = length(p - q);
                if (dist < f1) {
                    f2 = f1;
                    f1 = dist;
                    near = c;
                } else if (dist < f2) {
                    f2 = dist;
                }
            }
        }
        float reach = 1.0 - smoothstep(spread - 0.3, spread, r);
        crack = (1.0 - smoothstep(0.0, 0.03, f2 - f1)) * reach;
        uv += (hash2(near + 7.0) - 0.5) * 0.025 * min(Cracks, 1.0) * reach;
    }

    vec3 col;
    vec2 off = back * Chroma * 0.01 * (0.3 + r);
    if (Zoom > 0.0) {
        vec3 sum = vec3(0.0);
        for (int i = 0; i < 12; i++) {
            float s = float(i) / 11.0;
            sum += split(mix(uv, center, s * min(Zoom, 2.0) * 0.2), off);
        }
        col = sum / 12.0;
    } else {
        col = split(uv, off);
    }

    col = mix(col, vec3(dot(col, LUMA)), clamp(Grey, 0.0, 1.0));

    if (Impact > 0.0) {
        float grain = hash1(dot(floor(texCoord * OutSize / 2.0), vec2(1.0, 157.0)) + floor(Time * 0.5) * 13.0);
        float lit = smoothstep(0.36, 0.44, dot(col, LUMA) + (grain - 0.5) * 0.08);
        col = mix(col, vec3(lit), clamp(Impact, 0.0, 1.0));
    }

    if (Lines > 0.0) {
        float a = atan(d.y, d.x) / 6.2831853 + 0.5;
        float bins = 150.0;
        float id = floor(a * bins);
        float frame = floor(Time * 0.5);
        float h = hash1(id * 1.7 + frame * 31.0);
        float inner = 0.2 + 0.35 * hash1(id * 3.1 + frame * 5.0);
        float width = (0.1 + 0.4 * hash1(id + frame * 7.0)) * smoothstep(inner, inner + 0.5, r);
        float line = step(1.0 - clamp(Lines, 0.0, 1.0) * 0.55, h) * (1.0 - smoothstep(width * 0.5, width * 0.5 + 0.08, abs(fract(a * bins) - 0.5)));
        line *= smoothstep(inner, inner + 0.12, r);
        col = mix(col, vec3(dot(col, LUMA) > 0.5 ? 0.0 : 1.0), line * min(Lines, 1.0));
    }

    if (crack > 0.0) {
        col = mix(col, vec3(dot(col, LUMA) > 0.6 ? 0.05 : 1.0), crack * 0.85);
    }

    col = mix(col, 1.0 - col, clamp(Invert, 0.0, 1.0));
    fragColor = vec4(col, 1.0);
}
