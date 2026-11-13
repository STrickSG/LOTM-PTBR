# Black Emperor Pathway Abilities

## Resistance (Eloquence multiplier)

Most Black Emperor effects on Beyonders succeed only with a chance based on the **sequence tier** gap. Tiers: Seq 9–5, Seq 4–3, Seq 2, Seq 1, Seq 0. Non-Beyonders are always affected.

| Tier gap (target stronger by) | Success multiplier |
|---|---|
| 4+ tiers | 0% |
| 3 tiers | 3% |
| 2 tiers | 9% |
| 1 tier | 30% |
| same tier | 100% (30% for Seq 9–8 casters against Seq 7–5 targets) |
| target weaker | 115%–150% |

A Sequence 0 target can only be affected by a Sequence 0 caster.

## Pressure (Strata)

Many abilities interact with **pressure stacks**:
- The Black Emperor's own stacks (0–100) grow by 1 every 3 seconds while players/Beyonder NPCs are within 10 blocks (every 2 s while Gigantification is active), and decay by 1 every 6 seconds while alone. They drive **Gigantification**.
- Other entities accumulate stacks **pressured toward** a specific Black Emperor (from Gigantification and Entropy). **Commanding Presence** consumes these stacks.

---

## Active Abilities

---

### Definition Authority
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 7,000 · Seq 0: 14,000
**Cooldown:** Seq 1: 13 s · Seq 0: 10 s
*(Cannot be copied, replicated, shared, stolen, used in artifacts, or used by NPCs)*

Five selectable modes. Targeted modes fail against stronger Beyonders and roll the resistance chance otherwise (spirituality is refunded on failure).

**Mode 0 — Frailty** (range 30)
- Strips all beneficial effects, reduces the target's **max health by 30%** for 12 s, and applies Weakness III, Slowness II and Mining Fatigue III for 12 s.

**Mode 1 — Nothingness** (range 30)
- For **10 s**, all of the target's attacks deal **0 damage**. Strips beneficial effects and applies Nausea II (6 s).

**Mode 2 — Mortality** (range 34)
- Strips beneficial effects and deals `max HP × 42% + 12` damage (`× 78% + 12` if the target is 2+ sequences weaker), plus Wither III (8 s) and Weakness III (10 s).

**Mode 3 — Define as Real** (range 30)
- Targets a **substitute body** (Error avatar/parasite host or a projection). For **15 s**, all damage the substitute takes is also dealt to the real body as magic damage.

**Mode 4 — Sovereignty** (self)
- Removes harmful effects and grants Resistance V, Absorption IV, Regeneration III, Strength IV and Speed II for 15 s.
- Enemies within 14 blocks get Slowness IV, Weakness III and Nausea, and are knocked away.

---

### Distortion Authority
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 3,200 · Seq 0: 6,000
**Cooldown:** Seq 1: 7 s · Seq 0: 5 s
*(Cannot be copied, replicated, shared, stolen, used in artifacts, or used by NPCs)*

Five selectable modes:

**Mode 0 — Unwritten Space**
- A **14-block field** around the caster for **12 seconds**. Every 5 ticks, non-resisting enemies are randomly teleported (up to 7 blocks) and get Nausea and Slowness II; enemy projectiles are bent away.

**Mode 1 — Reversed Cause**
- For 10 s, the **next hit** the caster takes deals 0 damage and is returned to the attacker as magic damage.

**Mode 2 — Inverted Effects** (range 20)
- Every beneficial effect on the target is replaced by its opposite (Regeneration → Poison, Speed → Slowness, Strength → Weakness, Absorption/Health Boost → Wither, Night Vision → Blindness, …), plus Nausea (8 s) and Weakness II (10 s).

**Mode 3 — Exchanged Places** (range 60)
- Swaps positions with the target, who gets Nausea II (4 s).

**Mode 4 — Distorted Space**
- Folds the target (range 18) into a private sealed room in the **Mausoleum** dimension for **20 seconds**; they are kept inside until it expires.
- **Sneak-cast** to fold yourself away with no time limit; while inside you regenerate **1% max spirituality and 1% sanity every 0.5 s**. Casting again releases your own space.
- Black Emperor, Door and Darkness Beyonders — and anyone stronger than the owner — can break out by holding sneak for 1 second.

