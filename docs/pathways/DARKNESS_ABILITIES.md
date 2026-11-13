# Darkness Pathway Abilities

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

### Darkness Authority
**Sequence Requirement:** 0
**Spirituality Cost:** 12,000
**Cooldown:** 20 seconds
*(Cannot be shared or used by NPCs)*

Three selectable modes:

**Mode 0 — Dissolve** (hold 4 s)
- Darkness pours out from the caster, spreading up to **100 blocks** over 8 seconds (lasts 12 s).
- Non-allied entities caught in it are sunk into the ground and **killed**: Sequence 3+ instantly; Sequence 2 after 2 s, Sequence 1 after 3 s, Sequence 0 after 4 s (abilities sealed for the last 2 s, Weakness III / Mining Fatigue III after 2 s). Sequence 0 Death and Mother Beyonders are immune.
- Using an escape ability (Blink, Exile, Player Teleportation, Traveler's Door, Deceit escape, …) breaks the pull.

**Mode 1 — Destination** (hold 6 s)
- Like Dissolve but spreads up to **50 blocks** over 16 s (lasts 18 s) and affects **everyone, including allies**: every non-Sequence-0 entity dies instantly; Sequence 0 entities after 2 s.

**Mode 2 — Eternal Slumber** (range 24)
- Encases the target in a black concrete shell for **15 seconds**, keeping them asleep (Asleep, Weakness II, Slowness V, Blindness, Darkness, Mining Fatigue III) and continuously clearing mental effects (Mental Plague, Losing Control, Fooling, Nausea, corruption/frenzy effects).
- Using it on a slumbering target releases them.

---

### Concealment Authority
**Sequence Requirement:** 0
**Spirituality Cost:** 8,000
**Cooldown:** 5 seconds
*(Cannot be shared or used by NPCs; NPCs always use mode 0)*

A Darkness Sequence 0 **cannot be divined**, and divination near them is disturbed.

Five selectable modes:

**Mode 0 — Conceal Surroundings**
- Moves blocks into the Concealment World in an expanding sphere (starts at radius 2, +0.5 every second, 5 s per phase). Entities caught inside are sent to the Concealment World for **120 s** (weaker), **25 s** (equal) or **1.75 s** (significantly stronger).

**Mode 1 — Enter Concealed Area**
- Toggles the caster between the current dimension and the Concealment World (safe landing).

**Mode 2 — Conceal Thoughts** (range 16)
- Seals the target's abilities and holds them in place (Slowness XI, Weakness XI, Mining Fatigue XI, Blindness, Darkness): **10 s** if the target is stronger than the caster, **4 s** if equal, 1 s otherwise. Non-Beyonder mobs lose their AI for the duration.

**Mode 3 — Divination Mislead**
- Opens a screen to set **rules** that change what divination about the caster returns.

**Mode 4 — Conceal Name**
- Toggles whether the caster's name can be written in chat (same as Door's **Conceal Name**).

---

### Spirituality Tide
**Sequence Requirement:** 0
**Spirituality Cost:** 4,000
**Cooldown:** 2 seconds
*(Darkness pathway only; cannot be shared or used by NPCs)*

Changes the **global spirituality regeneration** of every Beyonder (`× (1 + 0.5 × tide)`):
- **Mode 0 — Suppress:** tide −1 (regeneration halved). Casting again resets it.
- **Mode 1 — Quicken:** tide +1 (regeneration ×1.5). Casting again resets it.
- **Mode 2 — Restore:** resets the tide to normal.

---

### Misfortune Authority
**Sequence Requirement:** 1
**Spirituality Cost:** 10,000
**Cooldown:** 5 seconds
*(Cannot be shared or used by NPCs)*

Three toggleable modes, each costing **80 spirituality every 5 seconds** while active:

**Mode 0 — Nation's Doom**
- Every 2 s, lowers the luck of every entity in a **500-block square** (by 400 per pulse, down to −6,360). Stronger Beyonders are unaffected; Sequence 0 (×0.2), concealed/peaceful targets (×0.25) and Wheel of Fortune Beyonders (×0.4) are affected less.

