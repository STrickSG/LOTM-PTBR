# Wheel of Fortune Pathway Abilities

## Spirituality

Wheel of Fortune uses the shared spirituality table at **3.5×**. Spirituality regenerates at **0.06% of max per tick** (1.2% per second) passively.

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

Where a cost or cooldown below is listed by sequence, the first number is Sequence 0.

---

## Luck

Luck is a number on the creature, not a potion. Absolute floor is **−10,000**. Sequence 0 of this pathway uses the component's hard maximum.

**Wheel of Fortune, Sequences 0–7**, use this cap:

| Sequence | Cap |
|----------|-----|
| 7        | 100 |
| 6        | 250 |
| 5        | 500 |
| 4        | 1,000 |
| 3        | 1,500 |
| 2        | 3,000 |
| 1        | 4,500 |
| 0        | hard maximum |

Everyone else, including Wheel of Fortune Sequences 8–9, uses the non-Wheel cap of **3,000**.

---

## Active Abilities

---

### Probability
**Sequence Requirement:** 0
**Spirituality Cost:** 8000
**Cooldown:** 6 seconds
*(Cannot be shared or used by NPCs)*

Only a Sequence 0 caster can land it. The looked-at creature is the target. With no target, it lands on the caster. Reach is 32 blocks.

**Mode 0 — Tornado**
**Mode 1 — Earthquake**
**Mode 2 — Meteor**
- Spawns that calamity on the target. Griefing follows the caster's griefing setting. Damage uses the Sequence 0 calamity scale.

**Modes 3–10 — Misfortune events**
- Deceit, Lightning, Disorder, Prohibition, Exile, Purification, Frenzy, Theft.
- Casts that Misfortune Gifting event on the target immediately.

---

### Global Luck
**Sequence Requirement:** 0
**Spirituality Cost:** 50000
**Cooldown:** 8 seconds
*(Cannot be shared or used by NPCs)*

**Mode 0 — Infinite fortune**
- Holds infinite luck for **2 minutes**.

**Mode 1 — Infinite misfortune**
- **Range:** 32 blocks.
- The target bears infinite misfortune for **2 minutes**.
- A Sequence 0 Darkness Beyonder refuses it, and the cast is refunded.
- No target refunds the cast.

**Mode 2 — World Rates**
- Opens the world passive-luck menu. The world amount starts at 0 until passive luck gain is turned on. The menu multiplies that amount.

**Mode 3 — Passive rates**
- Opens personal passive rates for a chosen player.

---

### Tunnel Effect
**Sequence Requirement:** 0
**Spirituality Cost:** see ability
**Cooldown:** none (toggle)
*(Cannot be shared or used by NPCs)*

Toggle. While it is on, the caster bends physical approach and escape around them.

---

### Mercury Reboot
**Sequence Requirement:** 1
**Spirituality Cost:** see ability
**Cooldown:** none (toggle)
*(Cannot be shared or used by NPCs)*

Toggle. Dropping below a tenth of maximum health throws the caster to a random safe place inside the overworld world border and seals abilities above Sequence 3. One sequence unseals every **10 minutes**.

---

### Reboot
**Sequence Requirement:** 1
**Spirituality Cost:** 20000 at Sequence 0, 15000 at Sequence 1. A weaker sequence pays the ability's base cost.
**Cooldown:** 8 seconds
*(Cannot be shared or used by NPCs)*

**Mode 0 — Save**
**Mode 1 — Save self**
- Stores the creature's current state.

**Mode 2 — Reboot**
- Returns the saved creature to that state.
- If nothing was saved, debuffs, parasitism, and control are cleared instead.

---

### Cycle of Fate
**Sequence Requirement:** 1
**Spirituality Cost:** 35000 at Sequence 0, 17500 at Sequence 1.
**Cooldown:** 1 second
*(Cannot be copied, replicated, stolen, shared, used by NPCs, or placed in an artifact)*

**Mode 0 — Create Cycle of Fate**
- Places an unmarked cycle on the caster.

**Mode 1 — Trigger Cycle of Fate**
- Rolls that cycle back.

**Mode 2 — Mark**
- Closes the cycle on the looked-at block. The area rolls back, newcomers are bound to where they entered, and the block must be destroyed to escape.

