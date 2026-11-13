# Sun Pathway Abilities

## Spirituality

Spirituality regenerates at **0.06% of max per tick** (1.2% per second) passively.

| Sequence | Max Spirituality | Regen/sec |
|----------|-----------------|-----------|
| 9        | 180             | 2.2/s     |
| 8        | 200             | 2.4/s     |
| 7        | 780             | 9.4/s     |
| 6        | 1,200           | 14.4/s    |
| 5        | 1,900           | 22.8/s    |
| 4        | 3,900           | 46.8/s    |
| 3        | 5,000           | 60.0/s    |
| 2        | 10,000          | 120.0/s   |
| 1        | 20,000          | 240.0/s   |
| 0        | 60,000          | 720.0/s   |

---

## Purification Damage

Sun pathway abilities at **Sequence 3 or stronger** deal a special damage type called **Purification Damage**. In addition to dealing normal damage, every hit drains the target's **digestion** — a hidden meter that represents how well a Beyonder has digested their potion. This only applies to **Beyonder players** (not mobs or non-Beyonders).

**Digestion drain per hit:**

There are two categories of Purification damage:

- **Direct** (melee hits, projectiles, spawned entities — `PURIFICATION` damage type):
  - Base drain: **5%** per hit.
  - **+1%** for each sequence the attacker is stronger than the victim.
  - **−1%** for each sequence the attacker is weaker than the victim.
  - Minimum: **1%** per hit.

- **Indirect** (ticking AoE abilities — `PURIFICATION_INDIRECT` damage type):
  - Base drain: **0.7%** per hit.
  - **+0.1%** for each sequence the attacker is stronger.
  - **−0.1%** for each sequence the attacker is weaker.
  - Minimum: **0.1%** per hit.

**When digestion reaches 0%**, each subsequent hit has a **10% chance** to:
- **Regress the victim by 1 sequence** (e.g. Sequence 5 → Sequence 6).
- Give the attacker the corresponding **Beyonder Characteristic item** for that sequence.
- Reset the victim's digestion to **100%** so they are not immediately vulnerable again.

Abilities marked as *purification damage type* above use `PURIFICATION` (direct). Abilities marked *purification damage type (indirect)* use `PURIFICATION_INDIRECT` (AoE ticks).

This mechanic also applies to **team members sharing Sun abilities** — if a non-Sun player uses a shared Sun ability from a Sequence 3 or stronger Sun teammate, the digestion drain still occurs.

---

## Active Abilities

---

### Light Authority
**Sequence Requirement:** 0
**Spirituality Cost:** 9,000
**Cooldown:** 8 seconds
*(Cannot be copied or shared)*

Three selectable modes:

**Mode 0 — Beams of Light**
- For **8 seconds**, pillars of light rain down every 2 ticks (4 random beams within **120 blocks**, plus extra beams aimed at enemies), each dealing **30 × multiplier** damage in a 4-block radius (scorching the ground with griefing).

**Mode 1 — Light Traversal**
- The caster becomes light and travels to the targeted point (standard range), dealing **18 × multiplier** light damage to everything along the path.

**Mode 2 — Prison of Light**
- Imprisons the targeted entity (standard range; not significantly stronger targets) in light for **10 seconds**: abilities sealed, held in place, and light damage (`3.6 × multiplier`) over time.

---

### Eternal Daytime
**Sequence Requirement:** 0
**Spirituality Cost:** 7,000
**Cooldown:** 3 seconds
*(Cannot be copied, replicated, shared, or used in artifacts)*

- Creates a permanent domain of **eternal daytime** with radius `250 × multiplier` around the caster (cast again to remove it). Light blocks are kept every 7 blocks.
- Inside (for entities weaker than the caster): purification is applied continuously (stronger against evil beings), concealment is dispelled (veils, concealed domains, hidden identities; hidden entities glow), and **concealment and sleep abilities cannot be used** (Lesser/Identity Concealment, Concealment, Concealed Domain, Shadow Concealment, Invisibility, Space Concealment, Psychological Invisibility, Historical Void Hiding, Sleep Inducement, Lullaby, Nightmare).
- Continuously registers purification and light interactions over the whole area.

---