**Mode 1 — Nation of Misfortune**
- Spawns a random **calamity** (meteor, tornado, earthquake, volcano, or tsunami near water; power 8) at a random spot within **250 blocks** every second.

**Mode 2 — Aura of Catastrophe** *(Sequence 0 only)*
- Same as Nation of Misfortune but within **48 blocks**, and also applies Nation's Doom luck loss.

---

### Sword of Darkness
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 2,850 · Seq 2: 4,400 · Seq 1: 6,750 · Seq 0: 9,500
**Cooldown:** Seq 3: 8 s · Seq 2: 6 s · Seq 1: 5 s · Seq 0: 3 s
*(Cannot be shared)*

- Summons **bone swords of darkness** around the caster for **30 seconds**.
- While they are active, pressing **attack** charges a surge (1.5 s charge, then aim) that fires a **world-cutting slash** along the look direction (90 blocks, 16 blocks tall, 1.5 blocks/tick). Surges can be repeated every 2 seconds after firing.
- **Damage:** `24 × multiplier`, split half darkness / half horror damage, to everything within 3 blocks of the slash (halved inside purification).
- Blinds everything within 25 blocks briefly when fired.
- **Sequence 1 and below:** every tick of the slash puts everything within 20 blocks of the caster to sleep (Asleep, Darkness, Blindness for 1 s) and applies a **0.7× damage modifier** for 2 s (1 s with morale boost).
- With griefing enabled, the slash cuts through all breakable blocks.

---

### Lesser Concealment
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 2,340 · Seq 3: 2,500 · Seq 2: 3,750 · Seq 1: 6,700 · Seq 0: 18,000
**Cooldown:** Seq 4: 7 s · Seq 3: 6 s · Seq 2: 4 s · Seq 1: 3 s · Seq 0: 2 s
*(Cannot be shared)*

Two selectable modes; both toggle the **Concealment** effect (power `10 − sequence`) on or off:
- **Mode 0 — Conceal Self**
- **Mode 1 — Conceal Target** (an ally or other entity within standard range)

**Duration:** 15 min (Seq 4), 30 min (Seq 3), 60 min (Seq 2), 100 min (Seq 1), 130 min (Seq 0).

---

### Identity Concealment
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 7,500 · Seq 1: 12,000 · Seq 0: 24,000
**Cooldown:** Seq 2: 6 s · Seq 1: 4 s · Seq 0: 3 s
*(Cannot be copied, replicated, stolen, or used in artifacts)*

One selectable mode.

**Mode 0 — Conceal Identity**
- **Range:** standard ability range (targets a nearby player; falls back to self if none found).
- Toggles the target's **nametag visibility** — hides them from the tab list and removes their nametag from all other players' clients.
- Using the ability again on a hidden player **reveals** them again.

---

### Concealment
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 6,500 · Seq 1: 10,000 · Seq 0: 18,000
**Cooldown:** Seq 2: 6 s · Seq 1: 4 s · Seq 0: 3 s
*(Cannot be copied, replicated, shared, used by NPCs, or used in artifacts)*

Seven selectable modes. (The former *Conceal Surroundings* / *Enter Concealed Area* modes moved to **Concealment Authority**.)

**Mode 0 — Conceal Others** (range 16)
- Conceals the target for **10 s** (target stronger than caster), **4 s** (equal) or **1 s** (weaker, non-Darkness): they become invisible to others, their vision is fogged, they cannot break/place/use blocks or items or attack, and they cannot be hurt by attackers outside concealed areas.

**Mode 1 — Conceal Area**
- Creates a permanent **veil** (radius 10, +4 per sequence below 2) around the caster: entities inside are hidden from outsiders. Only the caster, stronger Darkness Beyonders, those with Concealment Sense and Door Sequence 0 can see inside. Below Sequence 0, casting again removes the veil.

**Mode 2 — Conceal Ground**
- A 4-block patch of ground for **30 seconds**; anyone who can't see through it (or isn't stronger than the caster) **falls up to 16 blocks** through it.

**Mode 3 — Conceal Secrets**
- Choose a **word** (max 64 characters) to conceal from chat within 500 blocks (5,000 at Seq 1, everywhere at Seq 0). Concealed words can be released again from the list.

