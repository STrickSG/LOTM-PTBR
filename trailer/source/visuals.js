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

async function loadAll() {
  LIST = await (await fetch("/list")).json();
  const jobs = [];
  for (const id of PW_ORDER) jobs.push(load("em_" + id, `gui/icons/${id}_icon.png`));
  const env = { moon: "environment/crimson_moon.png", ether: "environment/spirit_ether.png", under: "environment/underworld.png", storm: "environment/forsaken_storm_clouds.png", fogwall: "environment/fog_wall.png", titlebg: "gui/title/background.png", lose: "gui/loosing_control_overlay.png", cauldron: "item/brewing_cauldron.png", seer: "item/seer_potion.png", crack: "fx/crack.png", mirror: "item/mirror.png", foolcard: "item/fool_card.png", sefirah: "gui/sefirah/sefirah_castle/sefirah_castle_gui.png" };
  for (const [k, v] of Object.entries(env)) jobs.push(load(k, v));
  POTIONS = LIST.item.filter(f => /_potion\.png$/.test(f) && !/empty/.test(f));
  CHARS = LIST.item.filter(f => /beyonder_characteristic/.test(f));
  ABILITIES = LIST.abilities.filter(f => !/flight|_e\.png/.test(f));
  for (const f of POTIONS) jobs.push(load(f, f));
  for (const f of CHARS) jobs.push(load(f, f));
  for (const f of ABILITIES) jobs.push(load(f, f));
  await Promise.all(jobs);
  ABILITIES = ABILITIES.filter(f => IMG[f]);
  POTIONS = POTIONS.filter(f => IMG[f] && IMG[f].height >= 32);
  for (const f of POTIONS) IMG[f].avg = avgColor(IMG[f]);
  for (const id of PW_ORDER) { EMB[id] = IMG["em_" + id]; EMB_BLUR[id] = blurred(EMB[id], 360, 26); }
  CLOUD.dark = alphaTex(IMG.storm, "#0c0306", 0.8);
  CLOUD.red = alphaTex(IMG.storm, "#ff3b22", 1.6);
  CLOUD.white = alphaTex(IMG.storm, "#ffffff", 1.2);
  CLOUD.gray = alphaTex(IMG.storm, "#9aa0ab", 1.0);
  CLOUD.fog = alphaTex(IMG.fogwall, "#ffffff", 1.0);
  CLOUD.ether = alphaTex(IMG.ether, "#ffffff", 1.0);
  CLOUD.under = alphaTex(IMG.under, "#ffffff", 2.2);
  for (let i = 0; i < 6; i++) { const g = mk(W / 2, H / 2), x = g.getContext("2d"), d = x.createImageData(W / 2, H / 2), r = R(99 + i); for (let k = 0; k < d.data.length; k += 4) { const v = 128 + (r() - .5) * 255; d.data[k] = d.data[k + 1] = d.data[k + 2] = v; d.data[k + 3] = 255; } x.putImageData(d, 0, 0); GRAIN.push(g); }
  { const x = VIG.getContext("2d"); const g = x.createRadialGradient(W / 2, H / 2, H * 0.35, W / 2, H / 2, H * 1.05); g.addColorStop(0, "rgba(0,0,0,0)"); g.addColorStop(1, "rgba(0,0,0,0.78)"); x.fillStyle = g; x.fillRect(0, 0, W, H); }
  buildSkyline(); buildWall(); buildCastle();
  await document.fonts.load('700 100px "Cinzel"'); await document.fonts.load('900 100px "Cinzel"'); await document.fonts.load('400 100px "Cinzel"');
  await document.fonts.load('italic 500 100px "Cormorant Garamond"'); await document.fonts.load('500 100px "Cormorant Garamond"');
  await document.fonts.ready;
}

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

