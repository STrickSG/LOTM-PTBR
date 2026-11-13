# Fool Pathway Abilities

## Spirituality

Spirituality regenerates at **0.06% of max per tick** (1.2% per second) passively.

| Sequence | Max Spirituality | Regen/sec |
|----------|-----------------|-----------|
| 9        | 630             | 7.6/s     |
| 8        | 700             | 8.4/s     |
| 7        | 2,730           | 32.8/s    |
| 6        | 4,200           | 50.4/s    |
| 5        | 6,650           | 79.8/s    |
| 4        | 13,650          | 163.8/s   |
| 3        | 17,500          | 210.0/s   |
| 2        | 35,000          | 420.0/s   |
| 1        | 70,000          | 840.0/s   |
| 0        | 210,000         | 2,520.0/s |

---

## Active Abilities

---

### Fooling
**Sequence Requirement:** 0
**Spirituality Cost:** 52,500
**Cooldown:** 5 seconds
*(Cannot be shared)*

- **Radius:** 50 blocks.
- **Duration:** 5 seconds (2 seconds against Visionary Sequence 0).
- Applies the **Fooling** status to all entities in range for the duration.

**Fooling Status:**
- **Inverted movement** — all directional input is reversed (forward↔back, left↔right, jump↔sneak). Stored as an attachment so it cannot be removed by milk or effect-clearing mechanics.
- **Scrambled abilities** — on every ability use, **25% chance** the ability fails entirely; otherwise a random ability from the target's own pathway is cast instead of the intended one.
- **Stun** — every 10 seconds, the target is stunned for **3 seconds** (complete inability to act).

---

### Grafting
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 10,000 · Seq 0: 20,000
**Cooldown:** 1 second
*(Cannot be copied, replicated; cannot be used by NPCs)*

Four selectable modes. All graft effects last **10 seconds** and are used in a two-click selection process (first click: select source; second click: select target/destination).

**Mode 0 — Graft Locations**
- **Range:** 30 blocks
- First use: marks a location. Second use: marks a second location.
- Creates a **Location Grafting entity** linking the two positions — abilities targeting one location are redirected to the other.
- *Shift+Hold* to view active grafting entities nearby. Shift while activating to remove the nearest one.

**Mode 1 — Graft Damage**
- **Range:** 30 blocks
- First use: selects a source entity. Second use: selects a target entity.
- All **incoming damage** to the source entity is **cancelled** and redirected to the target entity instead.
- Higher-sequence sources may resist the graft being applied.

**Mode 2 — Graft Abilities**
- **Range:** 30 blocks (or self if no target)
- First use: selects a source entity. Second use: selects a target entity.
- All **abilities used** by the source entity are redirected — the target entity casts them instead.
- Higher-sequence sources may resist per-ability-use (resistance check each time).

**Mode 3 — Change Target**
- **Range:** 30 blocks
- First use: selects a source entity. Second use: selects a target entity (or location).
- All **targeting** by the source entity (ability targets and entity targets) is **redirected** to the selected target/location for 10 seconds.

---

### Grafting Abilities
**Sequence Requirement:** 1
**Spirituality Cost:** 300 every 5 ticks while active (1200/s, toggle)

While active, harm aimed at the caster is **grafted onto someone else**: the first weaker Beyonder within 50 blocks, otherwise one of the caster's Historical Void summons or marionettes.
- **Damage** (2+): redirected for `10,000 × (damage / 5% max health)` spirituality (min 10,000).
- **Ability seals:** redirected for 10,000 spirituality per second of seal (cogitation, resurrection, meditation, reincarnation, Law of Sealing and apotheosis seals are exempt).
- **Luck loss:** redirected for 1,000 spirituality per 50 luck (min 1,000).
- Harmful effects can be redirected as well.
- After a redirect, a 7-second window starts; within the first 2 seconds, repeats of the same harm are redirected for free.
- Sources stronger than the caster (or equal-sequence Door Beyonders) cannot be grafted away.

---

### Miracle Creation
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 7,000 · Seq 1: 8,750 · Seq 0: 20,000
**Cooldown:** 5 seconds
*(Cannot be copied)*

