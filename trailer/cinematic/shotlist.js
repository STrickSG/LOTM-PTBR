// node shotlist.js  -> regenerates SHOTLIST.md from timeline.js (so the guide always matches the cut)
const fs = require('fs'), path = require('path');
const { SHOTS, LINES, bt, DURATION, PATHWAYS } = require('./timeline');
const tc = s => { const m = Math.floor(s / 60), r = s - m * 60; return `${m}:${r.toFixed(1).padStart(4, '0')}`; };
const len = s => bt(s.b - s.a);
const linesFor = s => LINES.filter(([a]) => a >= s.a && a < s.b).map(l => `“${l[2]}”`).join(' ');
const GEN_DESC = {
  S01: 'Cold open. A crimson moon rises behind the city skyline (clock tower, cathedral spires, lit windows); red-lit clouds and a flock of crows cross it. Text: “Beneath a crimson moon, / the world conceals its mysteries.” Tolling bell, ticking clock, music-box motif.',
  S06: 'All 22 pathway emblems explode outward into an orbiting ring. “TWENTY-TWO PATHWAYS / each a road to divinity.”',
  B1: 'Bestiary, rendered from the mod\x27s own mob models and textures: three tableaus of nine mobs (Forsaken Land creatures, monsters of myth and legend, spirits of the Spirit World), cut on the beat with lower-third titles.',
  S07: 'Endless floor of real ability icons rushing toward camera. “450+ ABILITIES / across 220 Sequences.”',
  S08: 'Flight through the coloured spirit ether. “Beyond the veil of reality, / other worlds await.”',
  S09: 'Warp-speed starfield; the 22 emblems spiral into a blinding core. “Climb the Sequences.” → “BECOME A GOD.” → blackout.',
  S10: 'Letterbox opens. **LOTMCRAFT** gold title with shine sweep · A LORD OF THE MYSTERIES MOD · NeoForge · Minecraft 1.21.1. Score resolves to C major.',
};
const ACTS = [
  ['I — The Crimson Moon', 0, 28, 'Ominous cold open: the moon rises over the city, then the city at night and the church. Bell, clock, music-box motif.'],
  ['II — Twenty-Two Pathways', 28, 74, 'Full percussion. One pathway per bar with a generated stinger, then a rapid-fire round, then 450+ abilities.'],
  ['III — Worlds', 74, 98, 'Half-time, choir and bells. One realm per bar with a lower-third title.'],
  ['IV — Ascension', 98, 122, 'The bestiary (all 27 custom mobs), the Mythical Creature Form, four world-ending abilities, then “Become a god.”'],
  ['Title', 122, 122 + 9.5 / (60 / 90), 'LOTMCRAFT title card.'],
];