// ===================== procedural props =====================
let SKYLINE, SKYLINE_FAR, WINDOWS = [];
function buildSkyline() {
  const r = R(42);
  const make = (col, base, hmin, hmax, landmarks, wins) => {
    const c = mk(W + 40, 620), x = c.getContext("2d"); x.fillStyle = col; const Hc = 620;
    let px = -20;
    while (px < W + 40) {
      const bw = 50 + r() * 120, bh = hmin + r() * (hmax - hmin);
      const top = Hc - bh; x.fillRect(px, top, bw, bh);
      const roof = r();
      if (roof < .4) { x.beginPath(); x.moveTo(px - 4, top); x.lineTo(px + bw / 2, top - 20 - r() * 40); x.lineTo(px + bw + 4, top); x.fill(); }
      else if (roof < .6) { x.fillRect(px + bw * .1, top - 12, bw * .8, 12); }
      const nch = Math.floor(r() * 3); for (let k = 0; k < nch; k++) { const cx = px + 8 + r() * (bw - 20); const ch = 18 + r() * 30; x.fillRect(cx, top - ch, 9, ch); x.fillRect(cx - 2, top - ch, 13, 4); }
      if (wins) for (let wy = top + 14; wy < Hc - 10; wy += 22) for (let wx = px + 8; wx < px + bw - 12; wx += 16) if (r() < 0.16) WINDOWS.push({ x: wx, y: wy - Hc, w: 6, h: 10, ph: r() * 6, f: r() < .15 ? 3 + r() * 5 : 0.3, warm: r() });
      px += bw - 2;
    }
    for (const L of landmarks) L(x, Hc);
    return c;
  };
  const clockTower = (x, Hc) => {
    const cx = 520, w = 90, top = Hc - 540; x.fillRect(cx - w / 2, top, w, 540);
    x.fillRect(cx - w / 2 - 12, top + 70, w + 24, 14);
    x.beginPath(); x.moveTo(cx - w / 2 - 6, top); x.lineTo(cx, top - 150); x.lineTo(cx + w / 2 + 6, top); x.fill();
    x.fillRect(cx - 2, top - 200, 4, 60);
  };
  const cathedral = (x, Hc) => {
    for (const [cx, hh] of [[1380, 470], [1500, 470]]) { x.fillRect(cx - 34, Hc - hh, 68, hh); x.beginPath(); x.moveTo(cx - 40, Hc - hh); x.lineTo(cx, Hc - hh - 180); x.lineTo(cx + 40, Hc - hh); x.fill(); x.fillRect(cx - 2, Hc - hh - 215, 4, 40); x.fillRect(cx - 12, Hc - hh - 200, 24, 4); }
    x.fillRect(1340, Hc - 330, 200, 330); x.beginPath(); x.moveTo(1330, Hc - 330); x.lineTo(1440, Hc - 410); x.lineTo(1550, Hc - 330); x.fill();
  };
  const dome = (x, Hc) => { x.beginPath(); x.arc(1010 - 380, Hc - 250, 70, Math.PI, 0); x.fill(); x.fillRect(1010 - 380 - 75, Hc - 250, 150, 250); };
  SKYLINE_FAR = make("#2a0a0d", 0, 160, 330, [dome], false);
  SKYLINE = make("#050203", 0, 90, 230, [clockTower, cathedral], true);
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
let CASTLE;
function buildCastle() {
  CASTLE = mk(1200, 800); const x = CASTLE.getContext("2d"); const r = R(77);
  const stone = x.createLinearGradient(0, 0, 0, 800); stone.addColorStop(0, "#0d0e13"); stone.addColorStop(1, "#040405"); x.fillStyle = stone;
  const tower = (cx, w, h, spire) => { x.fillRect(cx - w / 2, 800 - h, w, h); x.beginPath(); x.moveTo(cx - w / 2 - 8, 800 - h); x.lineTo(cx, 800 - h - spire); x.lineTo(cx + w / 2 + 8, 800 - h); x.fill(); for (let k = -w / 2; k < w / 2; k += 14) x.fillRect(cx + k, 800 - h - 10, 8, 10); };
  x.fillRect(260, 520, 680, 280);
  tower(600, 120, 560, 220); tower(430, 80, 420, 150); tower(770, 80, 420, 150); tower(300, 60, 320, 110); tower(900, 60, 320, 110); tower(520, 50, 470, 120); tower(680, 50, 470, 120);
  for (let k = 0; k < 40; k++) { x.fillRect(220 + r() * 760, 600 + r() * 140, 30 + r() * 60, 200); }
  x.globalCompositeOperation = "lighter";
  for (let k = 0; k < 70; k++) { const wx = 280 + r() * 640, wy = 300 + r() * 420; x.fillStyle = `rgba(255,${190 + r() * 50 | 0},${120 + r() * 60 | 0},${0.4 + r() * 0.5})`; x.fillRect(wx, wy, 5, 9); }
  x.fillStyle = "rgba(255,220,170,0.9)"; x.beginPath(); x.arc(600, 320, 16, 0, 7); x.fill();
}

// ===================== scenes =====================
// 1. cold open: crimson moon over the city
function sOpen(c, lt) {
  const fin = ss(lt / 3.5);
  const g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, "#030308"); g.addColorStop(.55, "#0d0508"); g.addColorStop(1, "#1d0607");
  c.globalAlpha = fin; c.fillStyle = g; c.fillRect(0, 0, W, H); c.globalAlpha = 1;
  const z = 1 + 0.05 * eInOut(lt / 15) + 0.06 * eIn3((lt - 13.2) / 1.8);
  c.save(); c.translate(W / 2, H * 0.5); c.scale(z, z); c.translate(-W / 2, -H * 0.5);
  stars(c, lt, fin * 0.9, -lt * 4, 0);
  const mp = eOut3(lt / 13.5); const my = lerp(860, 400, mp), ms = 600, mx = W / 2 + 40;
  const bright = fin * (0.85 + 0.15 * Math.sin(lt * 0.7)) + 0.6 * eIn3((lt - 13.6) / 1.4);
  radial(c, mx, my, ms * 1.9, "#b3140c", 0.38 * bright);
  radial(c, mx, my, ms * 0.85, "#ff4a2a", 0.25 * bright);
  c.save(); c.globalAlpha = fin; c.beginPath(); c.arc(mx, my, ms * 0.476, 0, Math.PI * 2); c.clip(); c.drawImage(IMG.moon, mx - ms / 2, my - ms / 2, ms, ms); c.restore();
  radial(c, mx, my, ms * 0.6, "#ff6040", 0.18 * bright);
  // clouds crossing the moon
  tile(c, CLOUD.dark, 4.2, lt * 38, 120, 0.85 * fin, "source-over", [0, 0, W, H]);
  tile(c, CLOUD.red, 4.2, lt * 38 + 6, 116, 0.22 * fin, "lighter");
  tile(c, CLOUD.dark, 6.5, -lt * 22 + 400, 300, 0.55 * fin);
  // far skyline + fog + near skyline
  c.globalAlpha = fin; c.drawImage(SKYLINE_FAR, -20 - lt * 3, H - 620 + 30);
  tile(c, CLOUD.red, 3, lt * 12, 0, 0.12 * fin, "lighter", [0, H - 360, W, 360]);
  c.globalAlpha = fin; c.drawImage(SKYLINE, -20 - lt * 6, H - 620 + 60);
  c.save(); c.globalCompositeOperation = "lighter";
  for (const w of WINDOWS) { const fl = w.f > 1 ? 0.6 + 0.4 * Math.sin(lt * w.f + w.ph) : 0.85 + 0.15 * Math.sin(lt * w.f + w.ph); c.globalAlpha = fin * fl * (0.55 + 0.45 * w.warm); c.fillStyle = w.warm > .5 ? "#ffb347" : "#ffd27a"; c.fillRect(w.x - 20 - lt * 6, H + 60 + w.y, w.w, w.h); }
  c.restore();
  // clock face on the tower
  radial(c, 520 - lt * 6, H + 60 - 470, 34, "#ffd9a0", 0.55 * fin);
  const fg = c.createLinearGradient(0, H - 200, 0, H); fg.addColorStop(0, "rgba(40,8,10,0)"); fg.addColorStop(1, "rgba(30,6,8,0.85)"); c.fillStyle = fg; c.globalAlpha = fin; c.fillRect(0, H - 200, W, 200);
  tile(c, CLOUD.white, 3.5, lt * 25, 40, 0.06 * fin, "lighter", [0, H - 260, W, 260]);
  motes(c, lt, 11, 40, "#ff6a3a", { vy: -14, vx: 8, size: [1, 3], a: 0.5 * fin, y0: H * 0.45, h: H * 0.55 });
  c.restore();
  const T1 = { font: "Cormorant Garamond", italic: true, weight: 500, size: 62, color: "#f1e4d2", spacing: 2, drift: 1.4, glow: 22, glowColor: "rgba(255,60,40,.55)", stagger: 0.04, fi: 0.7 };
  reveal(c, "Beneath a crimson moon,", W / 2, 965, lt, 1.4, 5.7, T1);
  reveal(c, "the world conceals its mysteries.", W / 2, 965, lt, 6.1, 10.3, T1);
  reveal(c, "Some will seek them out.", W / 2, 965, lt, 10.7, 14.6, { ...T1, fo: 0.3 });
  c.globalAlpha = 1;
}

// 2a. brewing
function sBrew(c, lt, t) {
  const cx = W / 2, cy = 820, mouthY = cy - 120;
  const hue = 270 - lt * 12;
  const bg = c.createRadialGradient(cx, mouthY, 0, cx, mouthY, 1300); bg.addColorStop(0, `hsl(${hue},45%,13%)`); bg.addColorStop(1, "#020103"); c.fillStyle = bg; c.fillRect(0, 0, W, H);
  stars(c, t, 0.35, 0, lt * 10);
  tinted(c, CLOUD.white, `hsl(${hue},60%,45%)`, img => tile(c, img, 3.4, 30, lt * 70, 0.32, "lighter"));
  tinted(c, CLOUD.white, `hsl(${hue - 90},60%,40%)`, img => tile(c, img, 5, -60 + lt * 10, lt * 45 + 200, 0.22, "lighter"));
  const r = R(31); let pulse = 0;
  const np = 34;
  // potions spiralling in
  for (let k = 0; k < np; k++) {
    const f = POTIONS[Math.floor(r() * POTIONS.length)]; const img = IMG[f];
    const ti = 0.15 + k * 0.19, dur = 1.45 + r() * 0.3; const ang0 = -Math.PI / 2 + (r() - .5) * Math.PI * 1.25; const dir = r() < .5 ? -1 : 1; const spin = (r() - .5) * 10;
    const p = (lt - ti) / dur;
    if (p >= 1) { const sp = lt - ti - dur; pulse += Math.exp(-sp * 5) * 0.35; if (sp < 0.9) splash(c, k, cx, mouthY, sp, img.avg); continue; }
    if (p < 0) continue;
    const e = eIn2(p); const rad = 1150 * (1 - e) + 10; const ang = ang0 + dir * e * 1.6;
    const px = cx + Math.cos(ang) * rad, py = mouthY + Math.sin(ang) * rad * 0.62 - Math.sin(p * Math.PI) * 60;
    const h = lerp(190, 56, e); const w = h * img.width / img.height;
    glowDot(c, px, py, h * 0.9, img.avg, 0.35 * ss(p / 0.15));
    pix(c, img, px, py, w, h, ss(p / 0.12), spin * p);
  }
  // cauldron glow + body
  const gcol = `hsl(${hue + 60},85%,60%)`;
  radial(c, cx, mouthY, 420 + pulse * 200, gcol, 0.35 + pulse * 0.4);
  rays(c, cx, mouthY - 40, 18, 900, gcol, 0.07 + pulse * 0.1, lt * 0.1, 0.035);
  pix(c, IMG.cauldron, cx, cy + 20, 460, 460, 1);
  radial(c, cx, cy + 40, 300, gcol, 0.18 + pulse * 0.2, "lighter");
  c.save(); c.globalCompositeOperation = "lighter"; c.globalAlpha = Math.min(1, 0.8 + pulse); c.fillStyle = gcol; c.beginPath(); c.ellipse(cx, mouthY + 6, 150, 22, 0, 0, 7); c.filter = "blur(10px)"; c.fill(); c.restore();
  motes(c, lt, 12, 45, gcol, { x0: cx - 150, w: 300, y0: 120, h: mouthY - 120, vy: -90, size: [2, 6], a: 0.8, wob: 30 });
  const TT = { size: 92, weight: 600, color: "#fff4e0", spacing: 10, drift: 2.5, glow: 28, glowColor: gcol, stagger: 0.035, fi: 0.4, fo: 0.35 };
  reveal(c, "BREW THE POTION.", W / 2, 210, lt, 0.12, 2.4, TT);
  reveal(c, "DRINK IT.", W / 2, 210, lt, 2.62, 4.9, TT);
  reveal(c, "BECOME A BEYONDER.", W / 2, 210, lt, 5.12, 7.5, { ...TT, size: 104, fo: 0.25 });
}
function splash(c, k, x, y, sp, color) {
  const r = R(500 + k); c.save(); c.globalCompositeOperation = "lighter";
  for (let i = 0; i < 12; i++) { const vx = (r() - .5) * 500, vy = -200 - r() * 500; const px = x + vx * sp, py = y + vy * sp + 900 * sp * sp; glowDot(c, px, py, 10 + r() * 10, color, (1 - sp / 0.9) * 0.9); }
  c.restore();
}

