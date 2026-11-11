// ===================== core =====================
const W = 1920, H = 1080;
const C = document.getElementById("c"), X = C.getContext("2d");
const mk = (w, h) => { const c = document.createElement("canvas"); c.width = w; c.height = h; return c; };
const L = mk(W, H), LX = L.getContext("2d");
const T = mk(W, H), TX = T.getContext("2d");
const clamp = (v, a = 0, b = 1) => Math.max(a, Math.min(b, v));
const lerp = (a, b, t) => a + (b - a) * t;
const ss = t => { t = clamp(t); return t * t * (3 - 2 * t); };
const eOut3 = t => 1 - Math.pow(1 - clamp(t), 3);
const eIn3 = t => Math.pow(clamp(t), 3);
const eIn2 = t => Math.pow(clamp(t), 2);
const eOutExpo = t => { t = clamp(t); return t >= 1 ? 1 : 1 - Math.pow(2, -10 * t); };
const eInOut = t => { t = clamp(t); return t < .5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2; };
const eOutBack = t => { t = clamp(t); const c1 = 1.70158, c3 = c1 + 1; return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2); };
function R(seed) { let a = seed >>> 0; return () => { a |= 0; a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; }
const hash = n => R(Math.floor(n) * 9973 + 17)();
function win(t, a, b, fi = .5, fo = .5) { if (t < a || t > b) return 0; return ss(Math.min(fi > 0 ? (t - a) / fi : 1, fo > 0 ? (b - t) / fo : 1, 1)); }

// ===================== assets =====================
const IMG = {}; let LIST = null; let POTIONS = [], ABILITIES = [], CHARS = [];
function load(key, src) {
  return new Promise(r => { const i = new Image(); i.onload = () => { IMG[key] = i; r(); }; i.onerror = () => { console.warn("missing", src); r(); }; i.src = "/tex/" + src; });
}
function rgbOf(c) { const x = mk(1, 1).getContext("2d"); x.fillStyle = c; x.fillRect(0, 0, 1, 1); const d = x.getImageData(0, 0, 1, 1).data; return [d[0], d[1], d[2]]; }
function rgba(c, a) { const [r, g, b] = rgbOf(c); return `rgba(${r},${g},${b},${a})`; }
const RGBA_CACHE = new Map();
function rgbaC(c, a) { let v = RGBA_CACHE.get(c); if (!v) { v = rgbOf(c); RGBA_CACHE.set(c, v); } return `rgba(${v[0]},${v[1]},${v[2]},${a})`; }

// luminance -> alpha texture of a colour (lets cloud textures occlude)
function alphaTex(img, color, gamma = 1) {
  const c = mk(img.width, img.height), x = c.getContext("2d"); x.drawImage(img, 0, 0);
  const d = x.getImageData(0, 0, c.width, c.height), p = d.data; const [r, g, b] = rgbOf(color);
  for (let i = 0; i < p.length; i += 4) { const l = (p[i] * .3 + p[i + 1] * .59 + p[i + 2] * .11) / 255; p[i] = r; p[i + 1] = g; p[i + 2] = b; p[i + 3] = Math.pow(l, gamma) * 255 * (p[i + 3] / 255); }
  x.putImageData(d, 0, 0); return c;
}
function blurred(img, size, px) {
  const c = mk(size, size), x = c.getContext("2d"); x.filter = `blur(${px}px)`; x.drawImage(img, px, px, size - 2 * px, size - 2 * px); return c;
}
function avgColor(img) {
  const c = mk(img.width, img.height), x = c.getContext("2d"); x.drawImage(img, 0, 0); const p = x.getImageData(0, 0, c.width, c.height).data;
  let r = 0, g = 0, b = 0, n = 0; for (let i = 0; i < p.length; i += 4) if (p[i + 3] > 128) { const s = Math.max(p[i], p[i + 1], p[i + 2]) - Math.min(p[i], p[i + 1], p[i + 2]); const w = 1 + s; r += p[i] * w; g += p[i + 1] * w; b += p[i + 2] * w; n += w; }
  return n ? `rgb(${r / n | 0},${g / n | 0},${b / n | 0})` : "#fff";
}
const DOT = (() => { const c = mk(128, 128), x = c.getContext("2d"); const g = x.createRadialGradient(64, 64, 0, 64, 64, 64); g.addColorStop(0, "rgba(255,255,255,1)"); g.addColorStop(.25, "rgba(255,255,255,.55)"); g.addColorStop(1, "rgba(255,255,255,0)"); x.fillStyle = g; x.fillRect(0, 0, 128, 128); return c; })();
const DOTS = new Map();
function dotOf(color) { let d = DOTS.get(color); if (d) return d; d = mk(128, 128); const x = d.getContext("2d"); x.drawImage(DOT, 0, 0); x.globalCompositeOperation = "source-in"; x.fillStyle = color; x.fillRect(0, 0, 128, 128); DOTS.set(color, d); return d; }
function glowDot(c, x, y, r, color, a = 1) { if (a <= 0 || r <= 0) return; c.globalAlpha = a; c.drawImage(dotOf(color), x - r, y - r, 2 * r, 2 * r); }

const GRAIN = []; const VIG = mk(W, H);
const EMB = {}, EMB_BLUR = {}, CLOUD = {}, SKY = {};

// ===================== drawing helpers =====================
function setFont(c, o) { c.font = `${o.italic ? "italic " : ""}${o.weight || 600} ${o.size}px "${o.font || "Cinzel"}"`; c.letterSpacing = (o.spacing || 0) + "px"; }
function fitSize(c, s, o, maxW) { setFont(c, o); const w = c.measureText(s).width; return w > maxW ? o.size * maxW / w : o.size; }
function txt(c, s, x, y, o) {
  c.save(); setFont(c, o); c.textAlign = o.align || "center"; c.textBaseline = "middle"; c.globalAlpha = clamp(o.alpha ?? 1);
  if (o.glow) { c.shadowColor = o.glowColor || o.color; c.shadowBlur = o.glow; }
  c.fillStyle = o.fill || o.color || "#fff";
  const dx = (o.align || "center") === "center" ? (o.spacing || 0) / 2 : 0;
  c.fillText(s, x + dx, y); if (o.double) c.fillText(s, x + dx, y);
  c.restore();
}
// cinematic per-letter reveal
function reveal(c, s, x, y, t, t0, t1, o) {
  if (t < t0 || t > t1) return;
  const st = o.stagger ?? 0.03, fi = o.fi ?? 0.5, fo = o.fo ?? 0.5;
  const out = fo > 0 ? ss((t1 - t) / fo) : 1;
  c.save(); const sp = (o.spacing || 0) + (o.drift || 0) * (t - t0);
  setFont(c, { ...o, spacing: sp }); c.textBaseline = "middle"; c.textAlign = "left";
  const w = c.measureText(s).width - sp;
  const x0 = o.align === "left" ? x : o.align === "right" ? x - w : x - w / 2;
  if (o.glow) { c.shadowColor = o.glowColor || o.color; c.shadowBlur = o.glow; }
  c.fillStyle = o.fill || o.color || "#fff";
  for (let i = 0; i < s.length; i++) {
    const a = ss((t - t0 - i * st) / fi) * out * (o.alpha ?? 1); if (a <= 0.003) continue;
    const cx = x0 + c.measureText(s.slice(0, i)).width; c.globalAlpha = a;
    c.fillText(s[i], cx, y + (1 - a) * (o.rise ?? 12));
  }
  c.restore();
}
function tile(c, img, scale, ox, oy, alpha = 1, comp = "source-over", region = [0, 0, W, H]) {
  const w = img.width * scale, h = img.height * scale; ox = ((ox % w) + w) % w; oy = ((oy % h) + h) % h;
  c.save(); c.globalAlpha = alpha; c.globalCompositeOperation = comp;
  const [rx, ry, rw, rh] = region; c.beginPath(); c.rect(rx, ry, rw, rh); c.clip();
  for (let x = rx - ox; x < rx + rw; x += w) for (let y = ry - oy; y < ry + rh; y += h) c.drawImage(img, x, y, w + 1, h + 1);
  c.restore();
}
// cloud band with soft top edge: full alpha below yFull, fading to 0 at yTop
const BAND = mk(W, H), BX = BAND.getContext("2d");
function band(c, img, scale, ox, oy, alpha, comp, yTop, yFull) {
  BX.globalCompositeOperation = "source-over"; BX.globalAlpha = 1; BX.clearRect(0, 0, W, H);
  tile(BX, img, scale, ox, oy, 1, "source-over");
  BX.globalCompositeOperation = "destination-in"; const g = BX.createLinearGradient(0, yTop, 0, yFull); g.addColorStop(0, "rgba(0,0,0,0)"); g.addColorStop(1, "rgba(0,0,0,1)"); BX.fillStyle = g; BX.fillRect(0, 0, W, H);
  BX.globalCompositeOperation = "source-over";
  c.save(); c.globalAlpha = alpha; c.globalCompositeOperation = comp; c.drawImage(BAND, 0, 0); c.restore();
}
function tinted(c, img, color, draw) { // draw coloured version of img via temp canvas
  const t = TINT; const tx = t.getContext("2d"); tx.globalCompositeOperation = "source-over"; tx.clearRect(0, 0, t.width, t.height);
  tx.drawImage(img, 0, 0, t.width, t.height); tx.globalCompositeOperation = "source-in"; tx.fillStyle = color; tx.fillRect(0, 0, t.width, t.height);
  draw(t);
}
const TINT = mk(512, 512);
function emblem(c, id, x, y, size, a = 1, glow = 0.7) {
  if (a <= 0) return;
  c.save(); c.globalCompositeOperation = "lighter";
  if (glow > 0) { c.globalAlpha = a * glow; const g = size * 1.35; c.drawImage(EMB_BLUR[id], x - g / 2, y - g / 2, g, g); }
  c.globalCompositeOperation = "screen"; c.globalAlpha = a; c.drawImage(EMB[id], x - size / 2, y - size / 2, size, size);
  c.restore();
}
function pix(c, img, x, y, w, h, a = 1, rot = 0) {
  if (!img || a <= 0) return; c.save(); c.imageSmoothingEnabled = false; c.globalAlpha = a; c.translate(x, y); if (rot) c.rotate(rot); c.drawImage(img, -w / 2, -h / 2, w, h); c.restore();
}
function rays(c, x, y, n, len, color, a, rot, width = 0.06) {
  c.save(); c.globalCompositeOperation = "lighter"; c.translate(x, y); c.rotate(rot);
  const g = c.createRadialGradient(0, 0, 0, 0, 0, len); g.addColorStop(0, rgbaC(color, a)); g.addColorStop(1, rgbaC(color, 0)); c.fillStyle = g;
  for (let i = 0; i < n; i++) { const ang = i / n * Math.PI * 2 + Math.sin(i * 12.9) * 0.2; const w = width * (0.6 + 0.8 * hash(i + 3)); c.beginPath(); c.moveTo(0, 0); c.lineTo(Math.cos(ang - w) * len, Math.sin(ang - w) * len); c.lineTo(Math.cos(ang + w) * len, Math.sin(ang + w) * len); c.fill(); }
  c.restore();
}
function radial(c, x, y, r, color, a, comp = "lighter") {
  c.save(); c.globalCompositeOperation = comp; const g = c.createRadialGradient(x, y, 0, x, y, r); g.addColorStop(0, rgbaC(color, a)); g.addColorStop(1, rgbaC(color, 0)); c.fillStyle = g; c.fillRect(x - r, y - r, 2 * r, 2 * r); c.restore();
}
function cover(c, img, zoom, a = 1, cx = 0.5, cy = 0.5) {
  const s = Math.max(W / img.width, H / img.height) * zoom; const w = img.width * s, h = img.height * s;
  c.save(); c.globalAlpha = a; c.drawImage(img, W / 2 - w * cx, H / 2 - h * cy, w, h); c.restore();
}
const STARS = (() => { const r = R(7); return Array.from({ length: 600 }, () => ({ x: r() * W, y: r() * H, s: Math.pow(r(), 3) * 2.2 + 0.4, ph: r() * 6.28, f: 0.5 + r() * 2, hue: r() })); })();
function stars(c, t, a, dx = 0, dy = 0, tint = null) {
  if (a <= 0) return; c.save(); c.globalCompositeOperation = "lighter";
  for (const s of STARS) {
    const x = ((s.x + dx * s.s) % W + W) % W, y = ((s.y + dy * s.s) % H + H) % H;
    const tw = 0.55 + 0.45 * Math.sin(t * s.f + s.ph); const al = a * tw * Math.min(1, s.s / 1.5);
    if (s.s > 1.8) glowDot(c, x, y, s.s * 4, tint || (s.hue > .7 ? "#ffd9c0" : "#cfe0ff"), al * 0.8);
    c.globalAlpha = al; c.fillStyle = "#fff"; c.fillRect(x, y, s.s * 0.8, s.s * 0.8);
  }
  c.restore();
}
function motes(c, t, seed, n, color, opts = {}) {
  const r = R(seed); const { x0 = 0, y0 = 0, w = W, h = H, vy = -40, vx = 0, size = [2, 7], a = 1, wob = 20, life = 0 } = opts;
  c.save(); c.globalCompositeOperation = "lighter";
  for (let i = 0; i < n; i++) {
    const px = r(), py = r(), sz = lerp(size[0], size[1], Math.pow(r(), 2)), sp = 0.5 + r(), ph = r() * 6.28;
    let x = x0 + ((px * w + vx * sp * t + Math.sin(t * 0.8 + ph) * wob) % w + w) % w;
    let y = y0 + ((py * h + vy * sp * t) % h + h) % h;
    const tw = 0.6 + 0.4 * Math.sin(t * 2 + ph * 3);
    glowDot(c, x, y, sz * 3, color, a * tw * 0.9);
  }
  c.restore();
}
let WALL;
function buildWall() {
  const cols = 24, rows = 30, cell = 96; WALL = mk(cols * cell, rows * cell); const x = WALL.getContext("2d"); x.imageSmoothingEnabled = false;
  const r = R(5); const order = ABILITIES.slice().sort(() => r() - .5);
  for (let j = 0; j < rows; j++) for (let i = 0; i < cols; i++) {
    const f = order[(j * cols + i) % order.length]; const img = IMG[f];
    x.fillStyle = "#0e0b16"; x.fillRect(i * cell + 4, j * cell + 4, cell - 8, cell - 8);
    x.strokeStyle = "rgba(180,150,255,0.18)"; x.lineWidth = 2; x.strokeRect(i * cell + 5, j * cell + 5, cell - 10, cell - 10);
    x.drawImage(img, i * cell + 12, j * cell + 12, cell - 24, cell - 24);
  }
}
function glitch(c, t, amount) {
  if (amount <= 0) return;
  TX.globalCompositeOperation = "copy"; TX.drawImage(c.canvas, 0, 0); TX.globalCompositeOperation = "source-over";
  const r = R(Math.floor(t * 30) * 31 + 7); const n = Math.floor(6 + amount * 14);
  for (let i = 0; i < n; i++) { const y = r() * H, h = 6 + r() * 60 * amount, dx = (r() - .5) * 120 * amount; c.drawImage(T, 0, y, W, h, dx, y, W, h); }
}
function goldGrad(c, y0, y1) { const g = c.createLinearGradient(0, y0, 0, y1); g.addColorStop(0, "#fff8dc"); g.addColorStop(0.45, "#f1cf7a"); g.addColorStop(1, "#b07a2a"); return g; }

// ===================================================================================
//  LOTMCraft cinematic trailer — generated scenes + in-game footage compositor
// ===================================================================================
const BAR = 104;                       // letterbox bar height (2.2:1)
const BL = mk(480, 270), BLX = BL.getContext("2d");
let MANIFEST = {}; const FRAMES = new Map();
let SKYLINE, SKYLINE_FAR, WINDOWS = [];

async function loadAll() {
  LIST = await (await fetch("/list")).json();
  MANIFEST = await (await fetch("/manifest")).json();
  const jobs = [];
  for (const id of PW_ORDER) jobs.push(load("em_" + id, `gui/icons/${id}_icon.png`));
  const env = { ether: "environment/spirit_ether.png", storm: "environment/forsaken_storm_clouds.png", fogwall: "environment/fog_wall.png", titlebg: "gui/title/background.png", lose: "gui/loosing_control_overlay.png", seer: "item/seer_potion.png", moon: "environment/crimson_moon.png" };
  for (const [k, v] of Object.entries(env)) jobs.push(load(k, v));
  CHARS = LIST.item.filter(f => /beyonder_characteristic_[a-z_]+\.png$/.test(f));
  ABILITIES = LIST.abilities.filter(f => !/flight|_e\.png/.test(f));
  for (const f of CHARS) jobs.push(load(f, f));
  for (const f of ABILITIES) jobs.push(load(f, f));
  await Promise.all(jobs);
  ABILITIES = ABILITIES.filter(f => IMG[f]); CHARS = CHARS.filter(f => IMG[f]);
  for (const id of PW_ORDER) { EMB[id] = IMG["em_" + id]; EMB_BLUR[id] = blurred(EMB[id], 360, 26); }
  CLOUD.white = alphaTex(IMG.storm, "#ffffff", 1.2);
  CLOUD.gray = alphaTex(IMG.storm, "#9aa0ab", 1.0);
  CLOUD.dark = alphaTex(IMG.storm, "#06070a", 0.8);
  CLOUD.red = alphaTex(IMG.storm, "#ff3b22", 1.6);
  CLOUD.fog = alphaTex(IMG.fogwall, "#ffffff", 1.0);
  CLOUD.ether = alphaTex(IMG.ether, "#ffffff", 1.0);
  for (let i = 0; i < 6; i++) { const g = mk(W / 2, H / 2), x = g.getContext("2d"), d = x.createImageData(W / 2, H / 2), r = R(99 + i); for (let k = 0; k < d.data.length; k += 4) { const v = 128 + (r() - .5) * 255; d.data[k] = d.data[k + 1] = d.data[k + 2] = v; d.data[k + 3] = 255; } x.putImageData(d, 0, 0); GRAIN.push(g); }
  { const x = VIG.getContext("2d"); const g = x.createRadialGradient(W / 2, H / 2, H * 0.35, W / 2, H / 2, H * 1.05); g.addColorStop(0, "rgba(0,0,0,0)"); g.addColorStop(1, "rgba(0,0,0,0.75)"); x.fillStyle = g; x.fillRect(0, 0, W, H); }
  await document.fonts.load('700 100px "Cinzel"'); await document.fonts.load('900 100px "Cinzel"'); await document.fonts.load('600 100px "Cinzel"'); await document.fonts.load('400 100px "Cinzel"');
  await document.fonts.load('italic 500 100px "Cormorant Garamond"'); await document.fonts.load('500 100px "Cormorant Garamond"'); await document.fonts.load('600 100px "Cormorant Garamond"');
  await document.fonts.ready;
  buildWall(); buildSkyline();
}

// ------------------------------------------------------------------ shared pieces
const ITALIC = { font: "Cormorant Garamond", italic: true, weight: 500 };
function fogSea(c, lt, a = 1, col = null, y0 = 380, y1 = 860) {
  const img = col ? null : CLOUD.gray;
  if (col) tinted(c, CLOUD.white, col, im => band(c, im, 3.4, lt * 26, 40, 0.55 * a, "lighter", y0, y1));
  else band(c, img, 3.4, lt * 26, 40, 0.55 * a, "source-over", y0, y1);
  band(c, CLOUD.gray, 5.2, -lt * 14 + 300, 120, 0.35 * a, "source-over", y0 + 120, y1 + 120);
}
function shockRings(c, x, y, lt, col, n = 3, rx = 1500, ry = 1100) {
  for (let k = 0; k < n; k++) { const p = eOutExpo((lt - k * 0.1) / 1.3); if (p <= 0 || p >= 1) continue; c.save(); c.globalCompositeOperation = "lighter"; c.strokeStyle = rgbaC(k ? col : "#ffffff", (1 - p) * 0.8); c.lineWidth = 14 * (1 - p) + 2; c.beginPath(); c.ellipse(x, y, p * rx, p * ry, 0, 0, 7); c.stroke(); c.restore(); }
}
function burst(c, x, y, lt, seed, n, col, speed = 1) {
  const r = R(seed); c.save(); c.globalCompositeOperation = "lighter";
  for (let i = 0; i < n; i++) { const a = r() * 6.283, v = (300 + r() * 1400) * speed; const d = v * (1 - Math.exp(-lt * 2.2)) / 2.2; glowDot(c, x + Math.cos(a) * d, y + Math.sin(a) * d * 0.75, 3 + r() * 6, r() < .3 ? "#ffffff" : col, Math.max(0, 1 - lt / 2.2)); }
  c.restore();
}
function buildSkyline() { // two silhouette layers of the city + lit windows (cold open)
  const r = R(42), WW = W + 220, Hc = 620;
  const make = (col, hmin, hmax, landmarks, wins) => {
    const c = mk(WW, Hc), x = c.getContext("2d"); x.fillStyle = col;
    let px = -20;
    while (px < WW) {
      const bw = 50 + r() * 120, bh = hmin + r() * (hmax - hmin);
      const top = Hc - bh; x.fillRect(px, top, bw, bh);
      const roof = r();
      if (roof < .4) { x.beginPath(); x.moveTo(px - 4, top); x.lineTo(px + bw / 2, top - 20 - r() * 40); x.lineTo(px + bw + 4, top); x.fill(); }
      else if (roof < .6) { x.fillRect(px + bw * .1, top - 12, bw * .8, 12); }
      const nch = Math.floor(r() * 3); for (let k = 0; k < nch; k++) { const cx = px + 8 + r() * (bw - 20); const ch = 18 + r() * 30; x.fillRect(cx, top - ch, 9, ch); x.fillRect(cx - 2, top - ch, 13, 4); }
      if (wins) for (let wy = top + 14; wy < Hc - 10; wy += 22) for (let wx = px + 8; wx < px + bw - 12; wx += 16) if (r() < 0.16) WINDOWS.push({ x: wx, y: wy - Hc, w: 6, h: 10, ph: r() * 6, f: r() < .15 ? 3 + r() * 5 : 0.3, warm: r() });
      px += bw - 2;
    }
    for (const L of landmarks) L(x);
    return c;
  };
  const clockTower = x => {
    const cx = 520, w = 90, top = Hc - 540; x.fillRect(cx - w / 2, top, w, 540);
    x.fillRect(cx - w / 2 - 12, top + 70, w + 24, 14);
    x.beginPath(); x.moveTo(cx - w / 2 - 6, top); x.lineTo(cx, top - 150); x.lineTo(cx + w / 2 + 6, top); x.fill();
    x.fillRect(cx - 2, top - 200, 4, 60);
  };
  const cathedral = x => {
    for (const [cx, hh] of [[1380, 470], [1500, 470]]) { x.fillRect(cx - 34, Hc - hh, 68, hh); x.beginPath(); x.moveTo(cx - 40, Hc - hh); x.lineTo(cx, Hc - hh - 180); x.lineTo(cx + 40, Hc - hh); x.fill(); x.fillRect(cx - 2, Hc - hh - 215, 4, 40); x.fillRect(cx - 12, Hc - hh - 200, 24, 4); }
    x.fillRect(1340, Hc - 330, 200, 330); x.beginPath(); x.moveTo(1330, Hc - 330); x.lineTo(1440, Hc - 410); x.lineTo(1550, Hc - 330); x.fill();
  };
  const dome = x => { x.beginPath(); x.arc(630, Hc - 250, 70, Math.PI, 0); x.fill(); x.fillRect(555, Hc - 250, 150, 250); };
  SKYLINE_FAR = make("#2a0a0d", 160, 330, [dome], false);
  SKYLINE = make("#050203", 90, 230, [clockTower, cathedral], true);
}
function crows(c, lt, a) { // a small flock crossing in front of the moon
  const r = R(13);
  c.save(); c.fillStyle = "#040102"; c.globalAlpha = a;
  for (let i = 0; i < 11; i++) {
    const t0 = 3.4 + r() * 1.8, sp = 150 + r() * 70, x = 1500 + r() * 260 - (lt - t0) * sp, y = 300 + r() * 230 + Math.sin(lt * 0.9 + i) * 10, s = 9 + r() * 8, fr = 9 + r() * 3;
    if (lt < t0 || x < -60) continue;
    const f = Math.sin(lt * fr + i * 1.7);
    c.beginPath(); c.moveTo(x - s * 1.6, y - s * 0.7 * f); c.quadraticCurveTo(x - s * 0.6, y - s * 0.2 * f - s * 0.2, x, y); c.quadraticCurveTo(x + s * 0.6, y - s * 0.2 * f - s * 0.2, x + s * 1.6, y - s * 0.7 * f);
    c.quadraticCurveTo(x + s * 0.5, y - s * 0.05 * f + s * 0.25, x, y + s * 0.3); c.quadraticCurveTo(x - s * 0.5, y - s * 0.05 * f + s * 0.25, x - s * 1.6, y - s * 0.7 * f); c.fill();
  }
  c.restore();
}

// ------------------------------------------------------------------ generated scenes
function sMoon(c, lt, t) { // S01 cold open: a crimson moon rises over the city (10.67 s)
  const D = bt(16), fin = 1; // fade-in is a black overlay at the end, so the moon never shows through the buildings
  const g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, "#030206"); g.addColorStop(.55, "#0d0408"); g.addColorStop(1, "#200507");
  c.globalAlpha = fin; c.fillStyle = g; c.fillRect(0, 0, W, H); c.globalAlpha = 1;
  const z = 1 + 0.045 * eInOut(lt / D) + 0.07 * eIn3((lt - (D - 1.4)) / 1.4);
  c.save(); c.translate(W / 2, H * 0.5); c.scale(z, z); c.translate(-W / 2, -H * 0.5);
  stars(c, lt, fin * 0.7, -lt * 4, 0, "#ffb0a0");
  const mp = 1 - Math.pow(1 - clamp(lt / (D - 0.4)), 1.7); const my = lerp(1060, 400, mp), ms = 580, mx = W / 2 + 40; const NY = H - 690, FY = H - 730; // moon centre, near/far skyline tops
  const bright = fin * (0.85 + 0.15 * Math.sin(lt * 0.7)) + 0.7 * eIn3((lt - (D - 1.3)) / 1.3);
  radial(c, mx, my, ms * 2.0, "#b3140c", 0.4 * bright);
  radial(c, mx, my, ms * 0.85, "#ff4a2a", 0.25 * bright);
  c.save(); c.globalAlpha = fin; c.beginPath(); c.arc(mx, my, ms * 0.476, 0, Math.PI * 2); c.clip(); c.drawImage(IMG.moon, mx - ms / 2, my - ms / 2, ms, ms); c.restore();
  radial(c, mx, my, ms * 0.6, "#ff6040", 0.18 * bright);
  // clouds crossing the moon
  tile(c, CLOUD.dark, 4.2, lt * 40, 120, 0.85 * fin, "source-over", [0, 0, W, H]);
  tile(c, CLOUD.red, 4.2, lt * 40 + 6, 116, 0.24 * fin, "lighter");
  tile(c, CLOUD.dark, 6.5, -lt * 24 + 400, 300, 0.55 * fin);
  crows(c, lt, fin);
  // far skyline + red haze + near skyline
  c.globalAlpha = fin; c.drawImage(SKYLINE_FAR, -20 - lt * 4, FY);
  { const hz = c.createLinearGradient(0, H - 560, 0, H - 120); hz.addColorStop(0, "rgba(160,20,14,0)"); hz.addColorStop(1, "rgba(160,20,14,0.22)"); c.save(); c.globalCompositeOperation = "lighter"; c.fillStyle = hz; c.fillRect(0, H - 560, W, 440); c.restore(); }
  c.globalAlpha = fin; c.drawImage(SKYLINE, -20 - lt * 8, NY);
  c.save(); c.globalCompositeOperation = "lighter";
  for (const w of WINDOWS) { const fl = w.f > 1 ? 0.6 + 0.4 * Math.sin(lt * w.f + w.ph) : 0.85 + 0.15 * Math.sin(lt * w.f + w.ph); c.globalAlpha = fin * fl * (0.55 + 0.45 * w.warm); c.fillStyle = w.warm > .5 ? "#ffb347" : "#ffd27a"; c.fillRect(w.x - 20 - lt * 8, NY + 620 + w.y, w.w, w.h); }
  c.restore();
  radial(c, 520 - 20 - lt * 8, NY + 150, 34, "#ffd9a0", 0.55 * fin); // clock face on the tower
  const fg = c.createLinearGradient(0, H - 330, 0, H - BAR); fg.addColorStop(0, "rgba(40,8,10,0)"); fg.addColorStop(1, "rgba(30,6,8,0.75)"); c.fillStyle = fg; c.globalAlpha = fin; c.fillRect(0, H - 330, W, 330); c.globalAlpha = 1;
  fogSea(c, lt, 0.35 * fin, "#6a1712", H - 420, H - 120);
  motes(c, lt, 11, 40, "#ff6a3a", { vy: -14, vx: 8, size: [1, 3], a: 0.5 * fin, y0: H * 0.45, h: H * 0.55 });
  c.restore();
  const dark = 1 - ss(lt / 2.5); if (dark > 0) { c.globalAlpha = dark; c.fillStyle = "#000"; c.fillRect(0, 0, W, H); c.globalAlpha = 1; }
  const T1 = { ...ITALIC, size: 60, color: "#f1e4d2", spacing: 2, drift: 1.4, glow: 22, glowColor: "rgba(255,40,30,.5)", stagger: 0.04, fi: 0.7, fo: 0.45 };
  reveal(c, "Beneath a crimson moon,", W / 2, 900, lt, 1.3, 5.1, T1);
  reveal(c, "the world conceals its mysteries.", W / 2, 900, lt, 5.5, D - 0.5, { ...T1, fo: 0.4 });
}

