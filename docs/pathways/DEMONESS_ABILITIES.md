# Demoness Pathway Abilities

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

### Chaos Authority
**Sequence Requirement:** 0
**Spirituality Cost:** 30,000
**Cooldown:** 20 seconds

**Mode 0 — Chaos Vortex**
- Spawns a **chaos vortex** (radius 5) 6 blocks in front of the caster that travels forward for **20 seconds**, dealing **6 × multiplier** damage to everything it catches (destroys terrain with griefing enabled).

---

### Apocalypse
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 12,000 · Seq 0: 20,000


- **Radius:** Expanding sphere — starts at 2 blocks, grows by 0.8 blocks every 2 ticks.
- **Effect Interval:** Every 2 ticks
- **Duration:** 3 seconds (30 hits)
- **Damage:** **17 × multiplier** chaos damage per hit.
- **Block Destruction:** Blocks below the caster are replaced with Obsidian; blocks above are cleared (if griefing is enabled).

---

### Disaster Manifestation
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 5,000 · Seq 1: 8,000 · Seq 0: 20,000


Three selectable modes:

**Mode 0 — Meteor**
- **Range:** standard ability range
- **Hits:** **1 hit** per cast
- **Damage:** **25 × multiplier**.
- **Explosion Radius:** 18 blocks with 2.5× knockback; destroys blocks if griefing is enabled.

**Mode 1 — Ice Age**
- **Radius:** Expanding sphere — starts at 0.5 blocks, grows by 0.5 blocks every tick.
- **Effect Interval:** Every 2 ticks (55 hits over 5.5 seconds)
- **Damage:** **1.3 × multiplier** per hit, split half water / half wind damage (in an expanding ring).
- **Block Transformation:** Converts blocks to Packed Ice if griefing is enabled.
- Applies a blizzard fog effect to nearby players.

**Mode 2 — Tornados**
- **Range:** standard ability range
- Spawns **1 main tornado** + **30 additional tornadoes** across a ±60 block area.
- **Tornado damage:** **~39.6 damage** each.

---

### Structural Collapse
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 5,000 · Seq 1: 6,700 · Seq 0: 15,000
**Cooldown:** Seq 2: 15 s · Seq 1: 13 s · Seq 0: 7 s


- **Target Range:** standard ability range; **Damage Radius:** 35 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **34 × multiplier** chaos damage.
- **Block Destruction:** Collapses unsupported blocks in a 40×23 ellipsoid at the target, making them fall level by level (if griefing is enabled).

---

### Petrification
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 1,700 · Seq 2: 2,500 · Seq 1: 4,000 · Seq 0: 10,000
**Cooldown:** Seq 3: 25 s · Seq 2: 15 s · Seq 1: 10 s · Seq 0: 5 s


Two selectable modes:

**Mode 0 — Single Target**
- **Range:** 15 blocks
- **Duration:**
  - Significantly stronger target: **2 seconds**
  - Equal target: **7 seconds**
  - Significantly weaker target: **40 seconds**
- Applies the **PETRIFICATION** effect (see below).
- **Block Transformation:** Converts blocks in a 2-block radius at the target to Stone if griefing is enabled.

**Mode 1 — Area**
- **Requires griefing to be enabled.** If disabled, the cast is cancelled with an error message.
- **Radius:** Expanding sphere — starts at 0.5 blocks, grows by 0.5 blocks every tick for 4 seconds.
- **Duration:**
  - Significantly stronger target: **1 second**
  - Equal target: **6 seconds**
  - Significantly weaker target: **40 seconds**
- Applies the **PETRIFICATION** effect to all entities in the expanding radius.
- Converts all blocks in the expanding sphere to Stone.

**Petrification Status** (every tick while active):
- Zeroes the target's velocity — complete inability to move.
- Disables Beyonder abilities for 1 second, refreshed every tick (effectively permanent for the duration).
- Disables AI of non-Beyonder mobs.
- **Blocks all incoming damage** entirely (movement speed attribute also set to −10 for client sync purposes).
- Cancels player item use (right-click).
- The effect is stored server-side and re-synced to nearby clients every 10 ticks to prevent client desync.