// 2b. act / lose control
function sDigest(c, lt, t) {
  const lose = lt >= 2.5; const lc = lt - 2.5;
  const hb = [0, 0.85, 1.7, 2.45, 3.1, 3.7].reduce((s, d) => s + Math.exp(-Math.max(0, lc - 0.15 - d) * 7) * (lc >= d + 0.15 ? 1 : 0), 0);
  const bg = c.createRadialGradient(W / 2, 470, 0, W / 2, 470, 1100);
  if (!lose) { bg.addColorStop(0, "#1c1030"); bg.addColorStop(1, "#030206"); }
  else { bg.addColorStop(0, `rgb(${70 + hb * 60},8,20)`); bg.addColorStop(1, "#050002"); }
  c.fillStyle = bg; c.fillRect(0, 0, W, H);
  const col = lose ? "#ff2a3a" : PATHWAYS.fool.glow;
  tinted(c, CLOUD.white, col, img => tile(c, img, 4, lt * 20, lt * 30, lose ? 0.25 : 0.15, "lighter"));
  const jit = lose ? (hash(Math.floor(t * 30)) - .5) * 14 * (0.4 + hb) : 0;
  const py = 470 + Math.sin(lt * 1.8) * 12; const s = 1 + (lose ? hb * 0.06 : 0.02 * lt);
  // orbiting motes
  c.save(); c.globalCompositeOperation = "lighter";
  for (let i = 0; i < 36; i++) { const a = i / 36 * 6.283 + lt * (0.6 + (i % 3) * 0.2); const rr = 230 + (i % 5) * 26 + Math.sin(lt + i) * 10; glowDot(c, W / 2 + Math.cos(a) * rr, py + Math.sin(a) * rr * 0.4, 6, col, 0.7); }
  c.restore();
  radial(c, W / 2, py, 380, col, 0.35 + hb * 0.3);
  const ph = 400 * s, pw = ph * IMG.seer.width / IMG.seer.height;
  pix(c, IMG.seer, W / 2 + jit, py, pw, ph, 1, Math.sin(lt * 1.2) * 0.06);
  if (lose) {
    // closing vision
    const os = 1.2 - 0.12 * ss(lc / 2.5) - hb * 0.04;
    c.save(); c.globalCompositeOperation = "multiply"; c.globalAlpha = ss(lc / 0.4);
    const ow = W * os, oh = H * os * 1.05; c.drawImage(IMG.lose, W / 2 - ow / 2, H / 2 - oh / 2, ow, oh); c.restore();
    radial(c, W / 2, H / 2, 1200, "#ff0022", 0.12 + hb * 0.12);
    const TT = { size: 132, weight: 900, spacing: 10 };
    const a = ss(lc / 0.15);
    for (const [dx, dy, colr, al] of [[-8, 0, "#00e5ff", 0.35], [8, 2, "#ff003c", 0.6]]) txt(c, "…OR LOSE CONTROL.", W / 2 + dx + jit * 1.5, 905 + dy, { ...TT, color: colr, alpha: a * al });
    txt(c, "…OR LOSE CONTROL.", W / 2 + jit, 905, { ...TT, color: "#ffe9e9", alpha: a, glow: 30, glowColor: "#ff1030" });
  } else {
    reveal(c, "Act the part to digest its power…", W / 2, 905, lt, 0.15, 2.5, { font: "Cormorant Garamond", italic: true, weight: 500, size: 66, color: "#efe6ff", spacing: 2, drift: 1.5, glow: 24, glowColor: col, fo: 0.15 });
  }
}
function glitch(c, t, amount) {
  if (amount <= 0) return;
  TX.globalCompositeOperation = "copy"; TX.drawImage(c.canvas, 0, 0); TX.globalCompositeOperation = "source-over";
  const r = R(Math.floor(t * 30) * 31 + 7); const n = Math.floor(6 + amount * 14);
  for (let i = 0; i < n; i++) { const y = r() * H, h = 6 + r() * 60 * amount, dx = (r() - .5) * 120 * amount; c.drawImage(T, 0, y, W, h, dx, y, W, h); }
}

// 3. sequence ladder (Fool)
function sLadder(c, lt, t) {
  const P = PATHWAYS.fool, col = P.glow;
  const step = Math.min(9, Math.floor(lt / BEAT)); const sl = lt - step * BEAT; const inZero = lt >= bt(9);
  const zl = lt - bt(9);
  const bg = c.createRadialGradient(1350, 540, 0, 1350, 540, 1400); bg.addColorStop(0, "#1a0d33"); bg.addColorStop(1, "#020104"); c.fillStyle = bg; c.fillRect(0, 0, W, H);
  stars(c, t, 0.6, 0, lt * 160);
  const camY = (inZero ? 9 : step + eOutExpo(sl / 0.3)) * 120;
  const emA = 0.12 + 0.05 * Math.min(step, 9) + (inZero ? 0.5 * eIn2(zl / 1.8) : 0);
  const emS = 900 + 30 * lt + (inZero ? 120 * eIn3(zl / 1.8) : 0);
  rays(c, 1350, 540, 22, 1400, col, 0.04 + (inZero ? 0.2 * eIn2(zl / 1.8) : 0), lt * 0.15);
  emblem(c, "fool", 1350, 540, emS, emA, 0.9);
  // ladder of steps
  c.save(); c.globalCompositeOperation = "lighter";
  for (let k = 0; k < 10; k++) {
    const y = 820 - k * 120 + camY - 120 * 0; const lit = k < step || (k === step && !inZero) || (k === 9 && inZero);
    if (y < -50 || y > H + 50) continue;
    const a = lit ? (k === Math.min(step, 9) ? 1 : 0.45) : 0.12; const w = 420;
    const g = c.createLinearGradient(1350 - w / 2, 0, 1350 + w / 2, 0); g.addColorStop(0, rgbaC(col, 0)); g.addColorStop(.5, rgbaC(lit ? "#ffffff" : col, a)); g.addColorStop(1, rgbaC(col, 0));
    c.fillStyle = g; c.fillRect(1350 - w / 2, y - 1.5, w, 3);
    glowDot(c, 1350, y, lit ? 26 : 10, col, a);
    txt(c, String(9 - k), 1350 + w / 2 + 40, y, { size: 30, weight: 600, color: lit ? "#fff" : col, alpha: a * 0.8 });
  }
  c.restore();
  // inward suction during zero
  if (inZero) {
    const r = R(8); c.save(); c.globalCompositeOperation = "lighter";
    for (let i = 0; i < 140; i++) { const a = r() * 6.283, d0 = 300 + r() * 1200, sp = 0.6 + r(); const ph = ((zl * sp * 0.6 + r()) % 1); const d = d0 * (1 - eIn2(ph)); glowDot(c, 1350 + Math.cos(a) * d, 540 + Math.sin(a) * d * 0.8, 4 + 6 * ph, col, ph * 0.9); }
    c.restore();
    radial(c, 1350, 540, 200 + 900 * eIn3(zl / 1.85), "#ffffff", 0.9 * eIn3(zl / 1.85));
  }
  // typography
  const lx = 560;
  txt(c, "SEQUENCE", lx, 330, { size: 40, weight: 600, spacing: 22, color: "#c8b4f0", alpha: 0.9 });
  const num = inZero ? "0" : String(9 - step);
  const e = eOutExpo((inZero ? zl : sl) / 0.25);
  const sc = lerp(1.35, 1, e);
  c.save(); c.translate(lx, 560); c.scale(sc, sc);
  const flick = inZero ? (0.55 + 0.45 * Math.sin(zl * 40) * (1 - zl / 2)) : 1;
  txt(c, num, 0, 0, { size: 320, weight: 700, color: "#ffffff", alpha: (0.3 + 0.7 * e) * flick, glow: 50, glowColor: col });
  c.restore();
  if (!inZero) {
    const name = P.seqs[9 - step].toUpperCase(); const sz = fitSize(c, name, { size: 82, weight: 600, spacing: 8 }, 760);
    txt(c, name, lx, 790 + (1 - e) * 20, { size: sz, weight: 600, spacing: 8, color: "#f3ecff", alpha: 0.3 + 0.7 * e, glow: 22, glowColor: col });
  } else {
    txt(c, "? ? ?", lx, 790, { size: 70, weight: 600, spacing: 20, color: "#f3ecff", alpha: 0.4 + 0.3 * Math.sin(zl * 25), glow: 20, glowColor: col });
  }
}

