# Abyss Pathway Abilities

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

### Abyssal Awakening
**Sequence Requirement:** 0
**Spirituality Cost:** 200

*(Cannot be copied, replicated, used in artifacts, stolen, or shared)*

- **Activation:** While active and in the Abyss dimension, the ability awakens the Abyss dimension, changing damage multipliers for entities within it.
- **Dimension Restriction:** Effects only apply inside the Abyss dimension.
- **Normal Abyss Damage Multipliers:**
  - **Purification Damage:** 0.25× damage (75% reduction).
  - **Normal Mod Damage:** 0.85× damage (15% reduction).
  - **Evil Damage:** 1.5× damage (50% increase).
- **Awakened Abyss Damage Multipliers:**
  - **Purification Damage:** 0× damage (completely negated).
  - **Normal Mod Damage:** 0.4× damage (60% reduction).
  - **Evil Damage:** 3× damage (200% increase).
- **Damage Type Restrictions:**
  - Only modded damage types are affected by the normal damage multiplier.
  - Vanilla Minecraft damage is completely unaffected.

---

### Degeneration
**Sequence Requirement:** 0
**Spirituality Cost:** 8000
**Cooldown:** 600 seconds

*(Cannot be copied, replicated, used in artifacts, stolen, or shared)*

Two selectable modes:

**Mode 0 — Degenerate Person**
- **Range:** 25 blocks (targeting distance).
- Targets a living entity and creates a hostile clone of them.
- **Clone Duration:** 5 minutes.
- **Clone Behavior:** The clone targets and attacks the original entity.
- **Clone Properties:**
  - Copies the original entity's data and characteristics.
  - Clones cannot drop items or experience.
- **Construct Severance:** All existing constructs belonging to the target are permanently freed:
  - Marionettes lose their controller and become hostile.
  - Avatars lose their original owner.
  - Historical Void summons are released, and their owner's summon slots are restored.
  - Subordinates lose their controller and become hostile.
  - All existing alliances between the constructs and their former master are removed.
- **Target Restrictions:**
  - Sun Pathway Beyonders of Sequence 4 or higher are immune.
  - Targets immune to degeneration cannot be affected.

**Mode 1 — Degenerate Area**
- **Radius:** 25 blocks around the caster.
- **Duration:** 60 seconds.
- Creates a temporary degeneration zone that affects nearby living entities and their constructs.
- **Construct Severance:**
  - Frees constructs belonging to affected entities.
  - Marionettes, Avatars, Historical Void summons, and Subordinates permanently lose their control connections.
  - Frees constructs without making them exclusively hostile to their former master.
  - Freed constructs instead attack the nearest living entity.
- **Clone Creation:**
  - Creates hostile clones of nearby players and Beyonders.
  - Clones target their original counterparts.
  - Non-Beyonder entities do not receive clones.
  - Clones created through this mode last for the remaining duration of the degeneration zone.
- **Sun Immunity:** Sun Pathway Beyonders of Sequence 4 or higher are immune to degeneration.

---

### Flames of the Abyss
**Sequence Requirement:** 1
**Spirituality Cost:** 800
**Cooldown:** 10 seconds

Two selectable modes:

**Mode 0 — Meteor Rain**
- Fires **8 meteors** staggered every 15 ticks (over ~5 seconds).
- Each meteor has a **16-block explosion radius** and **2.5× knockback**.
- **Hits:** **1 hit per meteor** — up to 8 total
- **Damage per meteor:** **~64 damage**.

**Mode 1 — Abyss Pillars**
- **Radius:** 18 blocks
- **Hits:** **1 hit** (direct damage burst) + pillar spawns
- **Damage:** **~54.9 damage per hit**.
- Spawns **12 pillars** in a ring (3–10 blocks out), then **20 random pillars** within 16 blocks at tick 12.
- Applies to all nearby entities:
    - **Poison:** Level 4, 20 seconds
    - **Wither:** Level 1, 6 seconds
    - **Slowness:** Level 3, 10 seconds
    - **Blindness:** Level 0, 5 seconds

---

### Malice Seed
**Sequence Requirement:** 2
**Spirituality Cost:** 1750
**Cooldown:** 100 seconds
*(Cannot be copied, or replicated)*

- **Range:** 25 blocks
- Plants an invisible seed inside a target. Each caster can have one seed per target.
- **Infection Chance:** 25% base, increased by 25% per Sequence the target is weaker and decreased by 25% per Sequence the target is stronger. Halved against Tyrant, Sun, Twilight Giant, and Abyss pathways.
- **Sun Immunity:** Sun pathway Beyonders of Sequence 4 or higher cannot be infected.
- **Backfire:** If the target is significantly stronger, the caster takes **10 damage** and **Losing Control (Level 4, 5 seconds)**.
- **Growth Interval:** One phase every 10 minutes normally, up to 3× faster depending on the target's sanity.
- **Maximum Phases:** Phase 3 (Sequences 2-1), Phase 4 (Sequence 0).
- **Phase 2:** Allows whispering messages to infected players only, disguised as another nearby player.
- **Phase 3:** Allows sending messages using the target's name and projecting the caster's camera onto them.
- **Phase 4(Sequence 0 only):** Allows possession of the target and direct control.
- **Detonation:** Deals degeneration damage based on target max health, Sequence difference, and growth phase. Ends possession and drains 5% sanity from nearby entities within 6 blocks.
- **Resurrection:** If the caster dies while a seed is active:
    - Death is cancelled and the caster is healed to 50% max health.
    - The caster teleports to the infected target.
    - The target takes degeneration damage based on growth and Sequence difference.
    - The seed is removed.
