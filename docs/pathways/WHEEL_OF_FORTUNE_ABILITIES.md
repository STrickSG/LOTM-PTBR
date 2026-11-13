# Wheel of Fortune Pathway Abilities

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

## Luck and Unluck

The Wheel of Fortune pathway revolves around the **Luck** and **Unluck** custom effects. Both are persistent status effects with a level (amplifier) that scales their per-tick chance-based behaviors.

### Luck
Luck is a beneficial effect that provides several passive probabilistic bonuses every tick or event. The level (amplifier) determines how strong each chance is, scaling linearly up to an amplifier of 19 (level 20). All chances below use the effect's **amplifier** value (0-indexed, so level 1 = amplifier 0).

| Effect | Formula |
|--------|---------|
| **Dodge incoming damage** | `3.5% × (amplifier + 1)`, max 65% |
| **Critical hit on outgoing damage** (×1.75) | `4% × (amplifier + 1)`, min 5%, max 90% |
| **Enemy trips** — deals `2.5 × (amplifier + 1)` damage to the last entity that hit you (within 6s), with knockback | lerp amplifier 0→19: 0.2%→3.5% per tick |
| **Remove a random harmful effect** (excluding Losing Control and Unluck) | lerp amplifier 0→19: 0.25%→5% per tick |
| **Double mining drops** — duplicates a random drop twice when breaking blocks | `10% + 4.5% × (amplifier + 1)`, max 99% |
| **Bonus item drop when mining** — drops a random valuable item (gold ingots, emeralds, diamonds, nether stars, etc.) | `1% × amplifier + 1%`, max 20% |
| **Hero of the Village** effect (amplifier + 1) | Applied continuously if amplifier > 1 |

### Unluck
Unluck is a harmful effect that triggers various negative events per tick or per action. All chances scale with amplifier (0-indexed).

| Effect | Formula |
|--------|---------|
| **Incoming damage amplified** (×1.5 + 0.25 per amplifier level) | `6% × (amplifier + 1)`, max 85% per hit |
| **Outgoing damage reduced to 40%** (weak hit) | `7% × (amplifier + 1)`, max 90% per hit |
| **Mining drops destroyed** | `3% + 2% × amplifier`, max 40% per block |
| **Tool damaged by 5 × (amplifier + 1)** extra durability on mining | `8% + 4% × amplifier`, max 60% per block |
| **Random harmful effect applied** (Weakness, Hunger, Poison, Wither, Blindness, Slowness, or Mining Fatigue — level 1, 5 seconds) | lerp amplifier 0→19: 0.1%→4% per tick |
| **Trip and take damage** — `10 + 1.875 × amplifier` damage, knockback, 2s cooldown | lerp amplifier 0→19: 0.05%→1.5% per tick |
| **Hostile mob spawned** within 5 blocks (Zombie, Skeleton, Spider, or Creeper), 15s cooldown | lerp amplifier 0→19: 0.05%→0.8% per tick |
| **Random inventory item dropped** | lerp amplifier 0→19: 0.08%→1.2% per tick |
| **Slip** — velocity becomes erratic, 3s cooldown | lerp amplifier 0→19: 0.2%→2.5% per tick |
| **Beyonder multiplier reduced by 40–70%** for 3–6s, 8s cooldown (scales with amplifier) | lerp amplifier 0→19: 0.08%→1% per tick |
| **Beyonder abilities disabled** for 2–5s, 15s cooldown (scales with amplifier) | lerp amplifier 0→19: 0.03%→0.5% per tick |
| **Bad Omen** effect (amplifier − 1, capped at 5) | Applied continuously if amplifier > 1 |

---

## Active Abilities

---

### Cycle of Fate
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 17,500 · Seq 0: 35,000
**Cooldown:** 1 second
*(Cannot be copied, replicated, stolen; cannot be used by NPCs)*

Two selectable modes:

**Mode 0 — Create Cycle**
- Spawns a **Cycle of Fate entity** at the caster's position.
- On creation, records a **40-block radius sphere** of the world: all blocks, block entities, and all living entities within range (positions, health, potion effects, inventories).
- Entities inside the cycle cannot leave its boundary — if they reach the edge they are pushed back.
- The cycle persists as long as the caster is alive, in the same dimension, and within **100 blocks** of it.
- Only one cycle can exist per caster. Two cycles cannot overlap.

**Mode 1 — Trigger Cycle**
- Restores the recorded world state:
  - All blocks and block entities in the 40-block radius are reset to their recorded state.
  - All tracked entities are restored to their recorded position, health, effects, and inventory.
  - Entities that were not present when the recording was made (newly spawned) are removed.
  - All active Marionette Controlling possessions within the area are cancelled.
