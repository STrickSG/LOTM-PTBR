// Bestiary: renders the mod's own mob models (parsed by mobs.js into mobs.json) in WebGL2, in three tableaus.
// Each mob is built from its real cubes + texture with Minecraft's box-UV layout; parts get a little procedural
// idle motion (wings flap, arms sway, heads turn) so the shot doesn't look like a static screenshot.
let MOBS = {};
const MOB_SCALE = { six_winged_gargoyle: 1.1, spirit_bizarro_bane: 2, spirit_blue_wizard: 4, spirit_translucent_wizard: 2.5, spirit_bane: 2.5, abscessed_hand: 1.5, grim_reaper: 1.5, headless_bride: 1.25, stone_golem: 1.25 };
const MOB_FLOAT = { asmann: 1.1, knowledge_demon: 1.3, monster_bird: 1.6, fire_raven: 1.3, spirit_ghost: 0.5, spirit_bubbles: 0.7, spirit_dervish: 0.5, spirit_malmouth: 0.8, spirit_blue_wizard: 0.3, spirit_translucent_wizard: 0.3 };
const MOB_ALPHA = { spirit_translucent_wizard: 0.55, spirit_ghost: 0.8 };
const TABLEAUS = [
  { label: ["CREATURES", "of the Forsaken Land"], fog: [0.09, 0.1, 0.13], key: [1.0, 0.95, 0.9], rim: [0.55, 0.65, 0.85], bg: ["#07080b", "#1a1e26"], mote: "#b8c4d8",
    mobs: ["six_winged_gargoyle", "swamp_giant", "black_hunting_giant_lizard", "deep_sea_naga", "storm_remnant", "shadow_lurker", "degenerated_beast", "ancient_wraith", "degenerate"] },
  { label: ["MONSTERS", "of myth and legend"], fog: [0.12, 0.06, 0.05], key: [1.0, 0.85, 0.7], rim: [1.0, 0.45, 0.2], bg: ["#090404", "#2a0f08"], mote: "#ff8a4a",
    mobs: ["stone_golem", "grim_reaper", "knowledge_demon", "headless_bride", "asmann", "monster_bird", "murloc", "fire_raven", "rabbit_of_knowledge"] },
  { label: ["SPIRITS", "of the Spirit World"], fog: [0.08, 0.05, 0.14], key: [0.9, 0.9, 1.0], rim: [0.7, 0.45, 1.0], bg: ["#06040c", "#1d1236"], mote: "#c9a8ff",
    mobs: ["spirit_bizarro_bane", "spirit_bane", "spirit_blue_wizard", "spirit_translucent_wizard", "spirit_malmouth", "spirit_ghost", "abscessed_hand", "spirit_dervish", "spirit_bubbles"] },
];
// slots, biggest mob first: [x, z] in blocks (camera looks toward +z)
const SLOTS = [[0, 2.8], [-2.3, 2.0], [2.3, 2.0], [-4.1, 1.0], [4.1, 1.0], [-1.25, -0.2], [1.25, -0.2], [-4.6, -1.0], [4.6, -1.0]];

// ---------------- tiny mat4 helpers (column-major)
const M4 = {
  id: () => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1],
  mul(a, b) { const o = new Array(16); for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++) { let s = 0; for (let k = 0; k < 4; k++) s += a[k * 4 + r] * b[c * 4 + k]; o[c * 4 + r] = s; } return o; },
  t: (x, y, z) => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, x, y, z, 1],
  s: (x, y, z) => [x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0, 0, 0, 0, 1],
  rx: a => { const c = Math.cos(a), s = Math.sin(a); return [1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0, 0, 0, 0, 1]; },
  ry: a => { const c = Math.cos(a), s = Math.sin(a); return [c, 0, -s, 0, 0, 1, 0, 0, s, 0, c, 0, 0, 0, 0, 1]; },
  rz: a => { const c = Math.cos(a), s = Math.sin(a); return [c, s, 0, 0, -s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]; },
  tp: (m, x, y, z) => [m[0] * x + m[4] * y + m[8] * z + m[12], m[1] * x + m[5] * y + m[9] * z + m[13], m[2] * x + m[6] * y + m[10] * z + m[14]],
  persp(fov, asp, n, f) { const t = 1 / Math.tan(fov / 2); return [t / asp, 0, 0, 0, 0, t, 0, 0, 0, 0, (f + n) / (n - f), -1, 0, 0, 2 * f * n / (n - f), 0]; },
  look(e, c, u) {
    const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]], nrm = a => { const l = Math.hypot(...a); return a.map(v => v / l); }, cr = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]], dt = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    const z = nrm(sub(e, c)), x = nrm(cr(u, z)), y = cr(z, x);
    return [x[0], y[0], z[0], 0, x[1], y[1], z[1], 0, x[2], y[2], z[2], 0, -dt(x, e), -dt(y, e), -dt(z, e), 1];
  },
};

