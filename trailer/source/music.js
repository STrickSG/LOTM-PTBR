// Procedural orchestral-ish score: events are recorded, then rendered in short chunks
// (each chunk has its own OfflineAudioContext so the node graph stays small) and mixed.
async function renderScore(lenOverride) {
  const SR = 48000, LEN = lenOverride || (DURATION + 0.5);
  let seed = 1234567;
  const rnd = () => { seed = (seed * 1103515245 + 12345) & 0x7fffffff; return seed / 0x7fffffff; };
  const m2f = m => 440 * Math.pow(2, (m - 69) / 12);
  function makeInst(ac) {
    // ---- buses
    const master = ac.createGain(); master.gain.value = 0.5;
    master.connect(ac.destination);
    const dry = ac.createGain(); dry.connect(master);
    function makeIR(dur, decay) {
      const n = Math.floor(SR * dur), b = ac.createBuffer(2, n, SR);
      for (let ch = 0; ch < 2; ch++) {
        const d = b.getChannelData(ch); let lp = 0;
        for (let i = 0; i < n; i++) {
          const x = i / n; const w = rnd() * 2 - 1;
          lp += (w - lp) * (0.9 - 0.75 * x); // darker tail
          d[i] = lp * Math.pow(1 - x, decay) * (i < SR * 0.01 ? i / (SR * 0.01) : 1);
        }
      }
      return b;
    }
    const rev = ac.createConvolver(); rev.buffer = makeIR(4.5, 2.4);
    const revOut = ac.createGain(); revOut.gain.value = 0.5; rev.connect(revOut); revOut.connect(master);
    const revSend = ac.createGain(); revSend.connect(rev);
  
    function out(node, wet = 0.3, pan = 0) {
      const p = ac.createStereoPanner(); p.pan.value = pan; node.connect(p); p.connect(dry);
      if (wet > 0) { const g = ac.createGain(); g.gain.value = wet; p.connect(g); g.connect(revSend); }
    }
    const noiseBuf = (() => { const b = ac.createBuffer(1, SR * 2, SR); const d = b.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = rnd() * 2 - 1; return b; })();
    function noise(t, dur) { const s = ac.createBufferSource(); s.buffer = noiseBuf; s.loop = true; s.start(t, rnd() * 1.5); s.stop(t + dur + 0.05); return s; }
    function gainEnv(t, a, peak, d, sustain = 0.0001, hold = 0) {
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, t);
      g.gain.exponentialRampToValueAtTime(Math.max(peak, 0.0002), t + a);
      if (hold > 0) g.gain.setValueAtTime(Math.max(peak, 0.0002), t + a + hold);
      g.gain.exponentialRampToValueAtTime(Math.max(sustain, 0.0001), t + a + hold + d);
      return g;
    }
    function filt(type, f, q = 0.7) { const b = ac.createBiquadFilter(); b.type = type; b.frequency.value = f; b.Q.value = q; return b; }
    const shaper = (() => { const c = new Float32Array(1024); for (let i = 0; i < 1024; i++) { const x = i / 512 - 1; c[i] = Math.tanh(x * 2.2); } return c; })();
    function sat() { const w = ac.createWaveShaper(); w.curve = shaper; w.oversample = "2x"; return w; }
  
    // ---- instruments
    function boom(t, amp = 1) {
      const o = ac.createOscillator(); o.type = "sine";
      o.frequency.setValueAtTime(120, t); o.frequency.exponentialRampToValueAtTime(30, t + 0.6);
      const g = gainEnv(t, 0.004, 1.1 * amp, 2.6); const s = sat();
      o.connect(g); g.connect(s); out(s, 0.35); o.start(t); o.stop(t + 3);
      const n = noise(t, 1.2); const f = filt("lowpass", 500); const g2 = gainEnv(t, 0.002, 0.7 * amp, 0.9);
      n.connect(f); f.connect(g2); out(g2, 0.5);
      const n2 = noise(t, 0.3); const f2 = filt("bandpass", 2400, 0.8); const g3 = gainEnv(t, 0.001, 0.25 * amp, 0.25);
      n2.connect(f2); f2.connect(g3); out(g3, 0.6);
    }
    function crash(t, amp = 0.5) {
      const n = noise(t, 3.2); const f = filt("highpass", 3500); const g = gainEnv(t, 0.003, amp, 3.0);
      n.connect(f); f.connect(g); out(g, 0.5, (rnd() - 0.5) * 0.4);
    }
    function taiko(t, amp = 0.8, p = 1) {
      const o = ac.createOscillator(); o.type = "sine";
      o.frequency.setValueAtTime(160 * p, t); o.frequency.exponentialRampToValueAtTime(55 * p, t + 0.14);
      const g = gainEnv(t, 0.002, amp, 0.55); o.connect(g); out(g, 0.28); o.start(t); o.stop(t + 0.7);
      const n = noise(t, 0.15); const f = filt("bandpass", 320 * p, 1.2); const g2 = gainEnv(t, 0.001, amp * 0.8, 0.09);
      n.connect(f); f.connect(g2); out(g2, 0.3);
    }
    function snare(t, amp = 0.5, pan = 0) {
      const n = noise(t, 0.4); const f = filt("highpass", 900); const f2 = filt("peaking", 2500, 1); f2.gain.value = 6;
      const g = gainEnv(t, 0.001, amp, 0.22); n.connect(f); f.connect(f2); f2.connect(g); out(g, 0.35, pan);
      const o = ac.createOscillator(); o.type = "triangle"; o.frequency.setValueAtTime(220, t); o.frequency.exponentialRampToValueAtTime(140, t + 0.08);
      const g2 = gainEnv(t, 0.001, amp * 0.6, 0.1); o.connect(g2); out(g2, 0.2, pan); o.start(t); o.stop(t + 0.2);
    }
    function hat(t, amp = 0.12) {
      const n = noise(t, 0.08); const f = filt("highpass", 7500); const g = gainEnv(t, 0.001, amp, 0.045);
      n.connect(f); f.connect(g); out(g, 0.08, (rnd() - 0.5) * 0.5);
    }
    function tick(t, amp = 0.15, hi = true) {
      const n = noise(t, 0.05); const f = filt("bandpass", hi ? 4200 : 2900, 9); const g = gainEnv(t, 0.0005, amp * 2.5, 0.035);
      n.connect(f); f.connect(g); out(g, 0.35, hi ? 0.25 : -0.25);
    }
    function str(t, m, dur, amp, cutoff) { // ostinato string/synth
      const g = gainEnv(t, 0.006, amp, dur, 0.0001); const f = filt("lowpass", cutoff, 2.5);
      for (const det of [-7, 7]) { const o = ac.createOscillator(); o.type = "sawtooth"; o.frequency.value = m2f(m); o.detune.value = det; o.connect(f); o.start(t); o.stop(t + dur + 0.1); }
      f.connect(g); out(g, 0.18, (rnd() - 0.5) * 0.3);
    }
    function pad(t, notes, dur, amp, { cutoff = 1400, attack = 1.2, release = 2.0, choir = true, wet = 0.6 } = {}) {
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, t);
      g.gain.linearRampToValueAtTime(amp, t + attack); g.gain.setValueAtTime(amp, t + Math.max(attack, dur));
      g.gain.linearRampToValueAtTime(0.0001, t + Math.max(attack, dur) + release);
      const lp = filt("lowpass", cutoff, 0.6); lp.connect(g);
      let sum = lp;
      if (choir) { // formant 'ah'
        const mix = ac.createGain(); mix.gain.value = 1;
        for (const [fq, q, gn] of [[730, 6, 1.6], [1090, 7, 1.0], [2440, 8, 0.4]]) { const bp = filt("bandpass", fq, q); const bg = ac.createGain(); bg.gain.value = gn; mix.connect(bp); bp.connect(bg); bg.connect(lp); }
        const thru = ac.createGain(); thru.gain.value = 0.35; mix.connect(thru); thru.connect(lp);
        sum = mix;
      }
      notes.forEach((m, i) => {
        for (const det of [-9, 0, 9]) {
          const o = ac.createOscillator(); o.type = "sawtooth"; o.frequency.value = m2f(m); o.detune.value = det + (rnd() - 0.5) * 4;
          const lfo = ac.createOscillator(); lfo.frequency.value = 4.5 + rnd(); const lg = ac.createGain(); lg.gain.value = 6; lfo.connect(lg); lg.connect(o.detune);
          const og = ac.createGain(); og.gain.value = 1 / notes.length;
          o.connect(og); og.connect(sum); o.start(t); o.stop(t + Math.max(attack, dur) + release + 0.1); lfo.start(t); lfo.stop(t + Math.max(attack, dur) + release + 0.1);
        }
      });
      out(g, wet);
    }
    function brass(t, notes, dur, amp, { bright = 2800 } = {}) {
      const g = gainEnv(t, 0.035, amp, 0.25, amp * 0.6, Math.max(0, dur - 0.3));
      const g2 = ac.createGain(); g2.gain.setValueAtTime(1, t + dur); g2.gain.linearRampToValueAtTime(0.0001, t + dur + 0.5);
      const f = filt("lowpass", 300, 1.5);
      f.frequency.setValueAtTime(300, t); f.frequency.exponentialRampToValueAtTime(bright, t + 0.07); f.frequency.exponentialRampToValueAtTime(bright * 0.45, t + 0.6);
      const s = sat();
      notes.forEach(m => { for (const det of [-6, 6]) { const o = ac.createOscillator(); o.type = "sawtooth"; o.frequency.value = m2f(m); o.detune.value = det; const og = ac.createGain(); og.gain.value = 0.5 / Math.sqrt(notes.length); o.connect(og); og.connect(f); o.start(t); o.stop(t + dur + 0.6); } });
      f.connect(s); s.connect(g); g.connect(g2); out(g2, 0.4);
    }
    function bell(t, m, amp = 0.3, dur = 5, pan = 0) {
      const f = m2f(m);
      const car = ac.createOscillator(); car.frequency.value = f;
      const mod = ac.createOscillator(); mod.frequency.value = f * 3.5;
      const mg = ac.createGain(); mg.gain.setValueAtTime(f * 5, t); mg.gain.exponentialRampToValueAtTime(f * 0.3, t + 2.5);
      mod.connect(mg); mg.connect(car.frequency);
      const g = gainEnv(t, 0.002, amp, dur); car.connect(g);
      const p2 = ac.createOscillator(); p2.frequency.value = f * 2.76; const g2 = gainEnv(t, 0.002, amp * 0.25, dur * 0.5); p2.connect(g2);
      out(g, 0.65, pan); out(g2, 0.65, pan);
      for (const o of [car, mod, p2]) { o.start(t); o.stop(t + dur + 0.1); }
    }
    function riser(t0, t1, amp = 0.4) {
      const n = noise(t0, t1 - t0); const f = filt("bandpass", 300, 2.5);
      f.frequency.setValueAtTime(300, t0); f.frequency.exponentialRampToValueAtTime(9000, t1);
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, t0); g.gain.exponentialRampToValueAtTime(amp, t1 - 0.02); g.gain.linearRampToValueAtTime(0.0001, t1);
      n.connect(f); f.connect(g); out(g, 0.4);
      const o = ac.createOscillator(); o.type = "sawtooth"; o.frequency.setValueAtTime(110, t0); o.frequency.exponentialRampToValueAtTime(880, t1);
      const lp = filt("lowpass", 2000); const og = ac.createGain(); og.gain.setValueAtTime(0.0001, t0); og.gain.exponentialRampToValueAtTime(amp * 0.25, t1 - 0.02); og.gain.linearRampToValueAtTime(0.0001, t1);
      o.connect(lp); lp.connect(og); out(og, 0.5); o.start(t0); o.stop(t1 + 0.05);
    }
    function swell(tEnd, len = 1.5, amp = 0.35) { // reverse cymbal
      const t0 = tEnd - len; const n = noise(t0, len); const f = filt("highpass", 2500);
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, t0); g.gain.exponentialRampToValueAtTime(amp, tEnd - 0.01); g.gain.linearRampToValueAtTime(0.0001, tEnd);
      n.connect(f); f.connect(g); out(g, 0.3);
    }
    function whoosh(t, amp = 0.3) {
      const n = noise(t - 0.45, 0.8); const f = filt("bandpass", 400, 1.5);
      f.frequency.setValueAtTime(400, t - 0.45); f.frequency.exponentialRampToValueAtTime(4000, t); f.frequency.exponentialRampToValueAtTime(600, t + 0.3);
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, t - 0.45); g.gain.exponentialRampToValueAtTime(amp, t); g.gain.exponentialRampToValueAtTime(0.0001, t + 0.35);
      n.connect(f); f.connect(g); out(g, 0.3);
    }
    function heartbeat(t, amp = 0.9) {
      for (const [dt, a] of [[0, 1], [0.26, 0.7]]) {
        const o = ac.createOscillator(); o.frequency.setValueAtTime(70, t + dt); o.frequency.exponentialRampToValueAtTime(38, t + dt + 0.15);
        const g = gainEnv(t + dt, 0.006, amp * a, 0.3); const s = sat(); o.connect(g); g.connect(s); out(s, 0.2); o.start(t + dt); o.stop(t + dt + 0.4);
      }
    }
    function drone(t, dur, m, amp, cutoff = 220) {
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, t); g.gain.linearRampToValueAtTime(amp, t + Math.min(4, dur / 3)); g.gain.setValueAtTime(amp, t + dur - 2); g.gain.linearRampToValueAtTime(0.0001, t + dur);
      const f = filt("lowpass", cutoff, 1);
      for (const [mm, tp, det] of [[m, "sawtooth", -5], [m, "sawtooth", 5], [m - 12, "sine", 0], [m + 7, "sawtooth", 0]]) { const o = ac.createOscillator(); o.type = tp; o.frequency.value = m2f(mm); o.detune.value = det; o.connect(f); o.start(t); o.stop(t + dur + 0.1); }
      f.connect(g); out(g, 0.5);
    }
  
  
    return { boom, crash, taiko, snare, hat, tick, str, pad, brass, bell, riser, swell, whoosh, heartbeat, drone };
  }
  const EV = [];
  const rec = (n, st) => (...a) => EV.push([n, a, st(a)]);
  const boom = rec("boom", a=>a[0]);
  const crash = rec("crash", a=>a[0]);
  const taiko = rec("taiko", a=>a[0]);
  const snare = rec("snare", a=>a[0]);
  const hat = rec("hat", a=>a[0]);
  const tick = rec("tick", a=>a[0]);
  const str = rec("str", a=>a[0]);
  const pad = rec("pad", a=>a[0]);
  const brass = rec("brass", a=>a[0]);
  const bell = rec("bell", a=>a[0]);
  const riser = rec("riser", a=>a[0]);
  const swell = rec("swell", a=>a[0]-(a[1]??1.5));
  const whoosh = rec("whoosh", a=>a[0]-0.45);
  const heartbeat = rec("heartbeat", a=>a[0]);
  const drone = rec("drone", a=>a[0]);

  // ---- chords (midi)
  const CH = {
    Dm: { b: 38, n: [50, 53, 57, 62] }, Bb: { b: 34, n: [50, 53, 58, 62] }, F: { b: 41, n: [53, 57, 60, 65] },
    C: { b: 36, n: [52, 55, 60, 64] }, Gm: { b: 43, n: [50, 55, 58, 62] }, A: { b: 45, n: [52, 57, 61, 64] },
    Eb: { b: 39, n: [51, 55, 58, 63] }, D: { b: 38, n: [50, 54, 57, 62] }
  };
  function ostinato(b0, b1, chordAt, amp, cut0, cut1, sixteenth = false) {
    const step = sixteenth ? 0.25 : 0.5;
    for (let b = b0; b < b1 - 1e-6; b += step) {
      const c = CH[chordAt(b)]; const k = Math.round((b - b0) / step);
      const pat = sixteenth ? [0, 12, 7, 12] : [0, 12];
      const m = c.b + 12 + pat[k % pat.length];
      const cut = cut0 + (cut1 - cut0) * ((b - b0) / (b1 - b0));
      str(bt(b), m, BEAT * step * 0.9, amp * (k % (sixteenth ? 4 : 2) === 0 ? 1 : 0.7), cut);
    }
  }
  const prog = (list, start, per = 4) => b => list[Math.floor((b - start) / per) % list.length];

  // ===== S1: cold open (beats 0-24)
  drone(0, bt(24) + 1.5, 38, 0.22);
  pad(0.6, [50, 57, 62, 65], 7, 0.10, { attack: 3.5, release: 3, cutoff: 1100 });
  pad(7.6, [46, 53, 58, 62], 7, 0.11, { attack: 3, release: 2.5, cutoff: 1200 });
  bell(0.3, 74, 0.22, 6, -0.2); bell(6.0, 69, 0.2, 6, 0.2); bell(10.6, 65, 0.22, 6, -0.1); bell(12.5, 62, 0.14, 5, 0.25);
  for (let b = 12; b < 24; b++) tick(bt(b), 0.05 + 0.04 * (b - 12) / 12, b % 2 === 0);
  riser(11.5, bt(24), 0.25); swell(bt(24), 2.0, 0.3);

  // ===== S2a: brew (24-36)
  boom(bt(24), 1.0); crash(bt(24), 0.35); bell(bt(24), 62, 0.25, 5);
  const brewProg = prog(["Dm", "Bb", "Gm"], 24);
  ostinato(24, 36, brewProg, 0.12, 500, 1500);
  for (let b = 24; b < 36; b += 4) { taiko(bt(b), 0.55, 0.9); pad(bt(b), CH[brewProg(b)].n, bt(4) - 0.2, 0.09, { attack: 0.8, release: 1.2 }); }
  for (const b of [28, 32]) { boom(bt(b), 0.45); }
  for (let b = 24; b < 36; b++) { tick(bt(b), 0.07, b % 2 === 0); }
  for (let b = 26; b < 36; b += 4) taiko(bt(b + 1.5), 0.35, 1.2);

  // ===== S2b: digest / lose control (36-44)
  ostinato(36, 40, () => "Dm", 0.1, 1200, 400);
  pad(bt(36), [50, 52, 57, 62], bt(4), 0.1, { attack: 0.6, release: 1, cutoff: 1000 });
  bell(bt(36), 76, 0.15, 4, 0.3);
  boom(bt(40), 1.1); crash(bt(40), 0.3);
  brass(bt(40), [50, 51, 56, 57, 62], bt(3.5), 0.32, { bright: 2200 });
  drone(bt(40), bt(4) + 0.6, 39, 0.2, 400);
  for (const dt of [0, 0.85, 1.7, 2.45, 3.1, 3.7]) heartbeat(bt(40) + 0.15 + dt * 1.0, 0.75 + dt * 0.04);
  swell(bt(44), 1.6, 0.4); riser(bt(41), bt(44), 0.18);

  // ===== S3: ladder (44-56)
  const ladderNotes = [62, 64, 65, 67, 69, 70, 72, 74, 76];
  ostinato(44, 53, prog(["Dm", "Bb", "C"], 44), 0.12, 700, 2400, true);
  for (let k = 0; k < 9; k++) {
    const t = bt(44 + k); taiko(t, 0.75, 1 + k * 0.03); boom(t, 0.28);
    bell(t, ladderNotes[k] + 12, 0.12, 2.5, (k % 2 ? 0.3 : -0.3)); brass(t, [ladderNotes[k], ladderNotes[k] - 12], BEAT * 0.6, 0.12, { bright: 2000 + k * 200 });
  }
  pad(bt(44), [50, 57, 62, 65], bt(9), 0.08, { attack: 1, release: 0.3 });
  riser(bt(53), bt(56) - 0.15, 0.45); swell(bt(56) - 0.15, 2.0, 0.35);
  for (let i = 0; i < 24; i++) { const x = i / 24; const b = 53 + 3 * (1 - Math.pow(1 - x, 1.6)) * 0.95; snare(bt(b), 0.12 + 0.25 * x, (rnd() - 0.5) * 0.3); }

  // ===== S3b: Fool reveal (56-60)
  boom(bt(56), 1.35); crash(bt(56), 0.5); crash(bt(56) + 0.02, 0.3);
  brass(bt(56), [38, 50, 57, 62, 65], bt(3.6), 0.4, { bright: 3200 });
  pad(bt(56), [50, 57, 62, 65, 69], bt(4), 0.14, { attack: 0.3, release: 1.5 });
  bell(bt(56), 74, 0.3, 6); bell(bt(56), 86, 0.12, 5, 0.3);

  // ===== S4: title (60-64)
  pad(bt(60), [46, 53, 58, 62, 65], bt(4), 0.12, { attack: 0.8, release: 1.0 });
  drone(bt(60), bt(4), 34, 0.18, 300);
  for (let b = 60; b < 64; b += 1) tick(bt(b), 0.1, b % 2 === 0);
  taiko(bt(60), 0.5); taiko(bt(62), 0.5); taiko(bt(63), 0.35); taiko(bt(63.5), 0.45);
  swell(bt(64), 1.4, 0.4);

  // ===== S4: montage (64-106)
  const mProg = prog(["Dm", "Bb", "F", "C"], 64);
  ostinato(64, 106, mProg, 0.12, 900, 2600, true);
  for (let b = 64; b < 106; b += 4) {
    const c = CH[mProg(b)];
    pad(bt(b), c.n, bt(4) - 0.1, 0.085, { attack: 0.25, release: 0.6, wet: 0.5 });
    drone(bt(b), bt(4) + 0.3, c.b, 0.1, 300);
    for (const [o, a, p] of [[0, 0.85, 0.85], [1.5, 0.55, 1.1], [2, 0.75, 0.85], [3.5, 0.4, 1.2]]) if (b + o < 106) taiko(bt(b + o), a, p);
    for (const o of [1, 3]) if (b + o < 106) snare(bt(b + o), 0.32);
    for (let h = 0; h < 4; h += 0.5) if (b + h < 106) hat(bt(b + h), h % 1 === 0 ? 0.08 : 0.05);
  }
  for (let b = 64; b < 106; b += 2) {
    const c = CH[mProg(b)];
    brass(bt(b), [c.b + 12, c.n[0], c.n[2]], BEAT * 0.55, 0.16, { bright: 2400 });
  }
  const melody = [[0, 69, 2], [2, 74, 2], [4, 77, 2], [6, 74, 2], [8, 72, 2], [10, 69, 2], [12, 67, 2], [14, 72, 2]];
  for (const rep of [84, 100]) for (const [o, m, d] of melody) if (rep + o < 106) brass(bt(rep + o), [m, m - 12], bt(d) - 0.08, 0.13, { bright: 3000 });
  for (const b of [64, 80, 96]) crash(bt(b), 0.35);
  for (let b = 64; b < 106; b += 2) whoosh(bt(b), 0.08);

  // ===== ring (106-112)
  boom(bt(106), 0.8); crash(bt(106), 0.4);
  brass(bt(106), [34, 46, 53, 58, 62], bt(3), 0.28); pad(bt(106), [46, 53, 58, 62, 65], bt(3), 0.13, { attack: 0.3, release: 0.8 });
  brass(bt(109), [36, 48, 55, 60, 64], bt(3) - 0.1, 0.3); pad(bt(109), [48, 55, 60, 64, 67], bt(3), 0.13, { attack: 0.3, release: 0.8 });
  for (let i = 0; i < 8; i++) taiko(bt(110 + i * 0.25), 0.4 + i * 0.06, 0.8 + i * 0.05);
  swell(bt(112), 1.6, 0.35);

  // ===== abilities (112-128)
  const aProg = prog(["Dm", "Gm", "Bb", "A"], 112);
  boom(bt(112), 1.0); crash(bt(112), 0.45);
  ostinato(112, 128, aProg, 0.12, 1200, 2800, true);
  for (let b = 112; b < 128; b += 4) {
    const c = CH[aProg(b)];
    pad(bt(b), c.n, bt(4) - 0.1, 0.08, { attack: 0.2, release: 0.5 });
    drone(bt(b), bt(4) + 0.3, c.b, 0.1, 320);
    for (const [o, a] of [[0, 0.85], [0.75, 0.4], [1.5, 0.6], [2, 0.8], [3, 0.5], [3.5, 0.45]]) taiko(bt(b + o), a, 0.9);
    for (const o of [1, 3]) snare(bt(b + o), 0.3);
    for (let h = 0; h < 4; h += 0.25) hat(bt(b + h), (h % 1 === 0) ? 0.07 : 0.04);
    for (let h = 0; h < 4; h += 1) tick(bt(b + h), 0.08, h % 2 === 0);
  }
  const popNotes = [74, 77, 81, 79, 74, 77, 82, 81, 86];
  for (let k = 0; k < 9; k++) bell(bt(119 + k), popNotes[k], 0.1, 2, (k % 2 ? 0.4 : -0.4));

  // ===== worlds (128-148): half-time, ethereal
  const wChords = ["Dm", "Bb", "Gm", "Eb", "F"];
  for (let w = 0; w < 5; w++) {
    const b = 128 + w * 4, c = CH[wChords[w]];
    boom(bt(b), 0.55); whoosh(bt(b), 0.25); taiko(bt(b), 0.8, 0.8);
    snare(bt(b + 2), 0.35); taiko(bt(b + 3.5), 0.4, 1.1);
    pad(bt(b), c.n.map(x => x + 12), bt(4) - 0.1, 0.07, { attack: 0.5, release: 1, cutoff: 2400 });
    pad(bt(b), c.n, bt(4) - 0.1, 0.08, { attack: 0.3, release: 0.8, choir: true });
    drone(bt(b), bt(4) + 0.3, c.b, 0.13, 260);
    for (let i = 0; i < 4; i++) bell(bt(b + i), c.n[(i + w) % 4] + 24, 0.06, 2.5, (i % 2 ? 0.5 : -0.5));
    for (let h = 0; h < 4; h += 0.5) hat(bt(b + h), 0.04);
    if (w === 3) { heartbeat(bt(b) + 0.1, 0.5); heartbeat(bt(b + 2) + 0.1, 0.5); }
  }
  ostinato(128, 148, b => wChords[Math.floor((b - 128) / 4)], 0.07, 700, 1400, false);
  // more realms (148-152)
  pad(bt(148), [45, 52, 57, 61, 64], bt(4), 0.12, { attack: 0.4, release: 0.6 });
  for (let b = 148; b < 152; b += 0.5) tick(bt(b), 0.1, (b * 2) % 2 === 0);
  boom(bt(148), 0.5);
  for (let i = 0; i < 6; i++) bell(bt(148 + i * 0.66), [69, 73, 76, 81, 76, 73][i], 0.08, 2, i % 2 ? 0.3 : -0.3);

  // ===== climax build (152-160)
  boom(bt(152), 0.8); crash(bt(152), 0.3);
  ostinato(152, 159.6, prog(["Dm", "Bb", "Gm", "A"], 152, 2), 0.14, 900, 5000, true);
  pad(bt(152), [50, 57, 62, 65], bt(4), 0.1, { attack: 0.4, release: 0.2 });
  pad(bt(156), [52, 57, 61, 64, 69], bt(3.6), 0.13, { attack: 0.3, release: 0.15 });
  brass(bt(152), [38, 50, 57, 62], bt(2) - 0.1, 0.18); brass(bt(154), [34, 46, 53, 58], bt(2) - 0.1, 0.2);
  brass(bt(156), [43, 55, 62, 67], bt(2) - 0.1, 0.22); brass(bt(158), [45, 57, 61, 64, 69], bt(1.6), 0.26);
  for (let b = 152; b < 159.6; b += 1) taiko(bt(b), 0.7, 0.9);
  { let b = 152; while (b < 159.7) { const x = (b - 152) / 7.7; snare(bt(b), 0.12 + 0.35 * x, (rnd() - 0.5) * 0.4); b += x < 0.4 ? 0.5 : x < 0.7 ? 0.25 : x < 0.88 ? 0.125 : 0.0625; } }
  riser(bt(154), bt(160) - 0.18, 0.5); swell(bt(160) - 0.18, 2.5, 0.45);

  // ===== final (160-)
  const T0 = bt(160);
  boom(T0, 1.5); crash(T0, 0.6); crash(T0 + 0.03, 0.4);
  brass(T0, [38, 50, 57, 62, 65, 69], bt(4) - 0.1, 0.42, { bright: 3400 });
  pad(T0, [50, 57, 62, 65, 69, 74], bt(4), 0.14, { attack: 0.2, release: 0.5 });
  taiko(T0, 0.9, 0.8); taiko(T0 + bt(1.5), 0.7, 0.9); taiko(T0 + bt(2), 0.8, 0.8);
  brass(T0 + bt(4), [34, 46, 53, 58, 62], bt(2) - 0.1, 0.32); pad(T0 + bt(4), [46, 53, 58, 62, 65], bt(2), 0.12, { attack: 0.1, release: 0.3 });
  taiko(T0 + bt(4), 0.7, 0.85);
  brass(T0 + bt(6), [38, 50, 54, 57, 62, 66], 3.0, 0.38, { bright: 3000 });
  pad(T0 + bt(6), [50, 54, 57, 62, 66, 69], 3.2, 0.15, { attack: 0.15, release: 3.5 });
  drone(T0 + bt(6), 6.5, 38, 0.18, 300);
  boom(T0 + bt(6), 0.9); crash(T0 + bt(6), 0.35);
  bell(T0, 74, 0.28, 6); bell(T0 + bt(6), 74, 0.25, 6, -0.2); bell(T0 + bt(6) + 2.4, 62, 0.2, 5, 0.2);


  // ---- render chunks
  const N = Math.ceil(SR * LEN); const mix = [new Float32Array(N), new Float32Array(N)];
  const CHUNK = 5, TAIL = 21;
  for (let c0 = 0; c0 < LEN; c0 += CHUNK) {
    const evs = EV.filter(e => e[2] >= c0 && e[2] < c0 + CHUNK); if (!evs.length) continue;
    const len = Math.min(LEN - c0, CHUNK + TAIL);
    const ac = new OfflineAudioContext(2, Math.ceil(SR * len), SR); const I = makeInst(ac);
    for (const [n, a] of evs) { const b = a.slice(); b[0] -= c0; if (n === "riser") b[1] -= c0; I[n](...b); }
    const buf = await ac.startRendering(); const off = Math.floor(c0 * SR);
    for (let ch = 0; ch < 2; ch++) { const d = buf.getChannelData(ch), m = mix[ch]; for (let i = 0; i < d.length && off + i < N; i++) m[off + i] += d[i]; }
  }
  const chs = mix;
  // ---- bus compressor (peak follower), fade, normalize
  let peak = 0; for (const d of chs) for (let i = 0; i < N; i++) peak = Math.max(peak, Math.abs(d[i]));
  { const thr = 0.3 * peak, ratio = 3.5, att = Math.exp(-1 / (0.004 * SR)), rel = Math.exp(-1 / (0.25 * SR)); let env = 0;
    for (let i = 0; i < N; i++) { const x = Math.max(Math.abs(chs[0][i]), Math.abs(chs[1][i])); env = x > env ? att * env + (1 - att) * x : rel * env + (1 - rel) * x;
      let g = 1; if (env > thr) g = Math.pow(env / thr, 1 / ratio - 1);
      const fade = i > N - 3 * SR ? Math.max(0, (N - i) / (3 * SR)) : 1; chs[0][i] *= g * fade; chs[1][i] *= g * fade; } }
  peak = 0; for (const d of chs) for (let i = 0; i < N; i++) peak = Math.max(peak, Math.abs(d[i]));
  const gain = 0.89 / peak;
  const report = [];
  for (let s = 0; s < LEN; s += 5) { let acc = 0, n = 0; for (let i = Math.floor(s * SR); i < Math.min(N, (s + 5) * SR); i += 8) { acc += chs[0][i] * chs[0][i]; n++; } report.push(`${s}s:${(20 * Math.log10(Math.sqrt(acc / n) * gain + 1e-9)).toFixed(1)}`); }
  const bytes = new DataView(new ArrayBuffer(44 + N * 4));
  const Wr = (o, s) => { for (let i = 0; i < s.length; i++) bytes.setUint8(o + i, s.charCodeAt(i)); };
  Wr(0, "RIFF"); bytes.setUint32(4, 36 + N * 4, true); Wr(8, "WAVE"); Wr(12, "fmt "); bytes.setUint32(16, 16, true); bytes.setUint16(20, 1, true); bytes.setUint16(22, 2, true);
  bytes.setUint32(24, SR, true); bytes.setUint32(28, SR * 4, true); bytes.setUint16(32, 4, true); bytes.setUint16(34, 16, true); Wr(36, "data"); bytes.setUint32(40, N * 4, true);
  let o = 44; for (let i = 0; i < N; i++) for (let c = 0; c < 2; c++) { const v = Math.max(-1, Math.min(1, chs[c][i] * gain)); bytes.setInt16(o, v * 32767, true); o += 2; }
  await fetch("/save/score.wav", { method: "POST", body: bytes.buffer });
  return { events: EV.length, report: report.join(" ") };
}