- The cycle entity is consumed on trigger.

---

### Disorder Authority
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 2,000 · Seq 2: 2,800 · Seq 1: 4,000 · Seq 0: 6,000
**Cooldown:** Seq 3: 14 s · Seq 2: 12 s · Seq 1: 10 s · Seq 0: 8 s
*(Cannot be shared)*

- Marks the targeted entity (24 blocks) as a **carrier of disorder** for **2 hours**: every 2 s (max once per 15 s per person) a random calamity (tornado, earthquake or meteor, power 14) strikes the carrier, and also its allies, the caster, and whoever it fights or who interacts with it within 16 blocks.
- For the first **10 minutes** the target is also **disordered**: every 15 s their view is thrown to a random direction, and each ability they use has a **20% chance** to fail (also turning their head away).

---

### Disorder Fate
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 1,800 · Seq 2: 2,600 · Seq 1: 3,600 · Seq 0: 5,500
**Cooldown:** Seq 3: 14 s · Seq 2: 12 s · Seq 1: 10 s · Seq 0: 8 s
*(Cannot be shared)*

- Weakens the targeted entity's fate (24 blocks) for **10 minutes**: its resistance against fate attacks (explosions, meteors, unluck, chaos, curse, imagination, …) is reduced by 75%, and Error fate abilities (Tamper Fate, Fate Siphoning) fail far less often against it.

---

### Shatter Fate
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 2,400 · Seq 2: 3,200 · Seq 1: 4,500 · Seq 0: 7,000
**Cooldown:** Seq 3: 16 s · Seq 2: 12 s · Seq 1: 10 s · Seq 0: 8 s
*(Cannot be shared)*

- Shatters every **prophecy** carried by the targeted player (24 blocks): all are removed and each one immediately becomes a random calamity (meteor, tornado, earthquake or plague) on them. Fails against holders of Disorder Authority (passive).

---

### Fate Keeper
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 100 · Seq 2: 200 · Seq 1: 300 · Seq 0: 400
**Cooldown:** 1 second
*(Cannot be shared)*

- Opens a list of the prophecies placed on the caster (trigger, action, author) where each can be removed, held back for 10 minutes, or released.
- Holders are notified whenever their fate is tampered with, siphoned, shattered or a prophecy fires.

---

### Prophecy
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 7,000 · Seq 1: 8,750 · Seq 0: 20,000
**Cooldown:** Seq 2: 4 s · Seq 1: 3 s · Seq 0: 2 s
*(Cannot be copied or replicated)*

Three selectable modes. All outcomes are **randomly chosen** each cast.

**Mode 0 — Manifest Disaster** (1 of 4 random outcomes)
- **Meteor** — **Target Range:** 85 blocks. **~45.7 × multiplier damage**, explosion radius 20, knockback 34.
- **Lightning** — **Target Range:** 70 blocks. Giant lightning strike with 35 branches. **~44.3 × multiplier damage**.
- **Tornados** — 1 main + 5 additional tornados in a ±20 block area. Targeted: **32.5 × multiplier**. Others: **~43.3 × multiplier**.
- **Tsunami** — **Target Range:** 40 blocks. **~43.3 × multiplier damage**.

**Mode 1 — Manifest Fortune** (1 of 2 random outcomes)
- Rains **50 random valuable items** in a 12-block area around the caster (emeralds, diamonds, gold, iron blocks, ancient debris, ender pearls, etc.).
- Or: applies **Luck (Level 27, 20 seconds)** to the caster.

**Mode 2 — Manifest Misfortune for Enemy** *(Target Range: 40 blocks)*
(1 of 3 random outcomes)
- Applies **Weakness V, Blindness V, Nausea V, Slowness V, Wither VII, Poison VII, Hunger VII**, and a **0.6× damage modifier** for **40 seconds**.
- Or: applies **Unluck (Level 21, 40 seconds)** to the target.
- Or: teleports the target to a random position up to 30 blocks away horizontally and up to 60 blocks upward.

---

### Words of Misfortune
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 7,000 · Seq 1: 10,000 · Seq 0: 20,000
**Cooldown:** 4 seconds
*(Cannot be copied; cannot be used by NPCs)*

- Spawns a **Misfortune Words entity** at 1 block above the caster's position.
- The entity applies **Unluck (Level 13, 5 minutes)** to all enemies that come near it.
- Accumulates an "affected count" (+10 per player, +1 per mob) and **self-destructs** when the total reaches **30**.
- Immune to Wheel of Fortune Beyonders of Sequence 2 or stronger.
- Casting again within 15 blocks removes the existing entity.