// 3b. the Fool
function sFool(c, lt, t) {
  const col = PATHWAYS.fool.glow;
  const bg = c.createRadialGradient(W / 2, 450, 0, W / 2, 450, 1300); bg.addColorStop(0, "#2a1450"); bg.addColorStop(1, "#030106"); c.fillStyle = bg; c.fillRect(0, 0, W, H);
  stars(c, t, 0.8, 0, lt * 20);
  tinted(c, CLOUD.white, col, img => tile(c, img, 4, lt * 20, -lt * 25, 0.18, "lighter"));
  rays(c, W / 2, 450, 26, 1500, col, 0.13, lt * 0.12);
  for (let k = 0; k < 3; k++) { const p = eOutExpo((lt - k * 0.12) / 1.4); if (p <= 0) continue; c.save(); c.globalCompositeOperation = "lighter"; c.strokeStyle = rgbaC(k ? col : "#ffffff", (1 - p) * 0.8); c.lineWidth = 16 * (1 - p) + 2; c.beginPath(); c.ellipse(W / 2, 450, p * 1500, p * 1100, 0, 0, 7); c.stroke(); c.restore(); }
  const r = R(3); c.save(); c.globalCompositeOperation = "lighter";
  for (let i = 0; i < 160; i++) { const a = r() * 6.283, v = 300 + r() * 1400; const d = v * (1 - Math.exp(-lt * 2.2)) / 2.2; glowDot(c, W / 2 + Math.cos(a) * d, 450 + Math.sin(a) * d * 0.75, 3 + r() * 6, r() < .3 ? "#ffffff" : col, Math.max(0, 1 - lt / 2.5)); }
  c.restore();
  const s = lerp(1.18, 1, eOutExpo(lt / 0.8)) * (1 + 0.02 * lt);
  emblem(c, "fool", W / 2, 450, 660 * s, 1, 1.0 + 0.3 * Math.exp(-lt * 3));
  reveal(c, "SEQUENCE 0", W / 2, 850, lt, 0.1, 2.6, { size: 38, weight: 600, spacing: 26, color: "#d6c4ff", fo: 0.35 });
  reveal(c, "THE FOOL", W / 2, 945, lt, 0.2, 2.6, { size: 126, weight: 700, spacing: 16, drift: 4, color: "#ffffff", glow: 40, glowColor: col, stagger: 0.05, fi: 0.35, fo: 0.35 });
}

// 4. 22 pathways title
function sTitle22(c, lt, t) {
  cover(c, IMG.titlebg, lerp(1.28, 1.14, eOut3(lt / 3)), 0.33);
  c.fillStyle = "rgba(0,0,0,0.35)"; c.fillRect(0, 0, W, H);
  c.drawImage(VIG, 0, 0);
  reveal(c, "TWENTY-TWO PATHWAYS", W / 2, 500, lt, 0.1, 2.7, { size: 108, weight: 600, spacing: 12, drift: 4, color: "#ffffff", glow: 34, glowColor: "#b49cff", stagger: 0.03, fi: 0.45, fo: 0.2 });
  reveal(c, "each a road to divinity", W / 2, 610, lt, 0.7, 2.7, { font: "Cormorant Garamond", italic: true, weight: 500, size: 52, color: "#e2d8ff", spacing: 2, drift: 1.2, fo: 0.2 });
}

// 4b. montage cards
function sMontage(c, lt, t) {
  const per = bt(2); const i = Math.min(MONTAGE.length - 1, Math.floor(lt / per)); const lc = lt - i * per;
  const P = PATHWAYS[MONTAGE[i]], col = P.glow; const side = i % 2 === 0 ? 1 : -1;
  const ex = side > 0 ? 600 : W - 600, ey = 540;
  const bg = c.createRadialGradient(ex, ey, 0, ex, ey, 1500); bg.addColorStop(0, rgbaC(col, 0.28)); bg.addColorStop(0.5, rgbaC(col, 0.06)); bg.addColorStop(1, "rgba(0,0,0,0)");
  c.fillStyle = "#020203"; c.fillRect(0, 0, W, H); c.fillStyle = bg; c.fillRect(0, 0, W, H);
  stars(c, t, 0.4, -lc * 30 * side, 0);
  c.save(); c.globalAlpha = 0.16; c.globalCompositeOperation = "lighter"; const bs = 1700; c.drawImage(EMB_BLUR[P.id], W - ex - bs / 2, ey - bs / 2, bs, bs); c.restore();
  tinted(c, CLOUD.white, col, img => tile(c, img, 4.5, lc * 60 * side + i * 300, lc * 20 + i * 170, 0.22, "lighter"));
  rays(c, ex, ey, 16, 1300, col, 0.08, lc * 0.25 * side + i);
  // sparks
  const r = R(1000 + i); c.save(); c.globalCompositeOperation = "lighter";
  for (let k = 0; k < 70; k++) { const a = r() * 6.283, v = 80 + r() * 380, d = 120 + v * lc; const px = ex + Math.cos(a) * d, py = ey + Math.sin(a) * d - 40 * lc; glowDot(c, px, py, 2 + r() * 5, r() < .25 ? "#ffffff" : col, 0.8 * ss(lc / 0.15) * (1 - lc / per * 0.5)); }
  c.restore();
  const e = eOutExpo(lc / 0.35);
  const size = 640 * lerp(1.14, 1, e) * (1 + 0.035 * lc);
  emblem(c, P.id, ex + side * (1 - e) * -30, ey, size, ss(lc / 0.1), 0.85);
  // text
  const tx = side > 0 ? 1030 : W - 1030; const al = side > 0 ? "left" : "right"; const slide = (1 - eOutExpo((lc - 0.04) / 0.4)) * 70 * side;
  const ta = ss((lc - 0.04) / 0.18);
  txt(c, "PATHWAY", tx + slide * 1.4, 400, { align: al, size: 30, weight: 600, spacing: 18, color: col, alpha: ta });
  const name = P.name.toUpperCase(); const sz = fitSize(c, name, { size: 124, weight: 700, spacing: 6 }, 820);
  txt(c, name, tx + slide, 490, { align: al, size: sz, weight: 700, spacing: 6, color: "#ffffff", alpha: ta, glow: 30, glowColor: col });
  c.save(); c.globalAlpha = ta; const lw = 420 * eOutExpo((lc - 0.1) / 0.5); const g = c.createLinearGradient(tx, 0, tx + side * lw, 0); g.addColorStop(0, rgbaC(col, 1)); g.addColorStop(1, rgbaC(col, 0)); c.fillStyle = g; c.fillRect(side > 0 ? tx : tx - lw, 568, lw, 3); c.restore();
  const s = P.seqs; const line = `${s[9]}  ·  ${s[8]}  ·  ${s[7]}  …  ${s[1]}`;
  const lsz = fitSize(c, line, { font: "Cormorant Garamond", italic: true, weight: 500, size: 42, spacing: 1 }, 840);
  txt(c, line, tx + slide * 0.6, 625, { align: al, font: "Cormorant Garamond", italic: true, weight: 500, size: lsz, spacing: 1, color: "#e8e2d8", alpha: ss((lc - 0.15) / 0.25) * 0.95 });
  txt(c, `SEQUENCE 9  →  SEQUENCE 0`, tx + slide * 0.4, 685, { align: al, size: 22, weight: 600, spacing: 8, color: col, alpha: ss((lc - 0.25) / 0.25) * 0.75 });
}

