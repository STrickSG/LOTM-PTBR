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
    const shelf = ac.createBiquadFilter(); shelf.type = "lowshelf"; shelf.frequency.value = 140; shelf.gain.value = -5; const hp = ac.createBiquadFilter(); hp.type = "highpass"; hp.frequency.value = 30; const pres = ac.createBiquadFilter(); pres.type = "peaking"; pres.frequency.value = 2500; pres.Q.value = 0.7; pres.gain.value = 2.5; master.connect(shelf); shelf.connect(hp); hp.connect(pres); pres.connect(ac.destination);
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
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, t); g.gain.linearRampToValueAtTime(amp, t + Math.min(4, dur / 3)); g.gain.setValueAtTime(amp, Math.max(t + Math.min(4, dur / 3), t + dur - 2)); g.gain.linearRampToValueAtTime(0.0001, t + dur);
      const f = filt("lowpass", cutoff, 1);
      for (const [mm, tp, det] of [[m, "sawtooth", -5], [m, "sawtooth", 5], [m - 12, "sine", 0], [m + 7, "sawtooth", 0]]) { const o = ac.createOscillator(); o.type = tp; o.frequency.value = m2f(mm); o.detune.value = det; o.connect(f); o.start(t); o.stop(t + dur + 0.1); }
      f.connect(g); out(g, 0.5);
    }
    function celesta(t, m, amp = 0.2, pan = 0, dur = 3) { // music box / celesta
      const f = m2f(m);
      for (const [mul, a, d] of [[1, 1, dur], [2, 0.28, dur * 0.4], [4.01, 0.12, dur * 0.18], [6.98, 0.05, 0.25]]) {
        const o = ac.createOscillator(); o.type = "sine"; o.frequency.value = f * mul;
        const g = gainEnv(t, 0.0015, amp * a, d); o.connect(g); out(g, 0.55, pan); o.start(t); o.stop(t + d + 0.1);
      }
      const n = noise(t, 0.03); const nf = filt("highpass", 6000); const ng = gainEnv(t, 0.0005, amp * 0.25, 0.02); n.connect(nf); nf.connect(ng); out(ng, 0.3, pan);
    }
    function glitch(t, dur = 0.15, amp = 0.3) { // digital tearing burst
      const n = noise(t, dur); const f = filt("bandpass", 400 + rnd() * 5000, 3);
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, t);
      const steps = Math.max(3, Math.floor(dur / 0.018));
      for (let i = 0; i < steps; i++) g.gain.setValueAtTime(rnd() < 0.55 ? amp : 0.0001, t + i * dur / steps);
      g.gain.setValueAtTime(0.0001, t + dur);
      const s = sat(); n.connect(f); f.connect(s); s.connect(g); out(g, 0.15, (rnd() - 0.5) * 0.8);
      const o = ac.createOscillator(); o.type = "square"; o.frequency.value = 60 + rnd() * 900; const og = ac.createGain(); og.gain.setValueAtTime(0.0001, t);
      for (let i = 0; i < steps; i++) og.gain.setValueAtTime(rnd() < 0.4 ? amp * 0.25 : 0.0001, t + i * dur / steps);
      og.gain.setValueAtTime(0.0001, t + dur); o.connect(og); out(og, 0.1); o.start(t); o.stop(t + dur + 0.02);
    }
    function sub(t, amp = 0.8, m = 24) { // long sub drop
      const o = ac.createOscillator(); o.type = "sine"; o.frequency.setValueAtTime(m2f(m + 12), t); o.frequency.exponentialRampToValueAtTime(m2f(m), t + 0.25);
      const g = gainEnv(t, 0.005, amp, 3.5); o.connect(g); out(g, 0.1); o.start(t); o.stop(t + 3.8);
    }
    return { boom, crash, taiko, snare, hat, tick, str, pad, brass, bell, riser, swell, whoosh, heartbeat, drone, celesta, glitch, sub };
  }

  // ---- event recorder (each event is rendered in the chunk where it starts)
  const EV = [];
  const rec = (n, st) => (...a) => EV.push([n, a, st(a)]);
  const at0 = a => a[0];
  const boom = rec("boom", at0), crash = rec("crash", at0), taiko = rec("taiko", at0), snare = rec("snare", at0), hat = rec("hat", at0),
    tick = rec("tick", at0), str = rec("str", at0), pad = rec("pad", at0), brass = rec("brass", at0), bell = rec("bell", at0),
    riser = rec("riser", at0), swell = rec("swell", a => a[0] - (a[1] ?? 1.5)), whoosh = rec("whoosh", a => a[0] - 0.45),
    heartbeat = rec("heartbeat", at0), drone = rec("drone", at0), celesta = rec("celesta", at0), glitch = rec("glitch", at0), sub = rec("sub", at0);

  // ---- harmony (C minor)
  const CH = {
    Cm: { b: 36, n: [55, 60, 63, 67] }, Ab: { b: 32, n: [56, 60, 63, 68] }, Fm: { b: 41, n: [56, 60, 65, 68] },
    G: { b: 43, n: [55, 59, 62, 67] }, Eb: { b: 39, n: [55, 58, 63, 67] }, Bb: { b: 34, n: [53, 58, 62, 65] },
    Db: { b: 37, n: [56, 61, 65, 68] }, C: { b: 36, n: [55, 60, 64, 67] },
  };
  // the trailer's motif: G C Eb–D C G Ab | G C Eb–F G–Eb D
  const MOTIF_A = [[0, 67, 1], [1, 72, 1], [2, 75, 1.5], [3.5, 74, 0.5], [4, 72, 1], [5, 67, 1], [6, 68, 2]];
  const MOTIF_B = [[0, 67, 1], [1, 72, 1], [2, 75, 1.5], [3.5, 77, 0.5], [4, 79, 1.5], [5.5, 75, 0.5], [6, 74, 2]];
  const prog = (list, start, per = 4) => b => list[Math.floor((b - start) / per) % list.length];
  function ostinato(b0, b1, chordAt, amp, cut0, cut1, sixteenth = false) {
    const step = sixteenth ? 0.25 : 0.5;
    for (let b = b0; b < b1 - 1e-6; b += step) {
      const c = CH[chordAt(b)]; const k = Math.round((b - b0) / step);
      const pat = sixteenth ? [0, 12, 7, 12] : [0, 12];
      const cut = cut0 + (cut1 - cut0) * ((b - b0) / (b1 - b0));
      str(bt(b), c.b + 12 + pat[k % pat.length], BEAT * step * 0.85, amp * (k % (sixteenth ? 4 : 2) === 0 ? 1 : 0.7), cut);
    }
  }
  function chordBed(b, ch, beats, { padAmp = 0.08, droneAmp = 0.06, choir = true, cutoff = 1400, up = 0 } = {}) {
    const c = CH[ch]; pad(bt(b), c.n.map(x => x + up), bt(beats) - 0.1, padAmp, { attack: 0.3, release: 0.8, choir, cutoff });
    if (droneAmp > 0) drone(bt(b), bt(beats) + 0.3, c.b, droneAmp, 300);
  }
  function motif(b0, phrase, fn, scale = 1) { for (const [o, m, d] of phrase) fn(bt(b0 + o * scale), m, bt(d * scale)); }

  // ===== ACT I: the crimson moon (0-28) =====
  // moon rises (0-16): low drone, tolling bell, clock, the motif on a lone music box, harmony sinks to Db
  drone(0, bt(28) + 0.5, 36, 0.12, 200);
  drone(bt(8), bt(8) + 0.4, 31, 0.06, 180);
  drone(bt(12), bt(4) + 0.6, 25, 0.08, 160);
  for (let b = 0; b < 16; b++) tick(bt(b), 0.04 + 0.04 * b / 16, b % 2 === 0);
  for (const b of [0, 4, 8, 12]) { bell(bt(b), 48, 0.16, 7, -0.15); bell(bt(b) + 0.01, 60, 0.06, 5, 0.15); boom(bt(b), 0.18 + b * 0.01); }
  pad(bt(0.5), [48, 55, 60, 63], bt(8), 0.07, { attack: 3.5, release: 2, cutoff: 700 });
  pad(bt(8), [44, 56, 60, 63], bt(4), 0.08, { attack: 1.5, release: 1.5, cutoff: 850 });
  pad(bt(12), [49, 56, 61, 65], bt(4), 0.09, { attack: 1.2, release: 1.0, cutoff: 1000 }); // Db: the Neapolitan, the darkest turn
  str(bt(12), 37, bt(4), 0.06, 500); str(bt(12) + 0.02, 49, bt(4), 0.04, 700);
  motif(4, MOTIF_A, (t, m) => celesta(t, m + 12, 0.15, (m % 3 - 1) * 0.3, 4));
  riser(bt(13), bt(16) - 0.05, 0.22); swell(bt(16), 1.8, 0.3);
  // the city (16-22) and the church (22-28)
  boom(bt(16), 0.45); sub(bt(16), 0.45, 24); whoosh(bt(16), 0.14); crash(bt(16), 0.2);
  chordBed(16, "Cm", 6, { padAmp: 0.08, droneAmp: 0, cutoff: 1100 });
  motif(16, MOTIF_B, (t, m, d) => { celesta(t, m + 12, 0.14, (m % 3 - 1) * 0.3, 3.5); str(t, m - 12, d, 0.045, 900); });
  for (let b = 16; b < 22; b += 2) taiko(bt(b), 0.28, 0.75);
  for (let b = 16; b < 22; b++) tick(bt(b), 0.05, b % 2 === 0);
  chordBed(22, "Ab", 4, { padAmp: 0.09, droneAmp: 0.07, cutoff: 1300 });
  chordBed(26, "G", 2, { padAmp: 0.11, droneAmp: 0.08, cutoff: 1600 });
  bell(bt(22), 55, 0.12, 5);
  taiko(bt(22), 0.4, 0.8); taiko(bt(24), 0.45, 0.8); taiko(bt(25), 0.35, 0.9); taiko(bt(26), 0.5, 0.85); taiko(bt(26.5), 0.4, 0.9); taiko(bt(27), 0.5, 0.95);
  for (const [b, a] of [[22, 0.4], [23, 0.42], [24, 0.45], [25, 0.48], [25.5, 0.5], [26, 0.52], [26.5, 0.55], [27, 0.58]]) heartbeat(bt(b) + 0.05, a);
  ostinato(24, 28, () => "Cm", 0.08, 400, 1400, true);
  riser(bt(24), bt(28) - 0.05, 0.35); swell(bt(28), 1.4, 0.45); snare(bt(27.5), 0.3); snare(bt(27.75), 0.45);

  // Everything below was composed at its original position and is moved 20 beats earlier
  // (the old Act II and the BEYONDERS title were cut).
  const SHIFT_FROM = EV.length, SHIFT = bt(20);

  // ===== ACT III: twenty-two pathways (48-100) =====
  boom(bt(48), 1.3); sub(bt(48), 0.7); crash(bt(48), 0.5); crash(bt(48) + 0.03, 0.3);
  brass(bt(48), [36, 48, 55, 60, 63, 67], bt(3.5), 0.36, { bright: 3000 });
  pad(bt(48), [60, 63, 67, 72], bt(4), 0.11, { attack: 0.2, release: 0.6 });
  for (let i = 0; i < 8; i++) taiko(bt(50 + i * 0.25), 0.3 + i * 0.07, 0.8 + i * 0.05);
  ostinato(48, 52, () => "Cm", 0.1, 600, 1600, true);
  const p3 = b => b < 68 ? prog(["Cm", "Ab", "Eb", "Bb"], 52)(b) : prog(["Cm", "Ab", "Cm", "G"], 68)(b);
  ostinato(52, 84, p3, 0.12, 900, 2800, true);
  for (let b = 52; b < 84; b += 4) {
    const c = CH[p3(b)];
    boom(bt(b), 0.7); whoosh(bt(b), 0.18);
    brass(bt(b), [c.b, c.b + 12, c.n[1], c.n[2]], BEAT * 0.7, 0.24, { bright: 2600 });
    chordBed(b, p3(b), 4, { padAmp: 0.075, droneAmp: 0.1 });
    for (const [o, a, p] of [[0, 0.85, 0.85], [1.5, 0.5, 1.1], [2, 0.75, 0.85], [2.75, 0.35, 1.2], [3.5, 0.45, 1.0]]) taiko(bt(b + o), a, p);
    for (const o of [1, 3]) snare(bt(b + o), 0.3);
    for (let h = 0; h < 4; h += 0.5) hat(bt(b + h), h % 1 === 0 ? 0.07 : 0.045);
  }
  for (const b of [52, 68]) crash(bt(b), 0.35);
  motif(68, MOTIF_A, (t, m, d) => { brass(t, [m - 12, m], d - 0.05, 0.15, { bright: 3000 }); str(t, m, d, 0.06, 3000); });
  motif(76, MOTIF_B, (t, m, d) => { brass(t, [m - 12, m], d - 0.05, 0.16, { bright: 3200 }); str(t, m, d, 0.06, 3200); });
  // rapid fire (84-96)
  const p3b = prog(["Ab", "Ab", "Bb", "Bb", "Cm", "G"], 84, 2);
  ostinato(84, 96, p3b, 0.13, 1500, 4500, true);
  for (let b = 84; b < 96; b += 2) {
    const c = CH[p3b(b)];
    boom(bt(b), 0.55); whoosh(bt(b), 0.14); taiko(bt(b), 0.8, 0.85); taiko(bt(b + 1), 0.55, 1.0); taiko(bt(b + 1.5), 0.45, 1.1);
    brass(bt(b), [c.b + 12, c.n[0], c.n[2]], BEAT * 0.6, 0.22, { bright: 2800 });
    pad(bt(b), c.n, bt(2) - 0.05, 0.08, { attack: 0.1, release: 0.3 });
    snare(bt(b + 1), 0.33); for (let h = 0; h < 2; h += 0.25) hat(bt(b + h), 0.05);
  }
  { let b = 92; while (b < 96) { const x = (b - 92) / 4; snare(bt(b), 0.1 + 0.3 * x, (rnd() - 0.5) * 0.4); b += x < 0.5 ? 0.25 : 0.125; } }
  riser(bt(92), bt(96) - 0.05, 0.4); swell(bt(96), 1.5, 0.4);
  // 450+ abilities (96-100)
  boom(bt(96), 1.2); sub(bt(96), 0.6, 20); crash(bt(96), 0.5);
  brass(bt(96), [32, 44, 56, 60, 63, 68], bt(3.6), 0.36, { bright: 3000 });
  pad(bt(96), [56, 60, 63, 68, 72], bt(4), 0.12, { attack: 0.2, release: 1.5 });
  for (let i = 0; i < 12; i++) celesta(bt(96.5) + i * 0.16, [84, 80, 79, 75, 72, 68][i % 6] - (i >= 6 ? 12 : 0), 0.08, (i % 2 ? .45 : -.45), 2);

  // ===== ACT IV: worlds (100-128) =====
  pad(bt(100), [56, 63, 67, 72], bt(4), 0.11, { attack: 1, release: 1.2, cutoff: 1600 });
  pad(bt(100), [68, 75, 79], bt(4), 0.05, { attack: 1.5, release: 1.2, cutoff: 2600 });
  drone(bt(100), bt(4) + 0.4, 32, 0.12, 260);
  for (let i = 0; i < 8; i++) celesta(bt(100 + i * 0.5), [80, 84, 87, 91, 87, 84, 80, 79][i], 0.07, i % 2 ? 0.5 : -0.5, 3);
  riser(bt(102), bt(104) - 0.05, 0.18); swell(bt(104), 1.2, 0.25);
  const realm = ["Cm", "Ab", "Cm", "G", "Ab", "Bb"];
  for (let w = 0; w < 6; w++) {
    const b = 104 + w * 4, ch = realm[w];
    boom(bt(b), 0.55); whoosh(bt(b), 0.22); taiko(bt(b), 0.75, 0.8);
    snare(bt(b + 2), 0.3); taiko(bt(b + 3.5), 0.35, 1.1); for (let h = 0; h < 4; h += 1) hat(bt(b + h + 0.5), 0.035);
    chordBed(b, ch, 4, { padAmp: 0.08, droneAmp: 0.07 });
    pad(bt(b), CH[ch].n.map(x => x + 12), bt(4) - 0.1, 0.045, { attack: 0.6, release: 1, cutoff: 2600 });
    for (let i = 0; i < 4; i++) bell(bt(b + i), CH[ch].n[(i + w) % 4] + 24, 0.05, 2.5, (i % 2 ? 0.5 : -0.5));
  }
  ostinato(104, 128, b => realm[Math.floor((b - 104) / 4)], 0.07, 700, 1500, false);
  motif(104, MOTIF_A, (t, m, d) => { str(t, m, d, 0.07, 2200); celesta(t, m + 12, 0.07, 0, 2.5); });
  motif(112, MOTIF_B, (t, m, d) => { str(t, m, d, 0.075, 2400); celesta(t, m + 12, 0.07, 0, 2.5); });
  for (let i = 0; i < 16; i++) celesta(bt(120 + i * 0.5), CH[realm[4 + (i >= 8 ? 1 : 0)]].n[i % 4] + 24, 0.05 + i * 0.004, i % 2 ? 0.4 : -0.4, 1.5);
  { let b = 124; while (b < 128) { const x = (b - 124) / 4; snare(bt(b), 0.08 + 0.32 * x, (rnd() - 0.5) * 0.4); b += x < 0.5 ? 0.5 : x < 0.75 ? 0.25 : 0.125; } }
  riser(bt(125), bt(128) - 0.05, 0.4); swell(bt(128), 1.6, 0.4);

  // ===== ACT V: ascension (128-144) =====
  const p5 = prog(["Cm", "Ab", "Eb", "Bb"], 128);
  boom(bt(128), 1.2); sub(bt(128), 0.6); crash(bt(128), 0.5);
  ostinato(128, 144, p5, 0.13, 1400, 4000, true);
  for (let b = 128; b < 144; b += 4) {
    const c = CH[p5(b)];
    chordBed(b, p5(b), 4, { padAmp: 0.09, droneAmp: 0.07 });
    for (const [o, a, p] of [[0, 0.9, 0.85], [0.75, 0.4, 1.1], [1.5, 0.6, 0.9], [2, 0.85, 0.85], [2.75, 0.4, 1.1], [3, 0.55, 0.95], [3.5, 0.6, 1.0]]) taiko(bt(b + o), a, p);
    for (const o of [1, 3]) snare(bt(b + o), 0.36);
    for (let h = 0; h < 4; h += 0.25) hat(bt(b + h), h % 1 === 0 ? 0.07 : 0.04);
    brass(bt(b), [c.b, c.b + 12], bt(3.8), 0.14, { bright: 1800 });
  }
  for (let b = 132; b < 144; b += 2) { boom(bt(b), 0.5); whoosh(bt(b), 0.12); }
  motif(128, MOTIF_A, (t, m, d) => { brass(t, [m - 12, m, m + 12], d - 0.04, 0.2, { bright: 3600 }); str(t, m + 12, d, 0.06, 4000); });
  motif(136, MOTIF_B, (t, m, d) => { brass(t, [m - 12, m, m + 12], d - 0.04, 0.21, { bright: 3800 }); str(t, m + 12, d, 0.06, 4200); });
  { let b = 140; while (b < 144) { const x = (b - 140) / 4; snare(bt(b), 0.12 + 0.3 * x, (rnd() - 0.5) * 0.4); b += x < 0.4 ? 0.25 : 0.125; } }
  riser(bt(141), bt(144) - 0.05, 0.42); swell(bt(144), 1.5, 0.4);

  // ===== become a god (144-152) =====
  boom(bt(144), 0.9); crash(bt(144), 0.4); sub(bt(144), 0.5);
  const p6 = prog(["Ab", "Bb", "Cm", "G"], 144, 2);
  ostinato(144, 151.75, p6, 0.14, 900, 6000, true);
  for (let b = 144; b < 152; b += 2) { chordBed(b, p6(b), 2, { padAmp: 0.1, droneAmp: 0.07 }); brass(bt(b), CH[p6(b)].n.map(x => x - 12).concat([CH[p6(b)].b]), bt(1.9), 0.2 + (b - 144) * 0.012); }
  for (let b = 144; b < 151.75; b += 1) taiko(bt(b), 0.7, 0.9);
  boom(bt(148), 0.9); crash(bt(148), 0.35);
  { let b = 148; while (b < 151.8) { const x = (b - 148) / 3.8; snare(bt(b), 0.14 + 0.36 * x, (rnd() - 0.5) * 0.4); b += x < 0.35 ? 0.25 : x < 0.7 ? 0.125 : 0.0625; } }
  riser(bt(146), bt(152) - 0.15, 0.5); swell(bt(152) - 0.12, 2.6, 0.5);

  // ===== title (152-) =====
  const T0 = bt(152);
  boom(T0, 1.5); sub(T0, 0.9); crash(T0, 0.6); crash(T0 + 0.03, 0.4);
  brass(T0, [36, 48, 55, 60, 63, 67, 72], bt(2) - 0.08, 0.42, { bright: 3400 });
  pad(T0, [55, 60, 63, 67, 72, 75], bt(2), 0.14, { attack: 0.1, release: 0.4 });
  taiko(T0, 0.9, 0.8); taiko(T0 + bt(1), 0.6, 0.9); taiko(T0 + bt(1.5), 0.7, 0.85);
  brass(T0 + bt(2), [32, 44, 56, 60, 63, 68], bt(2) - 0.08, 0.36); pad(T0 + bt(2), [56, 60, 63, 68, 72], bt(2), 0.13, { attack: 0.1, release: 0.3 });
  taiko(T0 + bt(2), 0.75, 0.85); taiko(T0 + bt(3.5), 0.5, 1.0);
  // Picardy third: resolve to C major
  brass(T0 + bt(4), [36, 48, 55, 60, 64, 67, 72], 3.4, 0.38, { bright: 3000 });
  pad(T0 + bt(4), [55, 60, 64, 67, 72, 76], 3.6, 0.15, { attack: 0.15, release: 3.5 });
  drone(T0 + bt(4), 6.2, 36, 0.16, 300); boom(T0 + bt(4), 0.9); crash(T0 + bt(4), 0.35);
  bell(T0, 72, 0.25, 6); bell(T0 + bt(4), 72, 0.22, 6, -0.2);
  motif(156 + 4, MOTIF_A.slice(0, 3), (t, m) => celesta(t, m + 12 + (m === 75 ? 1 : 0), 0.14, 0, 4), 1.3); // G C E — the motif, now in major

  for (let k = SHIFT_FROM; k < EV.length; k++) { const e = EV[k]; e[1][0] -= SHIFT; if (e[0] === "riser") e[1][1] -= SHIFT; e[2] -= SHIFT; }
  // Tape edits at bar lines (beats in the timeline before the cut): drop a 7th pathway bar, one rapid-fire
  // hit and one realm bar (Fool, Justiciar and the Abyss were cut). Applied from last to first.
  for (const [a, b] of [[100, 104], [66, 68], [44, 48]]) {
    const ta = bt(a), tb = bt(b), d = tb - ta;
    for (let k = EV.length - 1; k >= 0; k--) { const e = EV[k]; if (e[2] >= ta - 1e-6 && e[2] < tb - 1e-6) EV.splice(k, 1); }
    for (const e of EV) if (e[2] >= tb - 1e-6) { e[1][0] -= d; if (e[0] === "riser") e[1][1] -= d; e[2] -= d; }
  }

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
  const gain = 1.7 / peak; const SC = Math.tanh(1.7);
  const report = [];
  for (let s = 0; s < LEN; s += 5) { let acc = 0, n = 0; for (let i = Math.floor(s * SR); i < Math.min(N, (s + 5) * SR); i += 8) { acc += chs[0][i] * chs[0][i]; n++; } report.push(`${s}s:${(20 * Math.log10(Math.sqrt(acc / n) * gain + 1e-9)).toFixed(1)}`); }
  const bytes = new DataView(new ArrayBuffer(44 + N * 4));
  const Wr = (o, s) => { for (let i = 0; i < s.length; i++) bytes.setUint8(o + i, s.charCodeAt(i)); };
  Wr(0, "RIFF"); bytes.setUint32(4, 36 + N * 4, true); Wr(8, "WAVE"); Wr(12, "fmt "); bytes.setUint32(16, 16, true); bytes.setUint16(20, 1, true); bytes.setUint16(22, 2, true);
  bytes.setUint32(24, SR, true); bytes.setUint32(28, SR * 4, true); bytes.setUint16(32, 4, true); bytes.setUint16(34, 16, true); Wr(36, "data"); bytes.setUint32(40, N * 4, true);
  let o = 44; for (let i = 0; i < N; i++) for (let c = 0; c < 2; c++) { const v = 0.86 * Math.tanh(chs[c][i] * gain) / SC; bytes.setInt16(o, v * 32767, true); o += 2; }
  await fetch("/save/score.wav", { method: "POST", body: bytes.buffer });
  return { events: EV.length, report: report.join(" ") };
}