function sPathways(c, lt, t) { // S06 twenty-two pathways
  c.fillStyle = "#030208"; c.fillRect(0, 0, W, H);
  cover(c, IMG.titlebg, 1.3 - 0.04 * lt, 0.22);
  c.fillStyle = "rgba(0,0,0,0.35)"; c.fillRect(0, 0, W, H);
  stars(c, t, 0.7, -lt * 14, 0);
  shockRings(c, W / 2, 540, lt, "#b49cff", 3, 1700, 900);
  const e = eOutExpo(lt / 1.1); const items = [];
  PW_ORDER.forEach((id, i) => { const a = i / 22 * Math.PI * 2 + lt * 0.35 + (1 - e) * 2.4; const depth = (Math.sin(a) + 1) / 2; items.push({ id, x: W / 2 + Math.cos(a) * 860 * e, y: 545 + Math.sin(a) * 300 * e, depth }); });
  items.sort((a, b) => a.depth - b.depth);
  radial(c, W / 2, 540, 760, "#8a6cff", 0.2 * e);
  const drawItem = it => emblem(c, it.id, it.x, it.y, lerp(100, 240, it.depth) * (0.4 + 0.6 * e), lerp(0.3, 1, it.depth) * ss(lt / 0.2), 0.65);
  items.filter(i => i.depth < 0.5).forEach(drawItem);
  c.save(); c.fillStyle = "rgba(0,0,0,0.45)"; c.beginPath(); c.ellipse(W / 2, 545, 640, 160, 0, 0, 7); c.filter = "blur(30px)"; c.fill(); c.restore();
  reveal(c, "TWENTY-TWO PATHWAYS", W / 2, 505, lt, 0.05, 2.67, { size: 104, weight: 700, spacing: 12, drift: 4, color: "#ffffff", glow: 34, glowColor: "#b49cff", stagger: 0.025, fi: 0.35, fo: 0.15 });
  reveal(c, "each a road to divinity", W / 2, 605, lt, 0.6, 2.67, { ...ITALIC, size: 52, color: "#e2d8ff", spacing: 2, drift: 1.2, fo: 0.15 });
  items.filter(i => i.depth >= 0.5).forEach(drawItem);
}

