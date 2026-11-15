# Red Priest Pathway Abilities

## Spirituality

Spirituality regenerates at **0.06% of max per tick** (1.2% per second) passively.

| Sequence | Max Spirituality | Regen/sec |
|----------|-----------------|-----------|
| 9        | 144             | 1.7/s     |
| 8        | 160             | 1.9/s     |
| 7        | 624             | 7.5/s     |
| 6        | 960             | 11.5/s    |
| 5        | 1,520           | 18.2/s    |
| 4        | 3,120           | 37.4/s    |
| 3        | 4,000           | 48.0/s    |
| 2        | 8,000           | 96.0/s    |
| 1        | 16,000          | 192.0/s   |
| 0        | 48,000          | 576.0/s   |

---

## Active Abilities

---

### Sacrifice
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 3,000 · Seq 2: 5,000 · Seq 1: 10,000 · Seq 0: 24,000
**Cooldown:** 100 minutes
*(Cannot be copied, replicated, used in artifacts, stolen, shared with teammates, or used by NPCs)*

- Requires at least **500 kills** to activate.
- Consumes accumulated kills at a rate of 500 kills per second of duration, up to a maximum of 60 seconds. The ability will always consume enough kills to activate the maximum possible duration.
- After the animation (35 ticks), the caster's sequence is **temporarily reduced by 1** (e.g. Seq 1 → Seq 0) and gains the corresponding rank and abilities.
- While Sacrifice is active:
  - A red bar on the HUD shows remaining duration.
  - Sun Pathway's purification powers cannot drain digestion or regress the caster's sequence.
- At **Sequence 0** (nothing left to advance to), Sacrifice instead grants a **1.65× damage modifier** for the duration.
- When the duration expires, the caster **reverts to their original sequence** with digestion restored.
---

### Conquering
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 8,000 · Seq 0: 16,000
**Cooldown:** Seq 1: 25 s · Seq 0: 10 s

- **Radius:** 15 blocks
- Applies the **CONQUERED** effect to nearby entities: **level 12 for 15 seconds** against weaker targets, **level 6 for 4 seconds** against equal or stronger ones.
- Death Beyonders at most 2 sequences weaker than the caster are immune.

**CONQUERED Effect** (while active, every tick):
- Zeroes the target's velocity — complete inability to move.
- Forces the target's health down to **1 HP** if it is above that.
- Disables the target's Beyonder abilities for 1 second, refreshed every tick (effectively permanent for the duration).

---

### Flame Authority
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 4,000 · Seq 0: 6,800
**Cooldown:** Seq 1: 5 s · Seq 0: 3 s

Three selectable modes:

**Mode 0 — Destruction Spear**
- **Range:** 120 blocks
- **Damage:** **40 × multiplier** per hit.

**Mode 1 — Inferno**
- **Radius:** 22.5 blocks
- **Duration:** 4 seconds — one hit every 5 ticks
- **Damage:** **10 × multiplier** chaos damage per hit; sets targets on fire for 40 s.

**Mode 2 — Flame Vortex**
- **Radius:** 15 blocks
- **Duration:** 12 seconds — one hit every 5 ticks
- **Damage:** **10 × multiplier** chaos damage per hit; sets targets on fire for 40 s.

---

### Flight
**Sequence Requirement:** 2
**Spirituality Cost:** 60 every 5 ticks while active (240/s, toggle)
*(Cannot be shared or used by NPCs)*

- Toggles sustained flight for the caster.
- Deactivates automatically if flight is externally disabled.

---

### Weather Manipulation
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 2,500 · Seq 1: 4,000 · Seq 0: 10,000
**Cooldown:** Seq 2: 25 s · Seq 1: 20 s · Seq 0: 15 s

Three selectable modes:

**Mode 0 — Snow Storm**
- **Radius:** 60 blocks
- **Duration:** 15 seconds
- **Hits:** **150 hits** — one every 4 ticks (~41 base DPS)
- **Damage:** **1.33 × multiplier** per hit.
- Applies **Weakness (Level 1)** and **Slowness (Level 7)** for 5 seconds per hit.
- Creates snow layers and snow blocks if griefing is enabled.
- Forces rain weather for 5 minutes.

**Mode 1 — Drought**
- **Radius:** 90 blocks
- **Duration:** 15 seconds
- **Hits:** **150 hits** — one every 4 ticks (~41 base DPS)
- **Damage:** **1.33 × multiplier** per hit.
- Applies **Weakness (Level 1)** and **Slowness (Level 4)** for 5 seconds per hit.
- Creates fire, sand, and sandstone blocks if griefing is enabled.
- Forces rain weather for 5 minutes.