- **Death Restrictions:** Corruption, Information Destruction, and Losing Control Damage types bypass resurrection and remove the caster's seeds as well.
- **Purification/Baptism/Placate:** Can remove seeds or reduce their growth by one phase.
- **Seed Detection:** Sun, Visionary, and Twilight Giant pathways can detect seeds more easily every other Pathway needs to be at least one seq higher than the cast to detect the seed.
- **Concealment:** Will Hide the Target from the caster preventing them from using the seed to Resurrect

---

### Fear Aura
**Sequence Requirement:** 2
**Spirituality Cost:** 1000
**Cooldown:** 30 seconds
*(Cannot be copied)*

- **Radius:** 20 blocks
- **Duration:** 30 seconds (600 ticks)
- **Effect Interval:** Every tick
- Applies to all nearby entities each tick:
    - **Darkness:** Level 5, 1.5 seconds
    - **Blindness:** Level 4, 1 second
    - **Slowness:** Level 4, 1 second
    - **−60% damage modifier**
- **Sanity Drain:** −0.0033 per tick per entity.
- **Damage (vs. weaker targets only):** **~10.9 damage every 10 ticks** — **60 hits** over the full duration (~21.8 base DPS).
- **Purification Interaction:** Fully suppressed.

---

### Corrupting Voice
**Sequence Requirement:** 3
**Spirituality Cost:** 0 (toggle)
*(Cannot be copied, replicated, or used by NPCs)*

- **Range:** 50 blocks
- **Chat Cooldown:** 3 seconds between activations
- While active, each chat message sent by the caster deals damage and applies effects to all nearby entities:
    - **Damage:** `(2 + characters × 0.5) × 2` — scales with message length, capped at 30 characters (max **~32 damage** per message).
    - Applies **3 random negative effects** per target, drawn from: Slowness, Weakness, Blindness, Nausea, Hunger, Wither, Poison, Mining Fatigue, Losing Control. Random duration (10–30 seconds) and amplifier (0–4).

---

### Demonic Spells
**Sequence Requirement:** 4
**Spirituality Cost:** 400
**Cooldown:** 3 seconds

Three selectable modes:

**Mode 0 — Acid Swamp**
- **Radius:** 15 blocks
- **Duration:** 8 seconds (160 ticks)
- **Hits:** **8 hits** — one every 20 ticks (~20.8 base DPS)
- **Damage:** **~20.8 damage per hit**.
- Applies every hit to entities in range:
    - **Poison:** Level 2, 6 seconds
    - **Wither:** Level 1, 4 seconds
    - **Slowness:** Level 2, 4 seconds
- **Purification Interaction:** Cancels damage.

**Mode 1 — Filthy Illusion**
- Grants the caster **Invisibility** for 8 seconds.
- Spawns a **decoy clone** at the caster's position that lasts 5 seconds, then explodes:
    - **Explosion radius:** 15 blocks
    - **Damage:** **~20.2 damage**.
    - **Knockback:** 1.5×
- **Light_strong Interaction:** Destroys the clone early.

**Mode 2 — Hellfire Wall**
- **Radius:** 13 blocks (wall ring, ~164 barrier blocks, 18 blocks tall)
- **Duration:** 8 seconds (160 ticks)
- **Hit Interval:** Every 5 ticks (entities between 11–15 blocks from center)
- **Hits:** Up to **32 hits** over the full duration
- **Damage:** **~19.6 damage per hit**.

**Mode 3 — Projection**
- Allows the caster to use the **Projection** ability from Devil Worship.
- Can only be activated by players.
- Uses the existing Devil Worship Projection mechanics.

---

### Desire Control
**Sequence Requirement:** 4
**Spirituality Cost:** 150
**Cooldown:** 10 seconds
*(Cannot be copied or replicated)*

Two selectable modes:

**Mode 0 — Single Target**
- **Range:** 25 blocks
- **Duration:** 8 seconds (if target has sanity), 6 seconds otherwise
- Applies to target:
    - **Losing Control:** Level 1–4 (scales with sequence difference), for the duration
    - **Weakness:** Level 2, for the duration
- **Sanity Drain:** −0.3 × sequence multiplier (instant).

**Mode 1 — AOE**
- **Radius:** 20 blocks
- **Duration:** 6 seconds
- Applies to all nearby entities:
    - **Losing Control:** Level 0–3 (1 less than single-target equivalent)
    - **Nausea:** Level 1, 4 seconds
    - **Slowness:** Level 2, 4 seconds
- **Sanity Drain:** −0.15 × sequence multiplier (instant).

---

### Mind Fog
**Sequence Requirement:** 4
**Spirituality Cost:** 25 per tick (toggle)
*(Cannot be copied, replicated, or used by NPCs)*

