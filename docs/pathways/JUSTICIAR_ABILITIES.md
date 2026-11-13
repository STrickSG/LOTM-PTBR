# Justiciar Pathway — Abilities Reference

## Overview

The Justiciar pathway focuses on law enforcement, restriction, and judgment. Justiciars excel at controlling zones, restricting enemy actions, and delivering swift punishment to those who break their laws. Their abilities scale with sequence rank (lower sequence number = higher rank).

---

## Active Abilities

### Ancient Court of Judgment
- **Sequence Required:** 0
- **Spirituality Cost:** 25,000
- **Cooldown:** 2 minutes
- **Zone Radius:** 120 blocks | **Duration:** 50 seconds
- **Cannot be copied, replicated, or used by NPCs**

Summon the Ancient Court of Judgment, a massive permanent tribunal zone. Every 10 seconds, the Court randomly selects a new Prohibition from a wide list and enforces it on all entities within 120 blocks (except the caster). The active Prohibition rotates continuously until the Court expires.

**Possible Court Prohibitions:**

| Prohibition | Enforcement |
|---|---|
| Moving | Zeroes all entity velocity each tick |
| Running | Applies Slowness VI and disables sprinting |
| Breathing | Drains air supply to 0 each tick (restored when lifted) |
| Regeneration | Removes Regeneration effect each tick |
| Hostile Mobs | Pushes all hostile mobs out of the zone |
| Mobs | Pushes all non-player entities out of the zone |
| Undead | Pushes all undead entities out of the zone |
| Escaping | Pushes entities near the zone boundary back inward |
| Teleporting | Prevents teleportation |
| Projectiles | Blocks projectile firing |
| Sleeping | Prevents sleeping |
| Eating | Blocks food consumption |
| Drinking | Blocks potion drinking |
| Building | Blocks block placement |
| Destruction | Blocks block breaking |
| Explosions | Prevents explosions |
| Fall Damage | Disables fall damage |
| Speaking | Prevents chat |
| Swapping Abilities | Prevents ability swapping |
| Healing | Blocks all healing |
| Positive Effects | Blocks beneficial effects |
| Negative Effects | Blocks harmful effects |
| Interaction | Prevents entity/block interaction |
| Blinking | Prevents short-range teleportation |
| Concealment | Prevents invisibility |
| Sealing | Prevents ability sealing |

---

### World Judgment
- **Sequence Required:** 0
- **Spirituality Cost:** 20,000
- **Cooldown:** 45 seconds
- **Interaction Radius:** 30 blocks
- **Cannot be copied, replicated, or used by NPCs**

Designate a single target for World Judgment. Each time the designated target violates a Prohibition or Law, the judgment escalates in severity. Re-cast to release the target early. The target is notified when designated and when each tier triggers.

**Escalating Tiers:**

| Tier | Effect |
|---|---|
| 1 | 15 magic damage |
| 2 | 15 magic damage + Slowness IV (10 sec) |
| 3 | 15 magic damage + Slowness IV (10 sec) + all beneficial effects stripped |
| 4 | 15 magic damage + full paralysis (Slowness 127 + Levitation, 10 sec) |
| 5+ | Instant death |

---

### Order Proxy
- **Sequence Required:** 1
- **Spirituality Cost:** 200
- **Cooldown:** 20 seconds
- **Interaction Radius:** 50 blocks
- **Type:** Selectable (choose one variant per cast)

Act as a proxy of Order, invoking permanent prohibitions and laws or sacrificing yourself for overwhelming power. Choose one effect:

| Variant | Effect |
|---|---|
| Order Sacrifice | Grants a 3.0× ability multiplier boost and full damage immunity for 15 sec; caster is killed after the 15 sec expire |
| Prohibition: Resurrecting | Places a **permanent** zone (radius 50) prohibiting resurrection; max 3 zones |
| Prohibition: Dying | Places a **permanent** zone (radius 50) prohibiting death; max 3 zones |
| Prohibition: Demigods | Places a **permanent** zone (radius 50) prohibiting demigod-tier entities; max 3 zones |
| Law: Combat | Places a **permanent** law zone (radius 15) disabling combat; max 2 zones |
| Law: Losing Control | Places a **permanent** law zone (radius 15) preventing Losing Control; max 2 zones |