// 4c. ring of all 22
function sRing(c, lt, t) {
  c.fillStyle = "#030208"; c.fillRect(0, 0, W, H);
  cover(c, IMG.titlebg, 1.3 - 0.05 * lt, 0.12);
  stars(c, t, 0.7, -lt * 10, 0);
  const e = eOutExpo(lt / 1.1); const items = [];
  PW_ORDER.forEach((id, i) => { const a = i / 22 * Math.PI * 2 + lt * 0.42 + (1 - e) * 2; const depth = (Math.sin(a) + 1) / 2; items.push({ id, x: W / 2 + Math.cos(a) * 820 * e, y: 545 + Math.sin(a) * 270 * e, depth }); });
  items.sort((a, b) => a.depth - b.depth);
  radial(c, W / 2, 540, 700, "#8a6cff", 0.18 * e);
  const drawItem = it => emblem(c, it.id, it.x, it.y, lerp(110, 250, it.depth) * (0.4 + 0.6 * e), lerp(0.3, 1, it.depth) * ss(lt / 0.3), 0.6);
  items.filter(i => i.depth < 0.5).forEach(drawItem);
  const ta = ss((lt - 0.35) / 0.4) * (1 - ss((lt - 3.5) / 0.25));
  c.save(); c.fillStyle = "rgba(0,0,0,0.35)"; c.globalAlpha = ta; c.beginPath(); c.ellipse(W / 2, 545, 560, 150, 0, 0, 7); c.filter = "blur(30px)"; c.fill(); c.restore();
  const cnt = Math.round(220 * eOutExpo((lt - 0.35) / 1.2));
  txt(c, `${cnt} SEQUENCES`, W / 2, 520, { size: 104, weight: 700, spacing: 10, color: "#ffffff", alpha: ta, glow: 32, glowColor: "#a68bff" });
  txt(c, "across twenty-two Pathways", W / 2, 612, { font: "Cormorant Garamond", italic: true, weight: 500, size: 46, color: "#e3daff", alpha: ta * ss((lt - 0.8) / 0.4) });
  items.filter(i => i.depth >= 0.5).forEach(drawItem);
}

// 5. abilities wall
function sAbilities(c, lt, t) {
  c.fillStyle = "#000"; c.fillRect(0, 0, W, H);
  const yh = 400; const A = 760 * 760 * 0.95; const Hw = WALL.height, Ww = WALL.width;
  const S = 4000 - lt * 210;
  c.save(); c.imageSmoothingEnabled = true;
  for (let y = yh + 70; y < H; y += 3) {
    const d0 = y - yh, d1 = y + 3 - yh; const w0 = A / d0, w1 = A / d1;
    let sy0 = S - w0, sy1 = S - w1; const sh = sy1 - sy0;
    const sx = d0 * 1.35 / (H - yh); const dw = Ww * sx; const dx = W / 2 - dw / 2;
    let a = ((sy0 % Hw) + Hw) % Hw;
    if (a + sh <= Hw) c.drawImage(WALL, 0, a, Ww, sh, dx, y, dw, 3);
    else { const h1 = Hw - a; const f = h1 / sh; c.drawImage(WALL, 0, a, Ww, h1, dx, y, dw, 3 * f); c.drawImage(WALL, 0, 0, Ww, sh - h1, dx, y + 3 * f, dw, 3 * (1 - f)); }
  }
  c.restore();
  // horizon fog & glow
  const fg = c.createLinearGradient(0, yh, 0, yh + 420); fg.addColorStop(0, "rgba(0,0,0,1)"); fg.addColorStop(1, "rgba(0,0,0,0)"); c.fillStyle = fg; c.fillRect(0, yh, W, 420);
  radial(c, W / 2, yh + 60, 900, "#7a4cff", 0.22);
  const sky = c.createLinearGradient(0, 0, 0, yh + 70); sky.addColorStop(0, "#04030a"); sky.addColorStop(1, "#000"); c.fillStyle = sky; c.fillRect(0, 0, W, yh + 70);
  stars(c, t, 0.45, -lt * 8, 0);
  // scanning highlight line sweeping toward camera
  for (let k = 0; k < 2; k++) { const p = ((lt * 0.45 + k * 0.5) % 1); const y = yh + 80 + eIn2(p) * (H - yh - 80); const g = c.createLinearGradient(0, y - 40, 0, y + 40); g.addColorStop(0, "rgba(160,120,255,0)"); g.addColorStop(.5, `rgba(190,160,255,${0.25 * (1 - p)})`); g.addColorStop(1, "rgba(160,120,255,0)"); c.save(); c.globalCompositeOperation = "lighter"; c.fillStyle = g; c.fillRect(0, y - 40, W, 80); c.restore(); }
  const ce = eOutExpo((lt - 0.05) / 2.2); const n = Math.round(450 * ce);
  const ta = ss(lt / 0.2) * (1 - ss((lt - 9.6) / 0.3));
  txt(c, `${n}+`, W / 2, 170, { size: 170, weight: 700, spacing: 6, color: "#ffe8b0", alpha: ta, glow: 40, glowColor: "#ff9f30", fill: goldGrad(c, 100, 240) });
  txt(c, "ABILITIES", W / 2, 305, { size: 54, weight: 600, spacing: 34, color: "#ffffff", alpha: ta * ss((lt - 0.3) / 0.4) });
  txt(c, "each with its own icon, effects and mechanics", W / 2, 362, { font: "Cormorant Garamond", italic: true, weight: 500, size: 34, color: "#d9d0f0", alpha: ta * ss((lt - 1.0) / 0.5) * (1 - ss((lt - 4.0) / 0.4)) });
  // featured pops
  const pos = [[330, 650], [1590, 650], [600, 850], [1320, 850], [330, 650], [1590, 650], [600, 850], [1320, 850], [960, 720]];
  FEATURED.forEach(([id, name], k) => {
    const t0 = bt(119 - 112 + k); const pl = lt - t0; if (pl < 0 || pl > 1.7) return;
    const f = ABILITIES.find(x => x.endsWith("/" + id + "_ability.png")) || ABILITIES.find(x => x.includes("/" + id)); if (!f) return;
    const e = eOutBack(pl / 0.3), a = ss(pl / 0.12) * (1 - ss((pl - 1.35) / 0.3)); const [px, py] = pos[k];
    const sz = 190 * e;
    c.save(); c.globalAlpha = a * 0.85; c.fillStyle = "rgba(10,6,20,0.85)"; c.strokeStyle = "rgba(200,170,255,0.7)"; c.lineWidth = 3;
    c.beginPath(); c.roundRect(px - sz * 0.62, py - sz * 0.62, sz * 1.24, sz * 1.24, 18); c.fill(); c.stroke(); c.restore();
    const ac = IMG[f].avg || (IMG[f].avg = avgColor(IMG[f]));
    radial(c, px, py, sz * 1.4, ac, 0.45 * a);
    pix(c, IMG[f], px, py, sz, sz, a);
    c.save(); c.globalAlpha = a * 0.8; c.fillStyle = "rgba(6,4,12,0.9)"; c.beginPath(); c.roundRect(px - 210, py + 133, 420, 54, 27); c.fill(); c.restore();
    txt(c, name.toUpperCase(), px, py + 161, { size: 32, weight: 600, spacing: 5, color: "#ffffff", alpha: a, glow: 14, glowColor: ac });
  });
}
function goldGrad(c, y0, y1) { const g = c.createLinearGradient(0, y0, 0, y1); g.addColorStop(0, "#fff8dc"); g.addColorStop(0.45, "#f1cf7a"); g.addColorStop(1, "#b07a2a"); return g; }

