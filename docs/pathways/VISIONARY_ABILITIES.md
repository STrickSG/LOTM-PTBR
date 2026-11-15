# Visionary Pathway Abilities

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

## Sealed Mind World

While **Mind World Authority → Seal Mind World** is active, most Visionary mind abilities fail for Visionaries of Sequence 1 or weaker (and for non-Visionary users of them at Sequence 3 or weaker). Many Visionary abilities can also be **reflected** by an invisible, stronger Visionary target.

---

## Active Abilities

---

### Envision Position
**Sequence Requirement:** 0
**Spirituality Cost:** 4,000
**Cooldown:** 0.5 seconds
*(Cannot be copied, replicated, used by NPCs, or used in artifacts)*

Two selectable modes. Teleport range scales with sequence: `2^(9−seq)` blocks (e.g. Seq 9 = 1 block, Seq 0 = 512 blocks).

**Mode 0 — On Sight**
- Teleports the caster to the targeted block within range (line-of-sight targeting).

**Mode 1 — Coordinates**
- Opens a coordinate entry UI; teleports the caster to the specified location.

---

### Mind World Authority
**Sequence Requirement:** 0
**Spirituality Cost:** 1,000
**Cooldown:** 2 seconds
*(Cannot be copied, replicated, shared, stolen, used by NPCs, or used in artifacts)*

Three selectable modes:

**Mode 0 — Envisioning**
- Toggles **Mind World Envisioning** (1 spirituality every 5 ticks): creative-style flight and instant building; left-clicking breaks blocks instantly. Outside the Dream Maze it drains a lot of sanity while active.

**Mode 1 — Seal Mind World**
- Toggles a **global seal of the Mind World**. While sealed, Visionary abilities (Story Writing, Psychological Cue, Discernment, Manipulation, Mental Plague, Virtual Persona, Dream Traversal, Battle Hypnosis, Pure Idealism, …) cannot be used by Visionaries of Sequence 1 or weaker (non-Visionaries count as 2 sequences weaker). All Visionaries are notified.