### Pure White Light
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 3,000 · Seq 0: 6,000
**Cooldown:** Seq 1: 4 s · Seq 0: 2 s
*(Cannot be shared)*

- **Target Range:** 50 blocks; **Damage Radius:** expanding sphere
- **Radius:** expanding sphere, one hit every tick for 55 ticks (after a 0.5 s delay).
- **Damage:** **22 × multiplier** per hit, split ~⅓ purification / ⅓ light / ⅓ faith damage.
- Converts blocks to Light blocks within the expanding sphere if griefing is enabled.
- **Interactions:** Registers purification, light_source, light_strong, light_weak in a **25-block radius**.

---

### Divine Kingdom Manifestation
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 10,000 · Seq 0: 25,000
**Cooldown:** Seq 1: 360 s · Seq 0: 100 s
*(Cannot be copied, replicated, shared, or used in artifacts)*

- Summons a **Sun Kingdom entity** lasting **50 seconds** with a **120-block radius**.
- Every tick, affects all entities in range:
  - **Non-Beyonders:** Instantly killed.
  - **Beyonders Sequence 4 or weaker:** Abilities disabled for 5 seconds (refreshed every tick), effectively permanent for the duration. Made to Glow.
  - **Beyonders Sequence 3 or stronger:** Damage modifier reduced to **0.2×** for the duration. Made to Glow.
- **Interactions:** Registers purification, light_source, light_strong, light_weak.

---

### Spear of Light
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 2,000 · Seq 1: 3,000 · Seq 0: 6,000
**Cooldown:** Seq 2: 3 s · Seq 1: 2 s · Seq 0: 1 s
*(Cannot be shared)*

- **Range:** 50 blocks (projectile, spawns offset 4.5–8 blocks to the side)
- **Projectile Speed:** 3 blocks/tick
- **Hits:** **1 hit** on contact
- **Damage:** **32 × multiplier**.
- **Interactions:** Registers purification, light_source, light_strong, light_weak at the impact point.

---

### Solar Envoy
**Sequence Requirement:** 2
**Spirituality Cost:** 500 every 5 ticks while active (2000/s, toggle)
*(Cannot be copied, replicated, shared, or used in artifacts)*

- Transforms the caster into a levitating Solar Envoy form, hovering 5 blocks above their activation position.
- The caster is locked in place — velocity zeroed every tick, no gravity.
- **Radius:** `37 × multiplier` blocks
- **Hit Interval:** Every tick
- **Damage:** **8 × multiplier** per hit (half purification, half light).
- **Block Destruction:** Clears all blocks in a 25-block sphere and scatters fire if griefing is enabled (on activation).
- **Interactions:** Registers light_strong and light_weak continuously.

---

### Wings of Light
**Sequence Requirement:** 2
**Spirituality Cost:** None (free toggle)
*(Cannot be shared)*

- Toggles sustained flight for the caster (flying speed 0.45).
- Deactivates if flight is externally disabled.
- Displays a Wings of Light transformation visual on the caster.

---

### Set of Principles
**Sequence Requirement:** 3
**Spirituality Cost:** None
**Cooldown:** 1 second
*(Cannot be copied, replicated, shared, stolen, used by NPCs, or used in artifacts)*

Opens the **Principles** menu, where the caster swears to at least **2 dogmas**. Each dogma is a vow with a boon:

| Dogma | Vow | Boon |
|---|---|---|
| Justice | Never harm the weak (non-demigods) unless they are evil | Resistance and Strength while stronger non-allied Beyonders are near |
| Purification | Kill an evil-pathway Beyonder of your own sequence every 24 hours | Purification attacks deal 1.5× damage to evil pathways |
| Holiness | Never ally with evil-pathway Beyonders | Allies gain Resistance I |
| Peace | Never kill peaceful creatures | Immune to Hunger, extra saturation, random boons from meals, stronger golden apples |
| Clearance | Never use sealed artifacts | Duration, range and damage of abilities ×1.3 |
| Loyalty | Ally with a Sequence 1–0 being and never break the bond | Boosted abilities and attributes while that Archangel/God is near |
| Sanctuary | Never harm villagers, iron golems or other people's pets | Hero of the Village and Absorption near villagers |
| Radiance | Never dwell in darkness for long, never strike the blinded | Permanent Night Vision and regeneration under the open daytime sky |