let md = `# LOTMCraft — Cinematic Trailer: Storyboard & Shot List

_Generated from \`timeline.js\` by \`node shotlist.js\`. Don't edit by hand; edit the timeline and regenerate._

**Runtime:** ${tc(DURATION)} · **Score:** original, C minor, 90 BPM (one bar = 2.67 s), rendered by \`music.js\` · **Picture:** 1920×1080, 30 fps, 2.2:1 letterbox (opens on the title card)

**Shots:** ${SHOTS.length} total — ${SHOTS.filter(s => s.kind === 'gen').length} generated, ${SHOTS.filter(s => s.kind === 'game').length} in-game.
Every cut lands on the beat. In-game shots that have no footage yet render as a labelled slate, so the full trailer always renders.

## Structure

| Act | Time | What happens |
|---|---|---|
${ACTS.map(([n, a, b, d]) => `| ${n} | ${tc(bt(a))}–${tc(bt(b))} | ${d} |`).join('\n')}

## Storyboard (every shot, in order)

| # | Time | Len | Type | Content | On-screen text |
|---|---|---|---|---|---|
${SHOTS.map(s => {
  const content = s.kind === 'gen' ? GEN_DESC[s.id] : s.pw ? `**${PATHWAYS[s.pw].name}** — ${s.ability}${s.st ? ' (opens with a generated pathway stinger)' : ''}` : s.realm ? `**${s.realm[0]}** realm` : `**${s.title}**`;
  const text = s.kind === 'gen' ? '' : s.pw ? `Lower third: ${PATHWAYS[s.pw].name.toUpperCase()} PATHWAY / ${s.ability.toUpperCase()}${s.seq != null ? ` / Sequence ${s.seq} · ${PATHWAYS[s.pw].seqs[s.seq]}` : ''}` : s.realm ? `REALM / ${s.realm[0].toUpperCase()} / *${s.realm[1]}*` : linesFor(s);
  return `| ${s.id} | ${tc(bt(s.a))} | ${len(s).toFixed(1)}s | ${s.kind === 'gen' ? 'Generated' : '**In-game**'} | ${content} | ${text} |`;
}).join('\n')}

## Before you record (applies to every in-game shot)

**Recording**
- OBS (or similar): 1920×1080 **at 60 fps**, CQP/CRF ~16–18 or 50+ Mbps. 60 fps matters: the cut slows several shots to 75%, and the grade adds its own push-ins.
- Record each shot as its own file, **longer than needed** (the “Record” column). The renderer takes the middle of the clip by default; you can set an exact in-point later.
- Hide the HUD with **F1**, unless a shot says otherwise. Set FOV to ~50–60 for a more cinematic look. Turn off view bobbing.
- Bind **Cinematic Camera** (Controls → Miscellaneous) for smooth mouse look. In spectator mode, scroll to slow down your fly speed.
- Optional: shaders via Iris + Complementary/BSL make a huge difference. **Test first** that the mod's ability effects and particles still render correctly with shaders on.
- Don't colour-grade or add letterboxing yourself; the renderer does both.

**World and settings** (creative test world, cheats on)
\`\`\`
/gamerule doDaylightCycle false
/gamerule doWeatherCycle false
/gamerule doMobSpawning false
/gamerule allowAbilityGriefing true      (for destruction shots; turn it off for clean landscape shots)
/gamerule disableFlightInCombat false
/gamerule applyNotActingPenalty false
/reset_cooldowns @s                      (between takes)
\`\`\`
- **Two clients** make third-person shots much easier: one **actor** (casts abilities) and one **camera** in spectator mode. The dev setup already has \`run\` / \`run2\` / \`run3\` for that.
- Set the actor's pathway with \`/beyonder <pathway> <sequence>\` (OP). Each shot below lists the pathway and sequence to use.
- Targets: vanilla mobs or rogue Beyonders: \`/spawn_beyonder <pathway> <sequence> false false\`.
- Use a recognisable actor skin (dark Victorian coat) and keep the same skin for every shot.

## In-game shots

`;
for (const s of SHOTS.filter(s => s.kind === 'game')) {
  const head = s.pw ? `${PATHWAYS[s.pw].name} — ${s.ability}` : s.realm ? s.realm[0] : s.title;
  const setup = [...(s.pw && s.seq != null ? [`/beyonder ${s.pw} ${s.seq}`] : []), ...(s.setup || [])];
  md += `### ${s.id} · ${head}
- **In the cut:** ${tc(bt(s.a))}–${tc(bt(s.b))} (${len(s).toFixed(2)} s on screen${s.st ? `, of which the first ${bt(s.st).toFixed(2)} s is covered by the pathway stinger` : ''}${s.speed && s.speed !== 1 ? `, played at ${Math.round(s.speed * 100)}% speed` : ''}) · **Record:** ~${s.rec} s
- **Where:** ${s.where}
${setup.length ? `- **Setup:**\n${setup.map(x => !x.startsWith('/') ? `  - ${x}` : `  - \`${x.replace(/ \(.*\)$/, '')}\`${/ \(.*\)$/.test(x) ? ' ' + x.match(/ (\(.*\))$/)[1] : ''}`).join('\n')}\n` : ''}- **Camera:** ${s.camera}
- **Action:** ${s.action}
- **Treatment:** grade \`${s.grade}\`, digital push ${s.zoom[0]}→${s.zoom[1]}${linesFor(s) ? ` · text over shot: ${linesFor(s)}` : ''}

`;
}
md += `## Dropping footage into the cut

1. Save each clip as \`trailer/cinematic/footage/<ID>.mp4\` (\`.mov\`, \`.mkv\` and \`.webm\` work too), for example \`footage/P3.mp4\`.
2. Optional: fine-tune in \`footage/cuts.json\`. \`in\` is the start time in seconds within your clip (default: centred) and \`speed\` the playback speed (1 = real time):
   \`\`\`json
   { "P3": { "in": 2.4 }, "W1": { "in": 0.5, "speed": 0.6 }, "C3": { "speed": 0.5 } }
   \`\`\`
3. From \`trailer/cinematic\`:
   \`\`\`
   node render.js prep        # extracts frames for new or changed clips (cached)
   node render.js audio       # only needed if music.js changed
   node render.js video 6     # renders out/LOTMCraft_Cinematic_Trailer.mp4 (6 parallel workers)
   \`\`\`
   For a quick check of a few moments: \`node render.js sheet check 36 52 70\` writes \`frames/check.jpg\`.
`;
fs.writeFileSync(path.join(__dirname, 'SHOTLIST.md'), md);
console.log('SHOTLIST.md written,', md.length, 'chars');