Re-casting while standing inside an existing zone of the same type removes it. Prohibition zones broadcast to players within 50 blocks. Order Sacrifice also removes all Losing Control effects during the active window.

---

### Individual Balance
- **Sequence Required:** 2
- **Spirituality Cost:** 2,000
- **Cooldown:** 40 seconds
- **Interaction Radius:** 20 blocks (optimal: 10 blocks)
- **Duration:** `180 × multiplier` sec (3600 ticks × multiplier)

Impose individual balance on a single Beyonder target. The target's abilities are sealed for the duration. Broadcasts a message to players within 60 blocks upon activation. Cannot target non-Beyonders.

---

### Exile of Balance
- **Sequence Required:** 2
- **Spirituality Cost:** 1,200
- **Cooldown:** 1 minute
- **Interaction Radius:** 40 blocks

Assess the power balance between all nearby Beyonders and forcibly exile members of the dominant side until both sides are within 10% of each other in total power (measured as the sum of (10 − sequence) per Beyonder).

Exiled entities are removed from active participation for a random duration between **2 minutes and 4 minutes**. The caster can never be exiled by this ability. Enemies are sorted by power, with the strongest exiled first. If both sides are already balanced (within 10%), the ability fizzles. Broadcasts a pale blue ring effect on activation.

---

### Sword of Judgment
- **Sequence Required:** 3
- **Spirituality Cost:** 400
- **Cooldown:** 5 seconds
- **Interaction Radius:** `30 × multiplier` blocks

Issue a direct Judgment that cannot be avoided. Spawns a JudgmentSwordEntity 15 blocks above the target, which falls and deals **55% of the target's max health** on impact.

**Success Chance:** 40% base + 10% per time the target previously resisted a Prohibition.  
On a successful hit, the target's Prohibition resistance count is cleared. Creates a gold-white ring effect and camera shake on impact.

---

### Delivering Judgment
- **Sequence Required:** 3
- **Spirituality Cost:** 300
- **Cooldown:** 5 seconds

Teleport instantly to the entity that has resisted your Prohibition abilities the most times. Requires at least one entity to have previously resisted a Prohibition zone. Uses a waypoint visual effect on arrival.

---

### Balancing
- **Sequence Required:** 3
- **Spirituality Cost:** 1,600
- **Cooldown:** 30 seconds
- **Zone Radius:** 120 blocks | **Duration:** `3 × multiplier` minutes

Declare Balance over the lands. Within the zone, all Beyonders' ability multipliers are equalized toward the target value of 2.625 every 5 ticks — both buffs and penalties are neutralized. Broadcasts a message to all nearby players when declared.

---

### Law
- **Sequence Required:** 4
- **Spirituality Cost:** 800
- **Cooldown:** 5 seconds
- **Interaction Radius:** 40 blocks
- **Type:** Selectable (choose one variant per cast)

Declare a Law that reshapes the rules of engagement. Choose one effect:

| Variant | Effect |
|---|---|
| Weaken Mysticism, Enhance Reality | All Beyonders' (including caster's) ability multiplier reduced to 0.25× for `30 × multiplier` sec |
| Weaken Reality, Enhance Mysticism | All Beyonders' (including caster's) ability multiplier increased to 2.5× for `60 × multiplier` sec |
| Solace | Instantly kills all undead entities within 40 blocks (bypasses revival) |
| Law of Sealing | Seals the target's last used ability for 2 minutes (scales with multiplier) |

---

### Execution
- **Sequence Required:** 4
- **Spirituality Cost:** 1,200
- **Cooldown:** 30 seconds
- **Interaction Radius:** `20 × multiplier` blocks
- **Fail Chance:** Varies by sequence difference

Execute a target from afar via guillotine animation. If successful, the target is instantly killed and cannot be revived. Success bypasses all defenses.

| Situation | Fail Chance |
|---|---|
| Target is weaker (higher seq number) | 0% (always succeeds) |
| Same sequence | 85% |
| Target 1–2 sequences stronger | 70% |
| Target 3+ sequences stronger | 25% |

---

