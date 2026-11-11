// node mobs.js -> mobs.json
// Parses the mod's Java entity models (Mojang/Blockbench createBodyLayer format) into cubes + part transforms,
// so the trailer can render every custom mob in 3D with its real texture (see bestiary.js).
const fs = require('fs'), path = require('path');
const SRC = path.resolve(__dirname, '../../src/main');
const CLIENT = path.join(SRC, 'java/de/jakob/lotm/entity/client');
const TEX = path.join(SRC, 'resources/assets/lotmcraft/textures');
const LANG = JSON.parse(fs.readFileSync(path.join(SRC, 'resources/assets/lotmcraft/lang/en_us.json'), 'utf8'));

// mob id -> [model file, group]. Groups decide which tableau a mob appears in.
const MOBS = {
  six_winged_gargoyle: ['forsaken_land/SixWingedGargoyleModel.java', 'forsaken'],
  swamp_giant: ['forsaken_land/SwampGiantModel.java', 'forsaken'],
  black_hunting_giant_lizard: ['forsaken_land/BlackHuntingGiantLizardModel.java', 'forsaken'],
  deep_sea_naga: ['forsaken_land/DeepSeaNagaModel.java', 'forsaken'],
  shadow_lurker: ['forsaken_land/ShadowLurkerModel.java', 'forsaken'],
  degenerated_beast: ['forsaken_land/DegeneratedBeastModel.java', 'forsaken'],
  degenerate: ['forsaken_land/DegenerateModel.java', 'forsaken'],
  storm_remnant: ['forsaken_land/StormRemnantModel.java', 'forsaken'],
  ancient_wraith: ['forsaken_land/AncientWraithModel.java', 'forsaken'],
  monster_bird: ['forsaken_land/MonsterBirdModel.java', 'forsaken'],
  stone_golem: ['stone_golem/StoneGolemModel.java', 'forsaken'],
  murloc: ['murloc/MurlocModel.java', 'forsaken'],
  fire_raven: ['fire_raven/FireRavenModel.java', 'forsaken'],
  grim_reaper: ['spirits/grim_reaper/GrimReaperModel.java', 'spirit'],
  headless_bride: ['spirits/headless_bride/HeadlessBrideModel.java', 'spirit'],
  knowledge_demon: ['spirits/knowledge_demon/KnowledgeDemonModel.java', 'spirit'],
  asmann: ['spirits/asmann/AsmannModel.java', 'spirit'],
  spirit_bane: ['spirits/spirit_bane/SpiritBaneModel.java', 'spirit'],
  spirit_bizarro_bane: ['spirits/bizarro_bane/SpiritBizarroBaneModel.java', 'spirit'],
  spirit_blue_wizard: ['spirits/blue_wizard/SpiritBlueWizardModel.java', 'spirit'],
  spirit_translucent_wizard: ['spirits/translucent_wizard/SpiritTranslucentWizardModel.java', 'spirit'],
  spirit_malmouth: ['spirits/malmouth/SpiritMalmouthModel.java', 'spirit'],
  spirit_dervish: ['spirits/dervish/SpiritDervishModel.java', 'spirit'],
  spirit_ghost: ['spirits/ghost/SpiritGhostModel.java', 'spirit'],
  spirit_bubbles: ['spirits/bubbles/SpiritBubblesModel.java', 'spirit'],
  abscessed_hand: ['spirits/abscessed_hand/AbscessedHandModel.java', 'spirit'],
  rabbit_of_knowledge: ['spirits/knowledge_rabbit/RabbitOfKnowledgeModel.java', 'spirit'],
};

