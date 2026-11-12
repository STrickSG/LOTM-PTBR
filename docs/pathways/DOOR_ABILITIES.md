# Door Pathway Abilities

## Spirituality

Spirituality regenerates at **0.06% of max per tick** (1.2% per second) passively.

| Sequence | Max Spirituality | Regen/sec |
|----------|-----------------|-----------|
| 9        | 540             | 6.5/s     |
| 8        | 600             | 7.2/s     |
| 7        | 2,340           | 28.1/s    |
| 6        | 3,600           | 43.2/s    |
| 5        | 5,700           | 68.4/s    |
| 4        | 11,700          | 140.4/s   |
| 3        | 15,000          | 180.0/s   |
| 2        | 30,000          | 360.0/s   |
| 1        | 60,000          | 720.0/s   |
| 0        | 180,000         | 2,160.0/s |

---

## Recording and Replicating

The Door pathway has two signature mechanics for borrowing abilities from other Beyonders:

- **Recording** (Sequence 6): Watches for an ability being used within 15 blocks. On success (**50% chance**), stores a single-use copy of that ability. Fails if the ability cannot be copied (`canBeCopied = false`); backfires if the ability is more than 2 sequences stronger than the caster.

- **Replicating** (Sequence 2): A toggle that analyses abilities used within 20 blocks. After enough observed uses (1–20, depending on the ability's sequence), stores an **unlimited-use copy**. Fails if the ability cannot be replicated (`canBeReplicated = false`).

Recorded copies have 1 use. Replicated copies have unlimited uses.

---

## Active Abilities

---

### Sealing Authority
**Sequence Requirement:** 0
**Spirituality Cost:** 60,000
**Cooldown:** 10 seconds
*(Cannot be used by NPCs)*

Two selectable modes (the former *Make Trap* and *Seal Area* modes are disabled in code).

**Mode 0 — Seal Target**
- **Range:** standard ability range (`clamp(2^(9 − seq), 10, 200) × multiplier` → 200 × multiplier at Sequence 0).
- Seals the targeted entity inside a **barrier sphere** (radius = target's eye height, min 3 blocks) for **10 seconds**.
- While sealed: target is **completely immobile** (Slowness 101 every 4 ticks, velocity zeroed) and **all its abilities are sealed**; non-Beyonder mobs have their AI disabled.
- The seal breaks early if an **explosion** or **sealing_malfunction** interaction is possible at the target location.
- A target that is already sealed cannot be sealed again.

**Mode 1 — Lock Dimension**
- Seals the **current dimension** for **5 minutes** — no entity can travel into or out of it.
- Using the mode again in a sealed dimension unseals it.
- Cannot be used inside a Nightmare.

---

### Sealing Authority (Passive)
**Sequence Requirement:** 2

- All of the owner's Sealing effects (Sealing, Position: Seal) are treated as if cast **one sequence higher** (`max(0, seq − 1)`).
- At **Sequence 0**, the owner **cannot be sealed** at all — any ability-sealing applied to them is cancelled.

---

### Door Authority
**Sequence Requirement:** 0
**Spirituality Cost:** 60,000
**Cooldown:** 10 seconds

Two selectable modes. The selected effect lasts **5 minutes** and affects all doors in the dimension.

**Mode 0 — Malfunction**
- All doors **malfunction** — their open/close behavior is disrupted.

**Mode 1 — Strengthen**
- All doors are **strengthened** — right-clicking a door is cancelled (they cannot be opened normally).

---

### Space Fragmentation
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 12,000 · Seq 0: 22,500
**Cooldown:** Seq 1: 15 s · Seq 0: 5 s

Two selectable modes (Starfall is only available at **Sequence 0**). Both are holdable casts (2 s / 4 s).

**Mode 0 — Shatter Space**
- Centered on the caster. Spawns **9 afterimage copies** of the caster in a ring (radius **15**) and freezes time inside the ring (**0.001×** speed) for **10 seconds**.
- Every **10 ticks**, deals **15 × multiplier** space-destruction damage (base 6 × 2.5) to everything within 15 blocks.
- Entities in the band 15–25 blocks from the center are pulled inward.
- With griefing enabled, randomly breaks blocks inside the sphere every 10 ticks (1-in-30 chance per block).
- If more than half of the copies are destroyed, the shattered space collapses early.

**Mode 1 — Starfall** *(Sequence 0 only)*
- **Target Range:** `35 × multiplier` blocks.
- Builds up for **8 seconds**: every second deals **6 × multiplier** damage in a radius growing from 8 to 30 blocks, and pulls everything within 40 blocks toward the center (speed capped).
- With griefing enabled, carves an expanding hole from second 3 onward.
- At the end, a blast deals **60 × multiplier** damage within **40 blocks** and (with griefing) erases a ~32–37-block sphere of terrain.

---

### Space-Time Storm
**Sequence Requirement:** 0
**Spirituality Cost:** 50,000
**Cooldown:** 10 seconds
*(Cannot be copied)*

- **Target Range:** 60 blocks; **Damage Radius:** 35 blocks
- **Duration:** 12 seconds
- **Hit Interval:** Every 2 ticks
- **Hits:** **120 hits** over the full duration (~62 base DPS)
- **Damage:** **~6.2 damage per hit** (space damage type).
- Randomly converts blocks within the radius to Void or Air if griefing is enabled.

---

### Space-Time Labyrinth
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 20,000 · Seq 0: 40,000
**Cooldown:** Seq 1: 20 s · Seq 0: 10 s

- **Target Range:** 20 blocks.
- Opens a **mystical door** 6 blocks beside the target that drags them toward it for 1.25 seconds, then teleports them into the **Space-Time Labyrinth** dimension.
- Fails (only knocking the caster back) if the target is a **lower (stronger) sequence** than the caster.

---

### Position: Fragmentation
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 25,000 · Seq 0: 15,000
**Cooldown:** Seq 1: 30 s · Seq 0: 15 s

- Position Authority command (see **Position Authority** below): `position: fragmentation <player>`.
- Casts **Space Fragmentation — Shatter Space** centered on the named player, wherever they are.

---

### Black Hole
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 35,000 · Seq 0: 60,000
**Cooldown:** Seq 1: 100 s · Seq 0: 40 s
*(Cannot be copied)*

- **Target Range:** 27 blocks
- Spawns a **Black Hole entity** with a **10-block radius**.
- **Hit Interval:** Every tick
- **Damage:** **~5.7 damage per tick** (space damage type).
- Continuously pulls entities toward the black hole center.

---

### Player Teleportation
**Sequence Requirement:** 1
**Spirituality Cost:** Seq 1: 20,000 · Seq 0: 36,000
**Cooldown:** Seq 1: 10 s · Seq 0: 5 s
*(Cannot be copied, replicated, shared, or used by NPCs)*

- Teleports the caster directly to a selected online player (selected through the ability's sub-ability list).
- **Blocked if** the target is in the **Sefirah Castle**, the **Concealment World**, or the **Dream Maze**.
- The former concealment-power check is disabled.

---

### Position Authority
All Position abilities share the same mechanics:

- They are **not cast from the ability wheel**. The caster types a chat message starting with `position:` followed by the command and a player name, e.g. `position: to me Steve`. The message is not sent to chat.
- After the command, a **2-second cast** (progress bar) runs; the target receives a "ripple" warning. When the cast finishes, cost and cooldown are applied.
- Fails if the target cannot be found or watched (see **Dimension Sight** — concealed players and stronger Door Beyonders cannot be targeted) or if either player is in the Sefirah Castle, Concealment World, or Dream Maze.
- Cannot be copied, replicated, shared, stolen, or used by NPCs.
- Costs and cooldowns **increase with lower sequences** (Sequence 0 is the cheapest).

---

### Position: To Me
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 15,000 · Seq 1: 8,000 · Seq 0: 3,000
**Cooldown:** Seq 2: 30 s · Seq 1: 15 s · Seq 0: 5 s

- Command: `position: to me <player>`.
- Teleports the named player to the caster.

---

### Position: To
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 10,000 · Seq 1: 5,000 · Seq 0: 2,000
**Cooldown:** Seq 2: 20 s · Seq 1: 10 s · Seq 0: 5 s

- `position: to <player>` — teleports the caster to the named player.
- `position: to [player] <dimension> <x> <y> <z>` — teleports the named player (or the caster, if no name is given) to the given coordinates in the given dimension. Relative `~` coordinates are supported (relative to the target).

---

### Position: Cage
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 20,000 · Seq 1: 10,000 · Seq 0: 5,000
**Cooldown:** Seq 2: 40 s · Seq 1: 20 s · Seq 0: 10 s

- Command: `position: cage <player>`.
- Places a **Spatial Cage (Surround)** around the named player.

---

### Position: Seal
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 16,000 · Seq 1: 9,000 · Seq 0: 4,000
**Cooldown:** Seq 2: 30 s · Seq 1: 20 s · Seq 0: 10 s

- Command: `position: seal <player>`.
- Casts **Sealing** centered on the named player.

---

### Position: Tear
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 10,000 · Seq 1: 6,000 · Seq 0: 3,000
**Cooldown:** Seq 2: 15 s · Seq 1: 10 s · Seq 0: 5 s

- Command: `position: tear <player>`.
- Casts **Space Tearing** at the named player's position.

---

### Position: Flicker
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 32,000 · Seq 1: 20,000 · Seq 0: 10,000
**Cooldown:** Seq 2: 40 s · Seq 1: 20 s · Seq 0: none

- Command: `position: flicker <player> [hostile]` or `position: flicker [player] <dimension> <x> <y> <z> [hostile]`.
- Spawns a **clone** of the caster (Beyonder NPC with the caster's pathway, sequence, equipment, effects, name and current health fraction) at the named player or coordinates. Clones are allied with the caster and each other; adding `hostile` makes it attack nearby players.
- The clone's chunk is kept loaded. Clones drop nothing.
- The caster is notified (with coordinates) whenever a clone is attacked (at most every 3 seconds).
- **Using the ability from the wheel** opens a management menu: list all clones, remove them, toggle **anchor** (stop moving), or **possess** a clone in the same dimension (control it like a marionette).
- **Backlash:** when a clone dies, the caster loses **50%** of max health (**25%** at Sequence 1, **5%** at Sequence 0).

---

### Teleportation Authority
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 10,000 · Seq 1: 15,000 · Seq 0: 30,000
**Cooldown:** Seq 2: 6 s · Seq 1: 4 s · Seq 0: 2 s

Four selectable modes (NPCs always use Banish):

**Mode 0 — Self**
- Opens a coordinate screen; teleports the caster to the entered coordinates.

**Mode 1 — Self and Nearby**
- Opens a coordinate screen; teleports the caster and every entity within **20 blocks** to the coordinates.

**Mode 2 — Targets**
- Opens a coordinate screen; teleports every entity within **9 blocks** of the targeted point (range 30) to the coordinates (clamped to the world border).

**Mode 3 — Banish**
- Targets a point (standard range) and surrounds it with 20 mystical doors.
- All entities within **14 blocks** are banished to a random location in either **Deep Space**, the **Spirit World**, or the current dimension, and get Slow Falling for 10 s.
- Weaker targets (higher sequence) are banished instantly; equal/slightly stronger targets are banished after **5 seconds** if still within 14 blocks; significantly stronger targets are unaffected.

---

### Dimension Sight
**Sequence Requirement:** 2
**Spirituality Cost:** 1,500 + 40 per second while open
**Cooldown:** 3 seconds
*(Cannot be copied, shared, or used by NPCs)*

Opens a floating **window** in front of the caster that shows a live miniature of a remote area (radius 12 blocks, 8 below / 12 above), including terrain and living entities. Using the ability again closes the window. The window closes if the caster moves more than 48 blocks away from it, changes dimension, or runs out of spirituality.

**Mode 0 — Location**
- Choose a dimension and coordinates. Fails if the spot is inside a concealed space.

**Mode 1 — Player**
- Choose an online player; the window follows them. Concealed players and **stronger Door Beyonders** cannot be watched (a Door Sequence 0 sees through all concealment of non-Sequence-0 targets).
- **Attacking the window** (3,000 spirituality) **pulls the watched player through** to the caster. Unless the target is a Door Beyonder of equal or higher rank, they are sealed (abilities sealed, 0.6× damage, immobilised) for **10 seconds** (1 second if they are stronger than the caster).

Watched players who themselves have a concealment ability get a "you are being watched" warning.

---

### Blink Afterimages
**Sequence Requirement:** 2
**Spirituality Cost:** None (free toggle)

- While active, every **Blink** consumes one **Coward Worm** to leave an **afterimage** at the departure point.
- The afterimage is a Beyonder copy of the caster that attacks the caster's current target using a random copied ability (or a random own ability if none are copied).

---

### Symbolization
**Sequence Requirement:** 2
**Spirituality Cost:** 250 every 5 ticks while active (1000/s, toggle)
*(Cannot be copied, replicated, or used in artifacts)*

- Toggles sustained flight for the caster at **speed 0.225** (slower than Conceptualization).
- Cannot activate if the flight-disable cooldown is active. Re-checks **every tick** — cancels itself mid-flight if the cooldown triggers while active.
- On deactivation, resets fall distance every tick for **2.5 seconds** to prevent fall damage.
- Emits enchant and star particles continuously while active (denser than Conceptualization).

---

### Distortion Field
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 10,000 · Seq 1: 15,000 · Seq 0: 30,000
**Cooldown:** Seq 2: 25 s · Seq 1: 15 s · Seq 0: 10 s
*(Cannot be copied)*

- Creates a **barrier ring** (radius 40, 18 blocks tall) lasting **40 seconds**.
- **Effect Interval:** Every 6 ticks
- Each interval, all entities within range:
  - Are **randomly teleported ±8 blocks**.
  - Have a **1-in-15 chance** of having their abilities **disabled for 4 seconds**.
- The caster maintains a 4.5-block clear zone around themselves (barrier blocks continuously removed).

---

### Space Distortion
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 10,000 · Seq 1: 15,000 · Seq 0: 30,000
**Cooldown:** Seq 2: 25 s · Seq 1: 15 s · Seq 0: 10 s
*(Cannot be copied)*

- **Target Range:** 27 blocks; **Pull Radius:** 70 blocks
- **Duration:** 60 seconds
- **Effect Interval:** Every 2 ticks (600 intervals total)
- Each interval, pulls all entities within 70 blocks toward the target point at **4% velocity per interval**.

---

### Pocket Dimension
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 25,000 · Seq 1: 45,000 · Seq 0: 100,000
**Cooldown:** 2 seconds
*(Cannot be copied, replicated, or used in artifacts)*

- Teleports the caster to their **personal hollow sphere** (radius 22) in the Space dimension.
- On first visit, a grass floor is generated inside the sphere.
- A **return portal** is spawned at the center of the sphere.

---

### Area Miniaturization
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 6,000 · Seq 1: 8,500 · Seq 0: 18,000
**Cooldown:** 2 seconds
*(Cannot be copied, shared, or used by NPCs)*

Three selectable modes. The cost is refunded if nothing is affected. Door Sequence 0 Beyonders are immune.

**Mode 0 — Area** *(requires griefing)*
- Targets a point up to 50 blocks away. Removes all blocks (except bedrock) in a **20×9 ellipsoid** (max **10,000 blocks**) and stores them as an **Excavated Area** item that can restore the area.

**Mode 1 — Creature**
- Targets one creature within 20 blocks.
- **Mobs / weaker Beyonders:** removed from the world and stored as a **Miniature Creature** item.
- **Stronger Beyonders:** shrunk to 25% size for 5 seconds, then break free.
- **Players:** shrunk to 25% size (and damage modifier 0.25×) for **10 s** if weaker than the caster, **5 s** if equal, **1 s** if stronger.

**Mode 2 — Area of Creatures**
- Applies the Creature effect to every valid creature within **20 blocks** of a point up to 50 blocks away.

---

### Replicating
**Sequence Requirement:** 2
**Spirituality Cost:** 10 every 5 ticks while active (40/s, toggle)
*(Cannot be copied, replicated, shared, or used by NPCs)*

- While active, **analyses** every ability used by others within **20 blocks**. Repeated uses of the same ability by the same user within 2 seconds count once.
- Each ability needs a number of observed uses before it is **replicated as an unlimited-use copy**. The difficulty depends on the ability's lowest sequence:

| Ability Sequence | Uses needed |
|---|---|
| 9–7 | 1 |
| 6–5 | 2–3 |
| 4–3 | 4–6 |
| 2–1 | 7–10 |
| 0 | 15 |

- Below Sequence 2, the difficulty drops by one tier per sequence (Seq 1: −1, Seq 0: −2). If the user is **concealed**, the difficulty rises by one tier (max 20 uses).
- Abilities with `canBeReplicated = false` are reported as sealed and cannot be replicated. Already-copied abilities are ignored.
- Progress is shown to the caster in a replication-analysis HUD.

---

### Conceptualization
**Sequence Requirement:** 0
**Spirituality Cost:** 220 every 1 tick while active (4400/s, toggle)
*(Cannot be copied, replicated, used in artifacts, or shared)*

- Toggles sustained flight for the caster at **speed 0.35** (faster than Symbolization).
- Cannot activate if the flight-disable cooldown is active. Unlike Symbolization, does **not** re-check this every tick — once active it stays active until manually cancelled or overridden by another transformation.
- While active, reduces **all incoming damage by 80%** (damage is multiplied by 0.2×).
- Deactivates if another transformation overrides the CONCEPTUALIZATION transformation slot.
- On deactivation, resets fall distance every tick for **2.5 seconds** to prevent fall damage.
- Emits enchant, star, and end rod particles continuously while active.

---

### Sealing
**Sequence Requirement:** 2
**Spirituality Cost:** Seq 2: 7,500 · Seq 1: 12,000 · Seq 0: 24,000
**Cooldown:** Seq 2: 25 s · Seq 1: 15 s · Seq 0: 10 s
*(Cannot be copied or shared)*

- **Target Range:** standard ability range; **Radius:** 10 blocks.
- Every entity in the radius is sealed: **all abilities sealed**, **0.6× damage modifier**, and immobilised (Slowness 101 every 4 ticks).
- **Duration:** 10 seconds, or **1 second** against targets stronger than the caster.
- Door Beyonders of equal or higher rank are unaffected; targets currently protected by **The Corroder** are unaffected.
- Non-Beyonder mobs have their AI disabled for the duration.
- Affected by **Sealing Authority (Passive)**.

---

### Waypoint
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 7,500 · Seq 2: 10,000 · Seq 1: 15,000 · Seq 0: 30,000
**Cooldown:** 1 second
*(Cannot be copied, replicated, shared, stolen, or used by NPCs)*

Three selectable modes:

**Mode 0 — Set Waypoint**
- Saves the caster's current position (and dimension) as a waypoint.

**Mode 1 — Delete Waypoint**
- Opens a waypoint list to pick a waypoint to delete.

**Mode 2 — Select / Teleport**
- Opens a waypoint list; choosing one (within 2 minutes) teleports the caster there (cross-dimension capable).

---

### Spatial Cage
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 5,000 · Seq 2: 7,500 · Seq 1: 12,000 · Seq 0: 24,000
**Cooldown:** Seq 3: 30 s · Seq 2: 25 s · Seq 1: 15 s · Seq 0: 10 s

Two selectable modes, both holdable (3 s; instant at Sequence 0). Creates a hollow **barrier sphere (radius 5)** at the targeted point (standard range). Without griefing, only replaceable blocks are turned into barrier.

**Mode 0 — Surround** — lasts **10 minutes**.
- Everyone inside (except the caster) gets **Slowness X**, and **no damage can be dealt into or out of** the cage.

**Mode 1 — Open Front** — lasts **20 seconds**, open toward the caster.
- Everyone inside gets **Slowness IV**.

Both modes seal the abilities of anyone inside (re-applied every second) unless they are a stronger Beyonder than the caster. Casting on an existing cage of the same type **extends** it, up to **30 min** (Seq 3), **50 min** (Seq 2), **2 h** (Seq 1), **3 h** (Seq 0).

Door Beyonders of Sequence 2 or lower can dismantle a cage from within 8 blocks for **10 spirituality per remaining second** (free at Sequence 0), and cannot break its barrier blocks by hand.

---

### Wandering
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 7,500 · Seq 2: 10,000 · Seq 1: 15,000 · Seq 0: 30,000
**Cooldown:** 1 second
*(Cannot be copied, replicated, or used in artifacts)*

- Cycles the caster through available dimensions (excludes Sefirah Castle and Concealment World).
- Applies **Slow Falling** for **5 seconds** on arrival in each dimension.

---

### Space Tearing
**Sequence Requirement:** 3
**Spirituality Cost:** Seq 3: 5,000 · Seq 2: 7,500 · Seq 1: 12,000 · Seq 0: 22,500
**Cooldown:** Seq 3: 10 s · Seq 2: 7 s · Seq 1: 5 s · Seq 0: 3 s
*(Cannot be copied)*

- **Target Range:** 27 blocks
- Spawns a **Space Collapse entity** at the target location.
- **Hit Interval:** Every 4 ticks
- **Damage:** **~4.4 damage per hit** (space damage type).

---

### Concealed Bundle
**Sequence Requirement:** 4
**Spirituality Cost:** 4,000
**Cooldown:** 5 seconds
*(Cannot be copied, replicated, shared, or used by NPCs)*

- Requires a **bundle** (or an existing Concealed Bundle you own) in either hand.
- Turns a bundle into a **Concealed Bundle**: a bound storage container whose size depends on the sequence — **16** slots (Seq 4), **32** (Seq 3), **64** (Seq 2), **128** (Seq 1), **256** (Seq 0). Excess bundle contents are returned to the inventory.
- A bundle can only be opened a limited number of times (20 / 40 / 60 / 120 / 200 depending on size); recasting on an owned bundle upgrades its size and **resets the open counter**.
- Only the newest bundle issued to a player works; older ones become stale.

---

### Secret Keeping
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 2,340 · Seq 3: 2,500 · Seq 2: 3,750 · Seq 1: 6,700 · Seq 0: 18,000
**Cooldown:** Seq 4: 13 s · Seq 3: 10 s · Seq 2: 8 s · Seq 1: 7 s · Seq 0: 5 s

- Grants the caster and all **allies within 5 blocks** **Concealment V** for **10 minutes**.

---

### Door Transfiguration
**Sequence Requirement:** 4
**Spirituality Cost:** Toggle; each escape costs Seq 4: 1,170 · Seq 3: 1,150 · Seq 2: 1,875 · Seq 1: 3,150 · Seq 0: 8,100
*(Cannot be copied, replicated, shared, or used in artifacts)*

- While active, **all incoming damage is negated**. Ends automatically when spirituality drops below the escape cost.
- On being hit (at most once every 0.5 s), the caster becomes a door and **teleports 3–6 blocks away**, preferably away from the attacker.
- 1.75 s later, the door left behind **bursts**, dealing **22 × multiplier × scale** space-destruction damage in a 4.5-block radius (scale: ×1 Seq 4, ×1.1 Seq 3, ×2.25 Seq 2, ×2.8 Seq 1, ×3.5 Seq 0).

---

### Space Concealment
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 2,340 · Seq 3: 2,500 · Seq 2: 3,750 · Seq 1: 6,700 · Seq 0: 18,000
**Cooldown:** Seq 4: 3 s · Seq 3–2: 2 s · Seq 1–0: 1 s
*(Cannot be copied)*

Three selectable modes:

**Mode 0 — Conceal Location**
- **Range:** 20 blocks
- Creates a **5-block barrier cube** (Apprentice Door) at the target location lasting **30 seconds**.
- Repairs every 5 ticks if damaged.

**Mode 1 — Conceal Self**
- Creates a **5-block barrier cube** around the caster's current position.

**Mode 2 — Collapse All**
- Collapses all active concealed spaces.
- Deals **~22.4 damage** to entities inside each space and clears the blocks.

---

### Exile
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 2,340 · Seq 3: 2,500 · Seq 2: 3,750 · Seq 1: 6,700 · Seq 0: 18,000
**Cooldown:** Seq 4: 13 s · Seq 3: 10 s · Seq 2: 8 s · Seq 1: 7 s · Seq 0: 5 s
*(Cannot be copied)*

- **Target Range:** 20 blocks
- Creates an **Exile Doors entity** at the target location lasting **20 seconds**.

---

### Door Substitution
**Sequence Requirement:** 4
**Spirituality Cost:** Seq 4: 2,275 · Seq 3: 2,500 · Seq 2: 5,000 · Seq 1: 12,000 · Seq 0: 30,000
**Cooldown:** Seq 4–3: 8 s · Seq 2: 4 s · Seq 1: 3 s · Seq 0: 1 s
*(Cannot be copied, replicated, or used in artifacts)*

- Gives the caster an **Oak Door item** (up to **5 doors** held at a time).
- When the caster takes damage (except Losing Control damage):
  - The damage is **completely cancelled**.
  - One door is **consumed**.
  - The caster is **teleported** up to 7 blocks away randomly.

---

### Invisible Hand
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 815 · Seq 4: 975 · Seq 3: 1,000 · Seq 2: 1,500 · Seq 1: 2,400 · Seq 0: 6,000
**Cooldown:** Seq 5–4: 2 s · Seq 3–0: 1 s

Two selectable modes. **Target Range:** `15 × max(multiplier/4, 1)` blocks.

**Mode 0 — Push**
- Pushes the target entity away from the caster at **2.25× velocity**.

**Mode 1 — Pull**
- Pulls the target entity toward the caster at **2.25× velocity**.

If no entity is found in range, spawns failure particles at the targeted location.

---

### Blink
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 150 · Seq 4: 200 · Seq 3: 300 · Seq 2: 650 · Seq 1: 800 · Seq 0: 1,000
**Cooldown:** Seq 5: 2 s · Seq 4: 1 s · Seq 3–0: 0 s
*(Registers `blink_escape` / `escape` interactions in a 3-block radius for 2 seconds)*

Two selectable modes:

**Mode 0 — Blink**
- Teleports to the targeted block within **14 blocks** (clamped to the world border).
- With **Blink Afterimages** active, leaves an attacking afterimage behind (consumes a Coward Worm).

**Mode 1 — Barrage**
- Requires a target within 20 blocks. For **3 seconds**, the caster rapidly alternates between the target and random points around it (every 2 ticks), dealing **3 × multiplier** impact damage on every hit, then returns to the starting point.

At Sequence 5 or lower, blinking also breaks any **Charm** on the caster.

---

### Traveler's Door
**Sequence Requirement:** 5
**Spirituality Cost:** Seq 5: 1,140 · Seq 4: 1,680 · Seq 3: 1,750 · Seq 2: 3,000 · Seq 1: 4,500 · Seq 0: 8,000
**Cooldown:** 3 seconds
*(Cannot be copied)*

Two selectable modes:

**Mode 0 — Coordinates**
- Opens a UI to enter target X/Y/Z coordinates.
- Creates a **door** at the caster's position leading to those coordinates.
- Door lasts **10 seconds**.

**Mode 1 — Spirit World**
- Creates a **door** leading to the Spirit World.
- Door lasts **10 seconds**.

---

### Recording
**Sequence Requirement:** 6
**Spirituality Cost:** Seq 6: 720 · Seq 5: 810 · Seq 4: 900 · Seq 3: 940 · Seq 2: 1,800 · Seq 1: 3,000 · Seq 0: 8,000
**Cooldown:** Seq 6–5: 3 s · Seq 4–3: 2 s · Seq 2–0: 1 s
*(Cannot be copied, replicated, shared, or stolen)*

- Watches for any ability used within **15 blocks** over the next **5 seconds**.
- **50% chance** to successfully record the observed ability as a **single-use copy**.
- Fails if the ability has `canBeCopied = false`. If the ability's lowest sequence is more than 2 sequences stronger than the caster, the attempt **backfires** and reduces the caster to half a heart.

---

### Spells
**Sequence Requirement:** 8
**Spirituality Cost:** Seq 8: 150 · Seq 7: 290 · Seq 6: 400 · Seq 5: 570 · Seq 4: 680 · Seq 3: 750 · Seq 2: 1,200 · Seq 1: 2,000 · Seq 0: 4,500
**Cooldown:** 1 second

Four selectable modes:

**Mode 0 — Wind**
- **Range:** 10 blocks
- Pushes the target away continuously for **6 seconds**.

**Mode 1 — Electric Shock**
- **Range:** 15 blocks (projectile)
- **Hits:** **1 hit** on contact
- **Damage:** **~6.8 damage per hit**.

**Mode 2 — Freeze**
- **Range:** 4 blocks
- **Hits:** **1 hit** per cast
- **Damage:** **~7 damage per hit**.
- Applies **Slowness (Level 3, 2 seconds)** on hit.

**Mode 3 — Flash**
- **Range:** 12 blocks; **Radius:** 5 blocks
- Applies **Blindness** and **Slowness** for **5 seconds** to all entities in range.

---

### Door Opening
**Sequence Requirement:** 9
**Spirituality Cost:** Seq 9–8: 150 · Seq 7: 290 · Seq 6: 400 · Seq 5: 570 · Seq 4: 680 · Seq 3: 750 · Seq 2: 1,200 · Seq 1: 2,000 · Seq 0: 4,500
**Cooldown:** 1 second
*(Cannot be used by NPCs)*

- **Range:** 25 blocks
- Opens an **Apprentice Door** in or on the targeted solid block (must have air exposure on the facing side).
- The door lasts **10 seconds**.

---

### Conceal Name
**Sequence Requirement:** 0
**Spirituality Cost:** 8,000
**Cooldown:** 5 seconds
*(Cannot be shared or used by NPCs)*

- Toggles whether the caster's **name can be written**. While concealed, any chat message by another player containing the caster's name has it hidden, and the caster is told who wrote it.

---

## Passive Abilities

---

### Physical Enhancements (Door)
**Sequence Requirement:** 9

Passive potion-style buffs (effect levels) that scale with the current sequence:

| Sequence | Strength | Resistance | Speed | Bonus Health | Regeneration |
|---|---|---|---|---|---|
| 9 | — | — | +1 | — | — |
| 8 | — | — | +1 | +2 | — |
| 7 | — | — | +1 | +2 | — |
| 6 | +1 | +1 | +2 | +3 | — |
| 5 | +2 | +2 | +2 | +4 | — |
| 4 | +1 | +4 | +4 | +11 | +1 |
| 3 | +2 | +5 | +4 | +12 | +1 |
| 2 | +3 | +8 | +5 | +20 | +2 |
| 1 | +3 | +8 | +5 | +25 | +2 |
| 0 | +4 | +10 | +6 | +35 | +3 |

---

### Void Immunity
**Sequence Requirement:** 3

- **Passive:** Blocks all damage from falling out of the world (void damage above Y=−1000).

---

### Spirit World Awareness
**Sequence Requirement:** 5

- **Passive:** While in the Spirit World, the caster's equivalent **Overworld coordinates** are displayed in the action bar.