---

### Plague
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4–3: 1,700 · Seq 2: 2,500 · Seq 1: 4,000 · Seq 0: 10,000
**Cooldown:** Seq 4: 40 s · Seq 3: 35 s · Seq 2: 28 s · Seq 1: 23 s · Seq 0: 13 s

- **Radius:** 45 blocks (effects reach `45 × multiplier` blocks)
- **Duration:** 20 seconds
- **Hit Interval:** Every second
- **Damage:** **2.3 × multiplier** plague damage per hit.
- Applies every hit to all nearby entities:
  - **Wither:** Level 4, 1 second
  - **Blindness:** Level 5, 1 second
  - **Slowness:** Level 3, 1 second
- **Purification / Cleansing Interaction:** Cancels damage and effects.
- **Blooming Interaction:** Damage reduced to 0.4×.
- Dissipated by Twilight Authority.

---

### Curse
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 390 · Seq 6: 400 · Seq 5: 475 · Seq 4: 780 · Seq 3: 800 · Seq 2: 1,400 · Seq 1: 2,300 · Seq 0: 5,000
**Cooldown:** Seq 7: 20 s · Seq 6: 15 s · Seq 5: 10 s · Seq 4: 7 s · Seq 3: 5 s · Seq 2: 4 s · Seq 1: 3 s · Seq 0: 2 s
*(Cannot be copied, replicated, or used by NPCs)*

- **Requires a Blood item in the off-hand** belonging to the target.
- **Backfire:** If the target is significantly stronger, Losing Control is applied through the Visionary losing-control handler.
- **Duration:** 5 seconds (ticks every 8 ticks).
- Each interval has a 1-in-3 chance of one of the following:
  - **Damage:** **6 × multiplier** curse damage.
  - **Slowness (Level 3, 2 seconds)** + **Blindness (Level 3, 2 seconds)**.
  - *(Nothing on the third outcome.)*
- **Cleansing Interaction:** Cancels the curse.

---

### Mirror Self
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 600 · Seq 2: 900 · Seq 1: 1,200 · Seq 0: 1,500
**Cooldown:** Seq 3: 10 s · Seq 2: 8 s · Seq 1: 6 s · Seq 0: 5 s
*(Cannot be copied, replicated, shared, used by NPCs, or used in artifacts; Overworld only)*

Binds the caster's life to mirrors (glass blocks/panes).

**Mode 0 — Mark** — marks the targeted glass within 30 blocks as the caster's **mirror**.
**Mode 1 — Concealed** — adds a hidden **backup mirror** (max 2 at Seq 3, 5 at Seq 2, 8 at Seq 1–0).
**Mode 2 — Scatter** (hold 4 s) — scans for the nearest glass within 200 blocks and marks it.
**Mode 3 — Sever** *(Sequence 2 only)* — channel for **5 minutes**; for the next 5 minutes, revival through concealed mirrors also works against Absolute Death and Solace.

**Revival:** when the caster dies (not from mind or Losing Control damage, not from Malice Seed detonation), they revive with **25% health** and harmful effects cleared:
- At the marked mirror, inside the **Mirror World**, with a **30 s** rebirth (held in place, health capped at 25%).
- If that is blocked (Absolute Death / Solace) or unavailable, at a concealed mirror with a **5 min** rebirth (**10 min** under Sever).

---

### Mirror World Traversal
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 500 · Seq 3: 1,000 · Seq 2: 2,500 · Seq 1: 4,000 · Seq 0: 8,000
**Cooldown:** Seq 4: 10 s · Seq 3: 7 s · Seq 2: 5 s · Seq 1: 3 s · Seq 0: 1 s
*(Cannot be copied, replicated, shared, stolen, used by NPCs, used in artifacts, or used while controlling a body)*