function sAbilities(c, lt, t) { // S07 450+ abilities
  c.fillStyle = "#000"; c.fillRect(0, 0, W, H);
  const yh = 430; const A = 760 * 760 * 0.95; const Hw = WALL.height, Ww = WALL.width; const S = 4000 - lt * 520;
  c.save();
  for (let y = yh + 70; y < H; y += 3) {
    const d0 = y - yh, d1 = y + 3 - yh; const w0 = A / d0, w1 = A / d1; const sy0 = S - w0, sh = (S - w1) - sy0;
    const sx = d0 * 1.35 / (H - yh); const dw = Ww * sx; const dx = W / 2 - dw / 2; const a = ((sy0 % Hw) + Hw) % Hw;
    if (a + sh <= Hw) c.drawImage(WALL, 0, a, Ww, sh, dx, y, dw, 3);
    else { const h1 = Hw - a; const f = h1 / sh; c.drawImage(WALL, 0, a, Ww, h1, dx, y, dw, 3 * f); c.drawImage(WALL, 0, 0, Ww, sh - h1, dx, y + 3 * f, dw, 3 * (1 - f)); }
  }
  c.restore();
  const fg = c.createLinearGradient(0, yh, 0, yh + 420); fg.addColorStop(0, "rgba(0,0,0,1)"); fg.addColorStop(1, "rgba(0,0,0,0)"); c.fillStyle = fg; c.fillRect(0, yh, W, 420);
  radial(c, W / 2, yh + 60, 900, "#7a4cff", 0.24);
  const sky = c.createLinearGradient(0, 0, 0, yh + 70); sky.addColorStop(0, "#04030a"); sky.addColorStop(1, "#000"); c.fillStyle = sky; c.fillRect(0, 0, W, yh + 70);
  stars(c, t, 0.45, -lt * 8, 0);
  for (let k = 0; k < 2; k++) { const p = ((lt * 0.7 + k * 0.5) % 1); const y = yh + 80 + eIn2(p) * (H - yh - 80); const g = c.createLinearGradient(0, y - 40, 0, y + 40); g.addColorStop(0, "rgba(160,120,255,0)"); g.addColorStop(.5, `rgba(190,160,255,${0.25 * (1 - p)})`); g.addColorStop(1, "rgba(160,120,255,0)"); c.save(); c.globalCompositeOperation = "lighter"; c.fillStyle = g; c.fillRect(0, y - 40, W, 80); c.restore(); }
  const n = Math.round(450 * eOutExpo(lt / 1.4));
  txt(c, `${n}+`, W / 2, 250, { size: 170, weight: 700, spacing: 6, glow: 40, glowColor: "#ff9f30", fill: goldGrad(c, 180, 320) });
  txt(c, "ABILITIES", W / 2, 375, { size: 54, weight: 600, spacing: 34, color: "#ffffff", alpha: ss((lt - 0.2) / 0.4) });
  txt(c, "across 220 Sequences", W / 2, 440, { ...ITALIC, size: 38, color: "#d9d0f0", alpha: ss((lt - 0.6) / 0.4) });
}