const num = s => { s = s.trim().replace(/\(float\)\s*/g, '').replace(/(\d)[fFdD]\b/g, '$1').replace(/Mth\.PI/g, 'Math.PI').replace(/Math\.toRadians/g, '(x=>x*Math.PI/180)'); return Function('return (' + s + ')')(); };
function args(str, i) { // str[i] === '(' -> [list of top-level args, index after ')']
  let depth = 0, cur = '', out = [], q = false;
  for (let k = i; k < str.length; k++) {
    const ch = str[k];
    if (ch === '"') q = !q;
    if (!q && ch === '(') { if (depth++ === 0) continue; }
    if (!q && ch === ')') { if (--depth === 0) { if (cur.trim()) out.push(cur.trim()); return [out, k + 1]; } }
    if (!q && ch === ',' && depth === 1) { out.push(cur.trim()); cur = ''; continue; }
    cur += ch;
  }
  throw new Error('unbalanced');
}
function parseCubes(expr) {
  const cubes = []; let u = 0, v = 0, mirror = false; const re = /\.(texOffs|addBox|mirror)\(/g; let m;
  while ((m = re.exec(expr))) {
    const [a] = args(expr, m.index + m[0].length - 1);
    if (m[1] === 'texOffs') { u = num(a[0]); v = num(a[1]); }
    else if (m[1] === 'mirror') mirror = a.length ? a[0] === 'true' : true;
    else {
      const b = a[0].startsWith('"') ? a.slice(1) : a;
      let inflate = 0, mir = mirror;
      if (b[6]) { const d = /CubeDeformation\(([^)]*)\)/.exec(b[6]); if (d) inflate = num(d[1].split(',')[0]); else if (b[6] === 'true') mir = true; }
      cubes.push({ o: b.slice(0, 3).map(num), s: b.slice(3, 6).map(num), uv: [u, v], inflate, mirror: mir });
    }
  }
  return cubes;
}
function parsePose(expr) {
  expr = expr.trim();
  if (/PartPose\.ZERO/.test(expr)) return { p: [0, 0, 0], r: [0, 0, 0] };
  const m = /PartPose\.(offsetAndRotation|offset|rotation)\(/.exec(expr); if (!m) return { p: [0, 0, 0], r: [0, 0, 0] };
  const [a] = args(expr, m.index + m[0].length - 1); const n = a.map(num);
  if (m[1] === 'offset') return { p: n, r: [0, 0, 0] };
  if (m[1] === 'rotation') return { p: [0, 0, 0], r: n };
  return { p: n.slice(0, 3), r: n.slice(3, 6) };
}
function parseModel(file) {
  const src = fs.readFileSync(file, 'utf8');
  const body = src.slice(src.indexOf('createBodyLayer'));
  const tm = /LayerDefinition\.create\(\s*\w+\s*,\s*(\d+)\s*,\s*(\d+)\s*\)/.exec(body);
  const rootVar = (/PartDefinition\s+(\w+)\s*=\s*\w+\.getRoot\(\)/.exec(body) || [])[1];
  const vars = { [rootVar]: '__mesh' }; const parts = { __mesh: { parent: null, p: [0, 0, 0], r: [0, 0, 0], cubes: [] } };
  const re = /(?:PartDefinition\s+(\w+)\s*=\s*)?(\w+)\.addOrReplaceChild\(/g; let m;
  while ((m = re.exec(body))) {
    const [a] = args(body, m.index + m[0].length - 1);
    const name = JSON.parse(a[0]); const parent = vars[m[2]] ?? '__mesh';
    const key = parent + '/' + name; // names like cube_r1 repeat under different parents
    parts[key] = { name, parent, ...parsePose(a[2] || ''), cubes: parseCubes(a[1]) };
    if (m[1]) vars[m[1]] = key;
  }
  return { tw: tm ? +tm[1] : 64, th: tm ? +tm[2] : 64, parts };
}
function findTexture(id, rendererDir) {
  const r = fs.readdirSync(rendererDir).filter(f => f.endsWith('Renderer.java')).map(f => fs.readFileSync(path.join(rendererDir, f), 'utf8')).join('\n');
  const named = [...r.matchAll(/textures\/entity\/([a-z0-9_\/]+\.png)/g)].map(x => x[1]).filter(p => !/glow|eyes|emissive/.test(p));
  const cands = [...named, `forsaken_land/${id}.png`, `${id}/${id}.png`, `spirits/${id}/${id}.png`];
  return cands.find(p => fs.existsSync(path.join(TEX, 'entity', p)));
}
const out = {};
for (const [id, [rel, group]] of Object.entries(MOBS)) {
  try {
    const file = path.join(CLIENT, rel); const model = parseModel(file);
    let tex = findTexture(id, path.dirname(file));
    // renderers that compute the texture path: fall back to a file named after the mob anywhere under textures/entity
    if (!tex) { (function walk(d) { for (const e of fs.readdirSync(d, { withFileTypes: true })) { const p = path.join(d, e.name); if (e.isDirectory()) walk(p); else if (!tex && e.name === id + '.png') tex = path.relative(path.join(TEX, 'entity'), p).replace(/\\/g, '/'); } })(path.join(TEX, 'entity')); }
    const glow = tex && ['_glow.png', '_eyes.png', '_emissive.png'].map(s => tex.replace(/\.png$/, s)).find(p => fs.existsSync(path.join(TEX, 'entity', p)));
    const cubes = Object.values(model.parts).reduce((n, p) => n + p.cubes.length, 0);
    out[id] = { name: LANG[`entity.lotmcraft.${id}`] || id, group, tex: tex && 'entity/' + tex, glow: glow && 'entity/' + glow, ...model };
    console.log(`${id.padEnd(28)} ${String(Object.keys(model.parts).length).padStart(3)} parts ${String(cubes).padStart(4)} cubes  ${model.tw}x${model.th}  ${tex || 'NO TEXTURE'}${glow ? '  +glow' : ''}  "${out[id].name}"`);
  } catch (e) { console.log(`${id}: FAILED ${e.message}`); }
}
fs.writeFileSync(path.join(__dirname, 'mobs.json'), JSON.stringify(out));
console.log(Object.keys(out).length, 'mobs written to mobs.json');