Two selectable modes:

**Mode 0 — Enter**
- Requires glass (block or pane) within **20 blocks**. Moves the caster into the **Mirror World** dimension at the matching position and opens a **mirror gate** back to that glass.

**Mode 1 — Scan** *(inside the Mirror World)*
- Searches for the nearest glass within 100 blocks of the matching Overworld position and opens a mirror gate to it.

**Hold** inside the Mirror World to see the matching Overworld coordinates.

---

### Disease
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 950 · Seq 4: 975 · Seq 3: 1,000 · Seq 2: 1,450 · Seq 1: 2,500 · Seq 0: 7,500
**Cooldown:** Seq 5: 50 s · Seq 4: 35 s · Seq 3: 30 s · Seq 2: 25 s · Seq 1: 20 s · Seq 0: 10 s

- **Radius:** 20 blocks (Poison reaches `20 × multiplier` blocks)
- **Duration:** 10 seconds
- **Hit Interval:** Every second
- **Damage:** **1.3 × multiplier** plague damage per hit.
- Applies **Poison (Level 1, 1 second)** every hit to all nearby entities.
- **Purification / Cleansing Interaction:** Cancels damage and effects.
- **Blooming Interaction:** Damage reduced to 0.4×.

---

### Thread Manipulation
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 150 · Seq 5: 200 · Seq 4: 280 · Seq 3: 360 · Seq 2: 750 · Seq 1: 1,000 · Seq 0: 2,500
**Cooldown:** Seq 6–5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s

Three selectable modes:

**Mode 0 — Binding**
- **Range:** 20 blocks
- **Duration:** 5 seconds (15 s vs. significantly weaker targets, 1 s vs. significantly stronger ones)
- Pins the target completely — zeroes velocity every 5 ticks and applies:
  - **Asleep:** Level 10, 1 second (refreshed every 5 ticks)
  - **Weakness:** Level 10, 1 second
  - **Mining Fatigue:** Level 10, 1 second
- Disables AI of non-Beyonder mobs for the duration.
- **Burning Interaction:** Burns and removes the threads immediately.
- **Blink_escape Interaction:** Breaks the binding.
- Animated teal particle lines travel from the caster to the target.

**Mode 1 — Cocoon**
- Toggles a cocoon on/off for the **caster**.
- While in the cocoon (up to 20 seconds):
  - **Slowness:** Level 10, 1 second (refreshed every tick)
  - **Resistance:** Level 2, 1 second (continuous)
  - **Regeneration:** Level 2, 6 seconds (continuous)
  - Velocity zeroed every tick.
- **Burning Interaction:** Destroys the cocoon immediately.

**Mode 2 — Shoot**
- **Range:** 10 blocks (projectile)
- **Hits:** **1 hit** on contact
- **Damage:** **7 × multiplier** thread damage.
- Applies **Slowness (Level 5, 8 seconds)** on hit.

---

### Charm
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 150 · Seq 5: 200 · Seq 4: 280 · Seq 3: 360 · Seq 2: 750 · Seq 1: 1,000 · Seq 0: 2,500
**Cooldown:** Seq 6–5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s


- **Range:** 15 blocks
- **Duration:** 5 seconds (refreshed every 5 ticks with heart particles + **Slowness Level 3**).
- Charms the target — while charmed, if the target attempts to attack the caster, the hit is cancelled and the charm breaks.
- Only one charm can be active per target at a time (30-second cooldown after charm ends).
- **Battle Hypnosis Interaction:** Charm overrides Battle Hypnosis if the caster is equal or stronger sequence.
- Overrides Instigation and can break puppet soldier loyalty. Can be reflected by invisible Visionaries.
- Targets under **Malice Authority** are instead forced to stare at the caster for 10 seconds.
- **Marionette Interaction:** If the target is a marionette, charm kills it if the caster is at least one sequence stronger than the controller.

---