function sVeil(c, lt, t) { // S08 beyond the veil
  c.fillStyle = "#01030a"; c.fillRect(0, 0, W, H);
  const z = 1 + lt * 0.08;
  c.save(); c.translate(W / 2, H / 2); c.scale(z, z); c.translate(-W / 2, -H / 2);
  tinted(c, CLOUD.ether, `hsl(${200 + lt * 20},90%,60%)`, im => tile(c, im, 3.2, lt * 40, lt * 15, 0.7, "lighter"));
  tinted(c, CLOUD.ether, `hsl(${290 + lt * 25},85%,62%)`, im => tile(c, im, 2.1, -lt * 60 + 200, 120 - lt * 20, 0.45, "lighter"));
  tinted(c, CLOUD.ether, `hsl(${150 + lt * 30},80%,55%)`, im => tile(c, im, 5.5, lt * 25 + 600, 300, 0.3, "lighter"));
  c.restore();
  const r = R(91); c.save(); c.globalCompositeOperation = "lighter";
  for (let i = 0; i < 160; i++) { const x = (r() - .5) * 2, y = (r() - .5) * 1.2, z0 = r(); const zz = 1 - ((z0 + lt * 0.2) % 1); const p = 1 / (zz * 3 + 0.2); glowDot(c, W / 2 + x * W * 0.35 * p, H / 2 + y * H * 0.35 * p, 1.5 * p + 1, `hsl(${(i * 37 + lt * 60) % 360},90%,72%)`, Math.min(1, (1 - zz) * 2) * 0.8); }
  c.restore();
  c.save(); c.fillStyle = "rgba(0,0,0,0.35)"; c.beginPath(); c.ellipse(W / 2, 540, 620, 130, 0, 0, 7); c.filter = "blur(40px)"; c.fill(); c.restore();
  const TT = { ...ITALIC, size: 66, color: "#ffffff", spacing: 2, drift: 1.2, glow: 24, glowColor: "rgba(40,0,80,0.9)", fo: 0.25 };
  reveal(c, "Beyond the veil of reality,", W / 2, 500, lt, 0.1, 2.67, TT);
  reveal(c, "other worlds await.", W / 2, 585, lt, 0.85, 2.67, TT);
}

