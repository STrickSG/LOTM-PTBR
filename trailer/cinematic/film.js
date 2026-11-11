// Film-look post-processing for gameplay footage (WebGL2, one full-screen pass per frame).
//  1. 180° shutter motion blur: blends the two 60 fps source frames that fall inside one 30 fps output frame
//  2. digital push-in + handheld drift (done in the shader, with a little overscan so edges never show)
//  3. mild sharpening (footage is often scaled) and subtle chromatic aberration toward the corners
//  4. per-shot auto exposure, so a dark church and a sunny field sit together in one cut
//  5. grade: brightness / contrast / saturation from GRADES, soft highlight roll-off, lifted film blacks
//  6. Minecraft fix: pulls down the saturated grass greens, which otherwise scream "video game"
//  7. split toning: grade colour into shadows and mids, warm highlights
// Bloom/halation is added afterwards in 2D (see filmGlow).
let FILM = true; // false = the old CSS-filter treatment (used for before/after comparisons)
const FILM_GL = (() => {
  const cv = document.createElement("canvas"); cv.width = W; cv.height = H;
  const gl = cv.getContext("webgl2", { preserveDrawingBuffer: true, antialias: false, premultipliedAlpha: false });
  if (!gl) return null;
  const vs = `#version 300 es
  void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); }`;
  const fs = `#version 300 es
  precision highp float;
  uniform sampler2D uA, uB; uniform float uMix, uZoom, uExpo, uCon, uSat, uBri, uTintAmt, uGreen, uCA, uSharp, uWarm;
  uniform vec2 uOff, uRes; uniform vec3 uTint;
  out vec4 o;
  const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);
  vec3 src(vec2 uv) { uv = clamp(uv, vec2(0.0), vec2(1.0)); return mix(texture(uA, uv).rgb, texture(uB, uv).rgb, uMix); }
  vec3 rgb2hsv(vec3 c) { vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0); vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g)); vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r)); float d = q.x - min(q.w, q.y); return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + 1e-10)), d / (q.x + 1e-10), q.x); }
  vec3 hsv2rgb(vec3 c) { vec3 p = abs(fract(c.xxx + vec3(1.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0); return c.z * mix(vec3(1.0), clamp(p - 1.0, 0.0, 1.0), c.y); }
  float shoulder(float x) { const float k = 0.78; return x < k ? x : k + (1.0 - k) * (1.0 - exp(-(x - k) / (1.0 - k))); }
  void main() {
    vec2 uv = vec2(gl_FragCoord.x / uRes.x, 1.0 - gl_FragCoord.y / uRes.y);
    vec2 s = 0.5 + (uv - 0.5) / uZoom - uOff / uRes;
    // chromatic aberration (radial, grows toward the corners)
    vec2 d = (s - 0.5) * length(uv - 0.5) * uCA;
    vec3 c = vec3(src(s + d).r, src(s).g, src(s - d).b);
    // sharpen (unsharp mask against the 4 neighbours)
    vec2 px = 1.0 / uRes / uZoom;
    vec3 nb = (src(s + vec2(px.x, 0.0)) + src(s - vec2(px.x, 0.0)) + src(s + vec2(0.0, px.y)) + src(s - vec2(0.0, px.y))) * 0.25;
    c = max(c + (c - nb) * uSharp, 0.0);
    // exposure, brightness, contrast (pivot in the low mids), highlight roll-off
    c *= uExpo * uBri;
    c = (c - 0.38) * uCon + 0.38;
    c = vec3(shoulder(c.r), shoulder(c.g), shoulder(c.b));
    c = max(c, 0.0);
    // saturation, then tame Minecraft greens
    float L = dot(c, LUMA);
    c = mix(vec3(L), c, uSat);
    vec3 h = rgb2hsv(clamp(c, 0.0, 1.0));
    float g = smoothstep(0.17, 0.25, h.x) * (1.0 - smoothstep(0.42, 0.50, h.x)) * smoothstep(0.15, 0.4, h.y);
    h.y *= 1.0 - uGreen * g; h.z *= 1.0 - 0.07 * uGreen * g; h.x += 0.012 * g;
    c = hsv2rgb(h);
    // split toning: grade colour in the shadows and mids, warm highlights
    L = dot(c, LUMA);
    vec3 tn = uTint / max(max(uTint.r, uTint.g), max(uTint.b, 1e-3)); vec3 tc = tn - dot(tn, LUMA);
    float ws = 1.0 - smoothstep(0.05, 0.85, L) * 0.65;
    c += tc * uTintAmt * ws * 0.42;
    vec3 warm = vec3(1.0, 0.86, 0.68); vec3 wc = warm - dot(warm, LUMA);
    c += wc * uWarm * smoothstep(0.45, 1.0, L);
    // lifted, slightly tinted film blacks
    c = mix(0.016 + tc * 0.012 * uTintAmt, vec3(1.0), clamp(c, 0.0, 1.0));
    o = vec4(clamp(c, 0.0, 1.0), 1.0);
  }`;
  const sh = (t, s) => { const x = gl.createShader(t); gl.shaderSource(x, s); gl.compileShader(x); if (!gl.getShaderParameter(x, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(x)); return x; };
  const pr = gl.createProgram(); gl.attachShader(pr, sh(gl.VERTEX_SHADER, vs)); gl.attachShader(pr, sh(gl.FRAGMENT_SHADER, fs)); gl.linkProgram(pr);
  if (!gl.getProgramParameter(pr, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(pr));
  gl.useProgram(pr); gl.bindVertexArray(gl.createVertexArray()); gl.viewport(0, 0, W, H);
  const U = {}; for (const n of ["uA", "uB", "uMix", "uZoom", "uExpo", "uCon", "uSat", "uBri", "uTintAmt", "uGreen", "uCA", "uSharp", "uWarm", "uOff", "uRes", "uTint"]) U[n] = gl.getUniformLocation(pr, n);
  gl.uniform1i(U.uA, 0); gl.uniform1i(U.uB, 1); gl.uniform2f(U.uRes, W, H);
  const TEX = new Map(); // url -> texture (small LRU; consecutive frames reuse their upload)
  function tex(url, img) {
    if (TEX.has(url)) { const t = TEX.get(url); TEX.delete(url); TEX.set(url, t); return t; }
    const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, img);
    TEX.set(url, t); while (TEX.size > 6) { const [k, v] = TEX.entries().next().value; gl.deleteTexture(v); TEX.delete(k); }
    return t;
  }
  return { cv, gl, U, tex };
})();

// grade strings ("contrast(1.14) saturate(0.78) brightness(0.92)") -> numbers
function gradeNums(gr) { const n = k => { const m = new RegExp(k + "\\(([\\d.]+)\\)").exec(gr.f); return m ? +m[1] : 1; }; return { con: n("contrast"), sat: n("saturate"), bri: n("brightness") }; }
function hexRgb(h) { const n = parseInt(h.slice(1), 16); return [((n >> 16) & 255) / 255, ((n >> 8) & 255) / 255, (n & 255) / 255]; }

// per-shot auto exposure, measured once on the clip's middle frame (deterministic across render workers)
const EXPO = {};
const DARK_GRADES = new Set(["night", "candle", "bloodmoon", "crimson", "forsaken", "sickly", "violet"]);
const EXPO_TARGET = { night: 0.16 }; // darkness shots should stay dark
async function measureExposure(s) {
  const m = MANIFEST[s.id]; if (!m || EXPO[s.id] != null) return;
  const url = `/footage/_frames/${s.id}/${String(Math.ceil(m.count / 2)).padStart(5, "0")}.jpg`;
  const img = await new Promise(r => { const i = new Image(); i.onload = () => r(i); i.onerror = () => r(null); i.src = url; });
  if (!img) { EXPO[s.id] = 1; return; }
  const c = mk(64, 36), x = c.getContext("2d"); x.drawImage(img, 0, 0, 64, 36); const d = x.getImageData(0, 0, 64, 36).data;
  let sum = 0; for (let i = 0; i < d.length; i += 4) sum += (0.2126 * d[i] + 0.7152 * d[i + 1] + 0.0722 * d[i + 2]) / 255;
  const mean = sum / (d.length / 4), target = EXPO_TARGET[s.grade] ?? (DARK_GRADES.has(s.grade) ? 0.24 : 0.36);
  EXPO[s.id] = clamp(Math.pow(target / Math.max(mean, 0.02), 0.4), 0.88, 1.35);
}

function drawFilm(c, imgA, urlA, imgB, urlB, s, z, dx, dy) {
  const F = FILM_GL, gl = F.gl, U = F.U, gr = GRADES[s.grade] || GRADES.neutral, g = gradeNums(gr);
  gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, F.tex(urlA, imgA));
  gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, F.tex(urlB, imgB));
  gl.uniform1f(U.uMix, urlA === urlB ? 0 : 0.5);
  gl.uniform1f(U.uZoom, z * 1.012); gl.uniform2f(U.uOff, dx, dy);
  gl.uniform1f(U.uExpo, EXPO[s.id] ?? 1);
  gl.uniform1f(U.uCon, g.con * 1.06); gl.uniform1f(U.uSat, g.sat * 1.04); gl.uniform1f(U.uBri, g.bri);
  const tint = gr.tint ? hexRgb(gr.tint[0]) : [0.5, 0.6, 0.7]; gl.uniform3f(U.uTint, ...tint); gl.uniform1f(U.uTintAmt, gr.tint ? gr.tint[1] : 0.12);
  gl.uniform1f(U.uGreen, 0.45); gl.uniform1f(U.uCA, 0.006); gl.uniform1f(U.uSharp, 0.45); gl.uniform1f(U.uWarm, DARK_GRADES.has(s.grade) ? 0.04 : 0.08);
  gl.drawArrays(gl.TRIANGLES, 0, 3);
  c.drawImage(F.cv, 0, 0);
  filmGlow(c, gr);
}
// bloom + halation: only the bright parts glow (tight + wide), with a warm red fringe like film
const BL2 = mk(160, 90), BL2X = BL2.getContext("2d");
function filmGlow(c, gr) {
  BLX.filter = "brightness(0.85) contrast(3.2) blur(3px)"; BLX.globalCompositeOperation = "source-over"; BLX.clearRect(0, 0, 480, 270); BLX.drawImage(c.canvas, 0, 0, 480, 270); BLX.filter = "none";
  BLX.globalCompositeOperation = "multiply"; BLX.fillStyle = "#ffc9a8"; BLX.fillRect(0, 0, 480, 270); BLX.globalCompositeOperation = "source-over";
  BL2X.filter = "blur(4px)"; BL2X.clearRect(0, 0, 160, 90); BL2X.drawImage(BL, 0, 0, 160, 90); BL2X.filter = "none";
  c.save(); c.globalCompositeOperation = "screen"; c.globalAlpha = 0.2; c.drawImage(BL, 0, 0, W, H); c.globalAlpha = 0.26; c.drawImage(BL2, 0, 0, W, H); c.restore();
}