**Mode 2 — Tornados**
- Spawns **1 main tornado** + **30 additional tornadoes** across a ±60 block area.
- **Main tornado damage:** **~36.8 damage** (at target) or **~48.7 damage** (untargeted).
- **Additional tornado damage:** 17 each (fixed, unscaled).

---

### Essence of War
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 1,000 · Seq 2: 1,600 · Seq 1: 2,600 · Seq 0: 6,000
**Cooldown:** Seq 3: 40 s · Seq 2: 25 s · Seq 1: 20 s · Seq 0: 15 s

- Summons a **War Banner** at the caster's position lasting **30 seconds (600 ticks)**.
- **Radius:** 25 blocks
- **Effect Interval:** Every tick

**War Banner effects on the caster (within radius):**
- **Strength:** Level 7, refreshed every second
- **Speed:** Level 7, refreshed every second
- **+1.5× damage modifier** (removed if caster leaves radius or dies)

**War Banner effects on all other nearby entities (within radius):**
- **Weakness:** Level 4, refreshed every second
- **Slowness:** Level 4, refreshed every second
- **−25% damage modifier** (removed if entity leaves radius or dies)

---

### Fog of War
**Sequence Requirement:** 3
**Spirituality Cost:** 80 every 5 ticks while active (320/s, toggle)

- **Radius:** `20 × multiplier` blocks
- **Effect Interval:** Every 2 ticks
- Applies to all nearby enemies while active:
  - No light source nearby: **Blindness (Level 0, 2s)**, **Slowness (Level 2, 2s)**, **−30% damage modifier**
  - Light source nearby: **Slowness (Level 0, 2s)**, **−15% damage modifier**
- **Light_source Interaction:** Weakens the fog effect if a light source interaction is present.

---

### War Cry
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 570 · Seq 2: 800 · Seq 1: 1,100 · Seq 0: 3,000
**Cooldown:** Seq 3: 10 s · Seq 2: 8 s · Seq 1: 7 s · Seq 0: 5 s
*(Registers as a morale_boost interaction)*

- **Radius:** 20 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **12 × multiplier** awe damage.
- **Knockback:** 1.5× applied to hit entities.
- Applies to the caster for **5 seconds**:
  - **Strength:** Level 4
  - **Speed:** Level 5
  - **Resistance:** Level 1
  - **Resistance:** Level 1
  - **1.05× damage modifier**
- **Block Destruction:** Launches falling blocks in circle outlines (radii 3 and 5) if griefing is enabled.

---

### War Song
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 570 · Seq 2: 800 · Seq 1: 1,100 · Seq 0: 3,000
**Cooldown:** Seq 3: 60 s · Seq 2: 45 s · Seq 1: 40 s · Seq 0: 30 s
*(Registers as a morale_boost interaction)*

- **Duration:** 30 seconds (600 ticks)
- Applies to the caster for the duration:
  - **Speed:** +2 levels on top of existing
  - **1.1× damage modifier**
  - **+1.5× buff modifier**

---

### Chain of Command
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 624 · Seq 3: 570 · Seq 2: 890 · Seq 1: 1,600 · Seq 0: 4,000
**Cooldown:** Seq 4–3: 5 s · Seq 2–1: 4 s · Seq 0: 3 s
*(Cannot be used by NPCs)*