---

### Spiritual Baptism
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 1,750 · Seq 2: 2,300 · Seq 1: 3,500 · Seq 0: 7,000
**Cooldown:** 5 seconds
*(Cannot be copied or replicated; registers as a cleansing interaction)*

Two selectable modes:

**Mode 0 — On Self**
- Applies the baptism to the caster.

**Mode 1 — On Target**
- **Range:** 20 blocks (allies only; falls back to self if no ally found)
- Applies the baptism to the target.

**Baptism Effect:**
- Instantly heals a large amount of health (Instant Health Level 41).
- Removes all **harmful potion effects**.
- Extinguishes fire.
- Restores food to **20 (full)** and saturation to **20** (for players).
- Restores **15% sanity**.

---

### Blessing
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 2,275 · Seq 3: 2,350 · Seq 2: 3,500 · Seq 1: 5,000 · Seq 0: 8,500
**Cooldown:** Seq 4: 4 s · Seq 3–2: 3 s · Seq 1–0: 2 s
*(Cannot be shared or used by NPCs)*

Five selectable modes (target: looked-at ally or the caster):

**Mode 0 — Share Luck** — gives part of the caster's luck to the target.
**Mode 1 — Group Blessing** — shares luck with all allies nearby.
**Mode 2 — Lift Misfortune** — removes negative luck / misfortune from the target.
**Mode 3 — Fixed Blessing** — grants a fixed amount of luck (350 at Seq 4, 500, 750, 1,000, up to 1,500 at Seq 0).
**Mode 4 — Fortunate Event** — requires full luck (spends part of it at higher sequences); opens a menu to prepare and apply **fortunate events** to the target: pounds, valuables, a Beyonder characteristic, a recipe, a supplementary ingredient or meeting a Beyonder — of a chosen sequence range depending on the caster's sequence. Prepared events can strike together or one at a time.

---

### Misfortune Field
**Sequence Requirement:** 4
**Spirituality Cost:** 150 every 20 ticks while active (150/s, toggle)
**Cooldown:** 30 seconds
*(Cannot be copied)*

- **Radius:** 20 blocks
- **Duration:** 20 seconds
- **Effect Interval:** Every 2 ticks
- Applies **Unluck** to all nearby entities each interval. Unluck level scales with caster's multiplier: `round(multiplier × 3)`.

---

### Luck Perception
**Sequence Requirement:** 8
**Spirituality Cost:** None (free toggle)
**Cooldown:** 0 seconds (toggle)
*(Cannot be copied; cannot be used by NPCs; cannot be shared)*

- While active, displays the **Luck value** of the looked-at entity (within **20 blocks**) in the action bar every 10 ticks.
- If no entity is looked at, shows the caster's own Luck value instead.
- Blocked if the target is a Wheel of Fortune Beyonder of lower sequence than the caster, or significantly stronger.

---

### Lucky Sense
**Sequence Requirement:** 7
**Spirituality Cost:** None (free toggle)
*(Cannot be used by NPCs)*

- Every minute, senses lucky/unlucky things nearby and highlights them within `24 + 8 × (7 − sequence)` blocks.

---

### Passive Luck (menu)
**Sequence Requirement:** 5
**Spirituality Cost:** None

- Opens the Passive Luck settings: toggle luck dodging and disasters, pick the fortune behaviour, turn luck off and order dodges.

---

### Luck Release
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 2,200 · Seq 4: 4,550 · Seq 3: 5,800 · Seq 2: 11,600 · Seq 1: 24,000 · Seq 0: 70,000
**Cooldown:** 2 minutes
*(Cannot be replicated or used in artifacts)*

- Consumes all accumulated luck (from the Luck Accumulation passive) and converts it to a powerful **Luck** effect on the caster.
- Additional luck level gained scales with accumulated ticks: **1 level per 2 minutes of accumulation**, capped at **+8 levels**.
- The Luck effect's duration scales with the final level: `20 × 35 × (level / 2)` ticks.
- Stacks on top of any existing Luck the caster already has.

---

### Misfortune Gifting
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 1,000 · Seq 4: 1,500 · Seq 3: 1,750 · Seq 2: 2,200 · Seq 1: 3,500 · Seq 0: 8,400
**Cooldown:** 5 seconds

Two selectable modes:

**Mode 0 — Prepare** — opens a menu to queue **misfortunes** for the targeted entity: Deceit, Strong Lightning, Disorder, Prohibition, Exile, Purification, Frenzy, Ability Theft (the matching ability effect strikes them), plus a plain Unluck gift (Nausea II, Weakness II, Slowness II for 10 s). Queued misfortunes strike one at a time or together.
**Mode 1 — Apply** — gifts the prepared misfortunes to the target (reach 200 at Seq 5 up to 1,700 blocks at Seq 0).