Opens a selection wheel for one of four miracle categories. Costs are shared across all sub-miracles.

**Mode 0 — Structure Summoning** *(requires griefing)*
Choose one structure to summon at the caster's location:
- Village, End City, Pillager Outpost, Desert Temple, Evernight Church

**Mode 1 — Calamity Creation**
Choose one calamity:
- **Meteor** — **Target Range:** 85 blocks. Spawns a meteor. **~45.7 × multiplier damage**, explosion radius 17, knockback 45.
- **Tornados** — Spawns 1 main tornado + 5 additional tornadoes in a ±20 block area. Targeted tornado: **32.5 × multiplier damage**. Others: **~43.3 × multiplier damage**.
- **Volcano** — **Target Range:** 60 blocks. Spawns a volcano entity. **~41 × multiplier damage**.
- **Lightning** — **Target Range:** 70 blocks. Summons giant lightning. **~44.3 × multiplier damage**. 35 branches.

**Mode 2 — Area Manipulation**
Choose one area effect (70-block radius, 15 seconds):
- **Reverse Gravity** — All entities in a **60-block radius** have gravity reversed for **30 seconds** (−2× gravity multiplier).
- **Slow Time** — Creates a Time Change entity at the caster's position with **0.2× time multiplier**, **50-block radius**, for **15 seconds**.
- **Make Ground Hot** — Entities within **70 blocks** on the ground take **~6.9 × multiplier damage every 4 ticks** and are set on fire for 2 seconds. Ground blocks visually blacken. Lasts 15 seconds.
- **Darkness** — Applies **Blindness (Level 6, 10 seconds)** and drains sanity every 4 ticks to all entities within **70 blocks**. Blocks visually darken. Lasts 15 seconds.

**Mode 3 — Teleportation**
Opens a coordinate entry UI; teleports the caster to the specified location.

---

### Historical Void Hiding
**Sequence Requirement:** 3
**Spirituality Cost:** 35 every 5 ticks while active (140/s, toggle)
*(Cannot be copied, replicated, shared, or used in artifacts; not while controlling another body)*

- Moves the caster into the **Historical Void** dimension (at a safe height above the same coordinates), shrouded by the fog of history.
- Deactivating returns the caster to the exact position they left from. Using it while already inside the Historical Void returns them as well.
- Cancels itself if Historical Void Summon Self is active.

---

### Historical Void Summon Self
**Sequence Requirement:** 3
**Spirituality Cost:** 6,000
**Cooldown:** 4 minutes
*(Cannot be copied, replicated, used by NPCs, or used in artifacts)*

- From the Historical Void, summons a **projection of the caster** in the current world (2 blocks ahead) and, 1.75 s later, moves the caster's body into it.
- For **2 minutes** the caster acts in the world; afterwards (or if they would die) they are pulled back into the Historical Void instead — a lethal hit is cancelled with a full heal.
- Cannot be used while inside the Historical Void.

---

### Historical Void Borrowing
**Sequence Requirement:** 3
**Spirituality Cost:** 3,000 per borrow
**Cooldown:** 5 seconds
*(Cannot be copied, replicated, shared, used by NPCs, or used in artifacts)*

Borrows a past state of the caster from the Historical Void. Each borrow lasts **4 min** (Seq 2), **10 min** (Seq 1) or **60 min** (Seq 0); max simultaneous borrows **10 / 20 / 50**. When it expires, the borrowed state is returned.

- **Borrow Health** — full health.
- **Borrow Spirituality** — full spirituality.
- **Borrow Cleansed State** — removes harmful effects, ability seals, Mundane Conceptual Theft's slow and resets sanity to 100%.
- **Borrow Sequence** — take on the sequence of a marked past self (from Historical Void Summoning → Mark Self).
- **Borrow Effects** — re-applies beneficial effects the caster had in the past (capped to the borrow duration).
- **Return All Borrows** — ends every borrow now.

---