Breaking a vow seals the caster's own abilities for a minute; after 3 broken vows the caster slowly loses sanity and suffers random debuffs. A new sequence or pathway clears broken vows.

---

### Judgement of Justice
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 300 · Seq 2: 450 · Seq 1: 700 · Seq 0: 1,200
**Cooldown:** Seq 3: 40 s · Seq 2: 30 s · Seq 1: 25 s · Seq 0: 20 s

- Choose one of the caster's sworn dogmas and **judge** a target within 40 blocks: for **2 minutes** (×1.3 with Clearance, ×1.6 while enhanced by a Justice Halo) the target is bound by that vow.
- Each time the target breaks it (at most every 5 s), a verdict escalates: **weakened** (0.6× damage, Weakness, Slowness), then **nullified** (0.2× damage, spirituality drained), then **sealed** (0.2× damage, all abilities sealed for 2 minutes).

---

### Justice Halo
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 900 · Seq 2: 1,200 · Seq 1: 1,800 · Seq 0: 3,000
**Cooldown:** Seq 3: 2 minutes · Seq 2: 90 s · Seq 1: 75 s · Seq 0: 60 s

- Raises a halo of justice (radius **28**, lasts **45 s**, both ×1.3 with Clearance) around the caster. Everyone inside is bound by **all of the caster's dogmas** and judged by the same escalating verdicts.
- While the halo lasts (and 30 s after), the caster is **enhanced** (stronger Clearance/Purification boons). Revival effects like Darkness Revival don't work inside a halo.

---

### Sword of Justice
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 1,000 · Seq 2: 1,500 · Seq 1: 2,500 · Seq 0: 5,000
**Cooldown:** Seq 3: 5 s · Seq 2: 3 s · Seq 1: 2 s · Seq 0: 1 s
*(Cannot be shared)*

- **Target Range:** 20 blocks
- Summons a sword entity that descends from 15 blocks above the target.
- Applies **Slowness (Level 5, 1 second)** to the target on cast.
- **Hits:** **1 hit** on impact
- **Damage:** **15 × multiplier**.
- **Interactions:** Registers purification, light_source, light_strong, light_weak.

---

### Wall of Light
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 500 · Seq 2: 800 · Seq 1: 1,000 · Seq 0: 2,000
**Cooldown:** Seq 3: 3 s · Seq 2–1: 2 s · Seq 0: 1 s
*(Cannot be shared)*

- **Target Range:** 12 blocks; wall is **60 blocks wide** and **19 blocks tall**
- **Duration:** `15 × multiplier` seconds
- **Hit Interval:** Every 7 ticks per block position
- **Damage:** **3 × multiplier** per hit.
- **Knockback:** 1.4× away from each wall block on hit.
- Made of invisible Barrier blocks — persists through the duration, then removed.

---

### Flaring Sun
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 780 · Seq 3: 800 · Seq 2: 1,500 · Seq 1: 2,500 · Seq 0: 5,000
**Cooldown:** Seq 4: 12 s · Seq 3: 10 s · Seq 2: 7 s · Seq 1: 5 s · Seq 0: 4 s

- **Target Range:** 25 blocks; **Damage Radius:** `24 × multiplier` blocks
- **Duration:** 15 seconds
- **Hit Interval:** Every 4 ticks
- **Hit Interval:** every 5 ticks (60 hits)
- **Damage:** **4 × multiplier** per hit (half purification, half light).
- Melts terrain in a 9–10 block sphere with griefing.
- Creates a Sun entity at the target position for the duration.
- **Block Destruction:** Clears a 7-block sphere, fills with fire, and surrounds with basalt at radius 8 if griefing is enabled.
- **Interactions:** Registers purification, burning, light_source, light_strong, light_weak in a 14-block radius.

---

### Holy Eye
**Sequence Requirement:** 4
**Spirituality Cost:** 30 every tick while active (600/s, toggle)

- Projects a **holy beam** from the caster's eyes toward what they look at (25 blocks). Undead and evil targets hit by it take **1 × multiplier** light damage every tick.
- Registers light and purification interactions where it hits.

---

### Holy Equipment
**Sequence Requirement:** 4
**Spirituality Cost:** 1,000
**Cooldown:** 100 minutes
*(Cannot be used by NPCs)*