---

### Calamity Attraction
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6–5: 2,000 · Seq 4–3: 2,500 · Seq 2: 3,500 · Seq 1: 4,700 · Seq 0: 10,000
**Cooldown:** Seq 6: 10 s · Seq 5: 9 s · Seq 4: 8 s · Seq 3: 7 s · Seq 2: 6 s · Seq 1: 5 s · Seq 0: 4 s

Three selectable modes:

**Mode 0 — Calamity** — after a short delay, draws a random calamity (tornado, earthquake or meteor) onto the looked-at target or point; damage scales with sequence (`36 + 18 × (6 − sequence)`). With **Foresight** the caster is guaranteed to dodge it.
**Mode 1 — Unluck (Self)** — reverses the caster's luck into unluck.
**Mode 2 — Attraction** — toggles the passive calamity attraction on or off.

---

### Psyche Storm
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 1,000 · Seq 5: 1,100 · Seq 4: 1,700 · Seq 3: 1,750 · Seq 2: 2,500 · Seq 1: 4,100 · Seq 0: 11,000
**Cooldown:** 20 seconds

- **Radius:** 10 blocks (Seq 6), 18 (Seq 5), 28 (Seq 4 and below), × multiplier.
- Deals **4 × multiplier** spiritual damage to everyone in range (above Sequence 4), with stronger mental effects at Sequence 4 and below.

---

## Passive Abilities

---

### Physical Enhancements (Wheel of Fortune)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Fire Resistance |
|---|---|---|---|---|---|---|
| 9 | — | — | +1 | — | — | — |
| 8 | +1 | — | +2 | +5 | — | — |
| 7 | +2 | — | +2 | +6 | — | — |
| 6 | +2 | +1 | +2 | +7 | — | +1 |
| 5 | +2 | +2 | +2 | +9 | — | +2 |
| 4 | +3 | +7 | +4 | +16 | +1 | +2 |
| 3 | +3 | +8 | +4 | +17 | +1 | +3 |
| 2 | +4 | +11 | +5 | +25 | +2 | +3 |
| 1 | +4 | +12 | +5 | +30 | +2 | +4 |
| 0 | +6 | +15 | +6 | +45 | +3 | +6 |

---

### Luck Accumulation
**Sequence Requirement:** 5

- **Passive:** Continuously accumulates **luck** over time at **5 ticks per server tick** (5× real-time rate).
- Accumulated ticks are consumed by **Luck Release** to determine the bonus Luck level.

---

### Passive Luck
**Sequence Requirement:** 7

- **Passive:** Continuously applies a **Luck** effect to the caster. Level scales with sequence:

| Sequence | Luck Level |
|----------|-----------|
| 9–8      | —         |
| 7        | +3        |
| 6        | +5        |
| 5        | +6        |
| 4        | +10       |
| 3        | +13       |
| 2        | +17       |
| 1        | +20       |

---

### Passive Calamity Attraction
**Sequence Requirement:** 6

- **Passive:** Every **20–90 seconds**, a random calamity automatically spawns near the caster (within 6 blocks):
  - **Tornado** — damage **16 × multiplier**.
  - **Earthquake** — **~9.5 × multiplier damage** for 15 seconds, radius 34.
  - **Meteor** — damage **15 × multiplier**, explosion radius 7.
- When a calamity is **12 seconds** away from spawning, a warning is shown in the action bar.
### Passive Perception
**Sequence Requirement:** 9

- Warns of the nearest threat (constantly at Sequence 2 and below) and senses the Sefirah Castle. Grants a dodge chance from 5% (Seq 9) up to 32.5% (Seq 0).

---

### Mental Enhancements
**Sequence Requirement:** 8

- +5% movement speed; sanity loss is reduced (÷1.05).

---

### Foresight
**Sequence Requirement:** 5

- When hit, foresees a nearby safe spot for 30 s; guarantees dodging the caster's own Calamity Attraction; +8 divination power.

---

### Mercury Body
**Sequence Requirement:** 4

- +`6 + (4 − sequence)` divination power.

---

### Absolute Perception
**Sequence Requirement:** 4

- Reveals entities within `32 + 8 × (4 − sequence)` blocks (and whatever the caster looks at), warns of angels and approaching players, and shuts the vision of hostile watchers.

---

### Disorder Authority (Passive)
**Sequence Requirement:** 3

- Immune to Shatter Fate and skipped by area-of-effect fate abilities.

---