// 6. realms
function realmLabel(c, lt, kicker, name, tag, col) {
  const e = eOutExpo((lt - 0.08) / 0.5); const a = ss((lt - 0.05) / 0.25) * (1 - ss((lt - 2.3) / 0.2)); const x = 140 - (1 - e) * 60;
  const g = c.createLinearGradient(0, H - 380, 0, H); g.addColorStop(0, "rgba(0,0,0,0)"); g.addColorStop(1, "rgba(0,0,0,0.7)"); c.fillStyle = g; c.fillRect(0, H - 380, W, 380);
  txt(c, kicker, x, 800, { align: "left", size: 28, weight: 600, spacing: 16, color: col, alpha: a });
  txt(c, name, x, 878, { align: "left", size: 100, weight: 700, spacing: 6, color: "#ffffff", alpha: a, glow: 30, glowColor: col });
  txt(c, tag, x + 4, 955, { align: "left", font: "Cormorant Garamond", italic: true, weight: 500, size: 42, color: "#e9e4f2", alpha: a * ss((lt - 0.3) / 0.3) });
}
function sSpirit(c, lt, t) {
  c.fillStyle = "#01030a"; c.fillRect(0, 0, W, H);
  const z = 1 + lt * 0.06;
  c.save(); c.translate(W / 2, H / 2); c.scale(z, z); c.translate(-W / 2, -H / 2);
  tinted(c, CLOUD.ether, `hsl(${190 + lt * 20},90%,60%)`, img => tile(c, img, 3.2, lt * 40, lt * 15, 0.85, "lighter"));
  tinted(c, CLOUD.ether, `hsl(${290 + lt * 25},85%,62%)`, img => tile(c, img, 2.1, -lt * 60 + 200, 120 - lt * 20, 0.55, "lighter"));
  tinted(c, CLOUD.ether, `hsl(${140 + lt * 30},80%,55%)`, img => tile(c, img, 5.5, lt * 25 + 600, 300, 0.35, "lighter"));
  c.restore();
  // motes flying toward camera
  const r = R(91); c.save(); c.globalCompositeOperation = "lighter";
  for (let i = 0; i < 160; i++) { const x = (r() - .5) * 2, y = (r() - .5) * 1.2, z0 = r(); let zz = 1 - ((z0 + lt * 0.18) % 1); const p = 1 / (zz * 3 + 0.2); const px = W / 2 + x * W * 0.35 * p, py = H / 2 + y * H * 0.35 * p; glowDot(c, px, py, 1.5 * p + 1, `hsl(${(i * 37 + lt * 60) % 360},90%,72%)`, Math.min(1, (1 - zz) * 2) * 0.8); }
  c.restore();
  realmLabel(c, lt, "REALM", "THE SPIRIT WORLD", "A shifting plane of light, layered over our own", "#7fe7ff");
}
function sUnder(c, lt, t) {
  c.fillStyle = "#020403"; c.fillRect(0, 0, W, H);
  tinted(c, CLOUD.under, "#5f7d68", img => tile(c, img, 2.2, lt * 8, -lt * 6, 0.28, "lighter"));
  // gate
  const gx = W / 2 + 60, gy = 760, gw = 520, gh = 760;
  radial(c, gx, gy - 260, 700, "#7dffb0", 0.25);
  c.save(); c.globalCompositeOperation = "lighter"; const ig = c.createLinearGradient(0, gy - gh, 0, gy); ig.addColorStop(0, "rgba(140,255,190,0.0)"); ig.addColorStop(1, "rgba(140,255,190,0.55)"); c.fillStyle = ig;
  c.beginPath(); c.moveTo(gx - gw / 2 + 60, gy); c.lineTo(gx - gw / 2 + 60, gy - gh + 260); c.arc(gx, gy - gh + 260, gw / 2 - 60, Math.PI, 0); c.lineTo(gx + gw / 2 - 60, gy); c.fill(); c.restore();
  c.fillStyle = "#010201";
  c.fillRect(gx - gw / 2 - 30, gy - gh + 160, 90, gh - 160); c.fillRect(gx + gw / 2 - 60, gy - gh + 160, 90, gh - 160);
  c.beginPath(); c.arc(gx, gy - gh + 260, gw / 2 + 30, Math.PI, 0); c.arc(gx, gy - gh + 260, gw / 2 - 60, 0, Math.PI, true); c.fill();
  c.fillRect(0, gy - 20, W, 400);
  for (let k = -3; k <= 3; k++) { if (!k) continue; const px = gx + k * 270, hh = 150 + (3 - Math.abs(k)) * 25; c.fillRect(px - 6, gy - hh, 12, hh); radial(c, px, gy - hh - 6, 40, "#a8ffd0", 0.6); c.fillStyle = "#010201"; }
  tinted(c, CLOUD.white, "#9ad8b4", img => band(c, img, 4, lt * 30, 0, 0.3, "lighter", 520, 760));
  motes(c, lt, 22, 70, "#a8ffd0", { vy: -30, vx: 6, size: [2, 6], a: 0.65, wob: 30 });
  realmLabel(c, lt, "REALM", "THE UNDERWORLD", "Where the departed linger", "#8dffbc");
}
function sCastle(c, lt, t) {
  const g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, "#08090e"); g.addColorStop(0.6, "#3a3d48"); g.addColorStop(1, "#5a5d68"); c.fillStyle = g; c.fillRect(0, 0, W, H);
  stars(c, t, 0.3);
  radial(c, W / 2, 470, 760, "#c9cde0", 0.45, "source-over");
  emblem(c, "fool", W / 2, 230, 460, 0.16, 0.5);
  rays(c, W / 2, -100, 14, 1400, "#e8e6ff", 0.07, 1.57 + Math.sin(lt * 0.3) * 0.1, 0.03);
  band(c, CLOUD.gray, 4, -lt * 15, 200, 0.5, "source-over", 380, 620);
  const s = 1.0 + lt * 0.03; const cw = 1200 * s * 0.85, ch = 800 * s * 0.85;
  c.drawImage(CASTLE, W / 2 - cw / 2, 820 - ch + Math.sin(lt * 0.8) * 6, cw, ch);
  band(c, CLOUD.gray, 5, lt * 40, -640, 0.8, "source-over", 560, 760);
  band(c, CLOUD.gray, 3.5, -lt * 25, -760, 0.7, "source-over", 660, 860);
  band(c, CLOUD.white, 6, lt * 60, -840, 0.35, "lighter", 700, 950);
  motes(c, lt, 33, 40, "#ffffff", { vy: -10, vx: 20, size: [1, 3], a: 0.5 });
  realmLabel(c, lt, "REALM", "SEFIRAH CASTLE", "An ancient palace above the gray fog", "#d9dcf0");
}
function sAbyss(c, lt, t) {
  const g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, "#050001"); g.addColorStop(1, "#3a0204"); c.fillStyle = g; c.fillRect(0, 0, W, H);
  radial(c, W / 2, H + 200, 1100, "#ff2a0a", 0.45 + 0.08 * Math.sin(lt * 6));
  tinted(c, CLOUD.white, "#ff3a14", img => tile(c, img, 3, lt * 10, lt * 90, 0.35, "lighter"));
  tile(c, CLOUD.dark, 3.6, -lt * 12, lt * 120, 0.9);
  // spires
  const r = R(55); c.fillStyle = "#070000";
  for (let i = 0; i < 16; i++) { const x = r() * W, w = 40 + r() * 120, h = 200 + r() * 520; c.beginPath(); c.moveTo(x - w / 2, H); c.lineTo(x - w * 0.15, H - h * 0.7); c.lineTo(x + (r() - .5) * 30, H - h); c.lineTo(x + w * 0.2, H - h * 0.65); c.lineTo(x + w / 2, H); c.fill(); }
  motes(c, lt, 66, 110, "#ff7a2a", { vy: -160, vx: 20, size: [1.5, 5], a: 0.9, wob: 40 });
  motes(c, lt, 67, 30, "#ffd0a0", { vy: -260, vx: -10, size: [1, 3], a: 0.7, wob: 20 });
  emblem(c, "abyss", W / 2 + 420, 380, 520, 0.18 + 0.05 * Math.sin(lt * 4), 0.6);
  realmLabel(c, lt, "REALM", "THE ABYSS", "Depravity without end", "#ff5a3a");
}
function sMirror(c, lt, t) {
  // build source pattern in T, then kaleidoscope
  TX.save(); TX.globalCompositeOperation = "source-over"; TX.fillStyle = "#04060c"; TX.fillRect(0, 0, W, H);
  tinted(TX, CLOUD.ether, "#bcd4ff", img => tile(TX, img, 2.5, lt * 50, lt * 30, 0.8, "lighter"));
  tinted(TX, CLOUD.white, "#7c8cff", img => tile(TX, img, 3, -lt * 40, 100, 0.4, "lighter"));
  emblem(TX, "door", W / 2 + 200 + Math.cos(lt) * 120, H / 2 - 120, 420, 0.5, 0.4);
  TX.restore();
  c.fillStyle = "#000"; c.fillRect(0, 0, W, H);
  const n = 10, cx = W / 2, cy = H / 2 - 40, rad = 1300;
  for (let i = 0; i < n; i++) {
    c.save(); c.translate(cx, cy); c.rotate(i * Math.PI * 2 / n + lt * 0.12); if (i % 2) c.scale(1, -1);
    c.beginPath(); c.moveTo(0, 0); c.lineTo(rad, -rad * Math.tan(Math.PI / n) - 2); c.lineTo(rad, rad * Math.tan(Math.PI / n) + 2); c.closePath(); c.clip();
    c.drawImage(T, -W / 2 + 200, -H / 2 + 60); c.restore();
  }
  c.save(); c.globalCompositeOperation = "lighter"; c.strokeStyle = "rgba(220,235,255,0.25)"; c.lineWidth = 2;
  for (let i = 0; i < n; i++) { const a = i * Math.PI * 2 / n + lt * 0.12; c.beginPath(); c.moveTo(cx, cy); c.lineTo(cx + Math.cos(a) * rad, cy + Math.sin(a) * rad); c.stroke(); }
  c.restore();
  // flying shards
  const r = R(71); c.save(); c.globalCompositeOperation = "lighter";
  for (let i = 0; i < 26; i++) { const a = r() * 6.283, sp = 200 + r() * 600, d = (r() * 400 + sp * lt); const x = cx + Math.cos(a) * d, y = cy + Math.sin(a) * d; const s = 20 + r() * 50; c.save(); c.translate(x, y); c.rotate(lt * (r() - .5) * 6 + a); const g = c.createLinearGradient(-s, -s, s, s); g.addColorStop(0, "rgba(255,255,255,0.0)"); g.addColorStop(.5, "rgba(220,235,255,0.55)"); g.addColorStop(1, "rgba(255,255,255,0.0)"); c.fillStyle = g; c.beginPath(); c.moveTo(-s, -s * .3); c.lineTo(s * .6, -s); c.lineTo(s, s * .4); c.lineTo(-s * .2, s); c.fill(); c.restore(); }
  c.restore();
  realmLabel(c, lt, "REALM", "THE MIRROR WORLD", "Every reflection hides another world", "#c9dcff");
}
function sMore(c, lt, t) {
  c.fillStyle = "#020208"; c.fillRect(0, 0, W, H);
  cover(c, IMG.titlebg, 1.2 + lt * 0.03, 0.14);
  stars(c, t, 0.7, -lt * 15, 0);
  tinted(c, CLOUD.white, "#6b5cff", img => tile(c, img, 5, lt * 30, 0, 0.12, "lighter"));
  txt(c, "AND MANY MORE REALMS", W / 2, 300, { size: 34, weight: 600, spacing: 22, color: "#b9a8ff", alpha: ss(lt / 0.2) });
  const names = ["DREAM MAZE", "DEEP SPACE", "HISTORICAL VOID", "SPACE-TIME LABYRINTH", "CONCEALMENT WORLD"];
  names.forEach((n, k) => { const t0 = 0.12 + k * 0.3; const a = ss((lt - t0) / 0.25); const y = 400 + k * 92; txt(c, n, W / 2 + (1 - eOutExpo((lt - t0) / 0.4)) * 40, y, { size: 62, weight: 600, spacing: 10, color: "#ffffff", alpha: a, glow: 20, glowColor: "#8f7bff" }); });
}