Four selectable modes (manages the caster's **cohort**):

**Mode 0 — Invite Soldier** (range 3)
- Players are invited into the caster's cohort (team); a member of another cohort cannot recruit.
- Non-player entities that are not Beyonders or are weaker become **subordinates** (refunded if it fails).

**Mode 1 — Damage Focus** *(toggle, 20 spirituality every 5 ticks; leader with at least one player member)*
- The leader deals double damage; other cohort members deal `1 − 0.5 / memberCount` of their damage.

**Mode 2 — Damage Alleviation** *(toggle, 20 spirituality every 5 ticks; leader with members or subordinates)*
- Damage taken by the caster is split evenly with online members and loaded subordinates within 48 blocks in the same dimension.
- Both toggles end when spirituality runs out and are reset on login.

**Mode 3 — Command Menu** *(free)* — opens the Command Menu on the Cohort tab.

**Subordinates** are managed in the Command Menu (default key **G**): Follow / Hold, attack on/off, locate (glow for 5 s) and Release. Releasing ends the bond only: the entity lives on, is no longer an ally and gets its own AI back. Subordinates cannot be teleported by their controller; following ones catch up on their own when more than 24 blocks behind. Subordinates in unloaded chunks are still listed and can be released.

---

### Flame Mastery
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 360 · Seq 3: 490 · Seq 2: 650 · Seq 1: 1,000 · Seq 0: 2,200
**Cooldown:** Seq 4: 5 s · Seq 3: 4 s · Seq 2–1: 3 s · Seq 0: 2 s

Three selectable modes:

**Mode 0 — Fireball Barrage**
- Fires **15 × sequence multiplier** fireballs, one every 7 ticks.
- **Hits:** Up to ~15 hits per cast (one per fireball)
- **Damage per fireball:** **6.67 × multiplier**.
- **Projectile Speed:** 1.85 blocks/tick.

**Mode 1 — Eruption**
- **Radius:** 9 blocks
- **Hits:** **1 hit** per cast (3 stacked explosions)
- **Damage:** **20 × multiplier**.
- Launches 25 falling magma/basalt blocks into the air if griefing is enabled.

**Mode 2 — Flame Transformation**
- Toggles a fire transformation state; the caster propels forward continuously while transformed.
- No direct damage — used for movement.

---

### Flame Clones Creation
**Sequence Requirement:** 5
**Spirituality Cost:** 20 per clone
**Cooldown:** 2 minutes
*(Cannot be shared)*

- Summons **flame clones** around the caster: 3 (Seq 5), 4 (Seq 4–3), 5 (Seq 2–1), 6 (Seq 0).
- Clones are weak subordinate warriors (4 max health, 0.3× damage) that attack the caster's enemies and vanish after 10 seconds.

---

### Steel Skin
**Sequence Requirement:** 4
**Spirituality Cost:** 500 every 5 ticks while active (toggle; activated through Steel Mastery)
*(Cannot be copied, replicated, shared, stolen, or used in artifacts)*

- Reduces all incoming damage by **35%** (Seq 4), **40%** (Seq 3), **55%** (Seq 2), **60%** (Seq 1), **65%** (Seq 0).

---

### Steel Mastery
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 390 · Seq 3: 400 · Seq 2: 530 · Seq 1: 800 · Seq 0: 2,000
**Cooldown:** Seq 4: 3 s · Seq 3: 2 s · Seq 2–0: 1 s

Two selectable modes:

**Mode 0 — Steel Skin**
- Toggles the **Steel Skin** ability (see below).

**Mode 1 — Steel Chains**
- **Range:** standard ability range
- **Duration:** 8 seconds (160 ticks)
- **Effect Interval:** Every 5 ticks
- Applies **Slowness (Level 20, 0.5 seconds)** — complete immobility.
- **Blink_escape Interaction:** Chains are broken if the target has a blink_escape interaction.

---

### Cull
**Sequence Requirement:** 5
**Spirituality Cost:** 3 every 5 ticks while active (12/s, toggle)
*(Cannot be copied or replicated)*

- **Radius:** 30 blocks
- While active, applies a **1.25× damage modifier** to the caster.
- Makes all nearby entities glow (visible outline) to the caster.

---

### Pyrokinesis
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 190 · Seq 6: 225 · Seq 5: 250 · Seq 4: 350 · Seq 3: 400 · Seq 2: 600 · Seq 1: 800 · Seq 0: 2,400
**Cooldown:** Seq 7–6: 3 s · Seq 5–4: 2 s · Seq 3–0: 1 s

Four selectable modes (the fireball moved to **Compression**):

**Mode 0 — Flame Wave**
- **Radius:** 5.5 blocks; one hit after a short delay.
- **Damage:** **10 × multiplier**.

**Mode 1 — Wall of Fire**
- **Size:** 15 blocks wide, 7 blocks tall; lasts **20 seconds**.
- **Damage:** **1.67 × multiplier** per hit with knockback.

**Mode 2 — Fire Ravens**
- **Range:** standard ability range. Fires **8 ravens** at the target (or the aimed point).
- **Damage per raven:** **5 × multiplier**.

**Mode 3 — Flaming Spear**
- Throws a flaming spear (2 blocks/tick) for **12.5 × multiplier** damage.

---

### Compression
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 60 · Seq 6: 70 · Seq 5: 120 · Seq 4–3: 200 · Seq 2: 500 · Seq 1: 600 · Seq 0: 1,600 (per fireball; 60% per charge)
**Cooldown:** 1 second (2 s after a quick release)
*(Interaction flag: burning)*

- **Hold** to compress flames into **charges**: one charge every 2 s (Seq 7–6), 1.5 s (Seq 5), 1 s (Seq 4–3), 0.5 s (Seq 2–0). Max charges: 3 (Seq 7–6), 6 (Seq 5–4), 9 (Seq 3–2), 12 (Seq 1–0). Sequence 6 and lower always keep at least 1 charge (3 at Seq 2).
- **Release** to fire:
  - Normally a single fireball (**12 × multiplier** damage) using one charge.
  - At exactly **3 / 6 / 9 / 12 charges**, all charges fuse into a **giant fireball** dealing `12 × 1.25 × tier` damage with a `5.5 × tier` explosion (tier 1–4).

---

### Fire Armor
**Sequence Requirement:** 7
**Spirituality Cost:** 10% of current spirituality on activation (free toggle afterwards)

- Grants **+15 armor** and surrounds the caster with **fire plates**: 3 (Seq 7–6), 4 (Seq 5–4), 5 (Seq 3–2), 6 (Seq 1–0).
- Each plate absorbs one hit from a Beyonder of equal or higher sequence (stronger attackers may cost more or cannot be blocked); blocking costs **half of the current spirituality** and grants 2 s of immunity. Ends when no plates remain.

---

### Fire Augmentation
**Sequence Requirement:** 7
**Spirituality Cost:** 50 (Seq 7–5), 120 (Seq 4–3), 250 (Seq 2–0), plus 10% of that every 5 ticks while held
**Cooldown:** 2 seconds
*(Cannot be shared)*

- Conjures a flame **sword** (or, from Sequence 6, a flame **whip**) into an empty hotbar slot; its tier improves at Seq 4 and Seq 2. Using the mode again dismisses it.
- The weapon can't be dropped or looted and disappears on logout or when spirituality runs out.

---

### Provoking
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 50 · Seq 7: 90 · Seq 6: 100 · Seq 5: 125 · Seq 4–3: 200 · Seq 2: 400 · Seq 1: 640 · Seq 0: 1,600
**Cooldown:** Seq 8: 4 s · Seq 7: 3 s · Seq 6–5: 2 s · Seq 4–0: 1 s

- **Radius:** 18 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **7 × multiplier** provocation damage.
- **Knockback:** 1.5× applied to all hit entities.
- Applies to all nearby entities for `6 × multiplier` seconds:
  - **Slowness:** Level 1
  - **Weakness:** Level 1
- Sets all nearby mobs to target the caster.

---

### Trap
**Sequence Requirement:** 9
**Spirituality Cost:** Seq 9: 48 · Seq 8: 32 · Seq 7: 62.5 · Seq 6: 64 · Seq 5: 84 · Seq 4: 150 · Seq 3: 160 · Seq 2: 260 · Seq 1: 455 · Seq 0: 1,200
**Cooldown:** Seq 9: 8 s · Seq 8: 7 s · Seq 7: 6 s · Seq 6: 5 s · Seq 5: 4 s · Seq 4: 3 s · Seq 3: 2 s · Seq 2–0: 1 s

- Places a trap at the caster's position. Max active traps: 3 (Seq 9), 4, 5, 7, 8, 10, 11, 13, 14, 15 (Seq 0).
- **Trigger Radius:** 1.35 blocks; expires after **30 seconds**.
- On trigger: **5 × multiplier** impact damage and Slowness IV (5 s) to everyone on it, plus a size-4 block explosion if griefing is enabled.

---

## Passive Abilities

---

### Physical Enhancements (Red Priest)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Fire Resistance |
|---|---|---|---|---|---|---|
| 9 | +1 | — | +2 | — | — | — |
| 8 | +2 | — | +3 | +5 | — | — |
| 7 | +2 | — | +3 | +6 | — | +1 |
| 6 | +2 | +1 | +3 | +8 | — | +1 |
| 5 | +3 | +2 | +4 | +10 | — | +2 |
| 4 | +4 | +7 | +4 | +18 | +1 | +2 |
| 3 | +4 | +8 | +4 | +19 | +1 | +3 |
| 2 | +6 | +11 | +6 | +26 | +2 | +3 |
| 1 | +6 | +12 | +6 | +31 | +2 | +4 |
| 0 | +7 | +15 | +6 | +46 | +3 | +6 |

---

### Flaming Hit
**Sequence Requirement:** 7

- **Passive:** Each melee hit sets the target on fire for **+50 fire ticks**.

---

### Fire Resistance
**Sequence Requirement:** 7

- **Passive:** The caster takes no damage from fire or burning while this passive is active.