### Historical Void Summoning
**Sequence Requirement:** 3
**Spirituality Cost:** 0
**Cooldown:** 1 second
*(Cannot be copied, replicated, shared, used by NPCs, or used in artifacts)*

Six selectable modes. Maximum simultaneous summons and duration scale with sequence:

| Sequence | Max Summon Slots | Summon Duration |
|----------|------------------|-----------------|
| 3        | 3                | 2 minutes       |
| 2        | 9                | 5 minutes       |
| 1        | 27               | 20 minutes      |
| 0        | 100              | 60 minutes      |

**Mode 0 — Summon Item**
- Opens the caster's marked items. Clicking an item creates a temporary copy in the caster's inventory; it disappears after the duration and cannot be thrown. Blocks placed from it are removed at expiry.

**Mode 1 — Summon Entity**
- Opens the menu of **marked entities** and summons a temporary, allied copy 2 blocks ahead.
- Strong summons are costly: a Sequence 2 summon takes **3 slots** and drains **50 spirituality/s**, a Sequence 1 summon **5 slots** and **150/s**. Summon duration shrinks by 10% per sequence above 9 (min 10%).
- Summoning something of the caster's own or a stronger sequence can fail (`30% + 15%` per sequence gap, max 90%).

**Mode 2 — Mark Items** — store items that can be summoned later.
**Mode 3 — Mark Entity** — records the nearest living entity within 10 blocks (full data, stored persistently).
**Mode 4 — Mark Self** — records the caster's current self (used by Summon Entity and Historical Void Borrowing).
**Mode 5 — Return All** — returns every summoned item and entity at once.

---

### Marionette Controlling
**Sequence Requirement:** 5
**Spirituality Cost:** 0
**Cooldown:** 0.5 seconds
*(Cannot be used by NPCs or while controlling another body)*

Four selectable modes (only **Control** below Sequence 4). Requires one or more marionettes.

**Mode 0 — Control**
- Possesses the targeted marionette (range 5, or via a Marionette Controller item) and takes direct control of it. Possession range is limited to 7 blocks (Seq 5+), 75 (Seq 4), 200 (Seq 3), 500 (Seq 2), unlimited at Seq 1–0. Not usable while Discernment is active.

**Mode 1 — Damage Auto-Swap**
- Toggles automatic position-swapping: when the caster would take damage, they swap with a marionette, which takes the hit.

**Mode 2 — Swap**
- Swaps positions with the selected marionette (cross-dimension capable).

**Mode 3 — Add Worm**
- Places one of the caster's **worms** into the selected marionette, or takes it back if it already holds one.

*Hold* to view the selected marionette's name and health. *Shift+Hold* to cycle through marionettes.

---

### Puppeteering
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 1,660 · Seq 4: 2,275 · Seq 3: 2,500 · Seq 2: 3,800 · Seq 1: 7,000 · Seq 0: 17,500 (plus 20 every tick while threading)
**Cooldown:** Seq 5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s
*(Cannot be used by NPCs)*

Three selectable modes:

**Mode 0 — Puppeteer**
- **Range:** 7 blocks (Seq 5+), 75 (Seq 4), 200 (Seq 3), 500 (Seq 2), 2,000 (Seq 1), 5,000 (Seq 0).
- Spins spirit-body threads onto the target for a time based on the sequence gap; when it finishes, the target becomes the caster's **marionette** (or dies if the caster already has the maximum: 3 (Seq 5+), 20 (Seq 4), 50 (Seq 3), 100 (Seq 2), 250 (Seq 1), 500 (Seq 0) marionettes).
- Targets with less than 80% sanity are threaded much faster. Significantly stronger targets cannot be threaded — the caster gets **Losing Control VI for 8 s** instead.
- Effects on the target as threading progresses: Slowness V; from 20% Blindness III and Weakness; from 60% Mining Fatigue III and periodic 2-second ability seals.
- Diviners, stronger targets, and Fool players past 50% progress notice the threads (mobs turn on the caster).
- Threads break if the target loses more than 5% health, the caster drops below 50% of their starting health or 60% sanity, or either dies. Filth Flame Spirit and Steal Connection immunity block threading.
- Marionettes are set to 4% sanity (so they cannot revive).

