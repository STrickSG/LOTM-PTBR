// usage:
//   node render.js prep                      extract frames from footage/<SHOT>.mp4 (run after adding/changing clips)
//   node render.js audio                     render the score to out/score.wav
//   node render.js sheet <name> t1 t2 ...    contact sheet of frames at the given seconds -> frames/<name>.jpg
//   node render.js video [workers]           render picture + mux score -> out/LOTMCraft_Cinematic_Trailer.mp4
const start = require('./server'), pp = require('puppeteer-core'), { spawn, spawnSync } = require('child_process'), fs = require('fs'), path = require('path');
const FF = require('ffmpeg-static');
const TL = require('./timeline');
const CHROME = ['C:/Program Files/Google/Chrome/Application/chrome.exe', 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'].find(p => fs.existsSync(p));
const SRC_FPS = 60;

async function page(b) {
  const p = await b.newPage(); await p.setViewport({ width: 1920, height: 1080 });
  p.on('console', m => { if (m.type() === 'error' || m.type() === 'warning') console.log('[page]', m.text()); });
  p.on('pageerror', e => console.log('[pageerror]', e.message));
  await p.goto('http://localhost:' + (8775 + (process.env.PORT_OFF | 0)) + '/trailer.html');
  const r = await p.evaluate(() => window.READY); if (r !== 'ok') throw new Error(r);
  if (process.env.FILM_OFF) await p.evaluate(() => { FILM = false; }); // old treatment, for before/after sheets
  return p;
}

function prep() {
  const dir = path.join(__dirname, 'footage'), outDir = path.join(dir, '_frames');
  const cuts = fs.existsSync(path.join(dir, 'cuts.json')) ? JSON.parse(fs.readFileSync(path.join(dir, 'cuts.json'), 'utf8')) : {};
  const old = fs.existsSync(path.join(outDir, 'manifest.json')) ? JSON.parse(fs.readFileSync(path.join(outDir, 'manifest.json'), 'utf8')) : {};
  const manifest = {}; let found = 0;
  for (const s of TL.SHOTS.filter(s => s.kind === 'game')) {
    const c = cuts[s.id] || {};
    // cuts.json may name the clip ("file": "sun.mp4"); otherwise footage/<ID>.<ext>
    const file = c.file ? path.join(dir, c.file) : ['.mp4', '.mov', '.mkv', '.webm'].map(e => path.join(dir, s.id + e)).find(f => fs.existsSync(f));
    if (c.file && !fs.existsSync(file)) { console.log(`${s.id}: cuts.json names ${c.file}, which doesn't exist`); continue; }
    if (!file) continue; found++;
    const info = spawnSync(FF, ['-hide_banner', '-i', file], { encoding: 'utf8' }).stderr;
    const dm = /Duration: (\d+):(\d+):([\d.]+)/.exec(info); const clipDur = dm ? (+dm[1]) * 3600 + (+dm[2]) * 60 + (+dm[3]) : 0;
    const speed = c.speed ?? s.speed ?? 1;
    const need = TL.bt(s.b - s.a) * speed + 0.3;
    const inPt = c.in ?? Math.max(0, (clipDur - need) / 2); // default: centre of the clip
    const stamp = `${file}|${fs.statSync(file).mtimeMs}|${inPt}|${speed}`;
    const target = path.join(outDir, s.id);
    if (old[s.id] && old[s.id].stamp === stamp && fs.existsSync(target)) { manifest[s.id] = old[s.id]; console.log(s.id, 'cached'); continue; }
    fs.rmSync(target, { recursive: true, force: true }); fs.mkdirSync(target, { recursive: true });
    const r = spawnSync(FF, ['-y', '-loglevel', 'error', '-ss', String(inPt), '-i', file, '-t', String(need),
      '-vf', `fps=${SRC_FPS},scale=1920:1080:force_original_aspect_ratio=increase:flags=lanczos,crop=1920:1080`, '-q:v', '2', path.join(target, '%05d.jpg')], { stdio: 'inherit' });
    if (r.status) { console.log(s.id, 'ffmpeg failed'); continue; }
    const count = fs.readdirSync(target).filter(f => f.endsWith('.jpg')).length;
    manifest[s.id] = { count, fps: SRC_FPS, speed, in: inPt, clipDur, stamp };
    console.log(`${s.id}: ${path.basename(file)} in=${inPt.toFixed(2)}s speed=${speed} -> ${count} frames${clipDur < need + inPt ? '  (WARNING: clip shorter than needed)' : ''}`);
  }
  fs.mkdirSync(outDir, { recursive: true });
  for (const d of fs.readdirSync(outDir)) if (d !== 'manifest.json' && !manifest[d]) fs.rmSync(path.join(outDir, d), { recursive: true, force: true }); // clips that were removed
  fs.writeFileSync(path.join(outDir, 'manifest.json'), JSON.stringify(manifest, null, 1));
  console.log(`${found} of ${TL.SHOTS.filter(s => s.kind === 'game').length} in-game shots have footage.`);
}

(async () => {
  const [mode, ...args] = process.argv.slice(2);
  if (mode === 'prep') return prep();
  fs.mkdirSync(path.join(__dirname, 'out'), { recursive: true }); fs.mkdirSync(path.join(__dirname, 'frames'), { recursive: true });
  process.chdir(__dirname);
  const s = await start();
  const b = await pp.launch({ executablePath: CHROME, headless: true, protocolTimeout: 1800000, args: ['--ignore-gpu-blocklist', '--enable-gpu-rasterization', '--autoplay-policy=no-user-gesture-required'] });
  try {
    if (mode === 'sheet') {
      const name = args[0]; const ts = args.slice(1).map(parseFloat); const p = await page(b);
      const d = await p.evaluate(async ts => {
        const cols = 3, w = 640, h = 360, rows = Math.ceil(ts.length / cols); const s = document.createElement('canvas'); s.width = cols * w; s.height = rows * h; const x = s.getContext('2d'); x.font = 'bold 22px sans-serif';
        for (const [i, t] of ts.entries()) { await prep(t); render(t); x.drawImage(C, (i % cols) * w, Math.floor(i / cols) * h, w, h); x.fillStyle = '#ff0'; x.fillText(t.toFixed(2), (i % cols) * w + 6, Math.floor(i / cols) * h + 24); }
        return s.toDataURL('image/jpeg', 0.88);
      }, ts);
      fs.writeFileSync(path.join('frames', name + '.jpg'), Buffer.from(d.split(',')[1], 'base64')); console.log('sheet', name);
    } else if (mode === 'board') { // one key frame per shot -> frames/storyboard.jpg
      const KEY = { S01: 0.75, S06: 0.7, B1: 0.2, S09: 0.75, S10: 0.35 };
      const items = TL.SHOTS.map(s => ({ id: s.id, t: TL.bt(s.a) + TL.bt(s.b - s.a) * (KEY[s.id] ?? (s.st ? 0.1 : 0.55)), label: s.id + '  ' + (s.kind === 'gen' ? 'GENERATED' : 'IN-GAME') }));
      const p = await page(b);
      const d = await p.evaluate(async items => {
        const cols = 4, w = 480, h = 270, lab = 34, rows = Math.ceil(items.length / cols); const s = document.createElement('canvas'); s.width = cols * w; s.height = rows * (h + lab); const x = s.getContext('2d');
        x.fillStyle = '#0b0b0e'; x.fillRect(0, 0, s.width, s.height);
        for (const [i, it] of items.entries()) {
          await prep(it.t); render(it.t); const cx = (i % cols) * w, cy = Math.floor(i / cols) * (h + lab);
          x.drawImage(C, cx + 4, cy + lab, w - 8, h - 8);
          x.font = '600 18px Cinzel'; x.fillStyle = it.label.includes('GEN') ? '#d9b8ff' : '#ffd27a';
          const m = Math.floor(it.t / 60), sec = (it.t % 60).toFixed(1).padStart(4, '0');
          x.fillText(`${it.label}   ${m}:${sec}`, cx + 8, cy + 24);
        }
        return s.toDataURL('image/jpeg', 0.86);
      }, items);
      fs.writeFileSync(path.join('frames', 'storyboard.jpg'), Buffer.from(d.split(',')[1], 'base64')); console.log('storyboard written');
    } else if (mode === 'still') {
      const p = await page(b); const t = parseFloat(args[0]);
      const d = await p.evaluate(async t => { await prep(t); render(t); return C.toDataURL('image/jpeg', 0.92); }, t);
      fs.writeFileSync(path.join('frames', `still_${args[1] || t}.jpg`), Buffer.from(d.split(',')[1], 'base64'));
    } else if (mode === 'audio') {
      const p = await page(b); const r = await p.evaluate(() => renderScore()); console.log(r);
    } else if (mode === 'video') {
      const workers = parseInt(args[0] || '4'), fps = TL.FPS;
      const total = Math.ceil(TL.DURATION * fps); const per = Math.ceil(total / workers); const t0 = Date.now(); let done = 0;
      await Promise.all(Array.from({ length: workers }, async (_, w) => {
        const p = await page(b); const f0 = w * per, f1 = Math.min(total, f0 + per);
        const ff = spawn(FF, ['-y', '-loglevel', 'error', '-f', 'image2pipe', '-framerate', String(fps), '-c:v', 'mjpeg', '-i', '-', '-c:v', 'libx264', '-preset', 'slow', '-crf', '16', '-pix_fmt', 'yuv420p', '-tune', 'film', '-r', String(fps), path.join('out', `seg${w}.mp4`)], { stdio: ['pipe', 'inherit', 'inherit'] });
        for (let f = f0; f < f1; f++) {
          const d = await p.evaluate(async t => { await prep(t); render(t); return C.toDataURL('image/jpeg', 0.95); }, f / fps);
          const buf = Buffer.from(d.slice(d.indexOf(',') + 1), 'base64'); if (!ff.stdin.write(buf)) await new Promise(r => ff.stdin.once('drain', r));
          if (++done % 200 === 0) { const el = (Date.now() - t0) / 1000; console.log(`${done}/${total} frames, ${el.toFixed(0)}s elapsed, eta ${(el / done * (total - done)).toFixed(0)}s`); }
        }
        ff.stdin.end(); await new Promise(r => ff.on('close', r));
      }));
      fs.writeFileSync(path.join('out', 'segs.txt'), Array.from({ length: workers }, (_, w) => `file 'seg${w}.mp4'`).join('\n'));
      await new Promise((r, j) => {
        const ff = spawn(FF, ['-y', '-loglevel', 'error', '-f', 'concat', '-safe', '0', '-i', path.join('out', 'segs.txt'), '-i', path.join('out', 'score.wav'), '-c:v', 'copy', '-c:a', 'aac', '-b:a', '256k', '-shortest', '-movflags', '+faststart', path.join('out', 'LOTMCraft_Cinematic_Trailer.mp4')], { stdio: 'inherit' });
        ff.on('close', c => c ? j(new Error('ffmpeg ' + c)) : r());
      });
      console.log('done in', ((Date.now() - t0) / 1000).toFixed(0), 's');
    }
  } finally { await b.close(); s.close(); }
})().catch(e => { console.error(e); process.exit(1); });