// procedural idle motion per part name
function partAnim(name, t, ph) {
  const n = name.toLowerCase(); let x = 0, y = 0, z = 0;
  if (/wing/.test(n)) z = (/left/.test(n) ? -1 : 1) * 0.22 * Math.sin(t * 5 + ph);
  else if (/arm|claw|hand/.test(n)) x = 0.12 * Math.sin(t * 1.6 + ph + (/left/.test(n) ? Math.PI : 0));
  else if (/head/.test(n)) y = 0.18 * Math.sin(t * 0.8 + ph);
  else if (/tail|tentacle|tendril/.test(n)) y = 0.25 * Math.sin(t * 2 + ph);
  return [x, y, z];
}
// Minecraft ModelPart.Cube: 8 corners + 6 box-UV faces (same vertex order and UV rules as the game)
function cubeQuads(cb, tw, th) {
  let [x0, y0, z0] = cb.o, [w, h, d] = cb.s, g = cb.inflate || 0;
  let minX = x0 - g, minY = y0 - g, minZ = z0 - g, maxX = x0 + w + g, maxY = y0 + h + g, maxZ = z0 + d + g;
  if (cb.mirror) [minX, maxX] = [maxX, minX];
  const v7 = [minX, minY, minZ], v = [maxX, minY, minZ], v1 = [maxX, maxY, minZ], v2 = [minX, maxY, minZ], v3 = [minX, minY, maxZ], v4 = [maxX, minY, maxZ], v5 = [maxX, maxY, maxZ], v6 = [minX, maxY, maxZ];
  const [u, vv] = cb.uv; const f4 = u, f5 = u + d, f6 = u + d + w, f7 = u + d + w + w, f8 = u + d + w + d, f9 = u + d + w + d + w, f10 = vv, f11 = vv + d, f12 = vv + d + h;
  const P = (vs, u1, v1_, u2, v2_) => { let q = [[vs[0], u2, v1_], [vs[1], u1, v1_], [vs[2], u1, v2_], [vs[3], u2, v2_]].map(([p, a, b]) => [p, a / tw, b / th]); if (cb.mirror) q.reverse(); return q; };
  return [P([v4, v3, v7, v], f5, f10, f6, f11), P([v1, v2, v6, v5], f6, f11, f7, f10), P([v7, v3, v6, v2], f4, f11, f5, f12), P([v, v7, v2, v1], f5, f11, f6, f12), P([v4, v, v1, v5], f6, f11, f8, f12), P([v3, v4, v5, v6], f8, f11, f9, f12)];
}
// world-space triangles for one mob: [x,y,z,u,v,nx,ny,nz] per vertex, model space flipped like the game (scale -1,-1,1)
function mobTris(m, t, ph) {
  const out = []; const mats = {};
  const get = name => {
    if (mats[name]) return mats[name]; const p = m.parts[name];
    const a = partAnim(p.name || name, t, ph);
    const local = M4.mul(M4.t(...p.p), M4.mul(M4.rz(p.r[2] + a[2]), M4.mul(M4.ry(p.r[1] + a[1]), M4.rx(p.r[0] + a[0]))));
    return mats[name] = p.parent ? M4.mul(get(p.parent), local) : local;
  };
  for (const name of Object.keys(m.parts)) {
    const p = m.parts[name]; if (!p.cubes.length) continue; const mt = get(name);
    for (const cb of p.cubes) for (const q of cubeQuads(cb, m.tw, m.th)) {
      const w = q.map(([pp, a, b]) => { const r = M4.tp(mt, pp[0], pp[1], pp[2]); return [-r[0], -r[1], r[2], a, b]; });
      const e1 = [w[1][0] - w[0][0], w[1][1] - w[0][1], w[1][2] - w[0][2]], e2 = [w[2][0] - w[0][0], w[2][1] - w[0][1], w[2][2] - w[0][2]];
      let n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]]; const l = Math.hypot(...n) || 1; n = n.map(x => x / l);
      for (const i of [0, 1, 2, 0, 2, 3]) out.push(...w[i], ...n);
    }
  }
  return out;
}
const BEST = { ready: false };
async function bestiaryInit() {
  MOBS = await (await fetch("/mobs.json")).json();
  const cv = document.createElement("canvas"); cv.width = W; cv.height = H;
  const gl = cv.getContext("webgl2", { preserveDrawingBuffer: true, premultipliedAlpha: true, antialias: true, alpha: true });
  const vs = `#version 300 es
  in vec3 aP; in vec2 aT; in vec3 aN; uniform mat4 uPV; out vec2 vT; out vec3 vN; out float vD;
  void main() { gl_Position = uPV * vec4(aP, 1.0); vT = aT; vN = aN; vD = gl_Position.w; }`;
  const fs = `#version 300 es
  precision highp float; in vec2 vT; in vec3 vN; in float vD; out vec4 o;
  uniform sampler2D uTex, uGlow; uniform float uHasGlow, uAlpha, uFogN, uFogF; uniform vec3 uFog, uKey, uRim;
  void main() {
    vec4 c = texture(uTex, vT); if (c.a < 0.1) discard;
    vec3 n = normalize(gl_FrontFacing ? vN : -vN);
    float key = max(dot(n, normalize(vec3(-0.4, 0.9, -0.5))), 0.0);
    float rim = pow(max(dot(n, normalize(vec3(0.8, 0.35, 0.6))), 0.0), 1.5) + pow(max(dot(n, normalize(vec3(-0.9, 0.2, 0.5))), 0.0), 1.5) * 0.6;
    vec3 col = c.rgb * (0.22 + 0.78 * key * uKey + rim * uRim * 0.9);
    if (uHasGlow > 0.5) { vec4 g = texture(uGlow, vT); col += g.rgb * g.a * 0.9; }
    float f = smoothstep(uFogN, uFogF, vD); col = mix(col, uFog, f * 0.85);
    float a = c.a * uAlpha; o = vec4(col * a, a);
  }`;
  const sh = (ty, s) => { const x = gl.createShader(ty); gl.shaderSource(x, s); gl.compileShader(x); if (!gl.getShaderParameter(x, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(x)); return x; };
  const pr = gl.createProgram(); gl.attachShader(pr, sh(gl.VERTEX_SHADER, vs)); gl.attachShader(pr, sh(gl.FRAGMENT_SHADER, fs)); gl.linkProgram(pr); gl.useProgram(pr);
  const U = {}; for (const n of ["uPV", "uTex", "uGlow", "uHasGlow", "uAlpha", "uFogN", "uFogF", "uFog", "uKey", "uRim"]) U[n] = gl.getUniformLocation(pr, n);
  gl.uniform1i(U.uTex, 0); gl.uniform1i(U.uGlow, 1);
  const buf = gl.createBuffer(), vao = gl.createVertexArray(); gl.bindVertexArray(vao); gl.bindBuffer(gl.ARRAY_BUFFER, buf);
  const A = n => gl.getAttribLocation(pr, n);
  gl.enableVertexAttribArray(A("aP")); gl.vertexAttribPointer(A("aP"), 3, gl.FLOAT, false, 32, 0);
  gl.enableVertexAttribArray(A("aT")); gl.vertexAttribPointer(A("aT"), 2, gl.FLOAT, false, 32, 12);
  gl.enableVertexAttribArray(A("aN")); gl.vertexAttribPointer(A("aN"), 3, gl.FLOAT, false, 32, 20);
  const texOf = img => { const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE); gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, img); return t; };
  const loadImg = p => new Promise(r => { const i = new Image(); i.onload = () => r(i); i.onerror = () => r(null); i.src = "/tex/" + p; });
  const blank = texOf(Object.assign(mk(1, 1)));
  for (const [id, m] of Object.entries(MOBS)) {
    const img = m.tex && await loadImg(m.tex); const gimg = m.glow && await loadImg(m.glow);
    m.texGL = img ? texOf(img) : blank; m.glowGL = gimg ? texOf(gimg) : null;
    // rest-pose bounds -> scale to a display height, feet on the ground
    const tris = mobTris(m, 0, 0); let lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9];
    for (let i = 0; i < tris.length; i += 8) for (let k = 0; k < 3; k++) { lo[k] = Math.min(lo[k], tris[i + k]); hi[k] = Math.max(hi[k], tris[i + k]); }
    const natural = (hi[1] - lo[1]) * (MOB_SCALE[id] || 1) / 16;
    m.disp = clamp(natural, 1.1, 3.3); m.k = m.disp / (hi[1] - lo[1]); m.lo = lo; m.cx = (lo[0] + hi[0]) / 2; m.cz = (lo[2] + hi[2]) / 2;
  }
  Object.assign(BEST, { cv, gl, U, buf, ready: true });
}
// one tableau: 9 mobs on slots, biggest at the back centre; camera pushes in and drifts sideways
function drawTableau(c, lt, len, T) {
  const B = BEST, gl = B.gl, U = B.U; if (!B.ready) return;
  gl.viewport(0, 0, W, H); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
  gl.enable(gl.DEPTH_TEST); gl.enable(gl.BLEND); gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA); gl.disable(gl.CULL_FACE);
  const p = lt / len, side = T.side || 1;
  const eye = [side * lerp(-1.3, 1.0, eInOut(p)), lerp(2.0, 1.6, p), lerp(-10.2, -8.6, eOut3(p))];
  const PV = M4.mul(M4.persp(34 * Math.PI / 180, W / H, 0.1, 100), M4.look(eye, [0, 1.45, 1.2], [0, 1, 0]));
  gl.uniformMatrix4fv(U.uPV, false, PV); gl.uniform3f(U.uFog, ...T.fog); gl.uniform3f(U.uKey, ...T.key); gl.uniform3f(U.uRim, ...T.rim); gl.uniform1f(U.uFogN, 9); gl.uniform1f(U.uFogF, 24);
  const ids = T.mobs.filter(id => MOBS[id]).sort((a, b) => MOBS[b].disp - MOBS[a].disp);
  ids.forEach((id, i) => {
    const m = MOBS[id], [sx, sz] = SLOTS[i], ph = i * 1.7 + T.mobs.length;
    const tris = mobTris(m, lt + i, ph); const k = m.k, yaw = Math.atan2(-sx, 12) * 0.8 + 0.25 * Math.sin(lt * 0.5 + ph), cy = Math.cos(yaw), sy = Math.sin(yaw);
    const fl = (MOB_FLOAT[id] || 0) + (MOB_FLOAT[id] ? 0.12 * Math.sin(lt * 2 + ph) : 0);
    const arr = new Float32Array(tris.length);
    for (let j = 0; j < tris.length; j += 8) {
      const x = (tris[j] - m.cx) * k, y = (tris[j + 1] - m.lo[1]) * k, z = (tris[j + 2] - m.cz) * k, nx = tris[j + 5], nz = tris[j + 7];
      arr[j] = x * cy + z * sy + sx; arr[j + 1] = y + fl; arr[j + 2] = -x * sy + z * cy + sz; arr[j + 3] = tris[j + 3]; arr[j + 4] = tris[j + 4];
      arr[j + 5] = nx * cy + nz * sy; arr[j + 6] = tris[j + 6]; arr[j + 7] = -nx * sy + nz * cy;
    }
    gl.bindBuffer(gl.ARRAY_BUFFER, B.buf); gl.bufferData(gl.ARRAY_BUFFER, arr, gl.STREAM_DRAW);
    gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, m.texGL);
    gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, m.glowGL || m.texGL); gl.uniform1f(U.uHasGlow, m.glowGL ? 1 : 0);
    gl.uniform1f(U.uAlpha, MOB_ALPHA[id] || 1);
    gl.drawArrays(gl.TRIANGLES, 0, tris.length / 8);
  });
  c.drawImage(B.cv, 0, 0);
}
function sBestiary(c, lt, t, s) { // 6 beats: three tableaus of 9 mobs, cut on the beat
  const per = bt(2), i = Math.min(2, Math.floor(lt / per)), T = { ...TABLEAUS[i], side: i % 2 ? -1 : 1 }, l = lt - i * per;
  const g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, T.bg[0]); g.addColorStop(0.62, T.bg[1]); g.addColorStop(1, T.bg[0]); c.fillStyle = g; c.fillRect(0, 0, W, H);
  radial(c, W / 2 + 120, 430, 900, rgbaC(T.mote, 1), 0.16);
  tinted(c, CLOUD.white, T.mote, im => tile(c, im, 4, l * 30 + i * 400, i * 120, 0.18, "lighter"));
  drawTableau(c, l, per, T);
  // ground fog in front of their feet
  tinted(c, CLOUD.white, T.mote, im => band(c, im, 3.2, l * 40 + i * 300, 30, 0.22, "lighter", H - 470, H - 160));
  motes(c, l + i * 5, 21 + i, 40, T.mote, { vy: -18, size: [1, 3], a: 0.6 });
  // label (lower left), pops on each cut
  const a = ss(l / 0.18) * ss((per - l) / 0.12), x = 150 + 14 * eOut3(l / 0.5);
  txt(c, T.label[0], x, H - BAR - 168, { align: "left", size: 26, weight: 600, spacing: 16, color: T.mote, alpha: a });
  txt(c, T.label[1].toUpperCase(), x, H - BAR - 104, { align: "left", size: 64, weight: 700, spacing: 5, color: "#ffffff", alpha: a, glow: 26, glowColor: "rgba(0,0,0,0.85)" });
}
SCENES.bestiary = sBestiary;
