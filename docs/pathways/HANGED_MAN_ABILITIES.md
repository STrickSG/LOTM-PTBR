# Hanged Man Pathway — Ability Design

Nov 12, 2026 · @Jakob

## Overview
**Depravity** is the pathway's signature debuff. Hanged Man abilities add Depravity stacks to targets; stacks raise the damage of Degeneration attacks, and at 100 a non-player mob turns into a Corrupted variant that fights for nobody. On players, Depravity converts into sanity loss instead of mind control.

## Sequence 9 — Secrets Suppliant

| Ability | Type | How it works in-game |
| --- | --- | --- |
| Spirit Vision | Toggle (reuse `SpiritVisionAbility`) | Outlines entities through walls in 24 blocks. Beyonders glow by Sequence tier unless concealed (`ConcealmentAbility` hides them). |
| Divination | Active (reuse `DivinationAbility`) | Works, but with a 25% chance of a vague or wrong answer — worse than Fool/Door diviners. |
| Ritualistic Magic | Passive | Unlocks Hanged Man ritual recipes in `RitualsComponent`: candle + altar sacrifice rituals. Sacrificing a mob on an altar gives a short buff (Strength I, Regen I, or Night Vision for 5 min). |
| Sacrificial Knowledge | Passive | Honorific-name prayers in rituals cost 30% less spirituality. Each prayer to a sinister name has a 10% chance to cost 5 sanity. |
| Veil Sense | Passive | Rare ambient whispers and a brief vignette when standing in darkness (light level 0–3) or in the Forsaken Land. Pure atmosphere; warns of hidden mobs within 12 blocks. |

**Drawback:** max sanity reduced by 10% (cognitive distortion from the potion's knowledge).

## Sequence 8 — Listener

| Ability | Type | How it works in-game |
| --- | --- | --- |
| Listen (passive, always on) | Passive | Hears entities within 32 blocks: footsteps and voices show as directional subtitle markers, even through walls. Invisible and concealed Seq 7+ players appear as sound markers. |
| Whispers | Passive tick | Every 2–5 min, a whisper plays (custom sounds plus obscured chat text). Costs 2–5 sanity. Near a strong source (boss, Seq 4+ Beyonder, Forsaken Land, Chernobyl ruins) it doubles in frequency and cost. |
| Whispered Gift | Random event | 5% of whispers grant a random 60-second buff from a "distorted entity": Speed II, Resistance I, Wither aura, or a one-time lightning strike on next hit. Higher reward on a sanity roll. |
| Spirit Vision / Divination | Inherited | Divination accuracy improves (miss chance 15%). |

**Drawbacks**

- Sanity does not regenerate above 80% while Listen is on.
- Deafness doesn't help: removing sound (deafness effects, muted sound) does not stop whispers.
- If the player stays at Seq 8 for a long time (configurable, default 10 in-game days), whispers start to apply short Nausea and Darkness.

## Sequence 7 — Shadow Ascetic

| Ability | Type | How it works in-game |
| --- | --- | --- |
| Shadow Lurking | Toggle | Only usable at light level ≤ 7. Grants invisibility, no footstep sounds, and a grey desaturated shader (`ActiveShaderComponent`) with distant, reverbed audio. Mobs lose aggro. Breaks on attack or when the player steps into light ≥ 12. Drains spirituality per second. |
| Shadow Tracking | Active | Mark a target while lurking. For 5 min, see its outline and a direction arrow, and enter its shadow (teleport behind it) once. The target gets a "being watched" vignette on a 30% chance. |
| Shadow Shaping | Selectable | Shape shadows into a weapon (summoned shadow blade, Chill on hit) or an animal (a shadow wolf or bat that lasts 30 s). |
| Manipulating Shadows | Active | Must be lurking. Grabs the target's shadow: Slowness IV and no jumping for 3 s. Upgraded use: Shadow Chrysalis — encase the target in an unbreakable black cocoon for 4 s (it can't act, but also takes no damage). |
| Shadow Curse | Ritual / item | Needs a medium: the target's blood (item dropped when you hit a player, "Blood of X"), a ritual, or a shadow grabbed with Manipulating Shadows. Applies a 2-minute curse: Weakness, Slowness, and random damage ticks. Strength scales with the medium (blood > ritual > shadow). |
| Summon Shadows | Active, risky | Rolls a random shadow creature: 50% a loyal attacker, 30% a neutral one that wanders off, 20% one that feeds on the summoner (attacks the player and drains sanity). Lower sanity worsens the odds. |
| Listen (strengthened) | Toggle | Listen becomes a toggle; whispers only play while it is on. |