function sGod(c, lt, t) { // S09 climb the sequences / become a god (5.33 s)
  c.fillStyle = "#010103"; c.fillRect(0, 0, W, H);
  const r = R(17); const spd = 0.15 + 1.4 * eIn2(lt / 5.2);
  c.save(); c.globalCompositeOperation = "lighter"; c.lineCap = "round";
  for (let i = 0; i < 420; i++) {
    const x = (r() - .5) * 2, y = (r() - .5) * 2, z0 = r(); const zt = lt * 0.11 + lt * lt * 0.05;
    const z = 1 - ((z0 + zt) % 1); const z2 = Math.min(1, z + 0.02 * spd);
    const p = 1 / (z * 2.2 + 0.05), p2 = 1 / (z2 * 2.2 + 0.05);
    c.strokeStyle = `rgba(220,210,255,${Math.min(1, (1 - z) * 1.5) * 0.8})`; c.lineWidth = 1 + 2 * (1 - z); c.beginPath();
    c.moveTo(W / 2 + x * W * 0.3 * p2, H / 2 + y * H * 0.3 * p2); c.lineTo(W / 2 + x * W * 0.3 * p, H / 2 + y * H * 0.3 * p); c.stroke();
  }
  c.restore();
  const k = eIn3(lt / 5.1);
  radial(c, W / 2, H / 2 - 40, 120 + 900 * k, "#ffe2a8", 0.25 + 0.75 * k);
  rays(c, W / 2, H / 2 - 40, 30, 1600, "#ffd890", 0.05 + 0.25 * k, lt * 0.4);
  PW_ORDER.forEach((id, i) => {
    const a = i / 22 * Math.PI * 2 + lt * 0.45 + lt * lt * 0.1;
    const rr = 960 * (1 - eIn2(lt / 5.15)) + 30 * (1 - k); const x = W / 2 + Math.cos(a) * rr, y = H / 2 - 40 + Math.sin(a) * rr * 0.62;
    emblem(c, id, x, y, 90 + rr * 0.17, ss(lt / 0.4) * (1 - ss((lt - 5.0) / 0.2)), 0.8);
  });
  reveal(c, "Climb the Sequences.", W / 2, 905, lt, 0.1, 2.6, { ...ITALIC, size: 70, color: "#fff4df", spacing: 2, drift: 2, glow: 26, glowColor: "#ffb347", fo: 0.25 });
  reveal(c, "BECOME A GOD.", W / 2, 900, lt, 2.67, 5.2, { size: 100, weight: 700, color: "#ffffff", spacing: 12, drift: 6, glow: 36, glowColor: "#ffcf6a", fi: 0.3, fo: 0.12 });
  c.fillStyle = `rgba(0,0,0,${ss((lt - 5.22) / 0.08)})`; c.fillRect(0, 0, W, H);
}