---

### Fate
**Sequence Requirement:** 2
**Spirituality Cost:** 40000, 35000, 20000 for Sequences 0, 1, and 2.
**Cooldown:** 8 seconds
*(Cannot be shared or used by NPCs)*

Sequences 2 and weaker only have Prophecy, Victory, and Destruction. Sequence 1 adds Conceal Fate. Sequence 0 adds River of Fate.

**Mode 0 — Prophecy**
- The next chat line is read as `if <name> <trigger> then <action> within <minutes>`.
- Minutes run from **1 to 60**.
- If the prophecy lapses, the target loses **3000 luck**.

**Mode 1 — Victory**
- Lasts **10 minutes**. Luck swells while it is up.

**Mode 2 — Destruction**
- Lasts **20 minutes**.

**Mode 3 — Conceal Fate**
- Toggles concealment of the caster's fate.

**Mode 4 — River of Fate**
- Sequence 0 only.

A Sequence 0 Wheel of Fortune commands fate for cue checks.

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
**Spirituality Cost:** 20000, 8750, 7000 for Sequences 0, 1, and 2. Otherwise 1000.
**Cooldown:** 2, 3, and 4 seconds for Sequences 0, 1, and 2.
*(Cannot be shared)*

Each cast picks one random outcome of the selected mode. Base damage is 1 before the caster's multiplier.

**Mode 0 — Manifest Disaster**
- One of meteor, lightning, tornado, or tsunami at the looked-at point.
- Meteor damage is **25 × base damage**, before the ability multiplier.

**Mode 1 — Manifest Fortune**
- A shower of valuable items, or a strong Luck effect on the caster.

**Mode 2 — Manifest Misfortune for Enemy**
- A stack of harmful effects, Unluck, or a short random teleport.

A target under Disorder Fate is chased by the meteor.

---

### Words of Luck
**Sequence Requirement:** 2
**Spirituality Cost:** 20000, 10000, 7000 for Sequences 0, 1, and 2. Otherwise 1000.
**Cooldown:** 4 seconds
*(Cannot be shared or used by NPCs)*

Two fields. Each is a toggle: casting again within **100 blocks** of an existing field of that kind removes it. A field does not expire on its own. Both effects run once every **20 ticks**, and only inside the **100-block** radius of the words.

**Mode 0 — Words of Misfortune**
- Deals **2 Unluck damage** every second to each valid target in the radius.
- Once per second, also drips luck away with the Misfortune Field amounts for the caster's sequence.
- A Beyonder of Sequence 2 or stronger at half health or below does not take the 2 damage.
- High Spirituality, which this sequence has, kills a Beyonder of Sequence 5 or weaker in the radius.
- Wheel of Fortune Sequences 2 and stronger are skipped only when the caster does not have High Spirituality.
- Does not grant digestion.

**Mode 1 — Words of Fortune**
- Each other creature in the radius is siphoned once. The take is `max(100, |luck| / 5)`, and luck cannot fall below **−20,000**.
- One quarter of the gathered total, at least 1, is given to the caster and to allies who are inside the radius.
- The first time someone receives a share, negative luck on them is cleared.
- The action bar `Fortune gathers` is sent only while the caster is inside the radius, and only on a second where the gathered total changed.
- While the caster stands in the radius, digestion is multiplied by **×1.3**.
- If the words were placed by someone stronger than Sequence 2, that same second also adds **0.02** digestion. Words placed at Sequence 2 only keep the multiplier.

---

### Connection of Fate
**Sequence Requirement:** 2
**Spirituality Cost:** 22000, 16000, 8000 for Sequences 0, 1, and 2.
**Cooldown:** 6 seconds
*(Cannot be shared or used by NPCs)*

**Mode 0 — Mark Item**
- Marks the held item, or a dropped item the caster is standing over.

**Mode 1 — Open Menu**
- The menu can still a Cycle of Fate or remove its mark.
- From Sequence 1, each marked item has **Cycle**. It binds everyone within **100 blocks** to that item until the item is destroyed or leaves that place.

**Mode 2 — Invest Luck**
- Moves luck onto the marked item. The cast fails if the caster does not have that much luck.

**Mode 3 — Teleport to Mark**

