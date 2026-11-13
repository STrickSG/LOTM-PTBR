# Tyrant Pathway Abilities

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

## Active Abilities

---

### Energy Transformation
**Sequence Requirement:** 1
**Spirituality Cost:** 220 every 5 ticks while active (880/s, toggle)
*(Cannot be copied, replicated, or used in artifacts)*

- Toggles a transformation state that grants **sustained flight** at speed 0.75.
- Deactivates automatically if flight is disabled externally.

---

### Heavenly Punishment
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 4,500 · Seq 0: 10,000
**Cooldown:** Seq 1: 8 s · Seq 0: 5 s
*(Cannot be copied)*

- **Range:** 70 blocks
- **Hits:** **1 hit** per cast (giant lightning strike, 6 branches, 200-tick visual duration)
- **Damage:** **~65.9 damage per hit**.

---

### Electromagnetic Tornado
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 5,000 · Seq 0: 10,000
**Cooldown:** Seq 1: 10 s · Seq 0: 5 s
*(Cannot be copied)*

- **Range:** 12 blocks
- **Hits:** **1 hit** per cast (spawns an electromagnetic tornado entity)
- **Damage:** **~56.7 damage per hit**.

---

### Roar of the Thunder God
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 6,000 · Seq 0: 12,500
**Cooldown:** Seq 1: 15 s · Seq 0: 10 s
*(Cannot be copied)*

- **Radius:** 50 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **~64 damage per hit**.
- **Knockback:** 2.75× knockback applied to all hit entities.
- **Block Destruction:** Launches falling blocks in circle outlines from radius 3 to 25 across 3 Y-levels if griefing is enabled.

---

### Calamity Creation
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 5,000 · Seq 1: 8,000 · Seq 0: 20,000
**Cooldown:** Seq 2: 25 s · Seq 1: 20 s · Seq 0: 15 s

Four selectable modes:

**Mode 0 — Volcano**
- **Range:** 60 blocks
- **Hits:** **1 hit** per cast (spawns a volcano entity)
- **Damage:** **3.5 × multiplier**.

**Mode 1 — Snow Storm**
- **Radius:** 60 blocks
- **Duration:** 30 seconds
- **Hits:** **150 hits** — one every 4 ticks (~49.4 base DPS)
- **Damage:** **2.33 × multiplier** per hit (half water, half wind).
- Applies **Weakness (Level 1)** and **Slowness (Level 7)** for 5 seconds per hit.
- Creates SNOW and SNOW_BLOCK if griefing is enabled.

**Mode 2 — Drought**
- **Radius:** 90 blocks
- **Duration:** 30 seconds
- **Hits:** **150 hits** — one every 4 ticks (~49.4 base DPS)
- **Damage:** **2.33 × multiplier** per hit (half water, half wind).
- Applies **Weakness (Level 1)** and **Slowness (Level 4)** for 5 seconds per hit.
- Creates FIRE, SAND, and SANDSTONE blocks if griefing is enabled.

**Mode 3 — Tornados**
- **Range:** 12 blocks
- Spawns **1 main tornado** + **30 additional tornadoes**.
- **Main tornado damage:** **~48.7 damage**.
- **Additional tornado damage:** 17 each (fixed, unscaled).

---

### Wrath of the Ocean
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 3,000 · Seq 2: 5,000 · Seq 1: 8,000 · Seq 0: 20,000
**Cooldown:** Seq 3: 40 s · Seq 2: 30 s · Seq 1: 25 s · Seq 0: 20 s

Two selectable modes, both lasting **50 seconds** within **100 blocks** of the cast point and affecting only non-aquatic entities in water:

**Mode 0 — Boiling Water** — the water boils: **2 × multiplier** water damage every 0.5 s.
**Mode 1 — Repel** — the water pushes swimmers away from the cast point every 5 ticks.

---

### Torrential Downpour
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 2,500 · Seq 2: 3,500 · Seq 1: 6,500 · Seq 0: 12,500
**Cooldown:** Seq 3: 25 s · Seq 2: 20 s · Seq 1: 18 s · Seq 0: 15 s
*(Cannot be copied)*

- **Radius:** 25 blocks
- **Duration:** 30 seconds
- **Hits:** **60 hits** — one every 10 ticks (~23.8 base DPS)
- **Damage:** **~11.9 damage per hit**.
- Forces thunderstorm weather for the duration.
- Can freeze affected entities over time; creates WATER/ICE blocks if griefing is enabled.

---