### Punishment
- **Sequence Required:** 5
- **Spirituality Cost:** 150
- **Cooldown:** 5 seconds
- **Interaction Radius:** 20 blocks
- **Duration:** 5 minutes

Mark a target for Punishment (caster gains Glowing while active). Re-cast to cancel. Whenever the target commits any of the following acts, the caster gains a random buff and the target receives a random debuff (each lasting 10 sec):

| Trigger | Condition |
|---|---|
| Thorns | Marked target attacks the caster |
| Area Ability | Target uses an ability with radius ≥ 30 blocks within 60 blocks |
| Restriction | Target uses Imprison or Confinement nearby |
| Killing | Target kills any entity |
| Arson | Target places fire or soul fire blocks |

**Possible Buffs (caster):** Strength II, Speed II, Resistance II, Regeneration II, Absorption II  
**Possible Debuffs (target):** Slowness II, Weakness II, Blindness, Poison II, Wither

---

### Prohibition
- **Sequence Required:** 6
- **Spirituality Cost:** 800
- **Cooldown:** 15 seconds
- **Interaction Radius:** 40 blocks
- **Zone Radius:** 40 blocks | **Zone Duration:** `3 × multiplier` minutes | **Max Zones:** `3 × multiplier` per type

Declare a type of activity Prohibited within a zone. Beyonders of the same or higher rank can resist:
- Sequence ≤ 4 caster: 15% resist chance per resister
- Sequence > 4 caster: 40% resist chance per resister

Entities that resist are tracked; this count is used by Sword of Judgment and Delivering Judgment.

The available variants are gated by sequence rank. Higher-rank Justiciars (lower sequence number) unlock more powerful Prohibitions:

| Variant | Restriction | Unlocked At |
|---|---|---|
| Prohibit Beyonder Abilities | Blocks ability usage | Seq 6 |
| Prohibit Combat | Disables combat | Seq 6 |
| Prohibit Flying | Prevents flight | Seq 6 |
| Prohibit Item Use | Blocks item usage | Seq 4 |
| Prohibit Players | Restricts player interaction | Seq 3 |
| Prohibit Outside World | Prevents leaving the zone | Seq 3 |
| Prohibit Stand-ins | Blocks stand-in mechanics (substitutes, figurines, …) | Seq 3 |
| Prohibit Marionette Interchange | Blocks marionette swapping | Seq 3 |
| Prohibit Theft | Blocks theft abilities | Seq 3 |

---

### Imprison
- **Sequence Required:** 6
- **Spirituality Cost:** 100
- **Cooldown:** 3 seconds
- **Interaction Radius:** `15 × multiplier` blocks
- **Duration:** 60 s (Seq 6), 70 s (Seq 5), 100 s (Seq 4), 2 min (Seq 3), 4 min (Seq 2), 5 min (Seq 1), 10 min (Seq 0)

Freeze a single target completely in place. Fails against significantly stronger targets and targets protected by **The Corroder** (which also frees an imprisoned target). Re-cast to release the target early.

---

### Confinement
- **Sequence Required:** 6
- **Spirituality Cost:** 600
- **Cooldown:** 30 seconds
- **Interaction Radius:** 15 blocks
- **Cage Radius:** 6 blocks (hollow cube) | **Duration:** `60 × multiplier` sec

Erect invisible barrier walls forming a hollow cage around a targeted location. Targets inside cannot teleport out. Only one confinement can be active per caster; casting again removes the previous cage.

---

### Justice Language
- **Sequence Required:** 6
- **Spirituality Cost:** Seq 6: 200 · Seq 5: 250 · Seq 4: 360 · Seq 3: 410 · Seq 2: 580 · Seq 1: 820 · Seq 0: 1,400
- **Cooldown:** Seq 6: 4 s · Seq 5–4: 3 s · Seq 3–0: 2 s
- **Interaction Radius:** `20 × multiplier` blocks (Death: 8 blocks)
- **Type:** Selectable (choose one variant per cast)

Speak verdicts in the Language of Justice. Choose one effect:

| Variant | Effect |
|---|---|
| Maintain Secrecy | Blindness III (30 sec) + Confusion II (30 sec) |
| Death | Target within 8 blocks. Fail chance 70% vs. stronger, 30% vs. equal, 5% vs. weaker targets. At Seq 5 or lower: **18.5 × multiplier** damage instantly; at Seq 6 the caster dashes into the target for **14.8 × multiplier** damage and knockback. |
| Flog | Prepare caster's next attack to inflict bleeding (5 hits × 4% max health damage over ~5 sec) |

---

### Verdict: Exile
- **Sequence Required:** 6
- **Spirituality Cost:** 200
- **Cooldown:** 12 seconds
- **Interaction Radius:** `25 × multiplier` blocks

After a short delay (0.4 s), teleports the target a few blocks away and launches it away and upward (`2 × max(mult/2,1)` horizontal, `1.5 × max(mult/2,1)` vertical), applying Slow Falling for `10 × multiplier` sec. Accompanied by cone-shaped Holy Flame and Golden Note particle effects.

---

### Illusionary Torture Devices
- **Sequence Required:** 7
- **Spirituality Cost:** Seq 7: 100 · Seq 6: 120 · Seq 5: 160 · Seq 4: 220 · Seq 3: 250 · Seq 2: 360 · Seq 1: 510 · Seq 0: 880
- **Cooldown:** 1.5 seconds
- **Type:** Selectable (choose one variant per cast)

Employ illusionary torture instruments to punish and weaken targets. Choose one effect:

| Variant | Effect |
|---|---|
| Branding Iron | Places a Branding Iron (iron sword) in the caster's hand. On a fully-charged swing within `4×multiplier` blocks, deals **7.8 × multiplier** damage (12 × 0.65) + Weakness I (10 sec) + 0.12 sanity drain. Lasts 3–15 sec depending on sequence (seq 7→3s, scales down to seq 0→15s), then vanishes. |
| Psychic Lashing | Enchants the held weapon with Sharpness V (seq ≤ 4) or Sharpness III (seq > 4). |
| Psychic Piercing | Ranged attack within `18×multiplier` blocks. Deals **12 × multiplier** + up to 0.1% of target's max HP (scales with multiplier). Applies Slowness II + Weakness II (6 sec) and Confusion (5 sec). Drains 0.20 sanity. |
| Whip of Pain | Ranged attack within `12×multiplier` blocks. Deals **12 × multiplier** damage + Weakness I (4 sec). Drains 0.15 sanity. |

---

### Recognition
- **Sequence Required:** 8
- **Spirituality Cost:** None (free toggle)
- **Type:** Toggle (re-cast to deactivate)
- **Cannot be used in artifacts**

While active, scan for a target within `40×multiplier` blocks every 10 ticks. Displays the target's name, pathway, and sequence on the action bar. Information is hidden if the target is a fellow Justiciar of equal or higher sequence, or if the caster is weaker than the target (higher sequence number).

---

### Jurisdiction
- **Sequence Required:** 8
- **Spirituality Cost:** 0
- **Type:** Toggle (re-cast to dismiss); cannot be used in artifacts

Establish a Jurisdiction zone with a radius of `200×multiplier` blocks centered on the caster's position. While active:
- The boundary is marked with glow particles every 10 ticks.
- The caster is notified when any player enters or leaves the zone (checked every 5 ticks).
- Eye of Order radius is **doubled** while the caster is inside their own Jurisdiction.
- Eye of Order remains passively active (no spirituality drain) while inside the Jurisdiction.

Re-casting dismisses the active zone.

---

### Eye of Order
- **Sequence Required:** 8
- **Spirituality Cost:** 36 on activation + 3 per 10 ticks while active (toggle)
- **Duration:** 5 minutes max (ends early if spirituality reaches 0)
- **Type:** Toggle (re-cast to deactivate)

Open the Eye of Order, revealing all entities within a radius scaled to your sequence and color-coding them by threat level. Radius scales from 15 blocks at Sequence 8 up to 250 blocks at Sequence 0.

All revealed entities glow with a color indicating their nature:

| Color | Criteria |
|---|---|
| Red | Hostile mobs, or any mob actively targeting something |
| Black | Evil, disorder, or madness-pathway entities |
| Gold | All other living entities |

Entities are also made visible (invisibility stripped). Gold, red, and black dust particles continuously mark each highlighted entity.