**Mode 1 — Mass Puppeteering**
- Starts threading every valid target within a quarter of the range at once.

**Mode 2 — Cancel Mass Puppeteering**

---

### Shape Shifting
**Sequence Requirement:** 6
**Spirituality Cost:** 1,000
**Cooldown:** Seq 6: 5 s · Seq 5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s
*(Cannot be copied, replicated, shared, used by NPCs, or used in artifacts)*

Two selectable modes:

**Mode 0 — Change Shape**
- Opens a selection screen showing all memorised entity types.
- Transforms the caster's appearance to match the selected entity.

**Mode 1 — Reset Shape**
- Reverts the caster to their original form.

The current shape is restored when the player logs back in.

---

### Air Bullet
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 390 · Seq 6: 420 · Seq 5: 475 · Seq 4: 800 · Seq 3: 875 · Seq 2: 1,400 · Seq 1: 2,000 · Seq 0: 5,200
**Cooldown:** Seq 7: 3 s · Seq 6–5: 2 s · Seq 4–0: 1 s

- Fires a compressed-air projectile (1.6 blocks/tick, lasts up to 6 s) toward the aimed point.
- **Damage:** **15 × multiplier** wind damage in a 2.5-block radius on hit.
- Bullet size scales with sequence. (The old explosion on block contact was removed.)

---

### Flame Controlling
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 390 · Seq 6: 420 · Seq 5: 475 · Seq 4: 800 · Seq 3: 875 · Seq 2: 1,400 · Seq 1: 2,000 · Seq 0: 5,200
**Cooldown:** Seq 7: 3 s · Seq 6–5: 2 s · Seq 4–0: 1 s

- Fires a flame projectile (1 block/tick) toward the aimed point.
- **Damage:** **6 × multiplier** fire damage in a 2-block radius on hit; sets the target on fire for 5 seconds.
- On block contact: places fire if griefing is enabled.

---

### Flaming Jump
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 290 · Seq 6: 320 · Seq 5: 375 · Seq 4: 700 · Seq 3: 775 · Seq 2: 1,300 · Seq 1: 1,800 · Seq 0: 4,000
**Cooldown:** Seq 7: 3 s · Seq 6–5: 2 s · Seq 4–0: 1 s
*(Cannot be used by NPCs)*

Two selectable modes:

**Mode 0 — Close Flaming Jump**
- Teleports the caster to a **targeted fire** (fire, soul fire, campfire, …) within 50 blocks, or to the nearest fire within 20 blocks.
- Applies Fire Resistance II for 3 seconds and clears burning.
- *Hold* to highlight the targeted fire.

**Mode 1 — Far Flaming Jump** *(Sequence 4+)*
- Opens a menu listing known fires anywhere (tracked fire locations) and jumps to the chosen one.

---

### Damage Transfer
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 120 · Seq 6: 1,365 · Seq 5: 2,200 · Seq 4: 4,550 · Seq 3: 5,800 · Seq 2: 11,600 · Seq 1: 24,000 · Seq 0: 70,000
**Cooldown:** Seq 7: 90 s · Seq 6: 85 s · Seq 5: 80 s · Seq 4: 70 s · Seq 3: 60 s · Seq 2: 50 s · Seq 1: 40 s · Seq 0: 25 s

Two selectable modes:
- **Self** — heals the caster for **half of their missing health**.
- **Others** — heals the targeted entity (within 3 blocks) for half of its missing health.


---

### Paper Equipment
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 390 · Seq 6: 420 · Seq 5: 475 · Seq 4: 800 · Seq 3: 875 · Seq 2: 1,400 · Seq 1: 2,000 · Seq 0: 5,200
**Cooldown:** Seq 7: 3 s · Seq 6–5: 2 s · Seq 4–0: 1 s
*(Cannot be shared or used by NPCs)*

- Consumes one **Paper** from the inventory and folds it into a **Paper Sword**, **Paper Pickaxe**, **Paper Shovel** or **Paper Axe** (four modes).

---

