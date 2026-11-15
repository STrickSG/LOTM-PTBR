# Mother Pathway Abilities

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

### Plant Nurturing
**Sequence Requirement:** 9
**Spirituality Cost:** 10
**Cooldown:** 2 seconds

- Applies bonemeal twice to all growable blocks (crops, saplings, sugar cane) within a **4.5-block radius circle** at three vertical levels (below, at, and above the caster's feet) — effectively a thick disk of ~4.5 blocks radius.
- NPCs only use this when they have no combat target.

---

### World Creation
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 12,500 · Seq 0: 32,500
**Cooldown:** 2 seconds
*(Cannot be copied, replicated, or used by NPCs)*

- Teleports the caster to their personal **Nature pocket dimension**.
- Each player has a fixed location in the Nature dimension that persists across visits.
- On arrival, a **Return from Nature portal** entity is spawned which can teleport the player back to their original position.
- If the caster is already in the Nature dimension, casting again searches for the nearest Return portal within 200 blocks and activates it.

---

### Wrath of Nature
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 4,500 · Seq 0: 10,000
**Cooldown:** Seq 1: 5 s · Seq 0: 3 s
*(Cannot be copied)*

Three selectable modes:

**Mode 0 — Lightning**
- **Target Range:** 70 blocks (targeted location)
- Summons a giant lightning strike with **35 branches** once every 20 ticks for **4 seconds** (4 total strikes).
- Each strike deals **10 × multiplier damage**.

**Mode 1 — Fire**
- Creates a large fire effect in an **ellipsoid area (radius 45×18)** around the caster.
- Deals **4 × multiplier** fire damage to all enemies within 55 blocks every **4 ticks** for **5 seconds** (25 hits), setting them on fire for 8 s.
- Visually spreads outward from the caster as a wave.
- Restores original visual state after **~10 seconds** post-spread.

**Mode 2 — Moon**
- **Target Range:** 30 blocks (targeted position)
- Spawns a **Big Moon entity** at the target position + 25 blocks up, which persists for **20 seconds**.
- Only one Big Moon can exist within 100 blocks of the caster at a time.
- Every tick the moon: deals **3 × multiplier damage** to all entities within **120 blocks**, applies **Slowness IV** for 5 seconds, and drains **5 spirituality** from all nearby entities.

---

### Area Desolation
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 3,400 · Seq 1: 4,000 · Seq 0: 7,500
**Cooldown:** Seq 2: 14 s · Seq 1: 8 s · Seq 0: 4 s
*(Cannot be copied; requires griefing enabled)*

- Spawns a persistent **Desolate Area entity** at the caster's position.
- Casting again within 30 blocks removes the existing entity.
- The entity continuously corrupts a **200×200 area** (80 blocks per tick), converting:
  - Grass/Dirt/Podzol/Mud → Soul Sand / Soul Soil / Basalt (noise-based patches)
  - Flowers → Wither Roses
  - Logs → Polished Basalt
  - Leaves → Mangrove Roots
  - Crops/Saplings/Farmland → Soul Sand (crops destroyed without drops)
  - Vines → Removed
  - Bush blocks → Dead Bush (70%) or removed (30%)
  - Stone/Cobblestone/Sand/etc. → Basalt or Blackstone
- Every **1 second**: applies **Slowness, Weakness, Mining Fatigue, Hunger, and Wither** (0–3 amplifier based on distance from center) to all entities in a **100-block radius** (except Mother Beyonders Seq 2 or stronger).
- Every **2 seconds**: deals damage scaling with the caster's multiplier to all entities in range.
- Casting while a Blooming Area is within 30 blocks removes that Blooming Area instead.

---

### Blooming Area
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 3,400 · Seq 1: 4,000 · Seq 0: 7,500
**Cooldown:** Seq 2: 14 s · Seq 1: 8 s · Seq 0: 4 s
*(Cannot be copied; cannot be used by NPCs; requires griefing enabled)*

- Spawns a persistent **Blooming Area entity** at the caster's position.
- Casting again within 30 blocks removes the existing entity.
- The entity continuously nurtures a **200×200 area**:
  - Applies bonemeal to 15–30 random growable blocks per second (crops, saplings, grass, sugar cane).
  - Spawns 3–7 flowers or mushrooms every 0.5 seconds in designated patches (15–25 random patches, 5–10 block radius each).
  - Instantly grows all crops and saplings in the area every second.
- Every 10 seconds: applies **Saturation XXI, Regeneration XXI, and Hero of the Village VI** to all entities within the 200-block radius.

---

### Return to Earth
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 3,000 · Seq 2: 5,000 · Seq 1: 6,600 · Seq 0: 12,500
**Cooldown:** Seq 3: 15 s · Seq 2: 10 s · Seq 1: 8 s · Seq 0: 5 s

- Targets one entity within 20 blocks, or — with no target — every entity within 20 blocks.
- For **3 seconds** the targets are pulled into the earth: Slowness XXI, Weakness XXI and Blindness, a **0.8× damage modifier**, and **8 × multiplier** return-to-earth damage every 0.5 s.

---

### Maternal Embrace
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 2,500 · Seq 2: 3,300 · Seq 1: 4,500 · Seq 0: 10,000
**Cooldown:** Seq 3: 15 s · Seq 2: 10 s · Seq 1: 8 s · Seq 0: 5 s

- **Target Range:** standard ability range
- Spawns a **Coffin entity** around the target.
- Cannot affect targets that are significantly stronger than the caster, or stronger Mother Beyonders.
- On a valid target:
  - Seals all abilities for **2 seconds** (**15 seconds** against Death Beyonders).
  - Applies **Resistance XX, Slowness XX, and Blindness XX** for the same duration (entity is incapacitated but nearly invulnerable).
  - The target is continuously moved to the coffin position each tick.
  - Afterwards, the coffin and all effects are removed.
- If no entity is targeted, the coffin is spawned at the targeted location with no effect applied.

---

### Life Deprivation
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 2,500 · Seq 2: 3,300 · Seq 1: 4,500 · Seq 0: 10,000
**Cooldown:** Seq 3: 15 s · Seq 2: 10 s · Seq 1: 8 s · Seq 0: 5 s

Three selectable modes:

**Mode 0 — Target Entity**
- **Target Range:** 20 blocks
- Drains life from a single target every **2 ticks** for **2.5 seconds** (~12 hits).
- Deals **4 × multiplier** life-deprivation damage per hit (soul particles fly toward the caster).

**Mode 1 — Area**
- Drains life from all enemies within **30 blocks** for **2.5 seconds**.
- Deals **6 × multiplier** life-deprivation damage per hit per target.
- Also corrupts blocks in the area to Soul Soil over 3 seconds (requires griefing).

**Mode 2 — Trial**
- Targets an entity within **3 blocks** for **80 × multiplier** trial-of-death damage (at Sequence 2 or lower, split half death / half madness).

---

### Life Aura
**Sequence Requirement:** 4
**Spirituality Cost:** 3 every 5 ticks while active (12/s, toggle)
*(Cannot be used by NPCs)*

- Toggle ability. While active:
  - Every tick (griefing only): applies bonemeal to all growable blocks in a `30 × multiplier` by `7 × multiplier` ellipsoid around the caster (excluding short grass; skips fully-grown cocoa).
  - Every tick: puts all animals within **35 blocks** into "love mode" (breeds them).
  - Every tick: applies **Regeneration II** for 2 seconds to all **allies** within 35 blocks.

---

### Mutation Creation
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 550 · Seq 3: 625 · Seq 2: 1,100 · Seq 1: 1,700 · Seq 0: 4,000
**Cooldown:** Seq 4: 12 s · Seq 3: 10 s · Seq 2: 8 s · Seq 1: 7 s · Seq 0: 6 s

- **Target Range:** standard ability range
- Applies the **Mutated** effect to the target. Cannot be applied if the target is already Mutated.
- **Mutated effect:** amplifier ×1 (Seq 4–3), ×2 (Seq 2–1), ×3 (Seq 0) of the multiplier-scaled base value; randomly drains sanity and deals damage.
- **Duration** scales by relative strength:
  - Target weaker than the caster (or non-Beyonder): **30 seconds**
  - Equal sequence: **5 seconds**
  - Target stronger than the caster: **1 second**

---

### Underground Travel
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 380 · Seq 4: 550 · Seq 3: 625 · Seq 2: 1,000 · Seq 1: 1,300 · Seq 0: 3,000
**Cooldown:** Seq 5: 4 s · Seq 4: 3 s · Seq 3: 2 s · Seq 2–0: 1 s

- Must be standing on (or within 2 blocks of) the ground. The caster sinks into the earth (invisible) and, 0.6 s later, **emerges** at the ground below the targeted point (up to 20 blocks away).
- On emerging, deals **14.5 × multiplier** damage to everything within 2.5 blocks and knocks them upward.

---

### Golem Creation
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4–2: 1,500 · Seq 1: 1,800 · Seq 0: 3,000
**Cooldown:** 10 seconds

- Spawns an **Iron Golem** at the caster's position, allied to the caster.
- The golem has **200 max health** and **80 attack damage** (vs vanilla 100 HP and 7.5–21.5 damage).

---

### Nature Spells
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 300 · Seq 4: 500 · Seq 3: 700 · Seq 2: 1,000 · Seq 1: 1,500 · Seq 0: 3,500
**Cooldown:** Seq 5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s

Three selectable modes:

**Mode 0 — Swamp**
- Creates a swamp effect in a **20-block radius sphere** around the caster for **10 seconds** (200 ticks).
- Every 10 ticks: applies **Slowness III** to all nearby enemies, and pushes them slightly downward if they are airborne.
- Spawns ambient brown/earthquake particles across the area.
- The effect cancels if the caster moves too far from the origin.

**Mode 1 — Child of Oak**
- Toggle. Activating again cancels the effect.
- While active, every tick: grants the caster a **1.1× damage modifier** for 1.5 seconds, **Speed II**, and **Strength I**.
- Continuously maintained as long as the toggle is on and the caster is alive.

**Mode 2 — Nature's Wrath**
- **Target Range:** standard ability range
- Attaches a lingering nature curse to the target for **5 seconds**.
- Every **2 ticks**, while the caster remains in range:
  - 1-in-20 chance: deals **4 × multiplier** nature-wrath damage directly.
  - 1-in-25 chance: phases the target slightly downward (floor trap effect).
  - 1-in-30 chance: launches a vine attack dealing **4 × multiplier** damage from a random direction.
- Cannot be applied to a target already afflicted.

---

### Crossbreeding
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 134 · Seq 5: 160 · Seq 4: 260 · Seq 3: 280 · Seq 2: 470 · Seq 1: 800 · Seq 0: 1,200
**Cooldown:** 1 second
*(Cannot be copied, replicated, or used by NPCs)*

- **Target Range:** 20 blocks
- A two-click ability. First click selects the first mob; second click selects a different mob.
- Cannot target players, Beyonder NPCs, Ender Dragons, or Withers.
- On the second click: spawns a **Hybrid Mob** — a new entity of the second mob's type that visually renders the first mob's body (client-side hybrid rendering).
- The two selected mobs are not harmed or removed.

---

### Poison Creation
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 240 · Seq 5: 300 · Seq 4: 500 · Seq 3: 700 · Seq 2: 1,000 · Seq 1: 1,500 · Seq 0: 3,500
**Cooldown:** Seq 6: 4 s · Seq 5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s

Two selectable modes:

**Mode 0 — Poison Area**
- Creates an expanding poison cloud centered on the caster for **5 seconds**.
- The cloud radius grows **0.5 blocks per 2 ticks**, starting from 0.
- Every 10 ticks: deals **5 × multiplier** plague damage and applies **Poison IX** for 5 seconds to all entities in the cloud.

**Mode 1 — Poison Threads**
- **Target Range:** standard ability range
- Fires 8 animated poison threads at the target location.
- Deals **5 × multiplier** plague damage to the target entity.
- Applies **Poison IX** for **3 seconds**.

---

### Plant Manipulation
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 195 · Seq 6: 240 · Seq 5: 300 · Seq 4: 500 · Seq 3: 700 · Seq 2: 1,000 · Seq 1: 1,500 · Seq 0: 3,500
**Cooldown:** Seq 7: 5 s · Seq 6: 4 s · Seq 5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s

Two selectable modes:

**Mode 0 — Entrap**
- **Target Range:** standard ability range
- Binds the target with 6 vine tendrils for **2 seconds**.
  - Continuously applies **Slowness XI, Weakness XI, and Mining Fatigue XI** every 5 ticks.
  - Cancels all movement (velocity zeroed each tick).
  - If the target is a non-player mob that is not significantly stronger than the caster, it is fully AI-disabled.
- Does not apply to the same entity twice simultaneously.
- The entrap effect cancels immediately if the target uses a "Blink Escape"-type interaction.

**Mode 1 — Attack**
- **Target Range:** standard ability range
- Fires an animated vine attack at the target.
- Deals **5 × multiplier damage**.

---

### Healing
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 66 · Seq 7: 190 · Seq 6: 240 · Seq 5: 310 · Seq 4: 550 · Seq 3: 625 · Seq 2: 1,100 · Seq 1: 1,700 · Seq 0: 4,000
**Cooldown:** Seq 8: 10 s · Seq 7: 9 s · Seq 6: 8 s · Seq 5: 7 s · Seq 4: 5 s · Seq 3: 4 s · Seq 2: 2 s · Seq 1–0: 1 s

Two selectable modes. Non-player casters always use Mode 0.

**Mode 0 — Heal Self**
- Restores a fixed amount of health by sequence: 10 (Seq 8), 15 (Seq 7), 20 (Seq 6), 25 (Seq 5), 30 (Seq 4), 35 (Seq 3), 40 (Seq 2), 45 (Seq 1), 55 (Seq 0).
- At Sequence 0, also makes the healed entity **500 years younger** (Twilight aging).

**Mode 1 — Heal Others**
- **Radius:** 6 blocks (allies only)
- Restores the same amount to all allies in range.

---

### Cleansing
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 66 · Seq 7: 100 · Seq 6: 134 · Seq 5: 160 · Seq 4: 260 · Seq 3: 280 · Seq 2: 470 · Seq 1: 800 · Seq 0: 1,200
**Cooldown:** Seq 8: 10 s · Seq 7: 9 s · Seq 6: 8 s · Seq 5: 7 s · Seq 4: 5 s · Seq 3: 4 s · Seq 2: 2 s · Seq 1–0: 1 s
*(Registers as a cleansing interaction)*

Two selectable modes. Non-player casters always use Mode 0.

**Mode 0 — Cleanse Self**
- Removes all harmful potion effects from the caster (except Losing Control).
- Extinguishes fire.
- Restores food and saturation (players) by 3 (Seq 9–8), 5 (Seq 7–6), 6 (Seq 5), 10 (Seq 4), 12 (Seq 3), 20 (Seq 2–0).

**Mode 1 — Cleanse Others**
- **Radius:** 6 blocks (allies only)
- Same effect for all allies in range.

---

## Passive Abilities

---

### Physical Enhancements (Mother)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration |
|---|---|---|---|---|---|
| 9 | +1 | — | — | +2 | — |
| 8 | +1 | — | — | +6 | — |
| 7 | +1 | — | — | +8 | +1 |
| 6 | +2 | +1 | — | +10 | +1 |
| 5 | +2 | +2 | +1 | +12 | +2 |
| 4 | +3 | +7 | +2 | +24 | +3 |
| 3 | +3 | +8 | +2 | +28 | +3 |
| 2 | +4 | +11 | +3 | +36 | +4 |
| 1 | +4 | +12 | +3 | +42 | +4 |
| 0 | +6 | +15 | +3 | +64 | +5 |

---