## Sequence 6 — Rose Bishop

| Ability | Type | Reserve cost | How it works in-game |
| --- | --- | --- | --- |
| Flesh Regeneration | Passive | 1 per 2 HP | Strong regen while Reserve lasts. Negates death once per 5 min: at lethal damage, drop to 1 HP and spend 30 Reserve. Removes negative mob effects except soul-type ones. |
| Flesh Softening | Passive | — | 40% reduction to projectile and blunt damage; arrows and bullets "sink in". |
| Flesh Cloak | Toggle | 2/s | Red fleshy overlay: -25% magic/ability damage, -15% physical. |
| Flesh Blood Fusion | Toggle | 3/s | Melt into a blood puddle: move through 1-block gaps, sink through dirt-type blocks, invulnerable but can't attack. **Host variant:** right-click a non-boss mob or villager to hide inside it (reuse `ParasitationComponent`); see through its eyes and its health. Leaving kills the host. |
| Flesh Bomb | Active | 10 | Throw a flesh grenade that explodes into corrosive blood: acid pool that deals damage over time for 5 s. Sneak-use plants it on an adjacent target, which detonates on the next cast. |
| Flesh Bullets | Active | 2 | Rapid-fire small flesh projectiles from the body; short range, low damage. |
| Flesh Blood Servant | Active | 25 | Summons a flesh golem: high HP and damage, immune to sanity/mind attacks, explodes on command or death. Max 2. |
| Flesh Blood Curse | Active | 5 | Like Shadow Curse but needs the target's blood item; stronger and harder to cleanse. |
| Devouring | Active | — | Grab an adjacent target. Ongoing damage that refills Reserve; a mob killed this way is fully absorbed (no drops, +25 Reserve). |
| Body Shaping | Selectable | 15 | Extra arms (attack speed +50% for 30 s), bone blade (summoned weapon), hardened skin (Resistance II for 20 s). Cosmetic options: skin tone, bulk (via `ShapeShiftComponent`). |

## Sequence 5 — Shepherd

### Grazing

1. **Damage the soul.** The target must be below 25% HP, or killed by a Hanged Man ability within the last 3 s.
2. **Graze (active, channel 2 s).** The soul goes into `GrazedSoulsComponent`. A Beyonder target (player or Beyonder NPC) stores its pathway and Sequence; a vanilla mob stores a "mob soul" with a fixed kit (e.g. Blaze: fire charge; Enderman: blink; Evoker: fangs).
3. **Pick abilities.** A screen opens and the player chooses up to 3 of the soul's abilities (reuse the Error pathway's ability-copying code: `AbilityTheftAbility` and `CopiedAbilityComponent`).
4. **Use.** One soul is active at a time and the player switches instantly with a selectable wheel. Its abilities appear in the ability bar next to the player's own. They spend the soul's own spirituality pool, not the player's.

**Rules**