**Mode 4 — Reverse**
- Removes concealment from the targeted entity, or all veils/secrets around the caster — only those cast by the caster or by someone of equal or weaker sequence.

**Mode 5 — Presence of Peace** *(toggle)*
- Grants psychological invisibility; hostile mobs targeting the caster may give up (20% per watcher, max 85%).

**Mode 6 — Possess Projection**
- Takes control of a pending **projection** (a Beyonder NPC left by another concealment effect), travelling to it if needed.

---

### Concealed Domain
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 4,000 · Seq 1: 6,000 · Seq 0: 8,000
**Cooldown:** Seq 2: 5 s · Seq 1: 4 s · Seq 0: 2 s
*(Cannot be copied or used by NPCs)*

Summon a spherical concealed domain with a **30-block radius** centered on the caster's position. The domain hollows out a sphere of blocks, replacing them with concrete walls (1 block thick shell). Only the owner and their allies are allowed inside — non-allowed entities are physically blocked by the shell.

- **Night Vision:** Granted to all allowed entities inside every 3 ticks.
- **Top exit point:** Any entity near the top of the sphere (~27 blocks above center) is ejected outward.
- **Owner limit:** Discards if the owner moves more than **50 blocks** from the domain center, leaves the dimension, or dies.
- **Toggle:** Re-casting while within 60 blocks of an active domain removes it and restores all displaced blocks.
- **Duration:** the domain is removed automatically after **60 seconds**.
- **Interaction:** Destroyed by a `destruction` interaction from a stronger Beyonder.

---

### Surge of Darkness
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 3,850 · Seq 2: 4,500 · Seq 1: 8,000 · Seq 0: 18,500
**Cooldown:** Seq 3: 12 s · Seq 2: 9 s · Seq 1: 7 s · Seq 0: 5 s
**Duration:** 5 seconds (100 ticks)  
**Effect Interval:** Every 4 ticks

- **Radius:** 45 blocks flat
- **Damage:** **8 × multiplier** darkness damage every 4 ticks.
- **Purification Interaction:** Damage reduced to **0.3×**.
- **Block Darkening:** Darkens blocks in expanding waves; each block reverts after **5 seconds**.

---

### Horror Aura
**Sequence Requirement:** 3
**Spirituality Cost:** 20 every 10 ticks while active (40/s, toggle)
*(Cannot be shared; called "Horror Authority" at Sequence 0)*

- Now a **toggle**. Every 0.5 s affects all entities within **20 blocks** (ends while a purification interaction is possible at the caster).
- **Immune:** Darkness Beyonders of equal or higher rank, entities with a morale boost, and Holy Oath users of equal or higher rank.
- Affected entities get Darkness IV, Blindness IV and Slowness III, plus a **0.6× damage modifier**.
- **Staring at the caster** builds up (max 20 s): stronger Slowness and Mining Fatigue, sanity drain (`0.04–0.19` by sequence, +35% per second of staring), random **Losing Control** hits after 2 s, and after 8 s a 1-in-60 chance per pulse of a horror strike (10 damage to stronger targets, **lethal** otherwise).
- **Sequence 0:** long stares seal the target's abilities (up to 8 s) and each ability they use has up to a **75% chance to fail**.

---

### Night Domain
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 1,800 · Seq 3: 2,150 · Seq 2: 3,000 · Seq 1: 5,500 · Seq 0: 15,000
**Cooldown:** Seq 4: 25 s · Seq 3: 20 s · Seq 2: 15 s · Seq 1: 13 s · Seq 0: 10 s
**Duration:** 10 seconds (200 ticks)  
**Effect Interval:** Every 2 ticks

- **Radius:** 35 blocks
- **Effects on enemies (if not purified):**
  - **Blindness:** Level 20, 1 second
  - **Darkness:** Level 20, 1 second
  - **Luck:** −60 per interval (down to −960, or −240 if purified)
  - **Slowness:** Level 5 (Level 1 if purified), 1 second
  - **Damage:** **3 × multiplier** darkness damage every 2 ticks (100 hits over the duration)
  - **Debuff Modifier:** 0.8× damage for 2 seconds