---

### Commanding Presence
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 700 · Seq 2: 1,000 · Seq 1: 1,200 · Seq 0: 3,000
**Cooldown:** Seq 3: 10 s · Seq 2: 8 s · Seq 1: 7 s · Seq 0: 6 s
*(Cannot be copied, replicated, shared, stolen, or used in artifacts)*

- Targets a **player** within 30 blocks who has at least **15 pressure stacks** toward the caster (consumes 15) and passes the resistance roll.
- Gives the target a random **order** to finish within **30 seconds**: break 5–14 of a block, kill 1–3 of a mob type, take 2–5 hits, drop 1–3 items, sneak 5–10 times, or hit another player 1–2 times.
- **Failing** the order causes a random punishment for 10 s: all abilities sealed; spirituality drain; Nausea + Poison II with all buffs inverted; a random **Bribe** effect; abilities fire with a 2–4 s delay; or the target deals no damage.

---

### Gigantification
**Sequence Requirement:** 3
**Spirituality Cost:** None (free toggle)
*(Cannot be copied, replicated, shared, stolen, or used in artifacts)*

- Grows the caster from **3 to 6 blocks** tall (**5 to 10 blocks** at Sequence 2 or lower), scaling with the caster's **pressure stacks** (0–100).
- Size grants attack knockback, knockback resistance (max 95%), speed, step height, safe fall distance, jump strength and extra reach, plus **Strength III / Resistance III** (Strength V / Resistance IV at 50+ stacks).
- On activation: +3 stacks per nearby player/Beyonder NPC (10 blocks), who each gain 10 pressure toward the caster. While active, nearby entities gain 1 pressure every 3 s and the caster's own stacks grow faster.

---

### Bestowment
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 500 · Seq 3: 650 · Seq 2: 1,300 · Seq 1: 1,600 · Seq 0: 4,000
**Cooldown:** Seq 4–3: 20 s · Seq 2: 15 s · Seq 1: 13 s · Seq 0: 10 s
*(Cannot be copied or replicated)*

- **Target Range:** 15 blocks. Only works on weaker or equal targets (a Sequence 4 caster has a 40% chance against Sequence 3); Sequence 0 targets are immune to non-Sequence-0 casters.

Four selectable modes (durations grow by the listed amount per sequence below 9):

**Mode 0 — Rash** (10 s + 1 s/seq, max 20 s)
- Every 0.4 s: Nausea, Slowness II and random movement nudges. Every 6 s drops a random equipped item. Every 4 s the target casts a **random ability of its own** and hurts the nearest entity.

**Mode 1 — Sluggish** (12 s + 0.6 s/seq, max 18 s)
- Removes Regeneration and applies Slowness III every 2 s; drains spirituality every 2.5 s.

**Mode 2 — Anxiety** (10 s)
- Nausea and Weakness every second; drains **3% sanity per second**.

**Mode 3 — Will to Fight** (10 s + 1 s/seq)
- Weakness II and Slowness II; each of the target's abilities has a **40% chance to be sealed** for the duration.

---

### Exploit
**Sequence Requirement:** 4
**Spirituality Cost:** None
**Cooldown:** Seq 4: 15 s · Seq 3: 13 s · Seq 2: 11 s · Seq 1: 9 s · Seq 0: 7 s

Five selectable modes:

**Mode 0 — Flight** — creative-style flight for 10 s (20 s below Sequence 4).
**Mode 1 — Reach** — +5 block and entity reach for 10 s.
**Mode 2 — Extend Buffs** — triples the remaining duration of all beneficial effects (max 10 minutes).
**Mode 3 — End Debuffs** — removes all harmful effects, ability seals, Mental Plague, Frenzy and known damage-reduction debuffs (Divine Kingdom, Notary, Night Domain, Unluck, sanity loss, Hair Entanglement, Punishment, authority modifiers).
**Mode 4 — Space Jump** *(Sequence 2+)* — jumps into **Deep Space** for up to 2 minutes, landing within 60 blocks; using it again (or after the time runs out) returns the caster to the Overworld.

