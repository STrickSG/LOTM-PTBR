#version 150
// THE KINGDOM'S SKY (mesh abyss_disc high overhead, vertex abysskingdom:sf_model): storm clouds that spread with the kingdom (vColor.g = how
// far out, 0..1) and turn slowly round the eye of the storm straight above the caster. Their billows are lit hot magenta from below and
// from the eye (VeinA), violet in the thin parts (VeinB), pulsing with the kingdom's heartbeat (vColor.r); magenta lightning flashes
// light whole cloud banks and forked bolts crawl through them; three spiral arms of light wind into the eye, shafts of light turn out
// of it, a ring of light runs out from it on every heartbeat, and a deeper layer of cloud slides past behind the gaps. No sun, no eclipse. It fades out at its rim into the real sky beyond the kingdom.
uniform float GameTime;
uniform vec4 VeinA;
uniform vec4 VeinB;
in vec3 vObj;
in vec3 vN;
in vec3 vPos;
in vec2 uv;
in vec4 vColor;
out vec4 fragColor;
float h31(vec3 p) { return fract(sin(dot(mod(p, 289.0), vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float vn3(vec3 p) { vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h31(i), h31(i + vec3(1, 0, 0)), f.x), mix(h31(i + vec3(0, 1, 0)), h31(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h31(i + vec3(0, 0, 1)), h31(i + vec3(1, 0, 1)), f.x), mix(h31(i + vec3(0, 1, 1)), h31(i + vec3(1, 1, 1)), f.x), f.y), f.z); }
float fbm(vec3 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 5; i++) { s += a * vn3(p); p = p * 2.03 + vec3(1.7, 9.2, 3.1); a *= 0.5; } return s; }
float clouds(float r, float a, float t) {
    float sw = a + t * 0.012 + r * 2.4;
    vec3 q = vec3(cos(sw) * r * 7.0, sin(sw) * r * 7.0, t * 0.02);
    q += vec3(vn3(q * 0.8 + 5.0), vn3(q * 0.8 - 3.0), 0.0) * 1.2;
    return fbm(q) * 0.7 + fbm(q * 2.6 + vec3(4.0, 1.0, -t * 0.02)) * 0.3;
}
void main() {
    float fade = clamp(vColor.a, 0.0, 1.0);
    float reach = clamp(vColor.g, 0.0, 1.0);
    float r = uv.x;
    if (fade < 0.003 || r > reach + 0.02) discard;
    float t = GameTime * 1200.0;
    float a = uv.y * 6.2832;
    float c = clouds(r, a, t);
    float cIn = clouds(max(r - 0.012, 0.0), a, t);                                    // a step toward the eye: billows facing it are lit
    float lit = smoothstep(0.0, 0.08, c - cIn) + 0.35 * smoothstep(0.55, 0.8, c);
    float beat = clamp(vColor.r, 0.0, 1.0);
    vec3 hot = mix(VeinA.rgb, vec3(1.0, 0.7, 0.88), 0.35);
    // a deeper layer far above, seen through the gaps (parallax: it slides against the near layer as you move and look about)
    vec3 dir = normalize(vPos);
    vec2 pd = vec2(cos(a), sin(a)) * r + dir.xz / max(abs(dir.y), 0.15) * 0.1;
    float rd = length(pd), ad = atan(pd.y, pd.x);
    float cd = clouds(rd * 0.8 + 0.3, ad - t * 0.006, t * 0.7 + 40.0);
    vec3 deep = mix(vec3(0.004, 0.002, 0.008), VeinB.rgb * 0.12, smoothstep(0.4, 0.8, cd)) + VeinA.rgb * pow(smoothstep(0.55, 0.9, cd), 2.0) * 0.18 * (0.4 + 1.2 * exp(-rd * 2.5));
    float gap = 1.0 - smoothstep(0.3, 0.52, c);
    vec3 col = mix(vec3(0.008, 0.004, 0.013), vec3(0.075, 0.03, 0.095), smoothstep(0.32, 0.72, c));
    col = mix(col, deep, gap * 0.85);
    float eyeLight = 0.35 + 1.1 * exp(-r * 3.0);
    col += VeinA.rgb * lit * smoothstep(0.45, 0.7, c) * 0.8 * eyeLight * (0.75 + 0.6 * beat);
    col += VeinA.rgb * smoothstep(0.5, 0.85, c) * 0.26 * (0.8 + 0.5 * beat);                          // lit from below by the kingdom
    col += VeinB.rgb * (1.0 - smoothstep(0.3, 0.55, c)) * 0.08 * eyeLight;
    // the vortex: three glowing spiral arms winding into the eye, turning
    float arms = pow(0.5 + 0.5 * sin(3.0 * (a - t * 0.05) + log(max(r, 0.01)) * 5.5 + (c - 0.5) * 4.0), 5.0);
    col += VeinA.rgb * arms * smoothstep(0.42, 0.75, c) * 0.55 * exp(-r * 1.8) * smoothstep(0.03, 0.12, r);
    // the eye of the storm: a hot core and shafts of light turning slowly out of it
    float shafts = pow(vn3(vec3(a * 5.0, t * 0.15, 7.0)) * vn3(vec3(a * 11.0 + 3.0, t * 0.1, 2.0)) * 1.6, 3.0);
    col += hot * (exp(-r * 9.0) * 0.45 * (0.7 + 0.3 * sin(t * 0.7)) + shafts * exp(-r * 4.0) * 0.12 * smoothstep(0.03, 0.1, r) * smoothstep(0.3, 0.6, c));
    // the heartbeat: a ring of light runs out from the eye across the clouds on every beat
    float ringR = (1.0 - beat) * 0.95;
    col += VeinA.rgb * exp(-pow((r - ringR) / 0.035, 2.0)) * beat * smoothstep(0.35, 0.7, c) * 0.9;
    // lightning: banks flash now and then...
    float cell = floor(a * 4.0) + floor(r * 5.0) * 9.0;
    float tb = floor(t * 6.0);
    float flash = step(0.985, h31(vec3(cell, tb, 3.0))) * smoothstep(0.5, 0.75, c);
    col += hot * flash * (0.5 + 0.5 * lit);
    // ...and forked bolts crawl through them: three slots, each firing for a moment every couple of seconds, at a new place each time
    for (int k = 0; k < 3; k++) {
        float P = 1.6 + 0.7 * float(k);
        float ph = t / P + float(k) * 0.37;
        float on = 1.0 - smoothstep(0.03, 0.07, fract(ph));
        if (on <= 0.0) continue;
        float sd = floor(ph) + float(k) * 17.0;
        float r0 = 0.12 + 0.55 * h31(vec3(sd, 1.0, 2.0)), len = 0.25 + 0.2 * h31(vec3(sd, 3.0, 4.0));
        float a0 = h31(vec3(sd, 5.0, 6.0)) * 6.2832;
        // sideways distance (disc units) from a jagged path running outward along the angle a0, and from a fork off its middle
        float lat = (mod(a - a0 + 3.14159, 6.2832) - 3.14159) * r;
        float jag = (vn3(vec3(r * 60.0, sd, 1.0)) - 0.5) * 0.018 + (vn3(vec3(r * 14.0, sd, 3.0)) - 0.5) * 0.05;
        float inside = step(r0, r) * step(r, r0 + len);
        float d = abs(lat - jag);
        float rb = r0 + 0.4 * len, side = sign(h31(vec3(sd, 8.0, 9.0)) - 0.5);
        float fork = jag + (r - rb) * 0.7 * side + (vn3(vec3(r * 50.0, sd, 5.0)) - 0.5) * 0.015;
        d = min(d, mix(1.0, abs(lat - fork), step(rb, r) * step(r, rb + 0.6 * len)));
        float flick = on * (0.6 + 0.4 * step(0.5, h31(vec3(floor(t * 30.0), sd, 2.0))));
        col += vec3(1.0, 0.85, 0.95) * exp(-d * 900.0) * inside * flick * 1.4;                  // the white-hot bolt
        col += hot * exp(-d * 90.0) * inside * flick * 0.6;                                      // its glow
        col += VeinA.rgb * exp(-d * 14.0) * inside * flick * smoothstep(0.4, 0.8, c) * 0.45;    // the clouds round it lit up
    }
    float alpha = 0.95 * (1.0 - smoothstep(reach - 0.2, reach + 0.01, r));
    fragColor = vec4(col, alpha * fade);
}