**Mode 2 — Split Characteristics**
- Targeting a Visionary **Sequence 2** player with full digestion (or one of the caster's own avatars at Seq 2) promotes them to **Sequence 1** (limited by the `SEQ_1_AMOUNT` game rule). Using it again on a granted target revokes it and kills them. Without a target, lists the granted players/avatars.

---

### Story Writing
**Sequence Requirement:** 1
**Spirituality Cost:** 50 every 5 ticks while active (200/s, toggle)
*(Cannot be copied, replicated, shared, stolen, used by NPCs, or used in artifacts)*

- Works like **Psychological Cue** (see below): while active, the caster's chat messages are intercepted and parsed as **prophecies**, but **without any range limit** and even against **offline** players.
- Non-Visionary users write as if one sequence weaker. Sneak-cast to open the explanation screen / cancel.
- Cannot be active together with Psychological Cue; blocked by a sealed Mind World. Invisible Visionaries can reflect it.
- The former Write Player / Target / Disaster / Assault / Guidance modes were removed.

---

### Disaster Fantasia
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 7,500 · Seq 0: 18,000
**Cooldown:** Seq 1: 30 s · Seq 0: 24 s

Two selectable modes. **Target range:** 150 blocks.

**Mode 0 — Earthquake**
- Spawns an earthquake calamity at the target location.

**Mode 1 — Meteor Shower**
- Spawns **7 meteors** scattered within a **50 block radius** of the target location.

---

### Discernment
**Sequence Requirement:** 2
**Spirituality Cost:** 10 every 5 ticks while active (40/s, toggle)

- While active, shows the pathway and sequence of the entity the caster looks at (range 100 / 400 / 1,000 blocks at Seq 2 / 1 / 0), and reveals ability use within 500 / 2,000 / 10,000 blocks.
- While discerning, Pure Idealism, Manipulation and similar abilities can target through psychological invisibility.
- Stronger invisible Visionaries stay hidden; cancelled by a sealed Mind World.

---

### Dream Maze
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 2,500 · Seq 1: 4,000 · Seq 0: 10,000
**Cooldown:** Seq 2: 4 s · Seq 1: 3 s · Seq 0: 2 s
*(Cannot be copied or used by NPCs)*

Two selectable modes.

**Mode 0 — Self**
- Sends the caster into their own Dream Maze dimension.
- If already inside, ejects them back.

**Mode 1 — Others**
- Sends all **sleeping** entities within **25 blocks** into the caster's Dream Maze.
- Cannot be used from inside the maze.
- Targets find an exit by interacting with **oak doors** inside the maze.

---

### Dream Weave
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 1,600 · Seq 2: 2,000 · Seq 1: 3,000 · Seq 0: 7,500
**Cooldown:** Seq 3: 10 s · Seq 2: 6 s · Seq 1: 4 s · Seq 0: 2 s

Two selectable modes. **Target range:** 20 blocks.

**Mode 0 — Strong**
- Spawns **1 BeyonderNPC** at the target's position, **1 sequence below the caster**.
- The NPC is passive until the target attacks it, at which point it turns hostile.
- Lasts **10 seconds**, then discards.

**Mode 1 — Weak**
- Spawns **3 BeyonderNPCs** arranged in a triangle around the target, **3 sequences below the caster**.
- Same passive-until-attacked behavior.
- Lasts **5 seconds**, then discards.

---

### Mental Plague
**Sequence Requirement:** 4
**Spirituality Cost:** 600
**Cooldown:** Seq 4: 10 s · Seq 3: 7 s · Seq 2: 5 s · Seq 1–0: 3 s

Four selectable modes:

**Mode 0 — Place** — plants a dormant mental plague in the targeted entity; it grows in stages over time.
**Mode 1 — Activate (Sight)** — activates the plague in the looked-at infected target.
**Mode 2 — Activate (AoE)** — activates all of the caster's plagues nearby.
**Mode 3 — List** — lists infected entities.

**Activation:** for `5 × stage` seconds the victim gets Slowness, Darkness, Blindness, Mining Fatigue (XI) and Weakness IV, and is held in place.

---

### Manipulation
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 260 · Seq 3: 280 · Seq 2: 470 · Seq 1: 800 · Seq 0: 1,200
**Cooldown:** Seq 4: 5 s · Seq 3: 3 s · Seq 2: 2 s · Seq 1–0: 1 s

Three selectable modes:

**Mode 0 — Select Target** — marks the looked-at entity as the manipulation target (use again on it to clear).

**Mode 1 — Group Incite**
- Turns everyone within **80 blocks** against the selected (or looked-at) target: mobs target it; Beyonder players of equal or weaker sequence are forced to cast random own abilities every 3 seconds for 7 seconds.

**Mode 2 — Move** — psychologically moves the selected target (range 25 / 50 / 75 / 100 / 125 blocks at Seq 4 → 0).

(The old Control mode is disabled.)

---

### Virtual Persona
**Sequence Requirement:** 4
**Spirituality Cost:** 500
**Cooldown:** Seq 4: 3 s · Seq 3: 2 s · Seq 2: 1 s · Seq 1–0: 0 s

Five selectable modes (Create Avatar only at Sequence 3 or lower):

**Mode 0 — Self** — creates a new virtual persona (limited slots per sequence). Personas absorb incoming **mind-based damage**.
**Mode 1 — Move** — moves a persona onto the looked-at entity.
**Mode 2 — Check** — shows the personas affecting the looked-at entity.
**Mode 3 — Clear All** — removes all personas.
**Mode 4 — Create Avatar** — spawns a Visionary avatar of the caster.

Prophecies (Psychological Cue) ignore range against targets carrying the caster's persona.

---

### Dream Traversal
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 380 · Seq 4: 550 · Seq 3: 625 · Seq 2: 1,000 · Seq 1: 1,300 · Seq 0: 3,000
**Cooldown:** Seq 5: 4 s · Seq 4: 3 s · Seq 3: 2 s · Seq 2–0: 1 s

Two selectable modes (Hide is disabled):

**Mode 0 — Jump** — travels through dreams to the looked-at entity (teleport to it).
**Mode 1 — Jump in Range** — choose a sleeping target within 250 (Seq 5), 500, 1,000, 7,500, 15,000 or 200,000 blocks (Seq 0) and appear next to them.

Above Sequence 3 the target must be asleep.

---

### Nightmare Spectator
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 250 · Seq 4: 350 · Seq 3: 500 · Seq 2: 1,000 · Seq 1: 3,000 · Seq 0: 5,000
**Cooldown:** Seq 5: 10 s · Seq 4: 8 s · Seq 3: 7 s · Seq 2: 5 s · Seq 1–0: 3 s
*(Cannot be copied)*

- **Target range:** 200 blocks. Target must be **asleep**.
- **Damage:** **~`DamageLookup(5, 1.1)`** × multiplier per hit (~18–20 damage at sequence 5).
- Applies **Losing Control** effect (level 1, 4 seconds).
- Decreases target sanity by **~8.25% × (multiplier/2)**.

---

### Sleep Inducement
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 100 · Seq 4: 200 · Seq 3: 400 · Seq 2: 600 · Seq 1: 800 · Seq 0: 1,000
**Cooldown:** Seq 5–4: 2 s · Seq 3–0: 1 s
*(Cannot be copied)*

- **Target range:** 80 blocks.
- Only works if the caster's sequence is **weaker** than the target's (higher number).
- Applies **Asleep** status (level 1, 12 seconds).
- Animates particle lines from caster to target.

**Asleep Status:**
- Zeroes the target's velocity every tick — complete inability to move.
- Applies a **blurred screen** effect for the sleeping player (client-side).
- Jumping is cancelled while asleep.
- **Breaks immediately** if the sleeping entity takes any damage.

---

### Battle Hypnosis
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 250 · Seq 5–3: 300 · Seq 2: 400 · Seq 1: 500 · Seq 0: 550
**Cooldown:** Seq 6–5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s

Two selectable modes (AoE from Sequence 4):

**Mode 0 — Single** / **Mode 1 — AoE** — inflicts a random hypnosis on the target(s):
- **Freeze:** Slowness XI and held in place for 2 s.
- **Weaken:** Weakness VI and stumbling for 8 s.
- **Stop Beyonder Powers:** seals abilities (falls back to Freeze/Weaken against non-Beyonders).
- **Confuse:** the target turns on its allies.

Invisible Visionaries can reflect it; triggers Mind Rotter on the target.

---

### Dragon Scales
**Sequence Requirement:** 6
**Spirituality Cost:** 3 every 5 ticks while active (12/s, toggle)
*(Cannot be copied, replicated, used in artifacts, or stolen)*

- Passively applies **Resistance (Level 1)** every tick while active.

---

### Psychological Invisibility
**Sequence Requirement:** 6
**Spirituality Cost:** 6 every 5 ticks while active (24/s, toggle)
*(Cannot be copied, replicated, shared, stolen, or used in artifacts)*

- Makes the caster **invisible** and prevents mobs from targeting them while active.
- Applies **Invisibility** (level 51) continuously while active; ends under a sealed Mind World.

---

### Awe
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 100 · Seq 6: 150 · Seq 5: 200 · Seq 4: 280 · Seq 3: 360 · Seq 2: 750 · Seq 1: 1,000 · Seq 0: 2,500
**Cooldown:** Seq 7: 10 s · Seq 6–5: 9 s · Seq 4: 8 s · Seq 3: 7 s · Seq 2: 5 s · Seq 1: 3 s · Seq 0: 1 s

- **Radius:** `10 × multiplier` blocks (~11 at Seq 7, ~14 at Seq 6, ~18 at Seq 4, ~42.5 at Seq 0).
- Cannot affect lower-sequence Visionaries.
- **Damage:** **~`DamageLookup(7, 0.675)`** × multiplier per hit.
- Applies **Slowness (Level 11)** and **Weakness (Level 6)** for **10 seconds** to all nearby enemies.
- Applies a **0.625× damage multiplier** debuff to Beyonder targets for **10 seconds**.
- Continuously moves affected entities in random directions every 8 ticks for 10 seconds.
- Cancelled early by a **morale_boost** interaction on the target.

---

### Frenzy
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 100 · Seq 6: 150 · Seq 5: 200 · Seq 4: 280 · Seq 3: 360 · Seq 2: 750 · Seq 1: 1,000 · Seq 0: 2,500
**Cooldown:** Seq 7: 6 s · Seq 6–5: 5 s · Seq 4: 4 s · Seq 3–2: 3 s · Seq 1: 2 s · Seq 0: 1 s

- **Target range:** 20 blocks.
- Cannot affect lower-sequence Visionaries. Does not apply Losing Control to targets stronger than the caster.
- **Damage:** **~`DamageLookup(7, 0.85)`** × multiplier per hit.
- Applies **Losing Control (8 seconds)** with amplifier scaling by relative sequence:
  - Significantly weaker target: level 6
  - Equal or weaker target (same tier): level 2
  - Target stronger than caster (weaker sequence): level 3–4 (random)
- Decreases target sanity by **6.5% × multiplier** (further scaled by sequence difference).

---

### Placate
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 100 · Seq 6: 134 · Seq 5: 160 · Seq 4: 260 · Seq 3: 280 · Seq 2: 470 · Seq 1: 800 · Seq 0: 1,200
**Cooldown:** 5 seconds
*(Cannot be copied or replicated; registers as a morale_boost interaction)*

Four selectable modes. Sanity restored scales with the caster's sequence:

| Caster Seq | Sanity Restored |
|---|---|
| 7 | 15% |
| 6–5 | 17% |
| 4 | 20% |
| 3 | 22% |
| 2 | 25% |
| 1 | 27% |
| 0 | 35% |

**Mode 0 — Self**
- Restores sanity (see table) to the caster.
- Removes **Losing Control** and **Mental Plague** from the caster.

**Mode 1 — Others**
- **Radius:** 18 blocks (allies only).
- Restores sanity and removes **Losing Control** and **Mental Plague** from all nearby allies.

**Mode 2 — Check Cue**
- **Range:** 40 blocks (targets a looked-at player; falls back to self).
- Detects **Prophecies** planted on the target that the caster has sufficient sequence to perceive.
- Displays the trigger type, action type, and caster of each detected prophecy.

**Mode 3 — Remove Cue**
- **Range:** 40 blocks (targets a looked-at player; falls back to self).
- Removes detectable Prophecies from the target. Number removed scales with sequence:

| Caster Seq | Prophecies Removed |
|---|---|
| 7 | 1 |
| 6 | 2 |
| 5 | 3 |
| 4–3 | 10 |
| 2 | 20 |
| 1 | 30 |
| 0 | 60 |

---

### Psychological Cue
**Sequence Requirement:** 7
**Spirituality Cost:** 3.5 every 5 ticks while active (14/s, toggle)
*(Cannot be copied, replicated, stolen)*

- While active, the next chat message the caster sends is **intercepted** (not broadcast) and parsed as a **prophecy trigger statement**.
- If the message matches a valid trigger pattern and the target is within range, it plants a **Prophecy** on the target player.
- Range scales with sequence: Seq 7 = 10 blocks, Seq 6 = 20, Seq 5 = 30, Seq 4 = 50, Seq 3 = 75, Seq 2 = 125, Seq 1 = 200, Seq 0 = 300 blocks.
- If the target is significantly stronger, the cast fails and applies **Losing Control (Level 4, 25 seconds)** to the caster.
- Cannot be activated if a Story Writing target is already selected.
- Cannot target a Visionary of lower sequence than the caster.

**Prophecy System:**

A Prophecy is a persistent conditional effect planted on a target player. It consists of a **trigger** (a condition checked every tick) paired with an **action** (executed when the trigger fires). The prophecy is written as a natural-language chat message in the format:

`[PlayerName] [trigger keyword] [trigger args] then/and [action keyword] [action args]`

The number of simultaneous prophecies the caster can maintain scales with sequence:

| Caster Sequence | Max Active Prophecies |
|---|---|
| 7 | 5 |
| 6–5 | 10 |
| 4–3 | 15 |
| 2 | 25 |
| 1 | 40 |
| 0 | 80 |

**Triggers** (the condition that causes the action to fire):

| Keyword | Required Seq | Condition |
|---------|-------------|-----------|
| `instant` | 4 | Fires immediately when planted |
| `health [op] [value]` | 4 | Target's health crosses a threshold (operators: `<`, `<=`, `=`, `>=`, `>`) |
| `sanity [op] [value]` | 4 | Target's sanity crosses a threshold |
| `player [names...]` | 6 | Target enters a certain proximity to a named player |
| `on [x y z] [range]` | 7 | Target enters a position within `range` blocks |
| `has [item]` | 7 | Target picks up a specific item |
| `sealed` | 1 | Target is currently sealed (by Sealing Authority) |

**Actions** (what happens when the trigger fires):

| Keyword | Required Seq | Effect | Notes |
|---------|-------------|--------|-------|
| `teleport [x] [y] [z]` | 0 | Teleports the target to the given coordinates. Optionally prefix with a dimension id (e.g. `minecraft:the_nether [x] [y] [z]`). Position is clamped to the world border. | Players only. |
| `health [value]` | 0 | Sets the target's health to the given value. Cannot go below **30% of max health** (`min = maxHealth × 0.3`). Cannot exceed max health. | Accepts integers or decimals. |
| `sanity [value]` | 0 | Sets the target's sanity to the given value (0.0–1.0). Cannot be set below **0.4** (40%). If an integer ≤0 is given, sets to 0.4; if >0, sets to 1.0. | Decimal values are clamped to [0.4, 1.0]. |
| `weather [clear/rain/thunder]` | 0 | Sets the weather for **10 minutes**. | Affects the entire world. |
| `time [day/noon/sunset/night/midnight/sunrise/stop]` | 0 | Sets the world time to a preset (`day`=1000, `noon`=6000, `sunset`=12000, `night`=13000, `midnight`=18000, `sunrise`=23000). `stop` creates a **near-frozen time field** (0.001× speed) in a `50 × multiplier` block radius for **15 seconds**. | `stop` is local; all others affect the entire world. |
| `spawn [entity_id]` | 0 | Spawns any entity by its registry ID (e.g. `minecraft:zombie`) at the target's position. | Uses the standard entity registry — any valid entity ID works. |
| `calamity [meteor/tornado/earthquake/plague]` | 1 | Spawns a calamity centered on the target. **Meteor**: 25 meteors scattered within 50 blocks over ~5 seconds. **Tornado**: 1 large + 30 additional tornados within ±60 blocks. **Earthquake**: Seq 4-scale earthquake for 15 seconds, radius 65. **Plague**: 80-second plague aura (45 × multiplier block radius), applying Wither IV, Blindness V, Slowness III every second and dealing damage — reduced 60% if a blooming interaction is nearby, cancelled by purification/cleansing. | Plague also damages the caster. |
| `digest [value]` | 1 | Adjusts the target's digestion progress. Integer ≤0 drains fully; integer >0 fills fully. Decimal sets to that exact value (0.0–1.0). | Players only. |
| `seal` | 1 | Disables all of the target's Beyonder abilities for **30 seconds**. | |
| `unseal` | 1 | Re-enables all of the target's Beyonder abilities immediately. | |
| `say [message]` | 4 | Forces the target to broadcast a chat message as if they typed it. The message passes through normal chat event handling (can be intercepted by other effects). | Players only. |
| `stun` | 4 | Freezes the target in place for **10 seconds** (velocity zeroed and position locked every tick). | |
| `confusion` | 4 | Causes the target to **ignore allies** for **30 seconds** — their abilities treat allies as enemies. | |
| `skill [ability_id]` | 4 | Forces the target to use the specified ability by ID. | The ability must allow NPC use. |
| `drop [item_id / all]` | 7 | Forces the target to drop a specific item from their inventory (matched by item ID and components). Use `drop all` to drop the entire inventory. | Players only. |

---

### Telepathy
**Sequence Requirement:** 8
**Spirituality Cost:** 1 every 5 ticks while active (4/s, toggle)

*(Cannot be copied, replicated, shared, stolen, used by NPCs, or used in artifacts)*

- **Range:** standard ability range. Does not work on significantly stronger targets or invisible stronger Visionaries; triggers Mind Rotter.
- Displays the **name** and **sanity percentage** (color-coded) of the looked-at entity in the action bar, updated every 10 ticks.

---

### Spectating
**Sequence Requirement:** 9
**Spirituality Cost:** 0.125 every 5 ticks while active (0.5/s, toggle)
*(Cannot be used by NPCs, copied, or replicated)*

- **Range:** standard ability range. Fails on significantly stronger targets and on Fool Beyonders at least one sequence stronger.
- Grants **Night Vision** while active.
- Sends the looked-at entity's ID to the client for visual spectating effects.

---

## Passive Abilities

---

### Meta Awareness
**Sequence Requirement:** 1

- **Passive:** When any player says the caster's **username (or a non-trivial part of it, ignoring common words) or honorific name** in chat (at most every 10 s per speaker), the caster receives an automatic prayer notification showing the speaker's name, pathway, sequence, and coordinates (with a 5-second cooldown).
- Also triggers when another player successfully **divines** the caster.
- The caster can respond via the Honorific Names menu.

---

### Pure Idealism
**Sequence Requirement:** 2

- **Passive:** Provides a **sanity-scaling damage multiplier** bonus. The bonus scales linearly with current sanity (0% sanity = ×1.0 multiplier, 100% sanity = full bonus).
- Multiplier per sequence:
  - Sequence 2: up to **+5%** (×1.05 at full sanity)
  - Sequence 1: up to **+15%** (×1.15 at full sanity)
  - Sequence 0: up to **+25%** (×1.25 at full sanity)

---

### Pure Idealism (Active)
**Sequence Requirement:** 2
**Spirituality Cost:** 350
**Cooldown:** Seq 2: 5 s · Seq 1: 4 s · Seq 0: 2 s
*(Cannot be copied, replicated, shared, stolen, used by NPCs, or used in artifacts; Visionaries only)*

**Mode 0 — Gather Role** — study a non-Visionary Beyonder (chance `1 / (10 − sequence gap)`) to record its pathway and sequence.
**Mode 1 — Immerse into Role** — opens the screen of gathered roles to take one on (stops Discernment).
**Mode 2 — Meditate** — internalises the gathered role; lasts `360 × (10 − gap)` seconds, during which the caster is held in place, blinded and sealed. Using it again aborts.

---

### Physical Enhancements (Visionary)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Concealment | Fire Resistance | Night Vision |
|---|---|---|---|---|---|---|---|---|
| 9 | — | — | +1 | — | — | — | — | — |
| 8 | +1 | — | +1 | +1 | — | — | — | — |
| 7 | +1 | — | +2 | +2 | — | — | — | +1 |
| 6 | +1 | +1 | +2 | +4 | — | — | — | +1 |
| 5 | +1 | +2 | +2 | +6 | — | — | — | +1 |
| 4 | +3 | +5 | +4 | +12 | +1 | — | — | +1 |
| 3 | +3 | +6 | +4 | +15 | +1 | +0 | — | +1 |
| 2 | +4 | +9 | +5 | +23 | +2 | +0 | — | +1 |
| 1 | +4 | +12 | +6 | +30 | +2 | +0 | +4 | +1 |
| 0 | +6 | +12 | +7 | +40 | +3 | +0 | — | +1 |

---