function sEnd(c, lt, t) { // S10 title card
  c.fillStyle = "#000"; c.fillRect(0, 0, W, H);
  cover(c, IMG.titlebg, lerp(1.2, 1.06, eOut3(lt / 9)), 0.62);
  const dg = c.createRadialGradient(W / 2, 520, 0, W / 2, 520, 900); dg.addColorStop(0, "rgba(0,0,0,0.72)"); dg.addColorStop(1, "rgba(0,0,0,0.25)"); c.fillStyle = dg; c.fillRect(0, 0, W, H);
  radial(c, W / 2, 460, 800, "#ffcf6a", 0.12 + 0.3 * Math.exp(-lt * 1.5));
  burst(c, W / 2, 455, lt, 77, 120, "#ffd890", 0.8);
  const e = eOutExpo(lt / 1.0);
  c.save(); c.translate(W / 2, 455); const s = lerp(1.15, 1, e) + 0.012 * lt; c.scale(s, s);
  txt(c, "LOTMCRAFT", 0, 0, { size: 200, weight: 900, spacing: 26, alpha: e, fill: goldGrad(c, -100, 100), glow: 50, glowColor: "rgba(255,190,90,0.7)" });
  const sp = (lt - 1.1) / 1.1; if (sp > 0 && sp < 1) {
    TX.globalCompositeOperation = "source-over"; TX.clearRect(0, 0, W, H); TX.save(); TX.translate(W / 2, H / 2); setFont(TX, { size: 200, weight: 900, spacing: 26 }); TX.textAlign = "center"; TX.textBaseline = "middle"; TX.fillStyle = "#fff"; TX.fillText("LOTMCRAFT", 13, 0);
    TX.globalCompositeOperation = "source-in"; const sx = lerp(-900, 900, sp); const g = TX.createLinearGradient(sx - 160, -100, sx + 160, 100); g.addColorStop(0, "rgba(255,255,255,0)"); g.addColorStop(.5, "rgba(255,255,255,0.9)"); g.addColorStop(1, "rgba(255,255,255,0)"); TX.fillStyle = g; TX.fillRect(-W / 2, -H / 2, W, H); TX.restore();
    c.save(); c.globalCompositeOperation = "lighter"; c.drawImage(T, -W / 2, -H / 2); c.restore();
  }
  c.restore();
  const lw = 760 * eOutExpo((lt - 0.5) / 1.0);
  c.save(); const lg = c.createLinearGradient(W / 2 - lw / 2, 0, W / 2 + lw / 2, 0); lg.addColorStop(0, "rgba(240,200,120,0)"); lg.addColorStop(.5, "rgba(240,200,120,0.95)"); lg.addColorStop(1, "rgba(240,200,120,0)"); c.fillStyle = lg; c.fillRect(W / 2 - lw / 2, 588, lw, 2);
  c.translate(W / 2, 589); c.rotate(Math.PI / 4); c.fillStyle = `rgba(255,220,150,${ss((lt - 0.6) / 0.3)})`; c.fillRect(-7, -7, 14, 14); c.restore();
  reveal(c, "A LORD OF THE MYSTERIES MOD", W / 2, 655, lt, 0.8, 99, { size: 40, weight: 600, spacing: 16, color: "#f3e6cc", glow: 14, glowColor: "rgba(0,0,0,0.9)", stagger: 0.025, fo: 0 });
  reveal(c, "NeoForge  ·  Minecraft 1.21.1", W / 2, 728, lt, 1.6, 99, { ...ITALIC, size: 40, color: "#e9dcc0", spacing: 3, glow: 12, glowColor: "rgba(0,0,0,0.9)", fo: 0 });
  txt(c, "Inspired by Lord of the Mysteries by Cuttlefish That Loves Diving  ·  Unofficial fan project", W / 2, 1025, { ...ITALIC, size: 25, color: "#bdb3a2", alpha: ss((lt - 2.4) / 0.8) * 0.9 });
  c.fillStyle = `rgba(0,0,0,${ss((lt - 7.2) / 2.0)})`; c.fillRect(0, 0, W, H);
}

const SCENES = { moon: sMoon, pathways: sPathways, abilities: sAbilities, veil: sVeil, god: sGod, end: sEnd };

// ------------------------------------------------------------------ footage
const GRADES = {
  neutral: { f: "contrast(1.08) saturate(0.92)", tint: null },
  night: { f: "contrast(1.14) saturate(0.78) brightness(0.92)", tint: ["#1d4670", 0.32] },
  candle: { f: "contrast(1.12) saturate(0.9)", tint: ["#ff9a3c", 0.24] },
  bloodmoon: { f: "contrast(1.18) saturate(0.72) brightness(0.86)", tint: ["#8a1020", 0.34] },
  crimson: { f: "contrast(1.22) saturate(1.0) brightness(0.92)", tint: ["#c0102a", 0.38] },
  gold: { f: "contrast(1.1) saturate(1.05)", tint: ["#ffb347", 0.22] },
  storm: { f: "contrast(1.16) saturate(0.72)", tint: ["#3c5a8a", 0.3] },
  cosmic: { f: "contrast(1.12) saturate(1.0)", tint: ["#6a4cff", 0.24] },
  fire: { f: "contrast(1.14) saturate(1.05)", tint: ["#ff5a1f", 0.22] },
  violet: { f: "contrast(1.12) saturate(0.95)", tint: ["#b03cff", 0.24] },
  sickly: { f: "contrast(1.12) saturate(0.7)", tint: ["#6f8f3a", 0.28] },
  lush: { f: "contrast(1.08) saturate(1.0)", tint: ["#3cbf7a", 0.16] },
  ether: { f: "contrast(1.08) saturate(1.12)", tint: ["#9a7bff", 0.2] },
  forsaken: { f: "contrast(1.22) saturate(0.55) brightness(0.95)", tint: ["#4a5060", 0.3] },
  silver: { f: "contrast(1.15) saturate(0.45)", tint: ["#c8d4e8", 0.22] },
  frost: { f: "contrast(1.12) saturate(0.75) brightness(0.96)", tint: ["#7fb4e8", 0.3] },
  fog: { f: "contrast(1.05) saturate(0.5)", tint: ["#b0b8c8", 0.26] },
};
const SPEED_DEFAULT = {};
for (const s of SHOTS) if (s.kind === "game" && s.speed == null) s.speed = SPEED_DEFAULT[s.id] ?? 1;

function frameUrl(s, lt, next = 0) { // next=1: the following 60 fps frame (for the motion-blur blend)
  const m = MANIFEST[s.id]; if (!m) return null;
  const idx = clamp(Math.floor(lt * m.speed * m.fps) + 1 + next, 1, m.count);
  return `/footage/_frames/${s.id}/${String(idx).padStart(5, "0")}.jpg`;
}
function activeShots(t) { const b = t / BEAT; return SHOTS.filter(s => b >= s.a && b < s.b); }
async function prep(t) {
  const game = activeShots(t).filter(s => s.kind === "game");
  await Promise.all(game.map(s => typeof measureExposure === "function" ? measureExposure(s) : null));
  const urls = game.flatMap(s => [frameUrl(s, t - bt(s.a)), frameUrl(s, t - bt(s.a), 1)]).filter(u => u && !FRAMES.has(u));
  await Promise.all(urls.map(u => new Promise(r => { const i = new Image(); i.onload = () => { FRAMES.set(u, i); r(); }; i.onerror = () => r(); i.src = u; })));
  while (FRAMES.size > 24) FRAMES.delete(FRAMES.keys().next().value);
}