### Invisibility
**Sequence Requirement:** 7
**Spirituality Cost:** 13
**Cooldown:** 3 minutes
*(Cannot be copied)*

- Makes the caster **invisible** (Invisibility Level 20) and prevents mobs from targeting them for 60 seconds.
- A **light_strong** interaction (from a stronger Beyonder) can reveal the caster and cancel the effect early.
- Spirit Vision, Spectating, or Cull abilities can see through this invisibility.

---

### Black Flame
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 100 · Seq 6: 150 · Seq 5: 200 · Seq 4: 280 · Seq 3: 360 · Seq 2: 750 · Seq 1: 1,000 · Seq 0: 2,500
**Cooldown:** Seq 7–5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s
*(Registers as soul_burn and burning interactions)*

Three selectable modes:

**Mode 0 — Burn**
- **Range:** standard ability range (at target position)
- **Hit Radius:** 2.5 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **7 × multiplier** black-flame damage.
- Places a temporary light block at the target position (removed after 3 seconds).
- **Soul Burn / Burning Interaction:** Triggered on cast.

**Mode 1 — Shoot**
- **Range:** Travels until contact (up to long range)
- **Hit Radius:** 2.5 blocks
- **Hits:** **1 hit** on contact
- **Damage:** **7 × multiplier**; sets targets on fire for 5 s.
- On block contact: places fire if griefing is enabled.
- **Soul Burn / Burning Interaction:** Triggered on contact.

**Mode 2 — Expel**
- Launches an expanding ring of black flame upward from the caster.
- **Radius:** Expanding outward over 4 seconds (40 hits at 2-tick intervals).
- **Hits:** **40 hits** over the full duration
- **Damage:** **7 × multiplier** (in ring zone); sets targets on fire for 5 s.
- **Soul Burn / Burning Interaction:** Triggered on cast.

---

### Frost
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 100 · Seq 6: 150 · Seq 5: 200 · Seq 4: 280 · Seq 3: 360 · Seq 2: 750 · Seq 1: 1,000 · Seq 0: 2,500
**Cooldown:** Seq 7–5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s
*(Registers as freezing interaction)*

Three selectable modes:

**Mode 0 — Shoot**
- **Range:** Travels until contact
- **Hit Radius:** 2.5 blocks
- **Hits:** **1 hit** on contact
- **Damage:** **7 × multiplier**.
- Applies **Slowness (Level 6, 3 seconds)** on hit.
- On block contact: converts block to Packed Ice if griefing is enabled.

**Mode 1 — Frost Spear**
- **Range:** aimed up to the projectile aim distance
- **Hit Radius:** 2.5 blocks (projectile entity)
- **Hits:** **1 hit** on contact
- **Damage:** **7 × multiplier**.
- **Projectile Speed:** `2 × multiplier` blocks/tick.
- On block contact: converts block to Packed Ice if griefing is enabled.

**Mode 2 — Freeze Area**
- **Radius:** Expanding outward over 3 seconds (30 hits every 2 ticks)
- **Hit Zone:** Ring at current radius (±0.4 blocks)
- **Hits:** **30 hits** over the full duration
- **Damage:** **7 × multiplier** water damage (in expanding ring).
- Applies **Slowness (Level 10, 5 seconds)** to all nearby entities within the full radius.
- Creates Packed Ice rings at the current radius (3 Y-levels) if griefing is enabled.
- **Freezing Interaction:** Triggered on cast.

---

### Mirror Substitute
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 390 · Seq 6: 400 · Seq 5: 500 · Seq 4: 780 · Seq 3: 800 · Seq 2: 2,000 · Seq 1: 3,800 · Seq 0: 9,000
**Cooldown:** Seq 7: 12 s · Seq 6: 11 s · Seq 5: 10 s · Seq 4–3: 8 s · Seq 2: 4 s · Seq 1: 3 s · Seq 0: 1 s
*(Cannot be copied, replicated, shared, stolen, or used in artifacts)*