### Lightning Storm
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 3,000 · Seq 2: 4,000 · Seq 1: 7,000 · Seq 0: 15,000
**Cooldown:** Seq 3: 20 s · Seq 2: 19 s · Seq 1: 17 s · Seq 0: 15 s
*(Cannot be copied)*

- **Range:** 25 blocks (targeting); lightning spreads ±35 blocks horizontally
- **Duration:** 17 seconds of active lightning (20 seconds total)
- **Hit Interval:** Every 4 ticks — **5 to 18 bolts** per interval (**85 intervals** total)
- **Damage per bolt:** **~19.9 damage**.
- **Block Destruction:** Respects server griefing setting.

---

### Thunderclap
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 2,500 · Seq 2: 2,800 · Seq 1: 4,500 · Seq 0: 9,500
**Cooldown:** Seq 3: 4 s · Seq 2: 3 s · Seq 1–0: 2 s
*(Cannot be copied)*

- **Range:** 50 blocks
- **Hit Radius:** 8 blocks (during propulsion)
- **Duration:** 0.75 seconds (15 ticks) of movement
- **Hits:** **1 hit** (damages entities while propelling through them)
- **Damage:** **~25.1 damage per hit**.
- **Mechanics:** Launches the caster at 7× speed toward the target; stops within 3 blocks.

---

### Lightning Branch
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 900 · Seq 2: 1,200 · Seq 1: 2,000 · Seq 0: 5,000
**Cooldown:** Seq 3: 5 s · Seq 2: 4 s · Seq 1: 3 s · Seq 0: 2 s
*(Cannot be copied)*

- **Range:** 30 blocks
- **Hits:** **1 hit** per cast (branching lightning entity)
- **Damage:** **~20.5 damage per hit**.

---

### Tsunami
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 1,000 · Seq 3: 1,300 · Seq 2: 2,000 · Seq 1: 3,400 · Seq 0: 8,500
**Cooldown:** Seq 4: 16 s · Seq 3: 14 s · Seq 2: 12 s · Seq 1: 10 s · Seq 0: 8 s
*(Cannot be copied)*

- **Range:** 40 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **~19.6 damage per hit**.
- **Block Destruction:** Respects server griefing setting.

---

### Earthquake
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 1,000 · Seq 3: 1,300 · Seq 2: 2,000 · Seq 1: 3,400 · Seq 0: 8,500
**Cooldown:** Seq 4: 16 s · Seq 3: 14 s · Seq 2: 12 s · Seq 1: 10 s · Seq 0: 8 s
*(Cannot be copied)*

- **Radius:** 90 blocks (block search), 70 blocks (entity damage)
- **Duration:** 25 seconds
- **Hits:** **62 hits** — one every 8 ticks (~23.5 base DPS)
- **Damage:** **~11.8 damage per hit**.
- **Block Destruction:** Launches falling blocks with random velocity if griefing is enabled.

---

### Hurricane
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 1,200 · Seq 3: 1,500 · Seq 2: 2,250 · Seq 1: 4,000 · Seq 0: 9,000
**Cooldown:** Seq 4: 10 s · Seq 3: 9 s · Seq 2: 8 s · Seq 1: 7 s · Seq 0: 6 s
*(Cannot be copied)*

- **Range:** 12 blocks
- **Hits:** **1 hit** per cast (spawns a tornado entity)
- **Damage:** **~20.2 damage per hit**.

---

### Roar
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 1,000 · Seq 3: 1,200 · Seq 2: 2,000 · Seq 1: 3,000 · Seq 0: 7,000
**Cooldown:** Seq 4: 10 s · Seq 3: 9 s · Seq 2: 8 s · Seq 1: 7 s · Seq 0: 6 s
*(Cannot be copied)*

- **Radius:** 19 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **~22.6 damage per hit**.
- **Knockback:** 1.5× knockback applied to all hit entities.
- **Block Destruction:** Launches falling blocks in circle outlines (radii 3 and 5) if griefing is enabled.

---

### Water Mastery
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 480 · Seq 3: 500 · Seq 2: 800 · Seq 1: 1,000 · Seq 0: 2,000
**Cooldown:** Seq 4: 4 s · Seq 3: 3 s · Seq 2–1: 2 s · Seq 0: 1 s
*(Cannot be copied)*

Two selectable modes:

**Mode 0 — Water Wall**
- **Range:** 12 blocks; wall is **30 blocks wide** and **20 blocks tall**
- **Duration:** 30 seconds
- **Hit Interval:** Every 7 ticks
- **Hits:** Up to ~128 hits over full duration (per entity passing through)
- **Damage:** **~16.6 damage per hit**.
- **Knockback:** 1.4× on each hit.
- **Freezing Interaction:** Creates ICE blocks along the wall if a freezing interaction is active.