- **Self-buffs:**
  - **Speed:** Level 2, 2 seconds
  - **Buff Modifier:** 1.2× damage for 2 seconds
- **Particle Count:** 30–80 particles per tick (30 if purified).
- **Light_strong Interaction:** Completely cancelled if the opposing Beyonder is 1+ sequences higher and uses light_strong.

---

### Hair Entanglement
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 1,900 · Seq 3: 2,250 · Seq 2: 3,000 · Seq 1: 4,000 · Seq 0: 10,000
**Cooldown:** Seq 4: 6 s · Seq 3: 5 s · Seq 2: 4 s · Seq 1: 3 s · Seq 0: 2 s

- **Targeting Range:** standard ability range; particle animation spans up to **35 blocks**.
- **Effect Interval:** Every 5 ticks for the duration.
- **Duration:**
  - Target weaker than the caster: **20 seconds**
  - Equal target: **2 seconds**
  - Target stronger than the caster: **1 second** (no effect on stronger Darkness Beyonders)
- **Effects on target:**
  - **Asleep** (Level 10, 2 seconds, refreshed every interval)
  - **Weakness** (Level 10, 2 seconds)
  - **Mining Fatigue** (Level 10, 2 seconds)
  - Zeroes the target's velocity every interval.
  - Disables mob AI.
  - Disables Beyonder abilities for the duration.
  - Applies a **0.8× damage modifier** for 3 seconds (2 s with morale boost).
- **Visuals:** 8 animated particle lines traveling toward the target.

---

### Spirit Commanding
**Sequence Requirement:** 5
**Spirituality Cost:** 400
**Cooldown:** 1 second
*(Cannot be stolen, used by NPCs, or used in artifacts)*

Four selectable modes:

**Mode 0 — Capture** (range 8)
- Captures a **soothed** spirit (see Requiem → Sooth Souls) into the caster's spirit housing. Capacity **3** (**15** at Sequence 4 or lower).
- Success chance: 30% (+10% per previous failure); always for Sequence 9 spirits; 35% for spirits of the caster's sequence; never for stronger spirits.

**Mode 1 — Manage** — opens the spirit housing menu.
**Mode 2 — Command** — opens a menu to use the **powers** of housed spirits.
**Mode 3 — Release** — releases housed spirits to attack the targeted entity (within 24 blocks); sneak to release from the power slots. Recalls released spirits if any are out.

---

### Requiem
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 400 · Seq 5: 725 · Seq 4: 1,040 · Seq 3: 1,500 · Seq 2: 2,000 · Seq 1: 3,500 · Seq 0: 5,000
**Cooldown:** Seq 6–5: 5 s · Seq 4–3: 4 s · Seq 2–1: 3 s · Seq 0: 2 s

Five selectable modes:

**Mode 0 — Sooth** (standard range)
- Puts the target to sleep (Asleep XI, Weakness XI, Mining Fatigue XI, Blindness, Darkness, held in place) for **6 s** if the target is stronger than the caster, otherwise **1 s**. Only affects targets at most 1 sequence stronger; seals Beyonder abilities (halved under purification) and disables mob AI. Broken by an explosion interaction; blocked by Filth Flame Spirit.

**Mode 1 — Sooth Spirituality**
- For 30 s, the target's **Spirit Vision is disabled** and their toggle abilities cost **×1.5–×3** spirituality (more against weaker targets).

**Mode 2 — Sooth Souls**
- Every spirit or undead within 16 blocks at **30% health or less** is put to sleep for **90 s**; spirits become **capturable** by Spirit Commanding.

**Mode 3 — Sooth Mind** — restores **15% sanity** and removes Losing Control from the target (or the caster if none).
**Mode 4 — Sooth Own Mind** — same, on the caster.

---

### Nightmare
**Sequence Requirement:** 7
**Spirituality Cost:** Seq 7: 100 · Seq 6: 250 · Seq 5: 400 · Seq 4: 600 · Seq 3: 900 · Seq 2: 1,900 · Seq 1: 2,400 · Seq 0: 3,000
**Cooldown:** Seq 7–5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s
*(Cannot be copied or used by NPCs)*

Four selectable modes (Reshape is disabled):