---

### Magnify
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 600 · Seq 3: 800 · Seq 2: 1,500 · Seq 1: 2,000 · Seq 0: 6,000
**Cooldown:** Seq 4: 10 s · Seq 3: 9 s · Seq 2–1: 7 s · Seq 0: 5 s
*(Cannot be shared; at most one Magnify every 5 s)*

Five selectable modes. Targeted modes roll the resistance chance.

**Mode 0 — Damage** — for 10 s, all damage the caster deals is **doubled**; drains 1/20 of the cost every 5 ticks.
**Mode 1 — Grasp** (range 50) — teleports the target 2 blocks in front of the caster and locks them in place for 3 s.
**Mode 2 — Weather** — while raining, casts a Lightning Storm; otherwise spawns a **Tornado** at the targeted point (range 25).
**Mode 3 — Wounds** (range 5) — the target loses an extra **40%–60%** of its missing health (40% at Seq 4 → 60% at Seq 0).
**Mode 4 — Execution** (range 90) — requires the caster to have ≥75% spirituality and ≥75% health. Locks the target in place (no ender pearls / chorus fruit) and, after 2 s, removes a share of its **max health**:

| Sequence gap (target − caster) | Health removed |
|---|---|
| +2 or more | 120% |
| +1 | 80% |
| 0 | 60% |
| −1 | 40% |
| −2 or less | `20% − 10% × gap` (min 0%) |

Sequence 0 casters always remove 130% (except vs. Sequence 0). Targets of Sequence 2 or lower are immune unless the caster is Sequence 2 or lower; Sequence 0 targets only to Sequence 0.

---

### Disorder
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 350 · Seq 4: 500 · Seq 3: 600 · Seq 2: 1,000 · Seq 1: 1,300 · Seq 0: 4,000
**Cooldown:** Seq 5: 8 s · Seq 4–3: 7 s · Seq 2–1: 6 s · Seq 0: 5 s

Five selectable modes:

**Mode 0 — Domain**
- For 5–9 s (by sequence), a disorder circle surrounds the caster, draining extra spirituality every 5 ticks (15 at Seq 5 … 600 at Seq 0).
- **Projectiles** within 5 blocks are bent away; **targeted abilities** aimed at or near the caster are deflected 5–6 blocks to the side; players lose their target lock on the caster. Each deflection rolls the resistance chance and costs 80–1,000 spirituality.

**Mode 1 — Cleanse** — removes all harmful effects from the entity in front of the caster (within 3 blocks) or from the caster.

**Mode 2 — Distance** — the next **3 movements on the ground** become 6-block dashes (stopped by walls), at most one per second.

**Mode 3 — Frenzy** *(Sequence 3+)* — the targeted Beyonder (range 10) gets **3 frenzy charges**: each ability they use has a 20% chance to make their next hit deal **+30%**, otherwise a random chaotic event happens (ability cancelled with a full heal, launched to Y=200, fireworks, teleport, …) and their next hit deals **−30%**.

**Mode 4 — Entropy** *(Sequence 2+)* — a **25-block field** for 60 s that pulses every 10 s (6 pulses, each costing **8% of max spirituality**). Each pulse adds 2 pressure stacks to everyone inside and rolls an increasingly severe outcome: randomized selected ability, Losing Control + shuffled ability wheel, cooldown strain, spirituality drain + blindness, every harmful effect at once, or direct damage (`12% max HP + 2.5 × stack`). Stronger at Seq 1/0 (+25%/+50%).

---

### Majestic Aura
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 320 · Seq 4: 500 · Seq 3: 600 · Seq 2: 900 · Seq 1: 1,000 · Seq 0: 3,000
**Cooldown:** Seq 5: 15 s · Seq 4: 13 s · Seq 3: 12 s · Seq 2–1: 10 s · Seq 0: 5 s
*(Cannot be copied, shared, or used in artifacts)*

- Every entity within **10 blocks** that is **2+ sequences weaker** (non-Beyonders count as Seq 10) becomes a **subordinate** for 10 s: mobs stop targeting players and follow the caster, and anyone looking at the caster is forced to lower their head.

---