- **Radius:** 20 blocks
- **Effect Interval:** Every tick
- Each tick, each entity in range:
    - **Sanity Drain:** −0.05
    - **20% chance** of receiving one random effect (5 seconds each): Slowness I, Weakness I, Blindness I, Nausea I, Hunger II, or Wither I
- **Purification / Calming Interaction:** Cancels effect.

---

### Avatar of Desire
**Sequence Requirement:** 5
**Spirituality Cost:** 0 (toggle)
*(Cannot be copied, replicated, or used in artifacts)*

- Transforms the caster into a miniaturized form (scale 0.3×).
- Grants **Speed VIII** continuously while active.
- **Radius:** 3.75 blocks
- Applies **Losing Control** to nearby entities each tick:
    - Significantly weaker target: **Level 5, 10 seconds**
    - Significantly stronger target: Effect reflects onto caster (**Level 1, 2 seconds**) and the ability cancels.
    - Equal target: **Level 2–3, 5 seconds**
- **Purification Interaction:** Cancels the transformation.

---

### Defiling Seed
**Sequence Requirement:** 5
**Spirituality Cost:** 60
**Cooldown:** 7 seconds
*(Cannot be copied)*

- **Range:** 25 blocks
- Plants a seed in the target. Cannot be applied if already defiled.
- **Backfire:** If the target is significantly stronger, the caster takes **10 damage** and **Losing Control (Level 3, 5 seconds)**.
- **Duration:** 2 minutes (2400 ticks); ticks every 8 ticks.
- Each interval has a random chance (~14%) of dealing **~2 × sequence multiplier damage**, or inflicting **Losing Control** or **Slowness (Level 2–6, 9 seconds)**.

---

### Desire Symbiosis
**Sequence Requirement:** 5
**Spirituality Cost:** 300
**Cooldown:** 100 seconds
*(Requires the Curseling bloodline. Cannot be copied, replicated, stolen, shared, or used by NPCs. Can be used in artifacts.)*

- **Range:** 5–10 blocks (players only).
- **Target Restriction:** Target must be equal or weaker in Sequence.
- **Channel:** Hold the ability for **5 seconds** while keeping the target in range.
  - Releasing for more than 15 ticks or leaving the range fails the channel.
  - **Fail Lockout:** 10 minutes per caster and target.
  - If the target dies or leaves, the channel ends with no lockout.
- **Link:** On success, the target is given one random **Desire**. The target is told the desire but not who linked it.
  - **Kill Mob:** Zombie, Skeleton, Spider, Creeper, or Enderman.
  - **Gain Resource:** Diamond, Gold Ingot, Emerald, Netherite Scrap, or Lapis Lazuli (count must exceed the count at link time).
  - **Approach Player:** Stand within 2.5 blocks of another player (not the caster, not spectators).
- **Link Effect:** While linked, damage dealt to the caster by the target cannot reduce the caster below **1 health**.
- Each caster can only have one link at a time.
- **Link Duration:** Up to 20 minutes.
- **Link Ends When:**
  - The desire is fulfilled.
  - Either side dies.
  - **Cleansing** or **Purification**.

---
### Contract
**Sequence Requirement:** 6  
**Spirituality Cost:** 0
*(Cannot be copied, replicated, shared, or stolen)*

Three selectable modes:

**Mode 0 - Make Contract:**

Opens the Contract Builder.

- Click vocabulary terms to append them to the contract (no typing or drag-and-drop).
- **Shift-activating** opens an explanation screen covering contract forms, soul mechanics, and wording loopholes.
- Four buttons: **Sign as Party A**, **Sign as Party B**, **Leave Blank**, and **Clear**.
- Signing immediately creates a Contract Item.
- Contracts can have one or both party roles unassigned. They remain inactive until both parties are assigned.
- The first available role (Party A before Party B) is filled first.
- Right-clicking another player while holding an unassigned Contract Item sends them a contract request. Typing **"I accept"** accepts, while **"I decline"** cancels.
- Both parties receive the finalized contract terms in chat once complete.

**Contract Forms:**
- **Standard:** Exchanges items, souls, or combinations of both.
- **Return (IOU):** Creates an unconditional item debt, with the debtor's soul as collateral.
- **Return (Release):** Releases a soul currently held by the caster, optionally for payment.
- **Killing:** Rewards the killer when the specified victim dies.
- **Bind Life & Death:** Links two parties' lives for a resource paid forever or until optional duration expires.
- **Digest:** Trades Beyonder digestion progress between parties.

**Resources & Wording:**
- Item resources require a quantity and item name.
- Soul resources must specify their owner (e.g. "Dev's soul").
- Killing Contracts can be fulfilled by any entity bearing the specified victim's name, including mobs, shapeshifters, and players.
- Item obligations are fulfilled when the owed party possesses the required item.

**Soul Mechanics:**
- A player can only have **one pledged soul** across all active contracts.
- Holding a soul does not prevent its owner from harming the holder.
- Consuming a bound soul kills its owner and grants the holder **half the owner's Physical Enhancements** as a temporary boost.
- Soul consumption also applies sanity drain scaling with the Sequence difference until the owner's death.
- **IOU Foreclosure:** Creditors can forcibly claim the debtor's soul while the debt remains unpaid. Payment automatically releases the pledge.