**Mode 0 — Nightmare**
- Pulls the targeted entity (Sequence 4+: **all entities**) within `25 + 5 × (7 − seq)` blocks into the **Dream Maze** — a copy of the surrounding area — together with the caster. Targets with more current spirituality than the caster resist.
- Everyone's real bodies stay behind; damage to a body ends the nightmare and is applied to the dreamer.
- Lasts `8 + (caster spirituality − strongest target spirituality) / 150` seconds (max 60), or until the caster or a target leaves the area (players stronger than the caster can walk out). Casting again ends it. Two nightmares of the same sequence cancel each other.

**Mode 1 — Restrict** — inside the nightmare, holds the target asleep (Asleep XI) for 2 seconds.
**Mode 2 — Attack** — inside the nightmare, fires a projectile dealing **10 × multiplier** imagination damage.
**Mode 3 — Teleport** — teleports to the targeted block inside the nightmare.

---

### Midnight Poem
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 220 · Seq 7: 580 · Seq 6: 700 · Seq 5: 825 · Seq 4: 1,000 · Seq 3: 1,500 · Seq 2: 3,200 · Seq 1: 5,500 · Seq 0: 12,000
**Cooldown:** Seq 8–7: 6 s · Seq 6–5: 5 s · Seq 4–3: 4 s · Seq 2–1: 3 s · Seq 0: 2 s

Five selectable modes, unlocked by sequence: Lullaby & Wilt (Seq 8), Agitate (Seq 6), Console (Seq 4), Pacify (Seq 3).

**Mode 0 — Lullaby**
- **Radius:** `35 × max(multiplier/20, 1)` blocks. Puts targets to sleep (Asleep, Darkness, Blindness, held in place) for **2 s**, **20 s** against significantly weaker targets, **1 s** against significantly stronger ones.

**Mode 1 — Wilt**
- Deals **10 × multiplier** darkness damage to everything within **20 blocks** (×0.4 near a light source).

**Mode 2 — Agitate**
- Everything within 10 blocks gets Asleep, Darkness, Blindness, a **0.8× damage modifier** and is held in place: **20 s** if weaker than the caster, **3 s** if equal, **1 s** if stronger (non-Darkness).

**Mode 3 — Console**
- Restores **10% sanity**, removes Losing Control and lifts negative luck (+200, up to 3,000) for the caster and everyone within 10 blocks.

**Mode 4 — Pacify**
- **Radius:** `10 × max(multiplier/10, 1)` blocks. Targets **equal to or stronger than** the caster (in code, weaker targets are skipped) are put to sleep for **2 s** (equal) / **5 s** (stronger), abilities sealed (halved under purification), mob AI disabled.

---

## Passive Abilities

---

### Physical Enhancements (Darkness)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Night Vision |
|---|---|---|---|---|---|---|
| 9 | — | — | — | — | — | +1 |
| 8 | +1 | — | +1 | +5 | — | +1 |
| 7 | +2 | — | +2 | +6 | — | +1 |
| 6 | +2 | +1 | +2 | +7 | — | +1 |
| 5 | +2 | +2 | +2 | +9 | — | +1 |
| 4 | +3 | +7 | +4 | +16 | +1 | +1 |
| 3 | +3 | +8 | +4 | +17 | +1 | +1 |
| 2 | +4 | +11 | +5 | +25 | +2 | +1 |
| 1 | +5 | +13 | +5 | +32 | +2 | +1 |
| 0 | +6 | +15 | +6 | +45 | +3 | +1 |

---

### Darkness Revival
**Sequence Requirement:** 1

- **Sequence 1:** on death, loses a large amount of sanity; if sanity stays at 10% or above, revives with **50% health** at a random dark spot in the dimension.
- **Sequence 0:** revives with **full health** at a random dark spot. While in darkness (block light < 7 and not in daylight), damage can never bring a Darkness Sequence 0 below **1 heart**.
- Blocked by Absolute Death, Solace, and a Justice Halo.

---

### Concealment Sense
**Sequence Requirement:** 2

- Sees through **Concealment** veils, concealed entities and concealed ground.

---

### Nocturnality
**Sequence Requirement:** 9
**Status:** *Not yet implemented.*