### Corrosion
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 200 · Seq 5: 300 · Seq 4: 500 · Seq 3: 700 · Seq 2: 1,500 · Seq 1: 2,000 · Seq 0: 4,000
**Cooldown:** Seq 6–5: 5 s · Seq 4–3: 4 s · Seq 2–1: 3 s · Seq 0: 2 s

- Deals **8 damage** and knockback to every non-allied entity within **10 blocks**.
- Each one that fails resistance is **corroded for 20 s**: every 2 s it performs a forced action — players swing, crouch, swap hotbar slots, eat/drink, drop items or armour, place blocks or open a GUI; mobs wander, attack the nearest other mob, or hurt themselves.
- Corroded players deal **half damage** (and trigger another forced action) whenever they attack; corroded mobs cannot attack at all and won't target players or the caster.

---

### Distortion
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 200 · Seq 5: 250 · Seq 4: 400 · Seq 3: 500 · Seq 2: 900 · Seq 1: 1,200 · Seq 0: 3,000
**Cooldown:** 5 seconds

- The targeted entity (within 7 blocks) gets **Reversed Controls** for 10 s if it fails resistance (costs an extra 80–1,000 spirituality).
- Every non-allied player within 7 blocks has their **inventory shuffled**; mobs drop their target and are redirected.

---

### Seal
**Sequence Requirement:** 6
**Spirituality Cost:** 40 every 5 ticks while active (160/s, toggle)

- Seals the **enclosed room** the caster is standing in (detected from the surrounding walls; doors are closed). Only one seal per player; cannot be cast inside another seal.
- Players entering or leaving the sealed region are notified. Breaking the room's walls **breaches** the seal and ends it.

---

### Bribing
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 90 · Seq 6: 120 · Seq 5: 200 · Seq 4: 400 · Seq 3: 600 · Seq 2: 1,000 · Seq 1: 2,000 · Seq 0: 4,000
**Cooldown:** Seq 7–5: 6 s · Seq 4–3: 4 s · Seq 2–1: 2 s · Seq 0: 1 s

- Throws the item in the caster's **off-hand** as a bribe projectile (consumed unless in creative). The effect applies on hit if the target passes the resistance roll.

Four selectable modes:

**Mode 0 — Weaken** — Weakness II, Mining Fatigue II and Slowness II for 10 s.
**Mode 1 — Charm** — Weakness and Glowing for 10 s; **20% chance** the target becomes an **ally**, and nearby allies of the target may abandon it. A target can only be charmed once per 10 s.
**Mode 2 — Arrogance** — Nausea, and random stumbling for 20 s.
**Mode 3 — Connection** — links the caster and target for 30 s.

---

### Eloquence
**Sequence Requirement:** 9
**Spirituality Cost:** None (free toggle)

While active, the caster's **chat messages** persuade the entity they are looking at (within 16 blocks, at most every 2.5 s). Persuasiveness depends on message length and persuasive words ("please", "trust", "friend", "together", …).
- **Villagers:** 30–80% chance to give a temporary trade discount.
- **Others:** `(15% + 35% × persuasiveness) × resistance` chance to make the target hesitate (mobs drop their target; Weakness II, Slowness II and Glowing for 5–15 s).
- **Disarm:** small chance to make the target drop its held item; +18% when the message contains a command ("drop", "give", "surrender", "obey", …).

---

## Passive Abilities

---

### Physical Enhancements (Black Emperor)
**Sequence Requirement:** 8

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Night Vision |
|---

### Mental Resistance
**Sequence Requirement:** 8

- Recovers **30%** of every sanity loss immediately.

---

### Last Chance
**Sequence Requirement:** 5

- Triggers when health drops to **10%** or less (resets above 30%).
- While triggered: **immune to knockback**; at Sequence 4 or lower, abilities used have their cooldown cut to **30%** and outgoing damage is **×1.5**.

---

### Frenzied Pressure
**Sequence Requirement:** 3

- Manages the caster's **pressure stacks** (see *Pressure* above): +1 every 3 s with players/Beyonder NPCs within 10 blocks (every 2 s during Gigantification), −1 every 6 s when alone, capped at 100.