function drawGame(c, lt, t, s) {
  const len = bt(s.b - s.a); const url = frameUrl(s, lt); const img = url && FRAMES.get(url);
  if (!img) return slate(c, lt, t, s);
  const z = lerp(s.zoom[0], s.zoom[1], lt / len);
  const dx = Math.sin(t * 0.7) * 4 + Math.sin(t * 1.9) * 1.5, dy = Math.cos(t * 0.53) * 3;
  if (FILM && FILM_GL) { const urlB = frameUrl(s, lt, 1); const okB = FRAMES.has(urlB); return drawFilm(c, img, url, okB ? FRAMES.get(urlB) : img, okB ? urlB : url, s, z, dx, dy); }
  const gr = GRADES[s.grade] || GRADES.neutral;
  c.save(); c.filter = gr.f; c.translate(W / 2 + dx, H / 2 + dy); c.scale(z, z); c.drawImage(img, -W / 2, -H / 2, W, H); c.restore();
  if (gr.tint) { c.save(); c.globalCompositeOperation = "soft-light"; c.globalAlpha = gr.tint[1] * 1.4; c.fillStyle = gr.tint[0]; c.fillRect(0, 0, W, H); c.restore(); }
  // bloom
  BLX.filter = "blur(5px) brightness(0.9)"; BLX.clearRect(0, 0, 480, 270); BLX.drawImage(c.canvas, 0, 0, 480, 270); BLX.filter = "none";
  c.save(); c.globalCompositeOperation = "screen"; c.globalAlpha = 0.28; c.drawImage(BL, 0, 0, W, H); c.restore();
}

function wrapLines(c, s, maxW, o) { setFont(c, o); const words = s.split(" "); const lines = []; let cur = ""; for (const w of words) { const n = cur ? cur + " " + w : w; if (c.measureText(n).width > maxW && cur) { lines.push(cur); cur = w; } else cur = n; } if (cur) lines.push(cur); return lines; }
function slate(c, lt, t, s) { // stand-in until real footage exists
  const gr = GRADES[s.grade] || GRADES.neutral; const col = s.pw ? PATHWAYS[s.pw].glow : gr.tint ? gr.tint[0] : "#8a8fa0";
  c.fillStyle = "#07080b"; c.fillRect(0, 0, W, H);
  const bg = c.createRadialGradient(W / 2, 480, 0, W / 2, 480, 1200); bg.addColorStop(0, rgbaC(col, 0.22)); bg.addColorStop(1, "rgba(0,0,0,0)"); c.fillStyle = bg; c.fillRect(0, 0, W, H);
  tinted(c, CLOUD.white, col, im => tile(c, im, 4, lt * 30 + s.a * 50, s.a * 30, 0.12, "lighter"));
  if (s.pw) emblem(c, s.pw, 1500, 480, 620, 0.16, 0.5);
  if (s.realm) stars(c, t, 0.3, -lt * 10, 0);
  // viewfinder
  c.save(); c.strokeStyle = "rgba(255,255,255,0.55)"; c.lineWidth = 3; const ix = 150, iy = BAR + 50, L2 = 60;
  for (const [x, y, sx, sy] of [[ix, iy, 1, 1], [W - ix, iy, -1, 1], [ix, H - iy, 1, -1], [W - ix, H - iy, -1, -1]]) { c.beginPath(); c.moveTo(x, y + sy * L2); c.lineTo(x, y); c.lineTo(x + sx * L2, y); c.stroke(); }
  c.lineWidth = 1.5; c.beginPath(); c.moveTo(W / 2 - 18, H / 2); c.lineTo(W / 2 + 18, H / 2); c.moveTo(W / 2, H / 2 - 18); c.lineTo(W / 2, H / 2 + 18); c.globalAlpha = 0.35; c.stroke(); c.restore();
  if (Math.floor(t * 2) % 2 === 0) glowDot(c, ix + 22, iy + 40, 16, "#ff2a2a", 1);
  txt(c, `IN-GAME SHOT  ${s.id}`, ix + 50, iy + 40, { align: "left", size: 24, weight: 600, spacing: 6, color: "#ffffff", alpha: 0.85 });
  const tc = lt.toFixed(2).padStart(5, "0");
  txt(c, `footage/${s.id}.mp4  ·  ${tc}s / ${bt(s.b - s.a).toFixed(2)}s`, W - ix - 10, iy + 40, { align: "right", font: "Cormorant Garamond", weight: 600, size: 28, color: "#d8d8e0", alpha: 0.8 });
  const title = s.pw ? `${PATHWAYS[s.pw].name.toUpperCase()}  —  ${s.ability.toUpperCase()}` : s.realm ? s.realm[0].toUpperCase() : s.title.toUpperCase();
  const tsz = fitSize(c, title, { size: 58, weight: 700, spacing: 6 }, 1400);
  txt(c, title, W / 2, 330, { size: tsz, weight: 700, spacing: 6, color: "#ffffff", glow: 20, glowColor: col });
  const lines = wrapLines(c, s.action || "", 1250, { ...ITALIC, size: 38 }).slice(0, 2);
  lines.forEach((l, i) => txt(c, l, W / 2, 410 + i * 46, { ...ITALIC, size: 38, color: "#ebe6f5", alpha: 0.95 }));
  const camL = wrapLines(c, "CAMERA  " + (s.camera || ""), 1300, { font: "Cormorant Garamond", weight: 600, size: 30 }).slice(0, 2);
  camL.forEach((l, i) => txt(c, l, W / 2, 530 + i * 38, { font: "Cormorant Garamond", weight: 600, size: 30, color: "#c9c4d6", alpha: 0.85 }));
  const whL = wrapLines(c, "WHERE  " + (s.where || ""), 1300, { font: "Cormorant Garamond", weight: 600, size: 30 }).slice(0, 2);
  whL.forEach((l, i) => txt(c, l, W / 2, 620 + i * 38, { font: "Cormorant Garamond", weight: 600, size: 30, color: "#a9a4b6", alpha: 0.85 }));
  const pw = 900, pp = clamp(lt / bt(s.b - s.a)); c.fillStyle = "rgba(255,255,255,0.15)"; c.fillRect(W / 2 - pw / 2, 720, pw, 3); c.fillStyle = rgbaC(col, 0.9); c.fillRect(W / 2 - pw / 2, 720, pw * pp, 3);
}