---

### Authority
- **Sequence Required:** 9
- **Spirituality Cost:** Seq 6: 240 · Seq 5: 310 · Seq 4: 550 · Seq 3–2: 600 · Seq 1: 800 · Seq 0: 1,500
- **Cooldown:** Seq 6: 6 s · Seq 5: 5 s · Seq 4–3: 4 s · Seq 2–1: 3 s · Seq 0: 2 s
- **Interaction Radius:** standard ability range
- **Type:** Selectable (choose one variant per cast)

Exert the authority of an Arbiter over nearby entities. Choose one effect:

| Variant | Effect |
|---|---|
| Slow | Applies Slowness II (20 sec) and Confusion (8 sec) |
| Armor Remove | 40% chance to drop 2 random armor pieces from target |

Two selectable variants; the former *Strip Defense* variant and the Sequence 4 stun were removed.

---

## Passive Abilities

### Physical Enhancements (Justiciar)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Night Vision |
|---|---|---|---|---|---|---|
| 9 | +1 | — | +1 | +2 | — | — |
| 8 | +1 | — | +1 | +7 | — | — |
| 7 | +3 | — | +3 | +8 | — | — |
| 6 | +3 | +2 | +3 | +9 | — | — |
| 5 | +3 | +4 | +3 | +11 | — | — |
| 4 | +4 | +9 | +4 | +18 | +1 | — |
| 3 | +4 | +10 | +4 | +19 | +1 | — |
| 2 | +5 | +12 | +5 | +27 | +2 | — |
| 1 | +6 | +14 | +5 | +34 | +2 | — |
| 0 | +7 | +16 | +6 | +47 | +3 | +1 |

---

### Enhanced Mental Attributes (Justiciar)
- **Sequence Required:** 5
- **Rarity:** Uncommon

Passive resistances against mental and harmful effects:
- **Divination Immunity:** Cannot be targeted by Divination abilities.
- **Losing Control Resistance:** Duration of Losing Control effects is reduced by 40 ticks per tick event.
- **General Harmful Effect Resistance:** All other harmful effect durations are reduced by 10 ticks per tick event.

---

### Chaos Hunting
- **Sequence Required:** 3
- **Rarity:** Uncommon

Continuously scans a 50-block radius. Beyonders who outrank you (lower sequence number) and all Beyonders of **evil pathways** are revealed with a glow outline **visible only to you**.

---

## Cross-Ability Mechanics

Several abilities interact with shared state:

| Mechanic | Set By | Read By |
|---|---|---|
| Prohibition Resistance Count | Prohibition (target resists) | Sword of Judgment (+10% success per count), Delivering Judgment (selects highest-count target) |
| Last Used Ability | Any ability use | Law: Law of Sealing |
| Solace / Execution Death Flag | Law: Solace, Execution | Revival prevention systems |
| Individually Balanced | Individual Balance | Ability use prevention systems |
| Exiled Entities | Exile of Balance | Ability use / combat systems |
| World Judgment Tier | World Judgment | WorldJudgmentHandler (escalates on Prohibition violations) |
| Balancing Zones | Balancing | Prohibition (blocks effect application inside zone) |
| Confinement Zones | Confinement | Teleport event handler |
| Ancient Court Zones | Ancient Court of Judgment | Court enforcement tick |
| Order Proxy Zones | Order Proxy | Resurrection / death / combat event handlers |
| Flog State | Justice Language: Flog | LivingDamageEvent (triggers bleeding on next hit) |

---

## Ability Unlock Summary

| Sequence Required | Abilities Unlocked |
|---|---|
| 0 | Ancient Court of Judgment, World Judgment |
| 1 | Order Proxy |
| 2 | Individual Balance, Exile of Balance |
| 3 | Sword of Judgment, Delivering Judgment, Balancing, Chaos Hunting |
| 4 | Law, Execution |
| 5 | Punishment, Enhanced Mental Attributes |
| 6 | Prohibition, Imprison, Confinement, Justice Language, Verdict: Exile |
| 7 | Illusionary Torture Devices |
| 8 | Recognition, Jurisdiction, Eye of Order |
| 9 | Authority, Physical Enhancements, Order |
