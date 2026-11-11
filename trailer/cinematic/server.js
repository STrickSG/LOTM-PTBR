// Tiny static server for the renderer: mod textures (/tex/), extracted footage frames (/footage/), page files.
const http = require('http'), fs = require('fs'), path = require('path');
const TEX = path.resolve(__dirname, '../../src/main/resources/assets/lotmcraft/textures');
const ROOT = __dirname;
const types = { '.png': 'image/png', '.html': 'text/html', '.js': 'text/javascript', '.json': 'application/json', '.jpg': 'image/jpeg' };
let LISTCACHE = null;
function list() {
  if (LISTCACHE) return LISTCACHE;
  const out = {};
  for (const d of ['abilities', 'item']) {
    out[d] = [];
    (function walk(p, rel) { for (const e of fs.readdirSync(p, { withFileTypes: true })) { if (e.isDirectory()) walk(path.join(p, e.name), rel + e.name + '/'); else if (e.name.endsWith('.png')) out[d].push(rel + e.name); } })(path.join(TEX, d), d + '/');
  }
  return LISTCACHE = JSON.stringify(out);
}
module.exports = function start(port = 8775) {
  return new Promise(r => {
    const s = http.createServer((q, res) => {
      const u = decodeURIComponent(q.url.split('?')[0]);
      if (q.method === 'POST' && u.startsWith('/save/')) {
        const ch = []; q.on('data', d => ch.push(d));
        q.on('end', () => { fs.mkdirSync(path.join(ROOT, 'out'), { recursive: true }); fs.writeFileSync(path.join(ROOT, 'out', path.basename(u)), Buffer.concat(ch)); res.end('ok'); });
        return;
      }
      if (u === '/list') { res.setHeader('content-type', 'application/json'); return res.end(list()); }
      if (u === '/manifest') {
        const m = path.join(ROOT, 'footage', '_frames', 'manifest.json');
        res.setHeader('content-type', 'application/json'); return res.end(fs.existsSync(m) ? fs.readFileSync(m) : '{}');
      }
      const f = u.startsWith('/tex/') ? path.join(TEX, u.slice(5)) : path.join(ROOT, u === '/' ? 'trailer.html' : u);
      if (!path.resolve(f).startsWith(ROOT) && !path.resolve(f).startsWith(TEX)) { res.statusCode = 403; return res.end(); }
      fs.readFile(f, (e, b) => { if (e) { res.statusCode = 404; return res.end(); } res.setHeader('content-type', types[path.extname(f)] || 'application/octet-stream'); res.end(b); });
    }).listen(port + (process.env.PORT_OFF | 0), () => r(s));
  });
};