**Mode 1 — Flooding**
- **Radius:** 80 blocks
- **Duration:** 7 seconds (140 ticks)
- **Hit Interval:** Every 10 ticks
- Creates expanding circles of WATER blocks. Requires griefing to be enabled.

---

### Lightning
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 300 · Seq 4: 500 · Seq 3: 700 · Seq 2: 1,000 · Seq 1: 1,500 · Seq 0: 3,500
**Cooldown:** Seq 5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s

- **Targeting Range:** 25 blocks; lightning effect spans **50-block radius**
- **Hits:** **1 hit** per cast (6 branching lightning bolts)
- **Damage:** **~15.8 damage per hit**.
- **Block Destruction:** Respects server griefing setting.

---

### Siren Song
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 600 · Seq 4: 800 · Seq 3: 1,000 · Seq 2: 2,000 · Seq 1: 3,250 · Seq 0: 6,500
**Cooldown:** Seq 5: 45 s · Seq 4: 35 s · Seq 3: 33 s · Seq 2: 25 s · Seq 1: 23 s · Seq 0: 20 s
*At Sequence 5 only one of the three melodies (fixed per player) is unlocked; all three from Sequence 4.*

Three selectable modes:

**Mode 0 — Death Melody**
- **Radius:** 25 blocks
- **Duration:** `8 × multiplier` seconds
- **Hit Interval:** one hit every 18 ticks
- **Damage:** **3.5 × multiplier** per hit.

**Mode 1 — Strengthening Melody**
- **Duration:** `20 × multiplier` seconds
- Grants allies within range **Strength** and **Speed**; applies a **1.5× damage multiplier** buff for the duration.

**Mode 2 — Dazing Song**
- **Radius:** 25 blocks
- **Duration:** 20 seconds
- **Effect Interval:** Every 18 ticks
- Applies to enemies:
  - **Slowness:** Level 3, 1 second
  - **Weakness:** Level 3, 1 second
  - **Blindness:** Level 3, 1 second

---

### Wind Manipulation
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 200 · Seq 5: 250 · Seq 4–3: 400 · Seq 2: 900 · Seq 1: 1,250 · Seq 0: 3,000
**Cooldown:** Seq 6–5: 2 s · Seq 4–0: 1 s

Four selectable modes:

**Mode 0 — Wind Blade**
- **Range:** 50 blocks
- **Hits:** **1 hit** on contact
- **Damage:** **~13.4 damage per hit**.

**Mode 1 — Binding**
- **Radius:** 2.5 blocks
- **Duration:** 13 seconds
- **Effect Interval:** Every tick
- Pins entities in place. Countered by blink_escape interactions.

**Mode 2 — Flight**
- **Duration:** Up to 12 minutes (drains 3 spirituality per tick)
- Grants sustained flight.

**Mode 3 — Boost**
- Launches the caster upward if within 3.5 blocks of the ground.

---

### Scale Armor
**Sequence Requirement:** 4
**Spirituality Cost:** 2 every 5 ticks while active (8/s, toggle)
*(Cannot be copied or replicated)*

- While active, grants **+10 Resistance** enhancement levels.

---

### Blessings of Wind
**Sequence Requirement:** 6
**Spirituality Cost:** 100
**Cooldown:** 6 seconds

Four selectable modes, each lasting **8 seconds** (NPCs never use Glide):

**Mode 0 — Speed of Wind** — +6 Speed enhancement levels.
**Mode 1 — Penetrative Wind** — +2 Strength levels and a **1.3× damage modifier**.
**Mode 2 — Air Cushion** — +2 Resistance levels.
**Mode 3 — Glide** — Slow Falling II for 8 s with a gliding wind trail.

---

### Float
**Sequence Requirement:** 6
**Spirituality Cost:** 1 every tick while active (20/s, toggle)

- Lets the caster **stand and walk on water** surfaces.

---

### Floating Wind
**Sequence Requirement:** 6
**Spirituality Cost:** 1 every tick while active (20/s, toggle)

- While airborne, the wind holds the caster at their current height (slow horizontal movement only). Touching the ground releases the hover until the caster is airborne again.

---

### Water Manipulation
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 260 · Seq 6: 300 · Seq 5: 380 · Seq 4–3: 650 · Seq 2: 1,000 · Seq 1: 1,500 · Seq 0: 3,000
**Cooldown:** Seq 7: 3 s · Seq 6–5: 2 s · Seq 4–0: 1 s