**Life-and-Death Contracts:**
- While bonded and paid, either party's death instantly kills the other.
- Resurrection Abilities can bypass this.
- If the duration expires first, the bond ends without triggering the death-link.
- If a linked partner is offline when the bond triggers, their death is deferred until they next log in.

**Digest Contracts:**
- The giving party loses the agreed digestion progress once reached.
- The receiving party gains digestion scaled.

**NPC Contracts:**
- Only Party A can offer an unassigned contract to an NPC.
- NPCs must be willing to bargain; hostile or unwilling creatures attack instead.
- NPCs only accept **Standard** and **Killing** contracts.
- An NPC contract must claim exactly the NPC's soul. The other contract term must be an item payment or empty.
- NPCs cannot pledge souls already bound to another contract.
- Standard payments must match the NPC's desired item and meet or exceed the requested quantity.
- Payments are consumed directly from Party A's inventory, not transferred to the NPC.
- Once payment is completed, the NPC's soul becomes pledged and can be claimed by right-clicking the Contract Item.
- NPCs without custom names receive randomly generated names upon accepting.

**NPC Killing Contracts:**
- Some NPCs request the death of a specific villager instead of item payment.
- Party A must be the killer, the victim cannot be a player, and the victim's name must match the NPC's requested target.
- The Abyss generates a persistent villager matching the requested profession, level, and name between 30 and 100 blocks away.
- Only Party A can fulfill the request.
- If another entity kills the target, a replacement is generated within 100 blocks.
- If the contracted NPC dies before all terms are fulfilled, the contract is destroyed and its soul pledge released.
- If all terms are fulfilled, the Contract Item survives the NPC's death.

**Mode 1 - Destroy Unfinished Contract:**

Destroy an unsigned Contract Item held in your main hand.

- Only contracts missing at least one party assignment can be destroyed this way.
- Fully signed contracts cannot be destroyed using this mode.
- The Contract Item is immediately removed.

**Mode 2 - Check Desire:**

Look at a non-player creature within **8 blocks** to inspect its desires.

- Reveals what the NPC wants, including requested items or killing requests.
- Displays the reason behind its desire.
- Helps determine which contract terms will satisfy the NPC.

**Voiding Contracts:**
- Destroying a Contract Item you do not own requires being **2 full Sequences stronger** than its original caster at creation.
- Purification pathways (Tyrant, Sun, Twilight Giant, Abyss) only require **1 Sequence stronger**.
- Voiding cancels active drains and returns or transfers pledged souls according to the Release Transfer rule.

**Tooltip:**
Displays contract type, both parties, each term's pending/fulfilled status, and remaining expiry time for Life-and-Death contracts.
---

### Devil Transformation
**Sequence Requirement:** 6
**Status:** *Not yet implemented.*

---

### Flame Cage
**Sequence Requirement:** 6
**Spirituality Cost:**  150 
**Cooldown:** 60 seconds
*(Requires the Flame Devil bloodline.)*

- **Range:** 20 blocks .
- **Radius:** 5 
- **Duration:** 6 seconds
- **Hit Interval:** Every 3 ticks
- **Damage:** **~0.65 damage per hit**.
- **Cage Wall:** Targets that reach the edge of the cage are pushed back inward and given **Slowness (Level 5, 0.3 seconds)**, refreshed every interval.
- **Burning:** Each interval, every target inside has a **20% chance** of being set on fire for 3 seconds.

---

### Flame Spells
**Sequence Requirement:** 6
**Spirituality Cost:** 30
**Cooldown:** 1.75 seconds

*(Requires the Flame Devil bloodline)*

Two selectable modes:

**Mode 0 — Sulfur Fireball**
- **Throws:** 3 Fireballs
- **Range:** 50 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **~13.4 damage per hit**.
- **Projectile Speed:** 1.2 blocks/tick.
- **Block Destruction:** Respects server griefing setting.

**Mode 1 — Volcanic Eruption**
- **Radius:** 5 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **~14.3 damage per hit**.
- Sets targets on fire for **3 seconds**.
- Launches falling magma/basalt blocks from two circles (radii 3 and 5) if griefing is enabled.

---

### Language of Foulness
**Sequence Requirement:** 6
**Spirituality Cost:** 100
**Cooldown:** 6 seconds

- **Range:** 15 blocks

Six selectable modes. Sequences 6–5 unlock the first three modes; Sequence 4 and above unlock all six.

**Mode 0 — Slow**
- **Range:** AOE, 6–30 blocks (scales with sequence).
- **Duration:** 8 seconds (scales with multiplier and foulness).
- Immobilizes targets by resetting their velocity every tick.
- **Slowness:** Level 11, 2 seconds (refreshed every tick).
- Significantly stronger targets are affected for a shorter duration.

**Mode 1 — Corruption**
- **Range:** AOE, 6–30 blocks.
- **Duration:** 8 seconds (scales with multiplier and foulness).
- Cancelled if the target is significantly stronger.
- Applies once:
  - **Nausea:** Level 2, 8 seconds.
  - **Weakness:** Level 2, 8 seconds.
  - **Losing Control:** Level 1–3 (random), 8 seconds.