- Creates a **mirror figurine** (item given to the caster). Max figurines: 5 (Seq 7), 6 (Seq 6), 7 (Seq 5), 10 (Seq 4), 12 (Seq 3), 15 (Seq 2), 17 (Seq 1), 20 (Seq 0).
- When the caster takes a hit dealing **≥10% of max health** (or a lethal hit), one figurine is **consumed** (not against Twilight Sword, Sword of Darkness, Prohibition stand-in zones, or under Absolute Death):
  - The damage is **completely cancelled**.
  - The caster is **teleported** up to 7 blocks away randomly.
- Each figurine is a single-use damage negation.

---

### Instigation
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 50 · Seq 7: 90 · Seq 6: 100 · Seq 5: 125 · Seq 4–3: 200 · Seq 2: 400 · Seq 1: 640 · Seq 0: 1,600
**Cooldown:** Seq 8: 4 s · Seq 7: 3 s · Seq 6–5: 2 s · Seq 4–0: 1 s
*(Cannot be copied, used by NPCs)*

- **Range:** standard ability range
- Used twice in sequence — first use selects a target, second use selects another target.
- Makes the two selected mobs attack each other. Sets their attack damage to 5 if they have no attack attribute, and adds melee AI if absent.
- Cannot instigate a mob against itself; previous target must still be alive.

---

### Shadow Concealment
**Sequence Requirement:** 9
**Spirituality Cost:** 13
**Cooldown:** 45 seconds

- Makes the caster **invisible** (Invisibility Level 20) and prevents mobs from targeting them for **20 seconds**.
- A **light_source** interaction (any light source nearby) can reveal the caster and cancel the effect early.
- Spirit Vision, Spectating, or Cull abilities can see through this concealment.
- Displays shadow particle effects on the client.

---

### Mighty Blow
**Sequence Requirement:** 9
**Spirituality Cost:** Seq 9–8: 40 · Seq 7: 90 · Seq 6: 125 · Seq 5–4: 200 · Seq 3: 300 · Seq 2: 600 · Seq 1: 700 · Seq 0: 2,000
**Cooldown:** Seq 9–7: 3 s · Seq 6–3: 2 s · Seq 2–0: 1 s

- **Range:** Melee (optimal distance: 1.5 blocks)
- **Hit Radius:** 3.5 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **5 × multiplier** impact damage.

---

## Passive Abilities

---

### Physical Enhancements (Demoness)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Night Vision |
|---|---|---|---|---|---|---|
| 9 | +1 | — | +1 | — | — | +1 |
| 8 | +1 | — | +2 | +5 | — | +1 |
| 7 | +1 | — | +2 | +5 | — | +1 |
| 6 | +2 | +1 | +3 | +7 | — | +1 |
| 5 | +2 | +2 | +3 | +9 | — | +1 |
| 4 | +3 | +7 | +5 | +16 | +1 | +1 |
| 3 | +3 | +8 | +5 | +17 | +1 | +1 |
| 2 | +4 | +11 | +6 | +25 | +2 | +1 |
| 1 | +4 | +12 | +6 | +30 | +2 | +1 |
| 0 | +6 | +15 | +7 | +45 | +3 | +1 |

---

### Mirror Revival
**Sequence Requirement:** 3

- **Passive:** When the caster would die, the death is cancelled if there is a glass block or pane within **100 blocks**.
- The caster is **fully healed** and **teleported** to the nearest glass block.
- Does not trigger if the killing blow was mind damage.

---

### Blood Loss
**Sequence Requirement:** 7

- **Passive:** On melee hit (within 2 blocks), **40% chance** to drop a **Blood item** tagged with the hit target's UUID.
- The Blood item can be used with **Curse** to curse that specific target.

---

### Feather Fall
**Sequence Requirement:** 9

- **Passive:** When falling more than 3 blocks, automatically applies **Slow Falling (Level 2, 1.5 seconds)** to prevent fall damage.