---

### Revelation of Fate
**Sequence Requirement:** 2
**Spirituality Cost:** see ability
**Cooldown:** none (toggle)
*(Cannot be shared or used by NPCs)*

Toggle. Sight turns the colour of mercury. Marked blocks and creatures grant luck and a brief invulnerability.

---

### Disorder Authority
**Sequence Requirement:** 3
**Spirituality Cost:** 20000, 12000, 4000, 2000 for Sequences 0–3.
**Cooldown:** 8, 10, 12, 14 seconds for Sequences 0–3.
*(Cannot be shared)*

Above Sequence 0, the only mode is Distort.

**Mode 0 — Distort**
- **Range:** 24 blocks.
- The target carries disorder for **2 hours**.
- Coordinates stay hidden for **10 minutes**.
- Every **few seconds** the target looks aside.
- While the mark lasts, **20%** of the target's ability casts slip and are cancelled, unless Fate Keeper is holding them.
- Every 2 seconds a calamity can strike the carrier, their owner, an ally, or someone they have just fought, within **16 blocks**.

**Mode 1 — Realm Disorder** *(Sequence 0)*
- Every living creature within **100 blocks**, except the caster, spectators, and armour stands, is sent to a random loaded dimension.
- The landing is within **32 blocks** of that dimension's spawn, on a loaded surface. A column with no floor falls back to the spawn point.
- Fall distance is cleared.

**Mode 2 — Luck Disorder** *(Sequence 0)*
- Each target except a Wheel of Fortune Beyonder is set to a random luck from **−1000 to 1000**.

**Mode 3 — Position Disorder** *(Sequence 0)*
- Swaps the positions of the targets and blinds them for **10 seconds**. Needs at least two targets.

**Mode 4 — Total Chaos** *(Sequence 0)*
- Runs Luck Disorder, Position Disorder, and Realm Disorder, then scrambles pending Fate cues among the players in range.

---

### Disorder Fate
**Sequence Requirement:** 3
**Spirituality Cost:** 15000, 8000, 5600, 1800 for Sequences 0–3.
**Cooldown:** 8, 10, 12, 14 seconds for Sequences 0–3.
*(Cannot be shared)*

- **Range:** 24 blocks.
- For **10 minutes** the target barely resists prophecy and fate. Explosions, meteors, and Unluck, Chaos, Curse, and Imagination damage count as fate attacks against them.
- Fate Keeper can hold the target and stop the cast.

---

### Shatter Fate
**Sequence Requirement:** 3
**Spirituality Cost:** 12000, 10000, 5200, 2400 for Sequences 0–3.
**Cooldown:** 8, 10, 12, 16 seconds for Sequences 0–3.
*(Cannot be shared)*

- **Range:** 24 blocks. The target must be a player who already carries prophecies.
- Every prophecy on them is removed, replaced by a random calamity (meteor, tornado, earthquake, or plague), and triggered at once.
- Does not fire if Fate Keeper holds the target, or if Disorder Authority passive protects them.

---

### Fate Keeper
**Sequence Requirement:** 3
**Spirituality Cost:** 18500, 15250, 12000, 5000 for Sequences 0–3. Otherwise 100.
**Cooldown:** 1 second
*(Cannot be shared or used by NPCs)*

**Mode 0 — View**
- Opens the prophecies on a nearby player.

**Mode 1 — Keep Fate**
- The next ability cast nearby is held onto its nearest mark.

**Mode 2 — Deny Fate**
- The target's next ability misfires.
- A target whose sequence is beyond the caster's cannot be denied.

A cue placed by someone at least two sequences stronger is fixed and cannot be moved by a weaker keeper.

---

### Spiritual Baptism
**Sequence Requirement:** 3
**Spirituality Cost:** 7000, 3500, 2300, 1750 for Sequences 0–3.
**Cooldown:** 5 seconds
*(Cannot be shared. Registers as a cleansing interaction)*

Cleans the caster, or an ally in range if one is selected. Clears harmful effects and steadies the spirit.

---

### Blessing
**Sequence Requirement:** 4
**Spirituality Cost:** 8500, 5000, 3500, 2350, 2275 for Sequences 0–4.
**Cooldown:** 2, 2, 3, 3, 4 seconds for Sequences 0–4.
*(Cannot be shared or used by NPCs. Registers as a cleansing interaction)*