// 7. climax converge
function sClimax(c, lt, t) {
  c.fillStyle = "#010103"; c.fillRect(0, 0, W, H);
  // warp stars
  const r = R(17); const spd = 0.15 + 1.4 * eIn2(lt / 4.8);
  c.save(); c.globalCompositeOperation = "lighter"; c.lineCap = "round";
  for (let i = 0; i < 420; i++) {
    const x = (r() - .5) * 2, y = (r() - .5) * 2, z0 = r(); const zt = lt * 0.12 + lt * lt * 0.06;
    const z = 1 - ((z0 + zt) % 1); const z2 = Math.min(1, z + 0.02 * spd);
    const p = 1 / (z * 2.2 + 0.05), p2 = 1 / (z2 * 2.2 + 0.05);
    const px = W / 2 + x * W * 0.3 * p, py = H / 2 + y * H * 0.3 * p, qx = W / 2 + x * W * 0.3 * p2, qy = H / 2 + y * H * 0.3 * p2;
    c.strokeStyle = `rgba(220,210,255,${Math.min(1, (1 - z) * 1.5) * 0.8})`; c.lineWidth = 1 + 2 * (1 - z); c.beginPath(); c.moveTo(qx, qy); c.lineTo(px, py); c.stroke();
  }
  c.restore();
  const k = eIn3(lt / 4.6);
  radial(c, W / 2, H / 2 - 40, 120 + 900 * k, "#ffe2a8", 0.25 + 0.75 * k);
  rays(c, W / 2, H / 2 - 40, 30, 1600, "#ffd890", 0.05 + 0.25 * k, lt * 0.4);
  PW_ORDER.forEach((id, i) => {
    const a0 = i / 22 * Math.PI * 2; const a = a0 + lt * 0.5 + lt * lt * 0.12;
    const rr = 960 * (1 - eIn2(lt / 4.7)) + 30 * (1 - k); const x = W / 2 + Math.cos(a) * rr, y = H / 2 - 40 + Math.sin(a) * rr * 0.62;
    emblem(c, id, x, y, 90 + rr * 0.17, ss(lt / 0.4) * (1 - ss((lt - 4.5) / 0.25)), 0.8);
  });
  reveal(c, "Climb the Sequences.", W / 2, 930, lt, 0.1, 2.35, { font: "Cormorant Garamond", italic: true, weight: 500, size: 70, color: "#fff4df", spacing: 2, drift: 2, glow: 26, glowColor: "#ffb347", fo: 0.25 });
  reveal(c, "BECOME A GOD.", W / 2, 930, lt, 2.5, 4.6, { size: 100, weight: 700, color: "#ffffff", spacing: 12, drift: 6, glow: 36, glowColor: "#ffcf6a", fi: 0.3, fo: 0.15 });
  c.fillStyle = `rgba(0,0,0,${ss((lt - 4.62) / 0.12)})`; c.fillRect(0, 0, W, H);
}