// ------------------------------------------------------------------ overlays (no shake)
function pathStinger(c, lt, s) { // full-frame pathway flash on the downbeat, then the emblem lands in the lower third
  const P = PATHWAYS[s.pw], col = P.glow, D = bt(s.st), out = (lt - D) / 0.22;
  if (lt < D + 0.22) {
    const a = 1 - ss(out);
    c.save(); c.globalAlpha = a;
    const bg = c.createRadialGradient(W / 2, 470, 0, W / 2, 470, 1300); bg.addColorStop(0, rgbaC(col, 0.45)); bg.addColorStop(0.5, rgbaC(col, 0.08)); bg.addColorStop(1, "rgba(0,0,0,0)");
    c.fillStyle = "#030305"; c.fillRect(0, 0, W, H); c.fillStyle = bg; c.fillRect(0, 0, W, H);
    rays(c, W / 2, 470, 18, 1400, col, 0.12, lt * 0.5 + s.a);
    burst(c, W / 2, 470, lt, 300 + s.a, 90, col, 1.2);
    c.restore();
    const e = eOutExpo(lt / 0.3);
    const fly = ss(out); const ex = lerp(W / 2, 210, fly), ey = lerp(450, 872, fly), es = lerp(lerp(560, 470, e), 120, fly);
    emblem(c, s.pw, ex, ey, es, 1, 0.9);
    const ta = ss(lt / 0.08) * a;
    const name = P.name.toUpperCase(); const nsz = fitSize(c, name, { size: 120, weight: 700, spacing: 10 }, 1500);
    txt(c, name, W / 2, 800, { size: nsz * lerp(1.1, 1, e), weight: 700, spacing: 10, color: "#ffffff", alpha: ta, glow: 34, glowColor: col });
    txt(c, `${P.seqs[9].toUpperCase()}   →   ${P.seqs[0].toUpperCase()}`, W / 2, 890, { size: 26, weight: 600, spacing: 10, color: col, alpha: ta * 0.9 });
  }
}
function pathSuper(c, lt, s, len) {
  const P = PATHWAYS[s.pw], col = P.glow; const t0 = s.st ? bt(s.st) + 0.12 : 0.05;
  const a = ss((lt - t0) / 0.18) * (1 - ss((lt - (len - 0.22)) / 0.2)); if (a <= 0) return;
  const g = c.createLinearGradient(0, H - BAR - 300, 0, H - BAR); g.addColorStop(0, "rgba(0,0,0,0)"); g.addColorStop(1, "rgba(0,0,0,0.55)"); c.save(); c.globalAlpha = a; c.fillStyle = g; c.fillRect(0, H - BAR - 300, W, 300); c.restore();
  const pop = s.st ? 1 : eOutBack(lt / 0.3);
  if (!s.st || lt > bt(s.st) + 0.22) emblem(c, s.pw, 210, 872, 120 * pop, a, 0.9);
  const sl = (1 - eOutExpo((lt - t0) / 0.4)) * 40;
  txt(c, `${P.name.toUpperCase()} PATHWAY`, 300 + sl, 838, { align: "left", size: 24, weight: 600, spacing: 10, color: col, alpha: a });
  txt(c, s.ability.toUpperCase(), 300 + sl * 0.6, 885, { align: "left", size: 52, weight: 700, spacing: 4, color: "#ffffff", alpha: a, glow: 22, glowColor: col });
  if (s.seq != null) txt(c, `Sequence ${s.seq}  ·  ${P.seqs[s.seq]}`, 302 + sl * 0.4, 932, { align: "left", ...ITALIC, size: 30, color: "#e6e0ee", alpha: a * 0.9 });
}
function realmLabel(c, lt, s, len) {
  const [name, tag] = s.realm; const col = (GRADES[s.grade].tint || ["#ffffff"])[0];
  const e = eOutExpo((lt - 0.1) / 0.6); const a = ss((lt - 0.08) / 0.3) * (1 - ss((lt - (len - 0.3)) / 0.25)); const x = 150 - (1 - e) * 60;
  const g = c.createLinearGradient(0, H - BAR - 360, 0, H - BAR); g.addColorStop(0, "rgba(0,0,0,0)"); g.addColorStop(1, "rgba(0,0,0,0.6)"); c.save(); c.globalAlpha = a; c.fillStyle = g; c.fillRect(0, H - BAR - 360, W, 360); c.restore();
  txt(c, "REALM", x, 770, { align: "left", size: 26, weight: 600, spacing: 16, color: col === "#4a5060" ? "#a8b0c8" : col, alpha: a });
  txt(c, name.toUpperCase(), x, 845, { align: "left", size: 92, weight: 700, spacing: 6, color: "#ffffff", alpha: a, glow: 30, glowColor: "rgba(0,0,0,0.8)" });
  txt(c, tag, x + 4, 920, { align: "left", ...ITALIC, size: 40, color: "#ece8f2", alpha: a * ss((lt - 0.35) / 0.3) });
}
function lineOverlay(c, tb) {
  for (const [a, b, s] of LINES) {
    if (tb < a || tb > b) continue;
    reveal(c, s, W / 2, 900, tb * BEAT, bt(a), bt(b), { ...ITALIC, size: 58, color: "#f4f0f8", spacing: 2, drift: 1.2, glow: 22, glowColor: "rgba(0,0,0,0.95)", stagger: 0.03, fi: 0.5, fo: 0.35 });
  }
}

// ------------------------------------------------------------------ master
const SHOT_FX = { S01: { fo: 0.3 }, G01: { fi: 0.6 }, G02: { fo: 0.2 }, S08: { fi: 0.25 }, W1: { fi: 0.15 }, B1: { fi: 0.08 } };
const GLITCH = {};

function flashAt(t) { let f = 0; for (const [b, fl] of HITS) { const d = t - bt(b); if (d >= 0 && d < 1.2) f += fl * Math.exp(-d / 0.09); } return Math.min(1, f); }
function shakeAt(t) {
  let s = 0; for (const [b, , sh] of HITS) { const d = t - bt(b); if (d >= 0 && d < 1.5) s += sh * Math.exp(-d * 7); }
  if (t > bt(END_BEAT - 11) && t < bt(END_BEAT - 8)) s += 0.5 * eIn2((t - bt(END_BEAT - 11)) / bt(3)); // build into "become a god"
  if (t > bt(END_BEAT - 4) && t < bt(END_BEAT) - 0.1) s += 0.5 * eIn2((t - bt(END_BEAT - 4)) / bt(4));
  return s;
}
function render(t) {
  const tb = t / BEAT;
  X.setTransform(1, 0, 0, 1, 0, 0); X.globalAlpha = 1; X.globalCompositeOperation = "source-over"; X.filter = "none"; X.fillStyle = "#000"; X.fillRect(0, 0, W, H);
  let sh = shakeAt(t);
  const shots = activeShots(t);
  for (const s of shots) {
    const lt = t - bt(s.a), len = bt(s.b - s.a), fx = SHOT_FX[s.id] || {};
    if (s.shake) sh += s.shake * (0.5 + 0.5 * Math.sin(t * 3));
    LX.setTransform(1, 0, 0, 1, 0, 0); LX.globalAlpha = 1; LX.globalCompositeOperation = "source-over"; LX.filter = "none"; LX.shadowBlur = 0; LX.fillStyle = "#000"; LX.fillRect(0, 0, W, H);
    LX.save(); if (s.kind === "gen") SCENES[s.scene](LX, lt, t, s); else drawGame(LX, lt, t, s); LX.restore();
    LX.setTransform(1, 0, 0, 1, 0, 0); LX.globalAlpha = 1; LX.globalCompositeOperation = "source-over"; LX.shadowBlur = 0; LX.filter = "none";
    if (GLITCH[s.id]) glitch(LX, t, GLITCH[s.id](lt));
    const a = Math.min(fx.fi ? ss(lt / fx.fi) : 1, fx.fo ? ss((len - lt) / fx.fo) : 1);
    const px = sh * 14; const dx = (Math.sin(t * 91.3) + Math.sin(t * 57.1)) * 0.5 * px, dy = (Math.sin(t * 77.7) + Math.cos(t * 43.3)) * 0.5 * px; const zoom = 1 + Math.abs(px) * 2.2 / W;
    X.setTransform(zoom, 0, 0, zoom, W / 2 * (1 - zoom) + dx, H / 2 * (1 - zoom) + dy);
    X.globalAlpha = a; X.drawImage(L, 0, 0); X.globalAlpha = 1; X.setTransform(1, 0, 0, 1, 0, 0);
    if (s.kind === "game") {
      if (s.pw && s.st) pathStinger(X, lt, s);
      if (s.pw) pathSuper(X, lt, s, len);
      if (s.realm) realmLabel(X, lt, s, len);
    }
  }
  lineOverlay(X, tb);
  X.setTransform(1, 0, 0, 1, 0, 0);
  const f = flashAt(t); if (f > 0.003) { X.globalCompositeOperation = "lighter"; X.fillStyle = `rgba(255,248,235,${f})`; X.fillRect(0, 0, W, H); }
  X.globalCompositeOperation = "source-over"; X.drawImage(VIG, 0, 0);
  X.globalCompositeOperation = "overlay"; X.globalAlpha = 0.07; X.drawImage(GRAIN[Math.floor(t * FPS) % GRAIN.length], 0, 0, W, H);
  X.globalAlpha = 1; X.globalCompositeOperation = "source-over";
  // letterbox, opens for the title card
  const bh = BAR * (1 - eInOut((tb - END_BEAT) / 1.5));
  if (bh > 0.5) { X.fillStyle = "#000"; X.fillRect(0, 0, W, bh); X.fillRect(0, H - bh, W, bh); }
}
window.READY = loadAll().then(() => typeof bestiaryInit === "function" ? bestiaryInit() : null).then(() => "ok").catch(e => "ERR " + e.stack);