Reach grows with sequence, from 10 blocks up to 200, times the caster's multiplier.

**Mode 0 — Share luck**
- Gives half of the caster's current luck to the looked-at ally. The caster loses that half.

**Mode 1 — Group blessing**
- Splits that same half across allied players within **12 blocks**.

**Mode 2 — Lift misfortune**
- Sets a target whose luck is negative back to **0**.
- The caster pays exactly the amount that was negative.
- If the caster has less luck than that, nothing happens and the bar shows how much is required.

**Mode 3 — Apply event**
- Opens the blessing menu: pounds, valuables, characteristic, recipe, supplementary ingredient, or beyonder.
- Sequence 0 may choose a quantity. Beyonder gifts cap at 8, pounds at 64, anything else at 16.
- Sequence 0 pays **0** luck. Anyone else pays from their sequence cap, more for a stronger gift.
- Beyonder gifts only come from implemented pathways. Characteristics may be chosen from any known pathway.
- The gift goes to the looked-at creature, or to the caster if nobody is there.

---

### Misfortune Field
**Sequence Requirement:** 4
**Spirituality Cost:** 150
**Cooldown:** none (toggle)
*(Cannot be shared)*

- Radius is **16 blocks**, times the caster's multiplier when that multiplier is above 1.
- Every second, each valid target in the radius loses luck and takes **1 Unluck damage**.
- Luck removed per second: **25 / 50 / 75 / 100 / 150** at Sequences 4, 3, 2, 1, and 0. The floor is **1.5×** that sequence's luck cap, and never below **−10,000**.
- Wheel of Fortune Sequences 2 and stronger are spared, except a Sequence 1 target when the caster is Sequence 2 or stronger.
- A Darkness Beyonder is spared when their sequence is at least two steps stronger than the caster.

---

### Misfortune Gifting
**Sequence Requirement:** 4
**Spirituality Cost:** 25000, 20000, 18000, 12500, 10000, 5000 for Sequences 0–5.
**Cooldown:** 5 seconds

**Mode 0 — Prepare**
**Mode 1 — Apply**
- Opens a menu of ability events and luck misfortunes.
- The number of slots is `2 + max(0, 4 − sequence)`.
- Prepared cues fire when the target's luck falls to their line.
- Theft from this ability does not leave the stolen copy on the caster.

---

### Passive Luck
**Sequence Requirement:** 5
**Spirituality Cost:** see ability
**Cooldown:** 0

Opens the menu that sets fortune choice, dodge stock, and whether passive luck gain is suppressed.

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
**Spirituality Cost:** 70000, 24000, 11600, 5800, 4550, 2200 for Sequences 0–5.
**Cooldown:** 120 seconds
*(Cannot be shared)*

Spends the luck accumulated by the passive and turns it into a burst on the caster.

---

### Foresight
**Sequence Requirement:** 5

Passive. Marks where a calamity will land. The happy-villager and end-rod particles are sent only to the holder.

---

### Calamity Attraction
**Sequence Requirement:** 6
**Spirituality Cost:** 10000, 4700, 3500, 2500, 2500, 2000, 2000 for Sequences 0–6.
**Cooldown:** 4, 5, 6, 7, 8, 9, 10 seconds for Sequences 0–6.

Sequence 4 and stronger also have the Attraction toggle. Weaker sequences only have Calamity and Unluck.

**Mode 0 — Calamity**
- Calls a tornado, earthquake, or meteor onto the target.

**Mode 1 — Unluck (Self)**
- Pulls the caster's own luck down.

**Mode 2 — Attraction**
- Turns the passive calamity attraction off or on.
- From Sequence 4 upward it is off unless the toggle says otherwise.

Calamity damage scales as `(14 − sequence) / 12`, clamped to Sequences 0–9. Meteor base **25**, tornado base **0.8**, earthquake base **1.316**.

---

### Psyche Storm
**Sequence Requirement:** 6
**Spirituality Cost:** 11000, 4100, 2500, 1750, 1700, 1100, 1000 for Sequences 0–6.
**Cooldown:** 2, 5, 8, 10, 12, 14, 20 seconds for Sequences 0–6.