// 8. title card
function sEnd(c, lt, t) {
  c.fillStyle = "#000"; c.fillRect(0, 0, W, H);
  cover(c, IMG.titlebg, lerp(1.2, 1.06, eOut3(lt / 8)), 0.62);
  const dg = c.createRadialGradient(W / 2, 520, 0, W / 2, 520, 900); dg.addColorStop(0, "rgba(0,0,0,0.72)"); dg.addColorStop(1, "rgba(0,0,0,0.25)"); c.fillStyle = dg; c.fillRect(0, 0, W, H);
  radial(c, W / 2, 460, 800, "#ffcf6a", 0.12 + 0.3 * Math.exp(-lt * 1.5));
  const e = eOutExpo(lt / 1.0);
  c.save(); c.translate(W / 2, 455); const s = lerp(1.15, 1, e) + 0.012 * lt; c.scale(s, s);
  txt(c, "LOTMCRAFT", 0, 0, { size: 200, weight: 900, spacing: 26, alpha: e, fill: goldGrad(c, -100, 100), glow: 50, glowColor: "rgba(255,190,90,0.7)" });
  // shine sweep
  const sp = (lt - 1.1) / 1.1; if (sp > 0 && sp < 1) {
    c.save(); setFont(c, { size: 200, weight: 900, spacing: 26 }); c.textAlign = "center"; c.textBaseline = "middle";
    TX.globalCompositeOperation = "source-over"; TX.clearRect(0, 0, W, H); TX.save(); TX.translate(W / 2, H / 2); setFont(TX, { size: 200, weight: 900, spacing: 26 }); TX.textAlign = "center"; TX.textBaseline = "middle"; TX.fillStyle = "#fff"; TX.fillText("LOTMCRAFT", 13, 0);
    TX.globalCompositeOperation = "source-in"; const sx = lerp(-900, 900, sp); const g = TX.createLinearGradient(sx - 160, -100, sx + 160, 100); g.addColorStop(0, "rgba(255,255,255,0)"); g.addColorStop(.5, "rgba(255,255,255,0.9)"); g.addColorStop(1, "rgba(255,255,255,0)"); TX.fillStyle = g; TX.fillRect(-W / 2, -H / 2, W, H); TX.restore();
    c.globalCompositeOperation = "lighter"; c.drawImage(T, -W / 2, -H / 2); c.restore();
  }
  c.restore();
  const lw = 760 * eOutExpo((lt - 0.5) / 1.0);
  c.save(); const lg = c.createLinearGradient(W / 2 - lw / 2, 0, W / 2 + lw / 2, 0); lg.addColorStop(0, "rgba(240,200,120,0)"); lg.addColorStop(.5, "rgba(240,200,120,0.95)"); lg.addColorStop(1, "rgba(240,200,120,0)"); c.fillStyle = lg; c.fillRect(W / 2 - lw / 2, 588, lw, 2);
  c.translate(W / 2, 589); c.rotate(Math.PI / 4); c.fillStyle = `rgba(255,220,150,${ss((lt - 0.6) / 0.3)})`; c.fillRect(-7, -7, 14, 14); c.restore();
  reveal(c, "A LORD OF THE MYSTERIES MOD", W / 2, 655, lt, 0.8, 99, { size: 40, weight: 600, spacing: 16, color: "#f3e6cc", glow: 14, glowColor: "rgba(0,0,0,0.9)", stagger: 0.025, fo: 0 });
  reveal(c, "NeoForge  ·  Minecraft 1.21.1", W / 2, 728, lt, 1.6, 99, { font: "Cormorant Garamond", weight: 500, size: 40, color: "#e9dcc0", spacing: 3, glow: 12, glowColor: "rgba(0,0,0,0.9)", fo: 0 });
  txt(c, "Inspired by Lord of the Mysteries by Cuttlefish That Loves Diving  ·  Unofficial fan project", W / 2, 1025, { font: "Cormorant Garamond", italic: true, weight: 500, size: 25, color: "#bdb3a2", alpha: ss((lt - 2.4) / 0.8) * 0.9 });
  c.fillStyle = `rgba(0,0,0,${ss((lt - 6.3) / 2.0)})`; c.fillRect(0, 0, W, H);
}

// ===================== timeline =====================
const SCENES = [
  { a: 0, b: bt(24), fn: sOpen },
  { a: bt(24), b: bt(36), fn: sBrew, fo: 0.3 },
  { a: bt(36) - 0.3, b: bt(44), fn: sDigest, fi: 0.3, glitch: t => { const lc = t - bt(40); if (lc < 0) return 0; return [0, 0.85, 1.7, 2.45, 3.1, 3.7].reduce((s, d) => s + (lc >= d && lc < d + 0.12 ? 1 : 0), 0) * 0.8 + (lc < 0.25 ? 1 : 0); } },
  { a: bt(44), b: bt(56), fn: sLadder },
  { a: bt(56), b: bt(60), fn: sFool, fo: 0.35 },
  { a: bt(60) - 0.35, b: bt(64), fn: sTitle22, fi: 0.35 },
  { a: bt(64), b: bt(106), fn: sMontage },
  { a: bt(106), b: bt(112), fn: sRing },
  { a: bt(112), b: bt(128), fn: sAbilities },
  { a: bt(128), b: bt(132), fn: sSpirit },
  { a: bt(132), b: bt(136), fn: sUnder },
  { a: bt(136), b: bt(140), fn: sCastle },
  { a: bt(140), b: bt(144), fn: sAbyss },
  { a: bt(144), b: bt(148), fn: sMirror },
  { a: bt(148), b: bt(152), fn: sMore },
  { a: bt(152), b: bt(160), fn: sClimax },
  { a: bt(160), b: DURATION, fn: sEnd },
];
function flashAt(t) { let f = 0; for (const [b, fl] of HITS) { const d = t - bt(b); if (d >= 0 && d < 1.2) f += fl * Math.exp(-d / 0.09); } return Math.min(1, f); }
function shakeAt(t) {
  let s = 0; for (const [b, , sh] of HITS) { const d = t - bt(b); if (d >= 0 && d < 1.5) s += sh * Math.exp(-d * 7); }
  if (t > bt(53) && t < bt(56)) s += 0.6 * eIn2((t - bt(53)) / bt(3));
  if (t > bt(155) && t < bt(160) - 0.15) s += 0.5 * eIn2((t - bt(155)) / bt(5));
  return s;
}
let frameNo = 0;
function render(t) {
  X.setTransform(1, 0, 0, 1, 0, 0); X.globalAlpha = 1; X.globalCompositeOperation = "source-over"; X.filter = "none"; X.fillStyle = "#000"; X.fillRect(0, 0, W, H);
  const sh = shakeAt(t) * 16; const dx = (Math.sin(t * 91.3) + Math.sin(t * 57.1)) * 0.5 * sh, dy = (Math.sin(t * 77.7) + Math.cos(t * 43.3)) * 0.5 * sh;
  const zoom = 1 + Math.abs(sh) * 2.2 / W;
  for (const sc of SCENES) {
    if (t < sc.a || t >= sc.b) continue;
    LX.setTransform(1, 0, 0, 1, 0, 0); LX.globalAlpha = 1; LX.globalCompositeOperation = "source-over"; LX.filter = "none"; LX.imageSmoothingEnabled = true; LX.fillStyle = "#000"; LX.fillRect(0, 0, W, H);
    LX.save(); sc.fn(LX, t - sc.a, t); LX.restore();
    LX.setTransform(1, 0, 0, 1, 0, 0); LX.globalAlpha = 1; LX.globalCompositeOperation = "source-over"; LX.shadowBlur = 0;
    if (sc.glitch) glitch(LX, t, sc.glitch(t));
    const a = Math.min(sc.fi ? ss((t - sc.a) / sc.fi) : 1, sc.fo ? ss((sc.b - t) / sc.fo) : 1);
    X.setTransform(zoom, 0, 0, zoom, W / 2 * (1 - zoom) + dx, H / 2 * (1 - zoom) + dy);
    X.globalAlpha = a; X.drawImage(L, 0, 0); X.globalAlpha = 1;
  }
  X.setTransform(1, 0, 0, 1, 0, 0);
  const f = flashAt(t); if (f > 0.003) { X.globalCompositeOperation = "lighter"; X.fillStyle = `rgba(255,248,235,${f})`; X.fillRect(0, 0, W, H); }
  X.globalCompositeOperation = "source-over"; X.drawImage(VIG, 0, 0);
  X.globalCompositeOperation = "overlay"; X.globalAlpha = 0.07; X.drawImage(GRAIN[Math.floor(t * FPS) % GRAIN.length], 0, 0, W, H);
  X.globalAlpha = 1; X.globalCompositeOperation = "source-over";
}
window.READY = loadAll().then(() => "ok").catch(e => "ERR " + e.stack);