**Mode 2 — Death**
- **Range:** 15 blocks × multiplier scaling.
- **Duration:** 2 seconds.
- **Effect Interval:** Every tick.
- Cancelled if the target is significantly stronger.
- Applies **Wither (Level 4, duration scales with foulness)** every tick.
- **1 in 8 chance per tick** of dealing damage.
- **Damage per proc:** 14 × foulness multiplier.

**Mode 3 — Confusion**
- **Range:** AOE, 6–30 blocks.
- **Duration:** 2 seconds (scales with foulness).
- Cancelled if the target is significantly stronger.
- Seals all target abilities.
- Immobilizes the target and prevents jumping.

**Mode 4 — Sloth**
- **Range:** AOE, 6–30 blocks.
- **Duration:** 8 seconds (scales with foulness).
- Cancelled if the target is significantly stronger.
- Applies **Mining Fatigue (Level 3)**.
- Delays ability activation by 1 second.

**Mode 5 — Blasphemy**
- **Range:** AOE, 6–30 blocks.
- Cancelled if the target is significantly stronger.
- Recites the honorific name of another player, or a random fallback honorific if none are available.
- Each line is spoken every 1.25 seconds.
- Triggers the target's prayer handler using the spoken lines.

---

### Corrodling Ability
**Sequence Requirement:** 6
**Spirituality Cost:** 80
**Cooldown:** 5 seconds
*(Requires the Corroder bloodline.)*

Two selectable modes:

**Mode 0 — Corroding Flames**
- **Radius:** 2.75 × multiplier blocks
- **Hits:** **1 hit** per cast
- **Damage:** **~14.5 damage per hit** (Corrosion damage).
- Applies to everything hit (allies excluded):
  - **Corroded:** Level 0, 10 seconds
  - **Wither:** Level 1, 8 seconds × max(multiplier / 2, 1) (3-block radius)
- Leaves a temporary light block for ~1.25 seconds.
- **Purification Interaction:** Prevents Wither and Corroded. Damage is still dealt.

**Mode 1 — Dissolving Mist**
- **Radius:** 15 blocks (follows the caster)
- **Duration:** 15 seconds × multiplier
- **Hit Interval:** Every 20 ticks
- **Damage:** **~1.45 damage per hit** (base damage ÷ 10 × poison damage multiplier, Corrosion damage).
- Applies every pulse to all nearby entities (allies excluded from marking):
  - **Poison:** Level 1, 2 seconds
  - **Corroded:** Level 0, 3 seconds
  - **Dissolved Mark:** +10% damage taken from all sources while in the mist and for 3 seconds after.
- **Purification / Cleansing Interaction:** Cancels the pulse while the caster stands in it.
- **Mind Rotter Interaction:** Damage is multiplied by 1.25×.

### Curseling Curse
**Sequence Requirement:** 6
**Spirituality Cost:** 300
**Cooldown:** 120 seconds
*(Requires the Curseling bloodline)*