- Radius is **28 / 18 / 10** blocks at Sequence 4 or stronger, Sequence 5, and Sequence 6, times the caster's multiplier.
- One hit. Damage is **4**, split into Spiritual and Awe when the caster is Sequence 4 or stronger.
- Targets are slowed, weakened, nauseated, and spun.
- Sequence 5 and stronger also schedule a random calamity on each target after **10–30 seconds**. That calamity is spawned with no caster, so Disorder Authority passive treats it as an ownerless area and blocks it.
- Disorder Authority passive blocks the direct hit unless the caster's sequence number is strictly lower than the target's. A Sequence 4 Wheel does not damage a Sequence 3 holder. A Sequence 3 Visionary does not either. A stronger caster does.

---

### Lucky Sense
**Sequence Requirement:** 7
**Spirituality Cost:** see ability
*(Cannot be used by NPCs)*

About once a minute, a **50%** chance highlights nearby containers and dropped items.

---

## Passive Abilities

---

### Physical Enhancements (Wheel of Fortune)
**Sequence Requirement:** 9

Strength and resistance lines in this pathway are not applied. The live bonuses are:

| Sequence | Speed | Bonus Health | Regeneration | Fire Resistance |
|----------|-------|--------------|--------------|-----------------|
| 9        | +1    | —            | —            | —               |
| 8        | +2    | +5           | —            | —               |
| 7        | +2    | +6           | —            | —               |
| 6        | +2    | +7           | —            | +1              |
| 5        | +2    | +9           | —            | +2              |
| 4        | +4    | +16          | +1           | +2              |
| 3        | +4    | +17          | +1           | +3              |
| 2        | +5    | +25          | +2           | +3              |
| 1        | +5    | +30          | +2           | +4              |
| 0        | +6    | +45          | +3           | +6              |

---

### Passive Perception
**Sequence Requirement:** 9

---

### Mental Enhancements
**Sequence Requirement:** 8

---

### Passive Luck
**Sequence Requirement:** 7

Wheel of Fortune Sequences 0–7 gain and lose luck on their own sequence schedule. A personal rate, if one was saved, replaces the sequence chance and multiplies the amount. World Rates do not multiply Wheel amounts.

Sequences 8–9 and everyone else use the world amount (0 until passive luck gain is on), times the world multiplier, times a personal multiplier when one exists.

---

### Passive Luck Accumulation
**Sequence Requirement:** 5

Stores luck over time for Luck Release.

---

### Passive Calamity Attraction
**Sequence Requirement:** 6

A calamity is scheduled **4–8 minutes** out. The holder is warned for the last **60 seconds**. Foresight shows the landing particles only to that player. Sequence 4 and stronger do not attract unless Calamity Attraction is toggled on.

---

### Mercury Body
**Sequence Requirement:** 4

---

### Absolute Perception
**Sequence Requirement:** 4

Notices are chat messages, not the hotbar.

- A Sequence 0 Beyonder nearby: `A true god is nearby`.
- Otherwise the nearest Sequence 1 or 2: `An angel is nearby: <name>`.
- Also reports when spirit vision is closed, and when a nearby player is parasitized, a marionette, controlled, or disguised.

---

### Disorder Authority
**Sequence Requirement:** 3

Area attacks and Shatter Fate ask this passive.

- The holder is protected when the caster is missing, is not a Beyonder, is the holder, or is not strictly stronger.
- A caster whose sequence number is lower pierces it. Sequence 4 does not pierce Sequence 3. Sequence 3 does not pierce Sequence 3.
- A Sequence 0 Tyrant always pierces area attacks.
- `getNearbyEntities` uses the same rule, so Visionary area abilities and Wheel area damage agree.

---

### Fate Keeper
**Sequence Requirement:** 3

Stops Shatter Fate and Disorder Fate when the keeper is holding that fate. A cue from a caster at least two sequences stronger stays fixed.

---

### High Spirituality
**Sequence Requirement:** 2

While this passive is on the caster, Words of Misfortune no longer spare Wheel of Fortune Sequences 2 and stronger, and a Beyonder of Sequence 5 or weaker in that field is struck for 20 times their maximum health.