- Capacity: 7 souls when the potion is fully digested; fewer before (scale with acting progress).
- Grazed abilities run at **50% strength** if the soul was forced (the target didn't fall to 100 Depravity first), 75% if it was depraved.
- Souls wear away: each has durability that drops with use and slowly over time. At 0 it is gone.
- Passive abilities from a soul (e.g. Danger Premonition) only work while that soul is active.
- Graze a Saint (Seq 4) or stronger soul: allowed, but costs 30 sanity and has a loss-of-control roll.
- Losing the Grazing ability entirely (for example, to Error Theft or a Depriver) triggers rapid sanity loss — souls fighting inside the body. Merely disabling it (`DisabledAbilitiesComponent`) does not.
- Releasing a soul: only Demigod-level souls (Seq 4+) can be released as a temporary ally entity; one at a time.

### Strengthened

| Ability | Change |
| --- | --- |
| Devouring | Kills absorb the target's soul directly into Grazing (no separate graze step) and leave no corpse or drops. |
| Controlling Shadows | Upgrade of Manipulating Shadows: works on world shadows (any block at light ≤ 4), no lurking needed. Modes: **Bind** (root 3 s), **Crush** (damage plus breaks weak blocks in a 3×3), **Corrode** (damage over time plus armor durability loss). |

## Sequence 4 — Black Knight (Demigod)

| Ability | Type | How it works in-game |
| --- | --- | --- |
| Cull of Spiritual Flesh | Summoned weapon | A black greatsword item bound to the player. Hits ignore 50% armor and break shield-type ability barriers in one hit. Each hit adds 15 Depravity and deals extra damage = Depravity%. Against targets at ≥ 50 Depravity, the first hit also removes resistance effects. Damages soul-type entities (wraiths, spirits) normally. |
| Black Armor | Toggle transformation | Grow to about 2.5 blocks tall (scale attribute), black armor model with two red eye glows. +10 armor, +4 toughness, knockback immunity. **Fracture:** when a hit would deal over 30% max HP, a piece of armor breaks to absorb it (3 charges, regrow over 60 s). |
| Shadow of Depravation | Active | Spawns an uncontrollable shadow clone of the player's "depraved self" that attacks the nearest non-ally. Alt-use: purge mind effects (removes mind control, `VirtualPersonaComponent`, and similar mental debuffs; the purged effect spawns as a hostile shadow next to its source). Alt-use 2: burst into darkness — projectiles that touch it are either destroyed or reflected (50/50). |
| Commandeering Shadows | Active | The target's own shadow rises and binds it: rooted 4 s. While bound, attacking the shadow damages the target's max sanity / spirit (players) or max HP (mobs). |
| Flesh Rug | Toggle | Spread into a 7×7 flesh carpet: enemies on it get Slowness III, can't sprint or jump, and take minor damage. The player is invulnerable but immobile; drains Reserve. |

**Strengthened:** Grazing capacity 9 souls; up to 5 abilities per soul; any soul can be released as an ally with its full kit. Controlling Shadows gains **Shadow Cage**: black liquid fills a 15-block radius and hardens into a dome that blocks movement for 10 s.

**Mythical Creature Form (incomplete):** reuse `MythicalCreatureFormAbility`. A writhing shadow-and-flesh mass: all stats up, but sanity drains fast and the form ends in a loss-of-control roll.

## Sequence 3 — Trinity Templar

| Ability | Type | How it works in-game |
| --- | --- | --- |
| Shadow Substitute | Passive + charges | Shadow Integrity holds 3 charges. A hit over 20% max HP is redirected to the shadow, which flickers and loses a charge. At 0 the shadow is "destroyed": no substitution and the player casts no shadow (cosmetic) until it recovers — 1 charge per 90 s, faster in darkness. |
| Trinity | Toggle | Two shadowed heads (one young, one old) grow on the shoulders (render layer). Each head is one "third" of the body: on lethal damage, a head is consumed and the player is restored to full HP instantly. 2 uses, heads regrow over 5 min with Flesh Reserve. |
| Triple Grazing | With Trinity | Release up to 3 grazed souls at once, one per head. |
| Flesh & Blood Immortality | Passive | If killed while Reserve ≥ 50 and any flesh source is within 16 blocks (mob, corpse, meat item, Flesh Servant), the player rebuilds there after 5 s instead of dying, consuming that source. Fails if the killing blow was soul-damaging (Cull, soul-type abilities, Seq 2+ Profane Language). |
| Prayer Response | Passive | Players can pray to the Templar's honorific name in rituals; the Templar sees the message and location within 2000 blocks and can answer. |

**Strengthened:** Cull of Spiritual Flesh gains +25% damage. Grazing capacity 13 souls.

## Sequence 2 — Profane Presbyter (Angel)

| Ability | Type | How it works in-game |
| --- | --- | --- |
| Profane Language: Twist Words | Active, targeted | Marks a player for 30 s. Their next chat message is scanned for key words: "where/don't know" → **Imprisonment** (sealed in a small void cage for 8 s); "I am/my name" → **Separation** (splits off a hostile shadow copy with their abilities, and cancels their active summons); anything else → **Corruption** (+40 Depravity). Against mobs: the target's next ability cast is used instead. |
| Profane Language: Self-Proclamation | Channel | The player proclaims their honorific name (chat-typed or preset). Each word (up to 6) gives +5% damage and +1 effective Sequence-tier vs. resistance checks for 60 s. Interrupted by damage. |
| Spiritual Cull | Active, area | A cone of "spiritual" Cull: adds 30 Depravity and sinking-soul effects (Slowness, Mining Fatigue, a dark shader). Targets at ≥ 50 Depravity can't use abilities for 4 s. Depravity builds over time, never instantly. |
| Profane Curse | Active | A curse via words: a damage-over-time that grows each time the target uses an ability, and blocks healing. |
| Trinity Body | Upgrade | Each head can hold and use 2 grazed souls. |

**Strengthened:** Flesh and Shadow abilities +25%. Grazing capacity 18 souls.

**Mythical Creature Form (complete):** no longer ends in a loss-of-control roll. Gets the Seq 1–2 angel stack from `AngelAuthorityAbility` and `AngelFlightAbility` (shadow wings).

## Sequence 1 — Dark Angel

| Ability | Type | How it works in-game |
| --- | --- | --- |
| Shadow Ruler | Passive | Immune to abilities tagged `shadow` (Darkness pathway shadows, Hanged Man lower sequences, shadow mobs). Shadow creatures within 32 blocks become neutral or allied. Sun pathway purification damage reduced 50%. |
| Shadow World Step | Active | Step into the Shadow World (a no-light overlay layer) and re-emerge from any shadow within 64 blocks. |
| Degenerate Betrayal | Active, targeted | Make the target's held item, summons, or marionettes turn on them for 8 s (reuse `MarionetteComponent` ownership swap). Against a target at 100 Depravity: its own body betrays it — it attacks itself (players: forced Weakness, Nausea and self-damage). |
| Profane Language: "Blasphemer, die!" | Active | Short-range shout. Heavy wither-type life drain, -Seq 4 targets lose a mythical form, sanity damage. |
| Depraved Dependents | Upgrade | Released grazed souls become full-strength followers (no 50% penalty), up to 22. |
| Darkness Ocean | Active, area | A 20-block pool of black viscous liquid for 15 s. Projectiles and beam-type abilities entering it are deleted (e.g. Sun spears, Silver Rapier light). Enemies inside get Blindness, Slowness III, and jumbled ability bar order. |

**Strengthened:** Grazing capacity 22 souls.

## Sequence 0 — Hanged Man (True God)

| Ability | Type | How it works in-game |
| --- | --- | --- |
| Sin-Bearing (Scapegoat) | Toggle, aura | Allies within 32 blocks redirect lethal and "primary" hits to the Hanged Man. Followers can't be targeted by judgement/punishment-type abilities (e.g. Justiciar). |
| Sacrifice | Ultimate, once per real day | Sacrifice yourself: die, and pick an absolute outcome — every ally in 64 blocks fully healed and cleansed, or one chosen ally is guaranteed to survive/win the next lethal event. Respawn after 5 min. |
| Lord of Shadows | Passive | Full Shadow World mastery: everything from Seq 1, plus own shadows are always concealed from divination and Spirit Vision. |
| Devouring Darkness | Area | Darkness zone (up to 64 blocks) where entities without protection gain Depravity each second; mobs at 100 become Corrupted monsters that resurrect once. Mirrors the Forsaken Land's corrupting darkness. |
| Mutation | Active | Create Corrupted monsters from darkness (Resurrection: they revive once from flesh nearby). Can also mutate a target: random hostile body change (slowness limbs, extra eyes = blindness, etc.). |
| Degenerate Nature | Active, targeted | A shadow rises onto the target's back: permanent Depravity gain until cleansed by Seq 1+ or Eternal-Aeon-style redemption. |
| Seed of Filth | Active | Plant a seed in a target: hard-to-purify debuff that leaks their location and slowly bends their luck/fate (ties into `LuckComponent`). |
| Profane Language (Divine) | Active | Speech makes listeners in 24 blocks convulse: massive damage over time, black worm and white moth particles, sanity loss. |
| Grazing (Authority) | Passive | Unlimited capacity, any soul, full strength; can graze Uniquenesses if the soul is present. |

## Scaling and implementation notes

| Seq | Grazed souls | Abilities per soul | Souls released at once | Flesh death-saves |
| --- | --- | --- | --- | --- |
| 5 Shepherd | 7 | 3 | 1 (Demigod souls only) | 1 per 5 min |
| 4 Black Knight | 9 | 5 | 1 (any) | 1 per 4 min |
| 3 Trinity Templar | 13 | 5 | 3 | Trinity heads + Immortality |
| 2 Profane Presbyter | 18 | 6 | 3 (2 souls per head) | same |
| 1 Dark Angel | 22 | all | 22 followers | same |
| 0 Hanged Man | unlimited | all | unlimited | same |