- Summons a set of **Holy armor** (helmet, chestplate, leggings, boots) and a **Holy Sword**, equipping empty slots and adding the rest to the inventory.

---

### Unshadowed Spear
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 970 · Seq 3: 1,000 · Seq 2: 1,500 · Seq 1: 2,500 · Seq 0: 5,000
**Cooldown:** Seq 4: 4 s · Seq 3: 3 s · Seq 2: 2 s · Seq 1–0: 1 s

- **Range:** 50 blocks (projectile, spawns offset 3.5–6 blocks to the side)
- **Projectile Speed:** 3 blocks/tick
- **Hits:** **1 hit** on contact
- **Damage:** **12 × multiplier**.
- **Interactions:** Registers purification, light_source, light_strong, light_weak at the impact point.

---

### Unshadowed Domain
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 1,950 · Seq 3: 1,700 · Seq 2: 2,500 · Seq 1: 4,000 · Seq 0: 10,000
**Cooldown:** Seq 4: 45 s · Seq 3: 30 s · Seq 2: 25 s · Seq 1: 20 s · Seq 0: 15 s

- **Radius:** 40 blocks
- **Duration:** 30 seconds
- **Hit Interval:** Every 10 ticks
- **Hits:** **60 hits** over the full duration (every 10 ticks)
- **Damage:** **2 × multiplier** per hit (purification damage type; only damages enemies weaker than the caster).
- Fills all air blocks adjacent to solid blocks within 40 blocks with Light blocks on activation (removed on expiry).
- Applies **Glowing (Level 2, 2 seconds)** to all nearby entities every interval.
- **Interactions:** Registers purification, light_source, light_strong, light_weak in a **40-block radius** for 30 seconds.

---

### Light of Holiness
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 475 · Seq 4: 550 · Seq 3: 630 · Seq 2: 1,100 · Seq 1: 1,600 · Seq 0: 4,000
**Cooldown:** Seq 5: 4 s · Seq 4: 3 s · Seq 3: 2 s · Seq 2–0: 1 s

- **Target Range:** 45 blocks; beam descends from **18 blocks above** target
- **Hit Radius:** 8 blocks (per step of the beam)
- **Hits:** **22 hits** as the beam descends step by step over 22 ticks
- **Damage:** **7 × multiplier** per hit (split faith / light).
- Places Light blocks along the beam path (removed after ~2 seconds).
- **Interactions:** Registers purification and light_weak at the target point.

---

### Purification Halo
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 475 · Seq 4–3: 550 · Seq 2: 830 · Seq 1: 1,300 · Seq 0: 3,000
**Cooldown:** Seq 5: 9 s · Seq 4–3: 8 s · Seq 2: 7 s · Seq 1: 6 s · Seq 0: 5 s

- **Radius:** Expanding ring — starts at 0.5 blocks, grows by 0.25 blocks every 2 ticks, over 5 seconds.
- **Hit Zone:** Ring at current radius (±0.25 blocks)
- **Hits:** **50 hits** over the full duration
- **Damage:** **2 × multiplier** per hit (purification damage type).
- Creates a visible golden ring visual (radius 30) lasting 20 seconds.
- **Interactions:** Registers purification and light_weak in a 10-block radius.

---

### Notarization
**Sequence Requirement:** 6
**Spirituality Cost:** 100
**Cooldown:** 1 second
*(Cannot be copied, replicated, or used by NPCs)*

Two selectable modes:

**Mode 0 — Contract**
- Opens the notary contract menu to draft a contract between players with clauses such as *drop an item*, *don't kill*, *don't damage* or *don't come near* someone for a set time. Both parties confirm it.
- **Breach:** the violator is judged — Weakness, Slowness, Glowing and, at higher levels, Mining Fatigue, Hunger, Nausea, Blindness and Darkness, plus damage and a temporary seal (`30 + 30 × level` s). The level grows with the sequence gap (worse for a weaker violator).
- **Fulfilment:** the faithful party is blessed (Strength, Resistance, Regeneration, Speed, Absorption, Fire Resistance for `20 + 20 × level` s).

**Mode 1 — Investigate**
- Authenticates the target: checks whether something presented is genuine.

---