- **Requirement:** Must hold a **Blood** item owned by the target in the off-hand. Blood is consumed per use.
- **Range:** Unlimited (finds the Blood's owner in any loaded dimension).
- **Duration:** 8 seconds × max(multiplier, 1).
- **Tick Interval:** Every 12 ticks.
- Each tick applies to the target:
  - **Spirituality Drain:** −250
  - **Sanity Drain:** −0.03
- **Backfire:** If the target is significantly stronger, the caster takes **10 damage** and **Losing Control (Level 3, 5 seconds)**. Blood is not consumed.
- Non-Beyonder targets count as Sequence 10.
- **Cleansing Interaction:** Ends the curse early. The curse also ends if the target dies.
- **Foulness Bonus:** Curselings deal **1.5× damage and duration** with Language of Foulness.

---

### Blood Drop
**Sequence Requirement:** 6
**Spirituality Cost:** 0
*(Requires the Curseling bloodline)*

- While active, each hit that deals damage to a target within **2 blocks** has a **40% chance** to drop a **Blood** item on the victim.
- The Blood is tagged with the victim's identity.

### Sword of Lava
**Sequence Requirement:** 6
**Spirituality Cost:** 300
**Cooldown:** 60 seconds
*(Requires the Flame Devil bloodline)*

- **Conjure:** Places a **Lava Sword** in an empty hotbar slot (fails if the hotbar is full).
- **Dismiss:** Using the ability again while a Lava Sword exists removes it.
- **Sword Melee Damage:**
  - **Sequence 6–5:** 7
  - **Sequence 4–3:** 10
  - **Sequence 2–0:** 13
- **Item Restrictions:** Cannot be tossed, is removed from death drops, and is removed on login and logout.
- **Lava Wave Projectile** (fired with the sword):
  - **Hits:** **1 hit** per target
  - **Damage:** **15 damage per hit** .
  - **Projectile Speed:** 1.4 blocks/tick, lasts 38 ticks.
  - Sets targets on fire for **5 seconds** (players only if griefing is enabled).
  - **Durability Cost:** 12 per throw

---

### Phantom Form
**Sequence Requirement:** 6
**Spirituality Cost:** 35
**Cooldown:** 60 seconds (starts when the form ends)
*(Requires the Phantom bloodline)*

- Turns the caster into an invisible ghost. Grants **Invisibility** and cancels fall damage.
- **Damage Immunity:** Immune to normal damage. Only Beyonder ability damage can hurt a ghost, and it **breaks the form**.
- **Offense:** Normal attacks deal no damage. Ability damage can still hit.
- **World Interaction:** Cannot use or break blocks, use items, interact with entities, or attack.
- **Mob Targeting:** Normal mobs cannot target the ghost. Beyonder NPCs can.
- **Ability Use:**
  - **Sequence 6:** Cannot use abilities while a ghost.
  - **Sequence 5 and above (Wraith):** Can use abilities while a ghost.
- **Walls:** Inside blocks the caster gets **Blindness (Level 11)**, removed when clear.
- **Form End:** If inside blocks, teleports the caster to the nearest free space.

---

### Skin Harvest
**Sequence Requirement:** 6
**Spirituality Cost:** 10
*(Requires the Shapeshifter bloodline)*

- While active, kills made by the caster on humanoids drop a **Skin Mask** of the victim.
- **Valid Victims:** Players, Zombies, Husks, Drowned, Piglins, Pillagers, Villagers, and Beyonder NPCs.
- **Upgraded Masks:** Shapeshifters at or above the upgrade Sequence produce upgraded masks that also shift your spirit body.
- **Mask Form:** Wearing a mask changes the wearer's appearance. The form breaks after **20 total damage** taken, or if the wearer transforms.

---

### Devil Worship
**Sequence Requirement:** 7
**Spirituality Cost:** 100
**Cooldown:** 3 seconds

Two selectable modes:

**Mode 1 - Select Mob:**

Select a mob within **30 blocks** as your preferred tribute.

Valid targets:
- Villagers
- Pillagers
- Piglins
- Beyonder NPCs
- Players

Killing your selected target increases Devil Pleasure.

| Target | Kills for 100% |
|---|---:|
| Villagers | 100 |
| Pillagers | 100 |
| Piglins | 50 |
| Beyonder NPCs | 25 |
| Players | 10 |

- Changing your tribute resets Devil Pleasure.
- Changing tribute has a **30-minute cooldown**.
- Devil Pleasure is capped at 100%.

**Mode 2 - Summon Devil:**

At 100% Devil Pleasure, summon a Devil and choose a mission.

Available missions:
- **Kill Player:** Hunts a selected player.
- **Protection:** Guards you for 10 minutes.
- **Raid:** Attacks a faction and retrieves loot.
- **Seek:** Searches for a Beyonder characteristic, recipe, or sub-ingredient.

**Devil Summoning:**
- Summoning takes 20 seconds.
- Other players can use Projection to answer the ritual.
- A summoned Devil has a chance to escape control.
- Lower-sequence Devils have a greater chance of answering.
- Devil Pleasure is consumed when summoning.

**Devil Sequences:**

| Sequence | Summon Chance | Escape Chance |
|---|---:|---:|
| 6 | 60% | 20% |
| 5 | 25% | 40% |
| 4 | 15% | 60% |

Higher-sequence Devils have better mission success chances.

**Projection:**
Other players can answer certain Devil Worship rituals using Projection.
- Responders can take control of their summoned projection.
- Successful missions grant digestion bonuses.
- Digestion bonus depends on the difference between the responder's sequence and the Devil's rolled sequence.
- Raid and Seek missions cannot have the Responders take control of the Projection.
---
### Demonic Attribute
**Sequence Requirement:** 8
**Spirituality Cost:** 17
**Cooldown:** 7 seconds
- **Unlocked Abilities:** Slow + 2 randomly assigned abilities from Toxic Smoke, Poisonous Flame, Curse, and Sink Into Ground.
- **Range:** 20 blocks (targeted abilities).

Three selectable modes:

**Mode 0 — Slow**
- **Duration:** 4 seconds
- **Effect Interval:** Every tick
- Continuously stops the target's movement.
- Applies **Slowness (Level 3, 2 seconds)**.

**Mode 1 — Random Ability 1**

One of four randomly assigned abilities:
- **Toxic Smoke**
  - **Radius:** 6.5 × multiplier blocks
  - **Duration:** 5 seconds × multiplier
  - **Hit Interval:** Every 6 ticks
  - **Damage:** 30% of base damage × poison damage multiplier per hit.
  - Applies **Poison (Level 2, 1.5 seconds)** and **Blindness (Level 1, 0.5 seconds)**.
  - **Burning Interaction:** Explodes, dealing 115% base damage in a 9-block radius.
  - **Purification Interaction:** Cancels the smoke.

- **Poisonous Flame**
  - **Damage Radius:** 2.75 × multiplier blocks
  - **Damage:** 8.5 × poison damage multiplier.
  - Applies **Poison (Level 3, 8–24 seconds)** unless purified.
  - **Water Interaction:** Extinguishes the flame.
  - **Purification Interaction:** Prevents poison application.

- **Curse**
  - **Range:** 20 blocks
  - Deals **4 damage**.
  - Applies **Nausea (Level 2, 5 seconds)** and **Poison (Level 2, 5 seconds)**.

- **Sink Into Ground**
  - **Range:** 20 blocks (single target or AOE).
  - **Duration:** 10 seconds
  - **Hit Interval:** Every 10 ticks
  - **Damage:** 8.5 per hit against a single target, or 85% of base damage per hit against multiple targets.
  - Applies a **−80% damage modifier**.
  - Gradually pulls targets **1 block underground** over the duration.

**Mode 2 — Random Ability 2**
- Unlocks a second randomly assigned ability from the same four abilities.
- Cannot be the same ability as Mode 1.
---

## Passive Abilities

---

### Physical Enhancements (Abyss)
**Sequence Requirement:** 9

Includes **Fire Resistance** at Seq 6 and below. No Night Vision at any sequence.

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration | Other |
|----------|----------|------------|-------|--------------|--------------|-------|
| 9        | +1       | —          | +1    | —            | —            | — |
| 8        | +2       | —          | +2    | +5           | —            | — |
| 7        | +2       | —          | +2    | +6           | +1           | — |
| 6        | +3       | +3         | +3    | +7           | +2           | Fire Resistance +1 |
| 5        | +3       | +4         | +3    | +9           | +2           | Fire Resistance +2 |
| 4        | +4       | +8         | +4    | +18          | +3           | Fire Resistance +2 |
| 3        | +4       | +9         | +4    | +19          | +3           | Fire Resistance +3 |
| 2        | +5       | +12        | +5    | +27          | +4           | Fire Resistance +3 |
| 1        | +5       | +13        | +5    | +32          | +4           | Fire Resistance +4 |
| 0        | +6       | +14        | +6    | +47          | +6           | Fire Resistance +6 |

---

### Sin Lord
**Sequence Requirement:** 1

- **Passive:** Exerts a constant sanity-draining influence over nearby players who have committed enough kills.
- **Range:** 16 blocks.
- **Kill Requirement:** At least 50 kill points.
- **Kill Point Calculation:**
  - Player kills: 1 point each.
  - Villager kills: 1 point per 40 kills.
  - Beyonder NPC kills: 1 point per 20 kills.
- **Sanity Drain:** 0.001 base sanity damage per tick, adjusted by Sequence difference.
- **Kill Scaling:** Sanity drain increases based on the target's kill count:
  - Every 50 kill points grants an additional multiplier.
- **Immunity:**
  - Abyss pathway Beyonders of Sequence 2 or higher.
  - Sun pathway Beyonders of Sequence 4 or higher.
- **Targeting Restrictions:** Only affects targets that can be legally targeted by the caster.
- Targets with greater or equal kill points than the caster are unaffected.

---

### Malice Authority
**Sequence Requirement:** 2

- **Passive:** Provides resistance to **Losing Control** damage.
- Damage reduction depends on the Attacker's Sequence:
  - **Sequence 3 and below:** Completely negates Losing Control damage.
  - **Sequence 2:** Reduces Losing Control damage by 50%.
  - **Sequence 1:** Reduces Losing Control damage by 25%.

---

### Domain of the Body
**Sequence Requirement:** 2

- **Passive:** Regenerates **2 × (3 − Sequence)** health every second.
  - **Sequence 2:** +2 health/second.
  - **Sequence 1:** +4 health/second.
  - **Sequence 0:** +6 health/second.
- **Purification Interaction:** Taking Purification damage disables health regeneration for 40 seconds.
- **Retaliation:** When damaged, releases a corrosive retaliation against all nearby living entities within 16 blocks.
  - **Corrosion Damage:** 3 damage.
  - **Sanity Damage:** 1.5 base sanity damage, adjusted by Sequence difference.
  - **Maximum Sanity Loss:** 0.15 per target per retaliation.
  - **Cooldown:** 20 seconds.
- Retaliation can affect allies and other nearby living entities.

---

### Undying Blood
**Sequence Requirement:** 2

- **Passive:** Stores a reserve of blood that allows the caster to resurrect upon death.
- **Blood Capacity:**

| Sequence | Blood Capacity |
|----------|---------------:|
| 2        | 1,000 |
| 1        | 1,500 |
| 0        | 2,000 |

- **Resurrection:** When killed, automatically resurrects if sufficient blood is available.
  - Restores **50% maximum health**.
  - Removes fire and fall damage buildup.
  - Restores air supply.
  - Removes all harmful status effects.
  - Grants **Resistance V for 3 seconds**.
  - Consumes blood according to the damage source.
- **Resurrection Cost:** 250 base blood.
- **Damage Source Multipliers:**
  - **Explosions:** ×1.5
  - **Lightning:** ×1.5
  - **Fire:** ×1.5
  - **Corrosion:** ×1.5
  - **Fall Damage:** ×0.5
  - **Drowning:** ×0.5
  - **Other Damage:** ×1.0
- **Purification Interaction:** Purification damage drains blood at a rate of 1 blood per tick.
- **Purification Death:** Dying to Purification permanently removes the remaining blood reserve and prevents resurrection.
- **Blood Recovery:** Killing entities restores blood.
  - **Players:** Base gain is 25% of maximum blood capacity, adjusted by Sequence difference.
  - **Beyonder NPCs:** Same calculation as players.
  - **Ordinary Mobs:** Grant a reduced amount based on the caster's Sequence.
  - **Powerful Mobs:** Mobs with more than 100 maximum health count as Sequence 4.
  - **Ordinary Mobs:** Count as half a Sequence 9 for blood gain.
- **Restrictions:**
  - Cannot gain blood from killing summoned Devils.
  - Resurrection is unavailable if the blood reserve is insufficient.

---

### Word Immunity
**Sequence Requirement:** 3

- **Passive:** Blocks the application of **Blindness** and **Nausea** effects entirely.
- Actively removes these effects every tick if they somehow get applied.

---

### Demon of the Body
**Sequence Requirement:** 4

- **Passive:** Grants additional physical enhancements continuously.

---

### Mind Rotter
**Sequence Requirement:** 5
*(Requires the Corroder bloodline)*

- **Poison Damage:** Plague damage deals **1.25× damage** more.
- **Mind Protection:** Blocks mind invasion from attackers of equal or weaker Sequence.
- **Plague Immunity:** Immune to Mental Plague effects from owners of equal or weaker Sequence.
- **Retaliation:** When a protected invasion is attempted:
  - **Corrosion Damage:** **~15 damage** to the invader.
  - **Nausea:** Level 3, 10 seconds.
  - **Cooldown:** 1 second per invader.
- Allies are never punished.

---

### Filth Flame Spirit
**Sequence Requirement:** 5
*(Requires the Flame Devil bloodline)*

- **Fire Damage:** Fire Damage deals **1.25× damage** more.
- **Spirit Shield:** Blocks Spirt Body invasion from attackers of equal or weaker Sequence.
- **Retaliation:** When a shielded invasion is attempted:
  - **Filth Damage:** 12.5 damage to the invader.
  - **Burning:** 2 seconds.
  - **Cooldown:** 1 second per invader.
- Allies are never stopped or punished.

---

### Shadow Shift
**Sequence Requirement:** 6
*(Requires the Shadow Shifter bloodline)*

- **Passive:** Triggers when a hit leaves the caster at **20% health or lower**.
- **Cooldown:** 10 minutes.
- **Escape:** Teleports the caster **100 blocks** directly away from where they are facing, to the nearest safe spot.
- **Shadow Clone:** Leaves an Avatar clone with the caster's name for **60 seconds**, then it is destroyed.
- **Mob Redirect:** Mobs within 24 blocks targeting the caster switch to the clone.
- Grants the caster:
  - **Invisibility:** 6 seconds
  - **Speed IV:** 4 seconds
- Clones never have a bloodline.

---

### Curse Resistance
**Sequence Requirement:** 6

- **Passive:** Reduces damage received from **Curse** damage sources.
- **Damage Modifier:** Damage is multiplied by `max(0, 1 + sequence difference × 0.25)`.
- **Sequence Difference:** Target's Sequence − Attacker's Sequence.
- Damage increases when the attacker is stronger and decreases when the attacker is weaker.

---

### Fire Resistance (Abyss)
**Sequence Requirement:** 6

- **Passive:** Reduces damage received from **Fire** damage sources.
- **Damage Modifier:** Damage is multiplied by `max(0, 1 + sequence difference × 0.25)`.
- **Sequence Difference:** Target's Sequence − Attacker's Sequence.
- Damage increases when the attacker is stronger and decreases when the attacker is weaker.

---

### Poison Resistance
**Sequence Requirement:** 6

- **Passive:** Completely removes **Poison** effects every tick.
- **Damage Resistance:** Reduces damage received from **Plague** damage sources.
- **Damage Modifier:** Damage is multiplied by `max(0, 1 + sequence difference × 0.25)`.
- **Sequence Difference:** Target's Sequence − Attacker's Sequence.
- Damage increases when the attacker is stronger and decreases when the attacker is weaker.
---

### Devil Bloodline
**Sequence Requirement:** 6

- **Passive:** Assigns the caster one of six randomly selected Devil Bloodlines.
- **Available Bloodlines:**
  - Shadow Shifter
  - Phantom
  - Shapeshifter
  - Curseling
  - Corroder
  - Flame Devil
- **Sequence 0:** Sequence 0 Abyss Beyonders gain access to all six bloodlines and their associated abilities.

---

### Abyss Mental Resistance
**Sequence Requirement:** 7

- **Passive:** Reduces incoming sanity drain.
- **Sanity Drain Reduction:**
  - Having Abyss Mental Resistance alone reduces sanity drain by **25%**.
  - Having both Malice Authority and Mental Resistance reduces sanity drain by **50%**.
- Abyss Mental Resistance only applies to users above Sequence 2.

---

### Criminal Proficiency
**Sequence Requirement:** 9

- **Passive:** Grants additional combat enhancements while holding a qualifying weapon in the main hand.
- **Valid Weapons:** Swords, Axes, Tridents, Bows, Crossbows, and Maces.
- Enhancements are removed when holding an invalid weapon.

---