Six selectable modes (NPCs don't use Aqueous Light or Disperse Water):

**Mode 0 — Water Bolt**
- Fires a water bolt toward the aimed point.
- **Damage:** **3 × multiplier**.
- **Freezing Interaction:** Behaviour changes if a freezing interaction is detected at the target location.

**Mode 1 — Aqueous Light**
- **Range:** 8 blocks
- **Duration:** 20 seconds
- *(No direct damage)*

**Mode 2 — Suffocate**
- **Range:** 10 blocks
- Fills the target's lungs with water: air supply drained and 2.5 drowning damage repeatedly.

**Mode 3 — Disperse Water** *(griefing only, not in the Nether)*
- Fills a held bucket or glass bottle with water, or places a water block at the targeted spot (3 blocks).

**Mode 4 — Water Surge**
- **Hit Radius:** 5.5 blocks
- **Hits:** **1 hit** (burst after 18-tick delay)
- **Damage:** **3 × multiplier**.

**Mode 5 — Corrosive Rain**
- **Radius:** 5 blocks
- **Duration:** 15 seconds
- **Hits:** **30 hits** — one every 10 ticks (~11.7 base DPS)
- **Damage:** **1 × multiplier** per hit.

---

### Wrath
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 100 · Seq 7: 200 · Seq 6: 300 · Seq 5: 380 · Seq 4–3: 650 · Seq 2: 1,000 · Seq 1: 1,500 · Seq 0: 3,000
**Cooldown:** 12 seconds
*(Cannot be used by NPCs)*

- Flies into a rage for **10 seconds**: **1.75× damage modifier**, +3 Strength and +2 Speed enhancement levels. Costs some sanity (scaled by sequence).

---

### Illusory Scales
**Sequence Requirement:** 9
**Spirituality Cost:** 1 every 5 ticks while active (4/s, toggle)
*(Cannot be copied, replicated, shared, stolen, or used in artifacts)*

- Reduces incoming damage by **10%** (Seq 9), 15%, 20%, 25%, 30%, 35%, 40%, 55%, 60% up to **65%** (Seq 0).

---

### Perfect Balance
**Sequence Requirement:** 9
**Spirituality Cost:** None (free toggle)

- Immune to **knockback** from weaker attackers and to **Nausea I–II**.

---

### Raging Blows
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 25 · Seq 7: 50 · Seq 6: 100 · Seq 5: 200 · Seq 4: 300 · Seq 3: 400 · Seq 2: 600 · Seq 1: 700 · Seq 0: 800
**Cooldown:** Seq 8–6: 3 s · Seq 5–4: 2 s · Seq 3–0: 1 s

- **Radius:** 2.75 blocks per hit
- **Hits:** **9 hits** total, one every 6 ticks over 2.7 seconds
- **Damage:** **~8 damage per hit** — ~72 total.

---

## Passive Abilities

---

### Physical Enhancements (Tyrant)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Dolphins Grace | Night Vision | Oxygen Bonus |
|---|---|---|---|---|---|---|---|---|
| 9 | +1 | +1 | +1 | — | — | — | — | — |
| 8 | +2 | +2 | +2 | +5 | — | — | — | — |
| 7 | +2 | +2 | +2 | +6 | — | +1 | — | +1 |
| 6 | +2 | +3 | +2 | +7 | — | +2 | +1 | +3 |
| 5 | +2 | +4 | +2 | +9 | — | +2 | +1 | +1024 |
| 4 | +3 | +9 | +4 | +16 | +1 | +4 | +1 | +1024 |
| 3 | +4 | +10 | +4 | +17 | +1 | +4 | +1 | +1024 |
| 2 | +5 | +13 | +5 | +25 | +2 | +4 | +1 | +1024 |
| 1 | +5 | +15 | +6 | +30 | +2 | +4 | +1 | +1024 |
| 0 | +7 | +17 | +7 | +45 | +3 | +4 | +1 | +1024 |

---

### Riptide
**Sequence Requirement:** 4

- **Passive:** While in water, applies a **1.5× damage multiplier**. Removed automatically when out of water.
- Updates every tick.
### Lightning Arrow
**Sequence Requirement:** 5

- Arrows shot by the player fly **twice as fast** and deal **double damage**, crackling with lightning.

---

### Sea Creature Affinity
**Sequence Requirement:** 3

- When the caster fights (attacks or is attacked), **aquatic creatures within 32 blocks** rally against the opponent for **30 seconds**, gaining +2 Strength, +4 Resistance, +2 Speed, +9 Health, Dolphin's Grace and Regeneration II.

---