### God Says It's Effective
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 240 · Seq 5: 270 · Seq 4: 410 · Seq 3: 420 · Seq 2: 670 · Seq 1: 1,100 · Seq 0: 3,000
**Cooldown:** 20 seconds
*(Cannot be copied or replicated)*

- Applies a **+1.35× damage modifier** to the caster for **20 seconds**.
- Displays a golden particle ring around the caster every 35 ticks while active.

---

### God Says It's Not Effective
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 240 · Seq 5: 270 · Seq 4: 410 · Seq 3: 420 · Seq 2: 670 · Seq 1: 1,100 · Seq 0: 3,000
**Cooldown:** 20 seconds
*(Cannot be copied or replicated)*

- **Radius:** 15 blocks
- Applies a **0.8× damage modifier** to all Beyonders currently nearby for **20 seconds**.
- Targets are captured at cast time — entities that enter or leave the radius after activation are unaffected.
- Displays a golden particle ring around the caster every 35 ticks while active.

---

### Holy Water
**Sequence Requirement:** 7
**Spirituality Cost:** 80
**Cooldown:** 0.2 seconds
*(Cannot be used by NPCs)*

- Turns a held potion or splash potion into **Holy Water**: a potion of **Purification** (amplifier scales with the caster's multiplier, 3 s).

---

### Sun Halo
**Sequence Requirement:** 7
**Spirituality Cost:** 7 every 5 ticks while active (28/s, toggle)
*(Cannot be copied or replicated; registers morale_boost)*

- While active: the caster has Strength I, Speed II and Resistance I; allies within 20 blocks get Strength I and Speed II.

---

### Cleave of Purification
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 150 · Seq 6: 170 · Seq 5: 237 · Seq 4: 325 · Seq 3: 380 · Seq 2: 670 · Seq 1: 1,000 · Seq 0: 2,000
**Cooldown:** Seq 7: 4 s · Seq 6–5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s

- **Range:** Melee (optimal distance: 1 block); **Hit Radius:** 2.75 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **5 × multiplier** (purification damage type).
- Places a temporary Light block at the impact point (~1.25 seconds).
- **Interactions:** Registers purification and light_weak in a 2-block radius.

---

### Fire of Light
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 150 · Seq 6: 170 · Seq 5: 237 · Seq 4: 325 · Seq 3: 380 · Seq 2: 670 · Seq 1: 1,000 · Seq 0: 2,000
**Cooldown:** Seq 7–6: 3 s · Seq 5–3: 2 s · Seq 2–0: 1 s

- **Range:** 10 blocks; **Hit Radius:** `2.5 × multiplier` blocks
- **Hits:** **1 hit** per cast
- **Damage:** **6 × multiplier**, split ~⅓ purification / ⅓ light / ⅓ faith.
- Places a temporary Light block at the target position (~1.25 seconds).
- **Interactions:** Registers purification, burning, light_source, light_weak at the target point.

---

### Holy Oath
**Sequence Requirement:** 7
**Spirituality Cost:** None (free toggle)
*(Registers as a morale_boost interaction)*

- Continuously applies the following to the caster each tick:
  - **Strength:** Level 2
  - **Resistance:** Level 1
  - **Speed:** Level 3
  - **Health Boost:** Level 7 (+14 bonus hearts)
  - **Regeneration:** Level 2
  - **Night Vision:** Level 2

---

### Holy Light Summoning
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 150 · Seq 6: 170 · Seq 5: 237 · Seq 4: 325 · Seq 3: 380 · Seq 2: 670 · Seq 1: 1,000 · Seq 0: 2,000
**Cooldown:** Seq 7–6: 3 s · Seq 5–3: 2 s · Seq 2–0: 1 s

- **Target Range:** 40 blocks; beam descends from **18 blocks above** target
- **Hit Radius:** `2.5 × multiplier` blocks (per step of the beam)
- **Hits:** **22 hits** as the beam descends step by step over 22 ticks
- **Damage:** **6 × multiplier** per hit, split purification / light / faith.
- Places Light blocks along the beam path (removed after ~2 seconds).
- **Interactions:** Registers purification, light_source, light_weak at the target point.

---

### Holy Light
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 50 · Seq 7: 150 · Seq 6: 170 · Seq 5: 237 · Seq 4: 325 · Seq 3: 380 · Seq 2: 670 · Seq 1: 1,000 · Seq 0: 2,000
**Cooldown:** Seq 8–5: 2 s · Seq 4–0: 1 s

- **Target Range:** 16 blocks; beam descends from **14 blocks above** target
- **Hit Radius:** `2.5 × multiplier` blocks (per step of the beam)
- **Hits:** **18 hits** as the beam descends step by step over 18 ticks
- **Damage:** **3 × multiplier** per hit, split purification / light / faith.
- Places Light blocks along the beam path (removed after ~1 second).
- **Interactions:** Registers purification, light_source, light_weak at the target point.

---

### Sun Spells
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 100 · Seq 7: 150 · Seq 6: 170 · Seq 5: 237 · Seq 4: 325 · Seq 3: 380 · Seq 2: 670 · Seq 1: 1,000 · Seq 0: 2,000
**Cooldown:** Seq 8: 5 s · Seq 7–6: 4 s · Seq 5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s
*(Registers light_source, purification and light_weak)*

Four selectable modes (NPCs use Sunshine):

**Mode 0 — Sunshine**
- Places light at the targeted point for **12 seconds**; undead and evil beings within 10 blocks take **2 × multiplier** light damage every 5 ticks.

**Mode 1 — Blessing**
- Blesses the targeted ally (within 6 blocks) or the caster for **30 s**: +10% damage against, and −10% damage taken from, undead/evil beings.

**Mode 2 — Night Vision** — Night Vision for 60 s.

**Mode 3 — Illuminate** (formerly its own ability)
- Places a **Light block** at the targeted position (12 blocks) for **25 seconds** and registers light interactions there for 20 s.

---

### Evil Detection
**Sequence Requirement:** 8
**Spirituality Cost:** 2 every 5 ticks while active (8/s, toggle)
*(Cannot be used by NPCs)*

- All **undead and evil** beings within **50 blocks** glow for the caster only.

---

### Holy Song
**Sequence Requirement:** 9
**Spirituality Cost:** Seq 9: 80 · Seq 8: 100 · Seq 7: 150 · Seq 6: 170 · Seq 5: 237 · Seq 4: 325 · Seq 3: 380 · Seq 2: 670 · Seq 1: 1,000 · Seq 0: 2,000
**Cooldown:** Seq 9: 20 s · Seq 8: 19 s · Seq 7: 18 s · Seq 6: 17 s · Seq 5: 16 s · Seq 4: 15 s · Seq 3: 13 s · Seq 2: 10 s · Seq 1: 7 s · Seq 0: 5 s
*(Registers as a morale_boost interaction)*

- Immediately removes **Losing Control** from the caster and all allies within **10 blocks**.
- Applies to the caster for **20 seconds**:
  - **Strength:** Level 1
  - **Speed:** Level 2
  - **Resistance:** Level 1
- Plays music for the duration (audible within ~64 blocks).
- **Interactions:** Registers purification, light_weak, morale_boost.

---

## Passive Abilities

---

### Physical Enhancements (Sun)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Fire Resistance | Night Vision |
|---|---|---|---|---|---|---|---|
| 9 | +1 | — | +1 | +4 | — | — | — |
| 8 | +1 | — | +1 | +5 | — | — | — |
| 7 | +2 | +1 | +2 | +6 | — | — | — |
| 6 | +3 | +2 | +2 | +7 | — | +1 | — |
| 5 | +3 | +3 | +2 | +9 | — | +1 | +1 |
| 4 | +4 | +8 | +5 | +18 | +1 | +1 | +1 |
| 3 | +4 | +9 | +5 | +19 | +1 | +1 | +1 |
| 2 | +5 | +12 | +6 | +27 | +2 | +1 | +1 |
| 1 | +5 | +13 | +6 | +32 | +2 | +1 | +1 |
| 0 | +6 | +16 | +6 | +47 | +3 | +1 | +1 |

---

### Inextinguishable Light
**Sequence Requirement:** 0

- When the caster would die, they instead escape as light to a safe spot **200–500 blocks** away with **25% health**, fire cleared and 3 s of protection.
- Cooldown **30 minutes**; blocked by Absolute Death and Solace.

---

