// usage: node render.js sheet name t1 t2 ... | node render.js audio | node render.js video [workers] [fps] [from] [to]
const start = require('./server'), pp = require('puppeteer-core'), { spawn } = require('child_process'), fs = require('fs'), path = require('path');
const FF = require('ffmpeg-static');
const CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe';
async function page(b) {
  const p = await b.newPage(); await p.setViewport({ width: 1920, height: 1080 });
  p.on('console', m => { if (m.type() === 'error' || m.type() === 'warning') console.log('[page]', m.text()); });
  p.on('pageerror', e => console.log('[pageerror]', e.message));
  await p.goto('http://localhost:' + (8765 + (process.env.PORT_OFF|0)) + '/trailer.html');
  const r = await p.evaluate(() => window.READY); if (r !== 'ok') throw new Error(r); return p;
}
(async () => {
  const [mode, ...args] = process.argv.slice(2);
  fs.mkdirSync('out', { recursive: true }); fs.mkdirSync('frames', { recursive: true });
  const s = await start();
  const b = await pp.launch({ executablePath: CHROME, headless: true, protocolTimeout: 900000, args: ['--ignore-gpu-blocklist', '--enable-gpu-rasterization'] });
  try {
    if (mode === 'sheet') {
      const name = args[0]; const ts = args.slice(1).map(parseFloat); const p = await page(b);
      const t0 = Date.now();
      const d = await p.evaluate(ts => {
        const cols = 3, w = 640, h = 360, rows = Math.ceil(ts.length / cols); const s = document.createElement('canvas'); s.width = cols * w; s.height = rows * h; const x = s.getContext('2d'); x.font = 'bold 22px sans-serif';
        ts.forEach((t, i) => { render(t); x.drawImage(C, (i % cols) * w, Math.floor(i / cols) * h, w, h); x.fillStyle = '#ff0'; x.fillText(t.toFixed(2), (i % cols) * w + 6, Math.floor(i / cols) * h + 24); });
        return s.toDataURL('image/jpeg', 0.88);
      }, ts);
      fs.writeFileSync(path.join('frames', name + '.jpg'), Buffer.from(d.split(',')[1], 'base64'));
      console.log('sheet', name, ((Date.now() - t0) / ts.length).toFixed(0), 'ms/frame');
    } else if (mode === 'still') {
      const p = await page(b); const t = parseFloat(args[0]);
      const d = await p.evaluate(t => { render(t); return C.toDataURL('image/jpeg', 0.9); }, t);
      fs.writeFileSync(path.join('frames', `still_${t}.jpg`), Buffer.from(d.split(',')[1], 'base64'));
    } else if (mode === 'audio') {
      const p = await page(b); const r = await p.evaluate(() => renderScore()); console.log(r);
    } else if (mode === 'video') {
      const workers = parseInt(args[0] || '4'), fps = parseInt(args[1] || '30');
      const dur = await (await page(b)).evaluate(() => DURATION);
      const total = Math.ceil(dur * fps); const per = Math.ceil(total / workers); const t0 = Date.now(); let done = 0;
      await Promise.all(Array.from({ length: workers }, async (_, w) => {
        const p = await page(b); const f0 = w * per, f1 = Math.min(total, f0 + per);
        const ff = spawn(FF, ['-y', '-loglevel', 'error', '-f', 'image2pipe', '-framerate', String(fps), '-c:v', 'png', '-i', '-', '-c:v', 'libx264', '-preset', 'slow', '-crf', '16', '-pix_fmt', 'yuv420p', '-tune', 'film', '-r', String(fps), path.join('out', `seg${w}.mp4`)], { stdio: ['pipe', 'inherit', 'inherit'] });
        for (let f = f0; f < f1; f++) {
          const d = await p.evaluate(t => { render(t); return C.toDataURL('image/png'); }, f / fps);
          const buf = Buffer.from(d.slice(22), 'base64'); if (!ff.stdin.write(buf)) await new Promise(r => ff.stdin.once('drain', r));
          if (++done % 150 === 0) { const el = (Date.now() - t0) / 1000; console.log(`${done}/${total} frames, ${el.toFixed(0)}s elapsed, eta ${(el / done * (total - done)).toFixed(0)}s`); }
        }
        ff.stdin.end(); await new Promise(r => ff.on('close', r));
      }));
      fs.writeFileSync(path.join('out', 'segs.txt'), Array.from({ length: workers }, (_, w) => `file 'seg${w}.mp4'`).join('\n'));
      await new Promise((r, j) => {
        const ff = spawn(FF, ['-y', '-loglevel', 'error', '-f', 'concat', '-safe', '0', '-i', path.join('out', 'segs.txt'), '-i', path.join('out', 'score.wav'), '-c:v', 'copy', '-c:a', 'aac', '-b:a', '256k', '-shortest', '-movflags', '+faststart', path.join('out', 'LOTMCraft_Trailer.mp4')], { stdio: 'inherit' });
        ff.on('close', c => c ? j(new Error('ffmpeg ' + c)) : r());
      });
      console.log('done in', ((Date.now() - t0) / 1000).toFixed(0), 's');
    }
  } finally { await b.close(); s.close(); }
})().catch(e => { console.error(e); process.exit(1); });