### Paper Figurine Substitute
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 1,300 · Seq 6: 1,400 · Seq 5: 1,660 · Seq 4: 2,275 · Seq 3: 2,500 · Seq 2: 5,000 · Seq 1: 12,000 · Seq 0: 30,000
**Cooldown:** Seq 7–6: 10 s · Seq 5: 9 s · Seq 4–3: 8 s · Seq 2: 4 s · Seq 1: 3 s · Seq 0: 1 s
*(Cannot be copied, replicated, shared, stolen, or used in artifacts)*

- Gives the caster a **Paper Figurine Substitute item**. Max figurines: 5 (Seq 7), 6 (Seq 6), 7 (Seq 5), 10 (Seq 4), 12 (Seq 3), 15 (Seq 2), 17 (Seq 1), 20 (Seq 0).
- When the caster takes damage (except Losing Control damage):
  - The damage is **completely cancelled**.
  - One figurine is **consumed**.
  - The caster is **teleported** up to 7 blocks away randomly.

---

### Underwater Breathing
**Sequence Requirement:** 7
**Spirituality Cost:** 2 every 5 ticks while active (8/s, toggle)
*(Cannot be used by NPCs)*

- Can only be activated while standing in water — deactivates automatically if the caster leaves water.
- Continuously applies **Water Breathing** to the caster while active.
- Emits bubble particles in the direction the caster is looking.

---

## Passive Abilities

---

### Physical Enhancements (Fool)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Fire Resistance |
|---|---|---|---|---|---|---|
| 9 | — | — | +1 | — | — | — |
| 8 | +1 | — | +2 | +3 | — | — |
| 7 | +1 | — | +3 | +3 | — | +1 |
| 6 | +1 | +1 | +3 | +4 | — | +1 |
| 5 | +2 | +2 | +3 | +5 | — | +2 |
| 4 | +1 | +4 | +5 | +12 | +1 | +2 |
| 3 | +2 | +5 | +5 | +13 | +1 | +3 |
| 2 | +3 | +8 | +6 | +21 | +2 | +4 |
| 1 | +3 | +8 | +6 | +26 | +2 | +4 |
| 0 | +4 | +10 | +7 | +36 | +3 | +5 |

---

### Miracle of Resurrection
**Sequence Requirement:** 2

- **Passive:** When the caster would die (and is not controlling another body), if they have resurrection attempts remaining:
  - Death is **cancelled** (blocked by Absolute Death and Solace).
  - Inventory is **dropped** at the death location.
  - Caster is **teleported** to a random surface position up to 50 blocks away in the Overworld.
  - Caster is **fully healed**, all effects and toggles are removed, spirituality and sanity are restored, luck reset to 0 and Twilight aging cleared.
  - Caster is immediately placed into **Historical Void Hiding**.
  - All abilities are **sealed for 10 minutes**.
  - One resurrection attempt is consumed.

---

### Puppeteering Enhancements
**Sequence Requirement:** 4

- **Passive:** Enhances the Puppeteering ability. *(Specific mechanical effects are applied through the broader marionette system.)*

---

### Paper Daggers
**Sequence Requirement:** 8

- **Passive:** When the caster **right-clicks with a Paper item** in their main hand, one sheet of paper is consumed and a **Paper Dagger projectile** is launched.
- **Projectile Speed:** 1.2 blocks/tick; aimed up to the projectile aim distance.
- **Damage:** 3 per dagger.
- Works in creative mode without consuming paper.
### Acrobatics
**Sequence Requirement:** 8

- Jumping while sneaking **doubles** the jump velocity.
- Fall damage is reduced by 2 (falls dealing 2 or less are ignored).
- Immune to knockback from attackers at least one sequence weaker.

---

### Danger Premonition
**Sequence Requirement:** 8

- Shows a warning overlay pointing to a threat within `25 + 3 × (10 − sequence)` blocks: dangerous pathways, killers, stronger Beyonders, or entities looking at you with active abilities, a changed shape or artifacts. Allies, peaceful/hidden, psychologically invisible and highly concealed threats are ignored.

---

