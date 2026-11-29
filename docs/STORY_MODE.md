# Story Mode

Story mode is a data-driven quest and story system. Stories are plain JSON files in a data pack, so you can
write and change them without touching Java, and reload them in game with `/reload`.

It supports chapters, quests with objectives, branching through choices and conditions, NPC dialogue, timed
quests, side quests that unlock on their own, several endings, and shared progress in multiplayer.

The current story is **Act 1: The Survivor** (`lotmcraft:main`): `data/lotmcraft/lotm_stories/main.json` (locations,
barrier, atmosphere, chapters) plus one file per chapter in `main/`. See **Act 1** at the end for what is a placeholder.

---

## Turning it on

| Where | How |
|---|---|
| Singleplayer / new world | **Create World → Game → Story Mode: ON** |
| Existing world / server | `/story enable` (or `/gamerule lotmStoryMode true`) |
| Turn it off | `/story disable` |

The setting is the game rule `lotmStoryMode`, so it is saved with the world. On a dedicated server an operator runs
`/story enable` once.

Story mode hands out pathways through the story, so the free **pathway selection on first join is off**: switching
Story Mode on in Create World also sets `spawnWithCharacteristic` to false, and Act 1's `world` block sets it again
(that covers servers and `/story enable`).

A world plays one story. By default that's `lotmcraft:main`. You can switch with `/story select <id>`. Progress
for each story is kept separately.

## Multiplayer

Every story sets a `scope` that decides who shares progress:

| scope | Who shares progress |
|---|---|
| `player` | Nobody. Each player has their own story. |
| `team` (default) | Players in the same LotM cohort (`/rteam`), otherwise players on the same vanilla scoreboard team (`/team add party`, `/team join party <players>`). Everybody else plays alone. Joining a group switches you to that group's progress. Leaving it puts you back on your own. |
| `world` | The whole server shares a single storyline. |

How a shared group works:
- Any member's kills, items, and so on count toward the shared objectives.
- **Rewards** go to every member once each. Members who are offline get theirs the next time they log in.
- **Choices** are offered to every online member, and the first answer decides. Other members get a chat message
  saying what was picked. Set `"decided_by": "self"` on a choice to let only the triggering player answer it.

## Player controls

- **O**: opens the Story Journal. You can rebind it. It has three tabs (click them, or **Tab** / **Shift+Tab**):
  - **Quests**: pending decisions, active quests with their objectives, finished and failed quests, tracker on/off.
  - **Story**: where you are in the story. A timeline of every chapter you reached, in order, with the quests you
    finished and the decisions you made in each, ending at the current chapter ("You are here"), its active quests and
    their next objective.
  - **Log**: everything that was said and decided, oldest first: dialogue, every decision with the answer you picked
    (and who picked it, in a team), chapter changes and quest milestones. It opens at the newest entry; scroll, or use
    Page Up/Down, Home and End.
- **Story Log** key (unbound by default, see Controls): opens the journal straight on the Log tab.
- **I**: opens the **Story Map** (also the **Map** button in the journal). A parchment sketch of the land with the
  story's finished roads and three kinds of marks: gold diamonds - where your open objectives want you to go (pulsing;
  pinned to the edge, pointing the way, when off the map); red - places your active quests mention; ink squares -
  places you know. Scroll to zoom, drag to move, Space centers on you; the list on the right shows every mark with its
  distance and direction - click one to look at it. Hover a mark for its name, quest and distance. The tracker shows
  the direction and distance to the tracked quest's mark under its objectives.
- The quest tracker appears on the right side of the HUD. Objectives that just advanced flash gold; counted objectives
  show a progress bar.
- Dialogue: click or press Space/Enter to continue, **1-9** pick a choice. Esc closes it. An unanswered choice stays
  pending and can be reopened from the journal (**Decide...**) or with `/story decide`.

**Story items** - everything the story hands out (keepsakes, letters, formulas, ingredients, the brewing cauldron,
and potions brewed from a formula the story gave) - stay with the player when they die: they are taken out of the
death drops and given back on respawn (`give` with `"keep": false` opts out). If a story potion's advancement fails
(the player loses control and dies), story mode hands the potion back on respawn. The main story's world settings
turn `regressSequenceOnDeath` off.

**Lost items** (journal button): every story item handed out (`give`, `give_item`, `brewing_kit`, the Ember
Charm...) is written into a per-player ledger (`ItemLedger` in the story saved data). The button gives back whatever
the player was given and no longer has anywhere (inventory, ender chest, the items held for them after a death). Not
given back: what the story took back (`take`, `collect` with `consume`), food (eaten is not lost), and the formula
and ingredients of a potion the player has already drunk (`brewing_kit` items, and potion ingredients from `give`,
only while the player is weaker than that sequence).

**Already strong enough.** In a quest that ends in a `sequence` objective ("Brew the potion and drink it"), a member
who already is that sequence or stronger skips the preparation steps before it - every `condition` objective
(digesting, holding the formula and ingredients, brewing); talks and triggers still have to happen. The Chapter 4
"Brew the potion" quests also count a Beyonder of Sequence 9 or stronger. Brewing (the cauldron and the
Twilight Giant's knowledge recipes) accepts the characteristic as the main ingredient at any stack size.

**Story item textures.** `tools/story/paint_story_items.py` paints a 16x16 sprite for every named story item
(`assets/lotmcraft/textures/item/story/`), adds a `custom_model_data` override (from 731000 up) to the vanilla
item's model (`assets/minecraft/models/item/`, keeping vanilla overrides such as the clock's), and stamps the
number onto the story's `give` / `give_item` actions by item and name. New named items need a row in its `ITEMS`
table (and a sprite); run it after the story generators.

The log belongs to the story group (the whole team shares it), is saved with the world, and keeps the last 600
entries. Text is stored as it was shown, so placeholders like `{var:mentor_name}` stay as they were at the time. The same
line said twice in a row (a barrier's warning, for example) is kept once. `/story reset` clears it.

The story screens share an ink-and-brass sprite set in `textures/gui/sprites/story/`, generated by
`tools/story/paint_gui.py` (re-run it after changing colours, or replace the PNGs with hand-made art).

---

## File layout

```
data/<namespace>/lotm_stories/
    main.json                 ← a story (id = lotmcraft:main)
    main/chapter_1.json       ← extra quests for it  ("story": "lotmcraft:main")
    main/side_quests.json     ← ...as many files as you like
```

- A file **without** a `"story"` field is a story. Its id is its path.
- A file **with** `"story": "<id>"` adds `chapters`, `quests`, `interactions`, `choices`, `locations`, `barriers`
  and `areas` to that story. Use this to keep one file per chapter.
- Keys starting with `_` (e.g. `"_comment"`) are ignored, so you can leave notes in the files.

After editing, run `/reload`, then `/story validate`. Validation lists every broken reference (unknown quest,
chapter or choice ids, unknown items or entities, typos in types). The same warnings also go to the log.

## Text

Any text field (`title`, `lines`, `text`, `speaker`...) accepts:

- `"Plain text"` (§ colour codes work)
- `"#translation.key"`, translated through the lang files
- a vanilla text component: `{"text": "Red!", "color": "red", "bold": true}`

Placeholders: `{player}` is the viewer's name, and `{var:trust}` is the value of a story variable (number or text).

---

## Story file

```json
{
  "title": "The Crimson Moon",
  "description": "Optional notes (not shown in game)",
  "scope": "team",
  "start": ["awakening"],
  "variables": {"trust": 0},
  "world": { see "World settings" },
  "on_start": [ actions ],
  "on_end":   [ actions ],
  "chapters": [ {"id": "prologue", "title": "Prologue", "description": "A strange awakening",
                 "world": {...}, "on_enter": [ actions ]} ],
  "quests": { "awakening": { ... } },
  "interactions": [ ... ]
}
```

| Field | Meaning |
|---|---|
| `start` | Quest(s) started when a group begins the story |
| `variables` | Starting values for story variables |
| `on_start` / `on_end` | Actions run when the story starts / when an `end_story` action runs |
| `world` | World settings applied **once per world** when the story first becomes active. See **World settings** |
| `chapters[].world`, `chapters[].on_enter` | World settings / actions applied every time a group enters that chapter |
| `sort_order` | Order in `/story list`. When no story is selected, the world falls back to `lotmcraft:main`, or to the first story by this order if `main` doesn't exist |

## Quests

```json
"the_formula": {
  "chapter": "chapter_1",
  "title": "The Formula",
  "description": "Shown in the journal",
  "mode": "sequential",
  "objectives": [ ... ],
  "on_start": [ ... ],
  "on_complete": [ ... ],
  "rewards": [ ... ],
  "on_fail": [ ... ],
  "next": "crossroads",
  "next_mode": "all",
  "next_on_fail": "the_formula",
  "time_limit": 600,
  "fail_when": [ conditions ],
  "start_when": [ conditions ],
  "hidden": false,
  "silent": false,
  "repeatable": false
}
```

| Field | Meaning |
|---|---|
| `chapter` | Starting the quest switches the group to this chapter, which shows a big title |
| `world` | World settings applied when the quest starts (same format as the story's `world` block) |
| `mode` | `all` (default): every objective, any order. `any`: one objective is enough. `sequential`: objectives unlock one after another |
| `objectives` | See below. **A quest without objectives never finishes by itself**. Complete it with a `complete_quest` action, for example from a choice |
| `on_complete` | Runs once for the group |
| `rewards` | Runs **once per member**. Every action in it only affects that member |
| `next` | Follow-up quest(s): `"a"`, `["a", "b"]`, or `[{"quest": "a", "if": [conditions]}, ...]` |
| `next_mode` | `all`: start every follow-up whose `if` holds. `first`: only the first one (if / else-if / else) |
| `time_limit` | Seconds. The quest fails when time runs out. A countdown shows in the tracker |
| `fail_when` | The quest fails as soon as these conditions hold (checked every second) |
| `on_fail`, `next_on_fail` | What happens on failure |
| `start_when` | Turns the quest into a self-starting side quest. It starts the moment its conditions hold |
| `hidden` | Not shown in the tracker or journal (useful for invisible bookkeeping quests) |
| `waypoints` | Places shown on the story map (red) while the quest is active: `["city", {"location": "church_sun", "name": "The Sun's church"}]` |
| `silent` | No "New Quest" / "Quest Complete" popups. On by default for hidden quests |
| `repeatable` | Can be started again after it was completed or failed |
| `every` | `{"seconds": 5, "actions": [...]}`: runs while the quest is active (a marsh draining sanity, waves of attackers, counting a vigil) |

## Objectives

All objectives accept `count` (default 1), `description` (overrides the automatic text), `hidden`,
`waypoint` (a location shown on the story map as "where to go" while the objective is open; objectives with a
`location`, such as `reach` and `inspect`, show theirs automatically, `"waypoint": false` hides it) and
`on_complete`: actions that run once, the moment that objective is done. That keeps multi-step quests in one quest,
e.g. `"reach the crypt"` spawning what waits inside:

```json
{"type": "reach", "location": "cemetery", "radius": 16,
 "on_complete": [{"type": "beyonder", "location": "cemetery.crypt", "tag": "story_rogue", "pathway": "abyss", "sequence": 8}]}
```

| type | Fields | Completes when |
|---|---|---|
| `kill` | `entity` (id or `#tag`), `tag`, `name` | a member kills a matching entity. Kills by a member's companion count, and a tagged story enemy that dies some other way (lava, fall...) is credited to the nearest member within 32 blocks |
| `talk` / `interact` | `entity`, `tag`, `name` | a member right-clicks a matching entity |
| `collect` | `item` (id or `#tag`), `consume` | a member holds `count` items. With `consume: true` they are taken when the quest completes |
| `craft` | `item` | items are crafted |
| `mine` | `block` (id or `#tag`) | blocks are broken |
| `use_item` | `item` | an item is used up (eaten, drunk...) |
| `reach` | `location` **or** `x`, `y` (optional), `z`, `dimension`; `radius`, `name` | a member is close enough (locations are compared horizontally) |
| `inspect` | `location` + `radius` and/or `block` (id or `#tag`), `name` | a member right-clicks a matching block |
| `dimension` | `dimension` | a member is in that dimension |
| `structure` | `structure` (id or `#tag`) | a member stands inside the structure |
| `biome` | `biome` (id or `#tag`) | a member is in the biome |
| `sequence` | `max`, `pathway` (optional) | a member is a Beyonder of Sequence `max` or stronger (lower number) |
| `use_ability` | `ability` (optional ability id) | Beyonder abilities are used |
| `advancement` | `advancement` | a member has the advancement |
| `trigger` | `id` | `/story trigger <players> <id>` is run, a `trigger` action fires, or Java code calls it. Good for command blocks |
| `condition` | `condition` / `conditions` | the conditions hold. Give it a `description` |
| `wait` | `seconds` | that much time has passed since the quest started |

`collect`, `reach`, `dimension`, `structure`, `biome`, `sequence`, `advancement`, `condition` and `wait` are
checked once per second. The others react to events immediately.

**Order doesn't matter.** In a `sequential` quest, anything done for a step that hasn't come up yet - a boss killed
before its guards, a clue found early, a trigger, someone talked to too soon - is kept and counts the moment that step
comes up (each event counts for one step). A tagged story enemy that dies without a player's hand (lava, a fall,
another mob) is credited to the nearest member within 128 blocks.

**Enemies come back.** While a `kill` objective with a `tag` is open, or while a quest lists the tag in `"leash": [...]`
(use it for "defeat them" objectives built on `near_entity` with `invert`), such enemies that end up more than 36
blocks from every member are brought back beside a player and set on them.

## Actions

Most player-facing actions accept `"target": "all"` (default, every online member) or `"self"` (only the player
who triggered it). Every action also accepts an `"if": [conditions]` guard.

| type | Fields |
|---|---|
| `message` | `text` |
| `actionbar` | `text` |
| `title` | `title`, `subtitle`, `fade_in`, `stay`, `fade_out` (ticks) |
| `sound` | `sound` (id), `volume`, `pitch` |
| `dialogue` | `speaker`, `lines` (list of text) |
| `choice` | see **Branching** |
| `start_quest` / `complete_quest` / `fail_quest` | `quest` |
| `set_chapter` | `chapter`, `announce` (default true) |
| `end_story` | `ending` (an id you choose; also sets the variable `ending.<id>`) |
| `set_var` / `add_var` | `name`, `value` / `amount`. A text `value` (`"value": "church"`) makes a text variable |
| `trigger` | `id`, `amount`, which advances `trigger` objectives |
| `if` | `condition`, `then`, `else` |
| `random` | `options`: `[{"weight": 3, "actions": [...]}, ...]` |
| `delay` | `ticks`, `actions` (runs later). Pending delays are saved with the group's progress: if the server stops first, they run after the restart (with what was left of their wait) once a group member is online. A delay whose JSON was edited in between is dropped |
| `give` | `item`, `count`, `components` (or a full `stack` object) |
| `take` | `item`, `count` |
| `xp` | `amount`, `levels` |
| `effect` | `effect`, `duration` (ticks), `amplifier` |
| `teleport` | `location` (+ `dx/dy/dz`) **or** `x`, `y`, `z`, `dimension`; `yaw`, `pitch`, `surface` (land on the ground at the target) |
| `spawn` | `entity` (or an `npc` block, see **Story NPCs**), `location` (+ `dx/dy/dz`) **or** `x/y/z` **or** `dx/dy/dz` relative to the player; `dimension`, `nbt` (SNBT), `tag`, `name`, `invulnerable`, `no_ai`, `yaw`, `persistent` (default true), `unique` (skip if an entity with that tag is loaded) |
| `give_item` | `item`, `count`, `name`, `lore` (list), `custom_model_data` (its own texture, see **Story item textures**): an item with a display name, e.g. a keepsake |
| `give_book` | `title`, `author`, `pages` (list of text), `lore`: a readable written book item. The main story uses `document` instead |
| `document` | `id` (from the `documents` block), `show` (default true), `target`: the group gets the paper; it opens as a paper overlay for the targets and is kept in the journal's Papers tab until its `until` holds. With `show: false` only a toast appears |
| `learn` | `id` (or a list): sets `know.<id>`, which shows a knowledge entry that has no `when` of its own |
| `waypoint` | `location`, `id` (default: the location), `name`, `announce` (default true: "Marked on your map: ..." in the action bar): marks a place on the group's story map for good ("places you know") |
| `remove_waypoint` | `id` (or `"all"`) |
| `give_compass` | `location`, `name`, `lore`: a compass item that points at a story location. The main story uses map waypoints instead |
| `show_choice` | `choice`: shows a choice again, e.g. to loop back to a question hub |
| `npc` | `tag` + any of `form`, `form_nbt`, `skin`, `slim`, `pose`, `look_at_players`, `keep_distance`, `name`, `walk_to` (+ `dx/dy/dz`, `speed`, `yaw`), `follow` (`true`: walk along with the nearest player at `dx`/`dz` from them, at their pace; `false` stops; `walk_to` also ends it): changes or moves story NPCs that are already in the world. Standing player-shaped NPCs settle onto the ground when spawned and when they arrive |
| `resolve_location` | `location` / `locations`: finds/builds them now instead of on first use |
| `command` | `command` (no `/`, supports `{player}`), `as`: `player` (default, once per target) or `server` (once) |
| `set_beyonder` | `pathway`, `sequence` |
| `beyonder` | Spawns the mod's Beyonder NPCs: `pathway` (empty = random, `"player"` = the nearest player's), `sequence` (default 9; `0` = the nearest player's, `-1` = one stronger), `hostile` (default true), `skin` (an NPC skin name from `textures/entity/npc/`, e.g. `victorian_4`), `name`, `tag`, `count`, `spread`, `unique`, and `location` (+ `dx/dy/dz`) or `dx/dy/dz` relative to the player |
| `companion` | A friendly Beyonder that **follows the player and fights with them** (the mod's subordinate system) and is added as their **ally** (no friendly fire). Same fields as `beyonder`, plus `target` (`all` = one per online member, `self`) |
| | `spawn`, `beyonder` and `companion` also take `unkillable` (takes every hit and plays every hurt animation, but never drops below 1 health: an enemy the player can't beat, a companion that must survive), `boss_bar` (a boss health bar for players within 48 blocks) and `health` (max health). A `skin` with a folder (`story_npc/wren`) is looked up under `textures/entity/` |
| `dismiss_companions` | `tag`: companions with that tag leave (released, un-allied, removed) |
| `slay_allies` | `by` (tag of the killer), `radius` (default 40), `spare` (tags to leave alive): every ally or subordinate of the group near the killer is cut down |
| `time` | `set` (number or `sunrise`, `day`, `noon`, `sunset`, `night`, `midnight`), `keep_day` (default true: jump forward instead of rewinding the day counter), **or** `add` (ticks) |
| `weather` | `weather` (`clear`, `rain`, `thunder`), `duration` (seconds, default 600) |
| `gamerule` | `rule` (any vanilla or LotM game rule, e.g. `doDaylightCycle`, `allowBeyonderSpawning`), `value` |
| `gamerules` | `rules`: `{"doDaylightCycle": false, "randomTickSpeed": 3}` |
| `difficulty` | `difficulty` (`peaceful`, `easy`, `normal`, `hard`), `locked` |
| `world_spawn` | `location` or `x`, `y`, `z`; `angle`: the world's default spawn |
| `spawnpoint` | `location` or `x`, `y`, `z`, `dimension`; `angle`: players' respawn point. Without any position it uses where they stand |
| `world_border` | `size`, `center_x`, `center_z`, `seconds` (grow/shrink over time) |
| `gamemode` | `mode` (`survival`, `creative`, `adventure`, `spectator`) |
| `heal` | Full health and food |
| `remove_entities` | `tag`: removes all entities with that tag (e.g. story NPCs) |
| `death_guard` | `trigger`, `once` (default true), `heal` (0-1, default 0.3) **or** `remove: true`: a blow that would kill the player is cancelled instead - they keep `heal` of their health, get a moment of protection, and the `trigger` fires (story "anomalies", fights the player may lose without dying). It stays on the player until it fires (`once`) or is removed |
| `forsaken_landfall` | `along` (default 220): sets the targets (and their companions) down in the Forsaken Isle's gap, at the Giant King's Court, facing inland - from there they walk onto the isle and into the Forsaken Land. Without an isle (non-noise worlds) it takes them straight into the Forsaken Land |
| `ember` | The **Ember Charm**: `level` (1-5; gives the charm if the player has none), `add` (upgrade), `flicker` (true/false: the light stutters), `dim` (0-3: weaker until cleared), `remove` (the light is gone). In the Forsaken Land the charm keeps real light around its bearer (light blocks, wider at higher levels), protects them from the land's darkness, slows hostile mobs inside the light and burns those tagged `lotm_story_lightbane` (from level 3 it burns every hostile mob a little). Condition `ember` with `min` |
| `cutscene` | `lock` (default true), `hide_hud` (default true; titles, the action bar and the story atmosphere stay), `mute_music` (default true), `third_person`: locks movement and interaction until `{"type": "cutscene", "lock": false}`. `until_dialogue: true` ends it as soon as the dialogue shown during it has been read (and a `lock: false` that arrives while the player is still reading waits for them); queue its lines without `delay`s so there is no gap |
| `player_walk` | `location` (+ `dx`/`dz`), `speed` (0.1-1, default 0.5) or `stop: true`: during a cutscene, walks the player there (turning, jumping steps) |
| `gather_companions` | `tag` (optional): companions left in another dimension or far away come to their player (e.g. after crossing into the Forsaken Land) |
| `open_door` | `location`, `radius` (default 3), `open` (default true): opens (or shuts) the doors and trapdoors around a location - iron vault doors included |
| `fade` | `out` (default true: to black; false: back from black), `seconds` (default 1.5) |
| `camera` | `look_at` (a location, + `dx`/`dy`/`dz`, `dy` default 1.6) or `look_at_entity` (a tag): during a cutscene the camera turns there; without either it lets go. Cutscenes also take `letterbox` (default true: black bars top and bottom) |
| `brewing_kit` | `sequence` (or `-1` = one above the player's), `pathway` (default: the player's), `recipe` (default true), `ingredients`: `all` / `mod` (only the mod's own; vanilla ones are left to gather) / `vanilla` / `none`, or `slots`: indices into the recipe (`[4]` = main ingredient, `[0, 1]` = the first two supplementary ones). Hands out the formula and ingredients of the player's own pathway - every story-given item is a story item |
| `digest` | `amount` (0-1): digestion, for acting that fits the potion |
| `sanity` | `amount`: negative drains the mod's sanity, positive steadies it (0-1) |
| `spirit_world` | `enter` (default true): a guided trip into the Spirit World at the matching spot; `false` brings the player back to where they left |
| `store_day` | `name`: stores today's in-game day number in a variable (for countdowns, with `days_since`) |
| `save_position` / `return` | `id`: remember where each target stands, and send them back there later (dreams, visions) |

`time`, `weather`, `gamerule(s)`, `difficulty`, `world_spawn` and `world_border` change the **whole server**,
not just the story group. In a `player` or `team` story they affect everyone else too.

## Conditions

A list of conditions means **all** of them. Every condition accepts `"invert": true`.

| type | Fields |
|---|---|
| `all` / `any` / `not` | `conditions` (`not` also takes `condition`) |
| `var` | `name`, optional `op` (`== != > >= < <=`) and `value`. Without op/value it means "set / not 0". A text `value` compares a text variable (`==` / `!=`) |
| `flag` | `name` (same as `var` without op) |
| `quest_completed` / `quest_active` / `quest_failed` | `quest` |
| `chapter` | `chapter` |
| `choice` | `choice`, optional `option`: true if the choice was answered (with that option) |
| `beyonder` | – |
| `pathway` | `pathway` or `pathways` |
| `sequence` | `min`, `max`, optional `pathway` |
| `has_item` | `item`, `count` |
| `dimension` | `dimension` |
| `near` | `location` **or** `x`, `y`, `z`, `dimension`; `radius` (horizontal); with a `location`, optional `height` (also within that many blocks up or down - a basement under a house) |
| `day_time` | `min`, `max` (0–24000) |
| `advancement` | `advancement` |
| `members_online` | `min`, `max` |
| `random` | `chance` (0–1) |
| `has_brewing_kit` | `sequence`, `pathway` (default: the player's), `recipe` (default true): holds the formula and every ingredient. The characteristic of that pathway and sequence always counts as the main ingredient, and a player who already is that sequence (or stronger) passes |
| `sanity` / `digestion` | `min`, `max` (0-1) / `min` |
| `near_entity` | `tag`, `radius`: an entity with that tag is close (escorts) |
| `seen_by` | `tag`, `radius` (default 10), `sneak_radius` (default 4): a watcher with that tag can see the player - facing them with a clear line of sight (stealth; use it in `fail_when`) |
| `riding` | `entity` (optional; `minecraft:boat` matches every boat) |
| `is_night` | - |
| `days_since` | `name`, `min` (default 1): whole in-game days since `store_day` |
| `built` | `location`: the structure has been placed (e.g. before teleporting someone into it) |
| `forsaken_isle` | - : this world has a Forsaken Isle (the Berserk Sea and its fog wall). Flat and non-noise worlds don't |
| `has_document` | `id`: the group has been given that document |

Player-related conditions check the player who triggered the action. When there's none (timers, automatic
checks), they check whether **any** online member qualifies.

---

## Papers and what you know

Letters, notes and records are not items. A story file declares them in a `documents` block and hands them out with the
`document` action:

```json
"documents": {
  "torn_letter": {
    "title": "Torn Letter", "author": "Mother", "style": "note",
    "pages": ["...if this reaches you, then I was right, and I am sorry."],
    "until": {"type": "var", "name": "act7_complete"}
  }
}
```

- `style` picks the paper the overlay draws: `letter`, `note`, `book`, `file`, `ledger`, `map`, `official` (sprites
  `textures/gui/sprites/story/paper_<style>.png`, painted by `tools/story/paint_papers.py`). Text wraps and pages itself.
- `until` (optional condition): once it holds, the paper leaves the journal's **Papers** tab. Without it, it stays.
- Every paper the group was given is listed in the Papers tab (newest first); clicking one opens it again.

The **Known** tab ("What You Know") is a `knowledge` block: topics, and entries that show while `when` holds and
`until` doesn't. Entries only read story flags, so they also fill in for saves made before an entry existed. When a new
entry appears, members get a "You Learned Something" toast naming its topic.

```json
"knowledge": {
  "topics": {"mother": {"title": "Your Mother", "order": 1}},
  "entries": {
    "m_seen": {"topic": "mother", "title": "", "order": 12,
               "text": "You saw her in the carriage at the yard...",
               "when": {"type": "var", "name": "act4_mother_seen"},
               "until": {"type": "var", "name": "act7_complete"}}
  }
}
```

An entry without `when` shows once the `learn` action has been run for its id. In the main story, every paper and every
entry is written by `tools/story/gen_documents.py` (styles and `until` per paper in its `DOCS` table, the knowledge text
in `tools/story/knowledge_data.py` → `main/knowledge.json`). Run it after any generator or `gen_revisions.py`; it turns
any `give_book` it finds into a `document`.

---

## World settings

A `world` block can sit on the story, on a chapter, or on a quest. It's a shorthand for the world actions above:

```json
"world": {
  "time": "night",
  "weather": "clear",                              // or {"weather": "thunder", "duration": 300}
  "difficulty": "hard",
  "gamerules": {"doDaylightCycle": false, "allowBeyonderSpawning": false, "keepInventory": true},
  "spawn": {"x": 0, "y": 80, "z": 0},              // or a location: "spawn": "village.wake"
  "border": {"size": 2000},
  "actions": [ any other actions, e.g. commands ]
}
```

| Where | When it runs |
|---|---|
| story | Once per world, the first time the story is active (also after `/story enable` or `/story select`). `/story world apply` runs it again |
| chapter | Every time a group enters the chapter |
| quest | Every time the quest starts (before its `on_start`) |

Anything without a dedicated action can be done with a `command` action, e.g.
`{"type": "command", "command": "worldborder warning distance 20", "as": "server"}`.

---

## Locations: custom and semi-custom maps

Locations are named places of the story. Each is resolved **once per world** and remembered, so every group and every
later session uses the same spot. A location can

- **use the normal terrain**: put a structure template on the ground near the world spawn or relative to another
  location (semi-custom map: normal Minecraft world, story places built into it),
- **find a structure that generated naturally** (`locate`), with a fallback that builds one if there is none nearby,
- **point at fixed coordinates** of a hand-made map (custom map: no `structure`, just `x`/`y`/`z`).

```json
"locations": {
  "village": {"at": "spawn", "structure": "lotmcraft:story/ashen_village", "ground_level": 1, "blend": true,
              "entities": [{"entity": "minecraft:wandering_trader", "at": "figure", "tag": "story_figure", "name": "The Figure"}]},
  "safehouse": {"relative_to": "village", "dx": -320, "dz": -240, "lazy": true, "structure": "lotmcraft:beyonder_hideout",
                "ground_level": 1, "blend": true},
  "city": {"locate": "lotmcraft:victorian_city", "relative_to": "village", "max_distance": 900, "lazy": true,
           "fallback": {"relative_to": "village", "dz": 560, "structure": "lotmcraft:victorian_city", "ground_level": 9, "blend": true}},
  "lighthouse": {"x": 1200, "y": 70, "z": -40}
}
```

| Field | Meaning |
|---|---|
| `at: "spawn"` / `x`,`y`,`z` / `relative_to` + `dx`,`dz` (`dy`) / `locate` | Where it is. Without `y` the ground height is used |
| `at: "forsaken_arrival"` / `"forsaken_court"` / `"chernobyl"` | Places the world generator made in the Forsaken Land (the dimension is set for you): where crossing from the Forsaken Isle sets players down, the Giant King's Court, and the Chernobyl site nearest to `near` (another location), with `.entrance`, `.deep` (the walkable spot inside that is the longest walk from the entrance) and `.center`. `dx`/`dz` shift the first two |
| `at: "berserk_sea"` / `"isle_gap"` | Overworld places on the Forsaken Isle: open water on the Berserk Sea straight out from the gap in the fog wall (800 blocks from the isle's centre), and the gap's mouth at the outer end of the Giant King's Court. Their y is the sea level; give `"y"` (any value) to place a template on the water at that height (with `y_offset`). Without an isle they fall back to a spot south of `near` |
| `dimension` | Which dimension the location is in (default the overworld). Locations `relative_to` a Forsaken Land location need `"dimension": "lotmcraft:forsaken_land"` too |
| `toward`, `fraction` (default 0.5) or `distance`, `side` | With `relative_to`: on the way towards another location, e.g. halfway between the village and the city, `side` blocks to the right of the line. Good for places "on the road" when the other end isn't at a fixed spot |
| `locate`, `search_radius`, `max_distance`, `fallback` | Find a naturally generated structure (id or `#tag`) no further than `max_distance` blocks; otherwise use `fallback` |
| `structure` | Structure template to build there (centered on the spot). Its height is the median of the terrain across the whole footprint, like worldgen structures |
| `ground_level` (default 0) | How many bottom layers of the template are ground, the same value as a worldgen structure's `ground_level`: layer `ground_level` ends up level with the first air block above the terrain, and blending eases the land towards the layer below it. Story builds (`tools/story`) have their ground on layer 0, so use `1`; `0` for a template that stands on top of the terrain (evernight / blazing sun church); bigger for templates that bring a soil slab (harvest church `7`, Victorian city `9`). Values for the worldgen templates are in their `worldgen/structure/*.json` |
| `y_offset` | Extra blocks up/down on top of `ground_level` (normally not needed) |
| `exclude_entities` | Entity ids the template brings along that the story doesn't want, e.g. `["lotmcraft:beyonder_spawner", "lotmcraft:beyonder_npc"]` on the city so story mode has no Beyonder gathering there. They are skipped when placing and removed from the box afterwards |
| `flatten` (default true), `foundation` | Clear trees/terrain above and fill holes below the template with `foundation` |
| `blend` (default false), `blend_margin` (default 10, 2-24) | **Set this on every location that builds a structure.** Blend into the terrain instead of sitting on a cut-out pad: around the footprint the ground is eased from the structure's ground level back to its natural height over `blend_margin` blocks (cut down or built up, with a little noise so the edge isn't a perfect rectangle), using each column's own surface and soil (sand in a desert, snow stays snowy, trees on cut ground are removed). The footprint is filled with local soil instead of a foundation pillar, and the template's own ground near its edge is dressed in the local surface, fading towards the middle (template grass turns into sand/snow where grass doesn't belong). Replaces `flatten` |
| `avoid_water` (default true) | Search outward (further for big templates) for a spot whose whole footprint is dry land above sea level and not too steep, sampled on a grid across the footprint; if none is perfect, the driest one found |
| `rotation` | `none`, `90`, `180`, `270` or `random` |
| `lazy` | Build in the background after the world starts instead of during world creation (see below) |
| `priority` | Background build order, higher first (default 0). The main story builds the city (100) and the inn (90) first so the main road exists early |
| `entities` | Entities spawned once when the place is built (story NPCs): `entity`, `at` (a marker or `center`/`front`/`base`), `dx/dy/dz`, `yaw`, `tag`, `name`, `nbt`, `invulnerable`, `no_ai` (both default true) |

**Defaults for every location.** `"location_defaults": {"blend_margin": 12}` (in any story file, before the locations
it should apply to; the main file is read first) gives every location these fields unless it sets them itself. The
main story doesn't use it: every location that builds something says `"blend"` and `"ground_level"` itself. A
`fallback` inherits its parent's `blend`, `blend_margin`, `flatten` and `avoid_water` (not `ground_level`, which
belongs to the template).

**Markers.** Put DATA-mode structure blocks into a template and give them a name ("metadata") such as `figure` or
`keepsake`. They become sub-locations like `village.figure` and are removed when the template is placed. Every
built location also gets `.center` (top of the middle column), `.base` (floor level in the middle), `.front` (ground
just outside the north edge) and `.origin`. Use them anywhere a `location` is accepted.

**Building.** Non-lazy locations are built during world creation, before anybody joins. Lazy ones are queued and built
in the background right after the world starts: their chunks generate asynchronously, then the template is placed
one 16x16 column per tick. A big location (the 113x101 city) takes about a minute and never freezes the server; small
ones take a few seconds. Nothing is ever searched or built synchronously: if a lazy location is needed before it's
done (a compass, a teleport, `/story location tp`), it gets a provisional position right away (where it is going,
with the ground height estimated from the terrain noise) and is moved to the front of the build queue. Its markers and
entities appear when the build finishes, and the finished position replaces the provisional one.

**Prepared before play.** `"prepare"` names the places and walkways the opening of the story needs. They are built
first, with most of each server tick, while every player sees a loading screen (the story's title, a turning brass
sigil, falling ash, a progress bar with the current step, rotating tips). Players stand still and can't be hurt
meanwhile, and the story only starts when everything listed is ready. Everything else keeps building in the background
afterwards, as before.

```json
"prepare": {
  "title": "The Survivor",
  "locations": [{"id": "city", "text": "Raising the city"}, "inn"],
  "paths": [{"id": "village_to_inn", "text": "Laying the road to the inn"}, "inn_to_city"],
  "tips": ["Press O to open your journal.", "Not every voice that calls your name belongs to someone."]
}
```
Entries are ids or `{"id", "text"}` (the step shown while it is built). Non-lazy locations are built during world
creation anyway, so list the lazy ones the opening needs. A later story file can add to the lists.

**Plan first, build second.** Before anything is built, every queued location is planned in build order: its spot
is picked (dry ground, clear of everything planned or built before it) and recorded with its footprint. That takes a
moment per location (the terrain is read from the world generator's noise, so no chunk is generated for it);
building one can take a minute. Walkways only need the plans, so the main road is laid within
the first half minute while the city is still going up - and the city is then built exactly where the road ends.

**Story builds never overlap.** Every build records its footprint (`<id>.min` / `<id>.max`); a new one is pushed
outward, away from whatever it would touch, until it clears every earlier build by a few blocks. Templates bigger
than 96x96 are split into tiles off the server thread first, so each chunk only processes its own blocks (the large
city would otherwise cost about half a second per chunk).

`locate` searches never block the server either. The candidate spots within `max_distance` are worked out from the
structure's placement rules, spots in the wrong biome are dropped, and the rest are generated on the world-generation
threads; the nearest one that really has the structure wins. (A server-thread search used to freeze the game for
minutes on seeds without a nearby city.) `search_radius` is capped to what `max_distance` can reach. When the server stops, the chunks the
builders asked for are allowed to finish generating (at most 15 seconds, usually well under one) before the builders
let go of them: a chunk dropped half-way through generation can leave the shutdown spinning forever.

Location ids anywhere in the story may use variables: `"city.div_{var:church}_door"` is the door of the group's own
division (objective waypoints, `near`, `teleport`...).

`/story location list` shows what is resolved, `/story location tp <id>` takes you there, `/story location forget <id>`
makes it get placed again next time (the old blocks stay).

**Story builds** are generated by `tools/story/build_structures.py` (toolkit: `buildlib.py`) into
`data/lotmcraft/structure/story/`: `python tools/story/build_structures.py [names...]`. `tools/story/preview.py <names>`
renders an isometric view (stairs, slabs, fences and doors drawn with their own shapes, markers in magenta) without
starting the game; `--view nw|ne|sw|se` picks the corner, `--cut Y` cuts the build open above y, `--levels 1,6` draws
floor plans with an arrow on every stair pointing up its steps. It runs without Pillow (falls back to `tools/fx/minipil.py`).

`tools/story/lint_structures.py [names...]` checks the saved templates (hand-made ones too) for building quirks and
exits with 1 if it finds any: staircases with too little headroom (two free blocks over every step, three where you step
on to the next one), a slab or a wall at the top, or something standing at the foot; stairs that climb one way and face
another; doors that open into a wall or a step; ladders with nothing behind them or no way off at the top; carpets,
candles, plants and lanterns with nothing to stand or hang on, and chains hanging from air. Run it after every build.

The toolkit helps avoid them: `Template.climb(path, y, block)` lays a staircase along a list of cells (turning on
`"flat"` landings), every step facing the way up, and clears three blocks above each step (cutting the floor above);
`rail_hole()` puts a railing round the hole that leaves; `spiral()` builds a spiral stair round a core whose corner
steps face the new side, so it climbs without jumps. `gable_roof` / `hip_roof` close the roof's underside (no gap
between wall and roof). Every save runs `tidy()`, which takes out what would pop off or hang in the air.
`house()` gives two-storey houses a real staircase when one fits (`plan_stairs`: along a side or the back wall, or
turning in a back corner; a ladder otherwise), a gabled porch over the door (`porch=True`, the default) or a canopy
with a lantern, and `cottage()` furnishes kitchens, dining tables, beds with night stands, wardrobes and desks.

To replace a build with a hand-made one, save it with a structure block under the same name and keep the marker names:

| Template | Markers |
|---|---|
| `ashen_village` (64x64) | `wake`, `figure`, `figure_entry`, `plaza`, `door`, `table`, `keepsake`, `symbol`, `diary`, `notice`, `scav_herbs`, `scav_savings`, `scav_cauldron` |
| `haunted_ruin` | `entry`, `relic` |
| `trader_camp` | `fire`, `trader`, `wares` |
| `church_combat` | `priest`, `mentor` (`church_steam`, `church_knowledge` are still built but unused) |
| `incident_farm` | `entry`, `clue_bed`, `clue_vial`, `clue_journal`, `barn` |
| `black_market` (`ground_level` 9) | `entrance`, `doorman`, `grisel`, `broker`, `mott`, `fence`, `wren` |
| `city_market` | `bertram`, `ysolde`, `holt`, `vane`, `corwin`, `tilly`, `board` |
| `silent_house` | `entry`, `seals`, `diary`, `mirror` |
| `warehouse` | `entry`, `guards`, `crate`, `book` |
| `cemetery` | `entry`, `grave`, `crypt` |
| `morgue` | `entry`, `guards`, `slab` |
| `pell_flat` | `entry`, `pell` |
| `sunken_chapel` | `entry`, `choir_a`, `choir_b`, `altar`, `stranger` |
| `roadside_inn` | `entry`, `innkeeper`, `hearth`, `stable`, `sign` |
| `wayside_shrine`, `milestone`, `broken_cart`, `signpost`, `roadside_well`, `travelers_camp`, `watchtower`, `farmstead` | none (roadside features for walkways) |

## Walkways (procedural paths)

Roads between story locations are generated, not hand-built. Each path runs from one location to another in a
**style** defined in JSON; both can live in any story file.

```json
"path_styles": {
  "country_road": {
    "width": 3,
    "blocks": {"minecraft:dirt_path": 6, "minecraft:coarse_dirt": 2, "minecraft:gravel": 2},
    "edge": {"minecraft:coarse_dirt": 2, "minecraft:podzol": 1},
    "foundation": "minecraft:dirt",
    "bridge": {"deck": {"minecraft:spruce_planks": 1}, "rail": "minecraft:spruce_fence", "support": "minecraft:stripped_spruce_log"},
    "lamps": {"post": "minecraft:spruce_fence", "top": "minecraft:lantern", "height": 2, "spacing": 36},
    "features": [{"structure": "lotmcraft:story/wayside_shrine", "spacing": 150, "offset": 3, "chance": 1.0, "blend": true}],
    "wiggle": 8, "wavelength": 120, "clear_height": 4, "max_cut": 4
  }
},
"paths": {
  "village_to_inn": {"from": "village", "to": "inn", "trim_from": 36, "trim_to": 17, "style": "country_road"}
}
```

| Style field | Meaning |
|---|---|
| `width` | Road width in blocks |
| `blocks`, `edge` | Weighted palettes (`{"block": weight}` or one block id; block states like `"minecraft:oak_slab[type=top]"` work) for the road and its one-block border |
| `foundation` | Fills dips under the road (up to 6 deep) |
| `bridge` | Over water: `deck` palette, `rail` (on both sides) and `support` pillars down to the bottom every 4 blocks |
| `lamps` | `post` block stacked `height` high with `top` on it, every `spacing` blocks, alternating sides |
| `features` | Templates placed beside the road every `spacing` blocks with `chance`, `offset` blocks from the edge, front (north side) facing the road. Each feature sets `blend` (default false) like a location: the ground around it is eased over `blend_margin` blocks (default 3, never closer to the road than `offset` - 1) and it takes on the local soil; without it the feature gets a pad of the style's `foundation`. `ground_level` (default 1) as for locations |
| `wiggle`, `wavelength` | How far (blocks) and how often the road bends; ends are always straight |
| `clear_height`, `max_cut` | Plants and trees above the road are always cleared up to `clear_height`; solid terrain only where the road cuts at most `max_cut` deep |

A path needs `from`, `to` (locations or markers) and `style` (a name or an inline style object). `priority`
(optional) makes it go ahead of location builds: no location with a lower or equal priority starts building while the
path can be built (the main story gives the village - inn - city road 100). It starts and
ends at the edge of its two builds by itself (from their footprints); `trim_from` / `trim_to` can only push the ends
further out. `seed` fixes the shape.

The road follows the natural ground (roofs and trees don't lift it) but never climbs more than one block per step.
It bends around every other story build in its way, passing each on the side away from its centre and easing in and
out of the bend, and it never replaces or clears anything built: wherever a column holds planks, bricks, glass and the
like (a natural village, somebody's house), the road leaves those cells alone. Natural ground, plants, trees, water
and other walkways are fair game. Roadside features skip spots that overlap a build.

Each path starts as soon as both of its ends are *planned* - it doesn't wait for them to be built - and is built one
24-step segment at a time (chunks load asynchronously first). Paths are remembered per world. `/story path list` shows their state, `/story path rebuild <id>` builds one again (the
old blocks stay).

## Barriers

The "invisible force" that keeps players in an area. While `active_when` holds for a group, members who leave the
radius are pulled back with a nausea effect and a whisper. Each hit increases the variable `barrier.<id>`, fires the
trigger `barrier:<id>` (so a `trigger` objective can wait for "try to leave"), and runs `on_hit`. Creative and
spectator players are ignored.

```json
"barriers": {
  "village_edge": {"location": "village", "radius": 30,
                   "active_when": {"type": "quest_completed", "quest": "three_roads", "invert": true},
                   "sound": "minecraft:ambient.soul_sand_valley.mood", "cooldown": 80,
                   "on_hit": [ {"type": "dialogue", "target": "self", "speaker": "The Figure", "lines": ["It will not let you go yet."]} ]}
}
```

`"keep_out": true` turns a barrier around: players are kept **out** of the radius (pushed back; someone found well
inside is put at `exit`, a location). `"floor_dy": -18` gives a barrier a floor: anyone more than 18 blocks below its
location (falling off a floating island) is caught and put at `exit` (or the location). The churches' division houses use it with `active_when` "not of this church".

## Atmosphere and areas

The mood of the story is data too: a story-wide `"atmosphere"` that applies everywhere, and local `"areas"` around a
location that take over near it (they fade in over 10 blocks at their edge). Both understand the same fields:

| Field | |
|---|---|
| `darkness` | 0-1: darkens the view (0.15 is "overcast", 0.4 "something is wrong here") |
| `tint` | `{"color": "#1c1a2e", "strength": 0.1}` (or just `"#rrggbb"`): a colour wash over the view |
| `vignette` | 0-1: dark screen edges |
| `fog` | `{"start", "end", "color", "color_strength"}`: fog distance in blocks (never further than the render distance) and colour; `color_strength` (default 1) is how much the colour replaces the sky/fog colour |
| `particles`, `sound` | Falling particles and an ambient loop (see below) |
| `active_when` | Conditions; only applies while they hold |

Unset fields keep what applies around them (an area without `darkness` keeps the story-wide darkness). Everything
eases in and out, so walking into an area or a story change never pops. Darkness, tint and vignette are drawn under
the HUD, so text stays readable.

```json
"atmosphere": {"darkness": 0.14, "vignette": 0.55, "tint": {"color": "#1c1a2e", "strength": 0.10},
               "fog": {"start": 40, "end": 170, "color": "#525866", "color_strength": 0.45}}
```
`"atmosphere"` can also be a list of such objects with different `active_when` (e.g. a darker one for a later act).

Areas sit around a location: falling particles, fog, an ambient sound and the screen effects above. `no_mob_spawns`
also keeps natural mob spawns out of the area.

```json
"areas": {
  "ashfall": {"location": "village", "radius": 40, "no_mob_spawns": true,
              "particles": [{"type": "minecraft:white_ash", "density": 6, "spread": 14, "fall": 0.015}],
              "fog": {"start": 2, "end": 34, "color": "#4f4b48"},
              "darkness": 0.30, "vignette": 0.85, "tint": {"color": "#2a2420", "strength": 0.12},
              "sound": {"sound": "minecraft:ambient.basalt_deltas.mood", "interval": 220, "volume": 0.35},
              "exclude": [{"location": "village.wake", "radius": 2.5}],
              "active_when": [ conditions ]}
}
```
`exclude` makes holes where no particles fall (Act 1's "ash that does not fall"). Particle types must be simple
particles (ash, white_ash, soul, smoke, snowflake...).

---

## Branching

There are three tools, and they combine well.

**1. Choices**: the player decides.

```json
{"type": "choice", "id": "neil_offer", "speaker": "Old Neil",
 "lines": ["I have a formula. Will you take it?"],
 "options": [
   {"id": "accept", "text": "Accept", "actions": [{"type": "start_quest", "quest": "the_formula"}]},
   {"id": "bribe",  "text": "Offer an emerald", "if": {"type": "has_item", "item": "minecraft:emerald"},
    "actions": [ ... ]},
   {"id": "refuse", "text": "Refuse", "actions": [{"type": "start_quest", "quest": "the_hard_way"}]}
 ]}
```
- `id` must be unique within the story. The result is remembered: `{"type": "choice", "choice": "neil_offer", "option": "accept"}`.
  It is also stored as the variable `choice.neil_offer` (the option's index).
- Options whose `if` fails are shown greyed out; options whose `visible_if` fails are hidden (e.g. a question that was
  already asked).
- Choices can also be defined in a file's top-level `"choices": [ ... ]` list and shown with `show_choice`. Options that
  run `show_choice` on their own choice build a **question hub** (ask as much as you like, then pick).

**2. Conditional follow-ups**: the story reacts to earlier decisions.

```json
"next_mode": "first",
"next": [
  {"quest": "redemption",  "if": {"type": "var", "name": "trust", "op": ">=", "value": 3}},
  {"quest": "betrayal",    "if": {"type": "choice", "choice": "neil_offer", "option": "refuse"}},
  "neutral_path"
]
```

**3. `if` actions** for smaller variations inside a quest (different dialogue, bonus rewards...).

Endings: run `{"type": "end_story", "ending": "good"}`. The story's `on_end` can then branch on
`{"type": "var", "name": "ending.good"}`. Side quests keep working after the ending.

## Story NPCs

Story characters are `lotmcraft:story_npc` entities. They stand still, can't be pushed, never despawn, and never trade
or wander off. **Nothing hurts them**: no player hits, abilities, magic, fire, effects, knockback or direct health
changes, and mobs don't target them. Only creative players and `/kill` can remove them. Their look is set with an `npc` block, both in a
location's `entities` and in the `spawn` action:

```json
{"at": "figure", "tag": "story_figure", "name": "The Figure",
 "npc": {"form": "player", "skin": "lotmcraft:hooded_figure", "pose": "sit", "look_at_players": false}}
```

| Field | Meaning |
|---|---|
| `form` | `player` (default): a player model. Or any entity id, vanilla or lotmcraft (`minecraft:villager`, `lotmcraft:murloc`, `minecraft:enderman`...): the NPC is drawn as that entity and gets its size |
| `form_nbt` | Customises the form, e.g. `"{VillagerData:{profession:\"minecraft:cleric\",level:5,type:\"minecraft:taiga\"}}"` |
| `skin` | For player form. `"lotmcraft:hooded_figure"` = `assets/lotmcraft/textures/entity/story_npc/hooded_figure.png` (drop your own 64x64 skins there, any namespace works). A full path ending in `.png` is used as is. `"player:<name>"` / `"uuid:<uuid>"` = that Minecraft account's skin (downloaded once) |
| `slim` | Slim (3px) arms |
| `pose` | `stand` (default) or `sit` (place it at seat height, e.g. `"dy": 0.5` on a stair) |
| `look_at_players` | Default true: the head follows nearby players. False keeps it perfectly still |
| `name_through_walls` | Default true. False: the name tag only shows while the viewer can actually see the NPC (the churches' people use this) |
| `keep_distance` | Blocks. A player who comes closer makes the NPC stand and ease back (at most 3.5 blocks from its spot, never through walls), facing them; once they're further away it returns, sits back down and turns as before. The Figure uses 2.6 |

Story NPCs can also be summoned directly:
`/summon lotmcraft:story_npc ~ ~ ~ {Form:"player",Skin:"player:Notch",CustomName:'"Notch"',CustomNameVisible:1b}`.

The `npc` action changes NPCs that are already in the world (all loaded NPCs with that tag), e.g. to make the Figure
stand up: `{"type": "npc", "tag": "story_figure", "pose": "stand"}`. It accepts `form`, `form_nbt`, `skin`, `slim`,
`pose`, `look_at_players`, `keep_distance`, `name` and `vanish`.

**Leaving.** `vanish` makes NPCs with that tag leave - because they're no longer needed, or because the character is
somewhere else now:

```json
{"type": "npc", "tag": "story_figure", "vanish": {"when": "now", "effect": "door"}}
{"type": "npc", "tag": "story_wren", "vanish": "away"}
```

| `when` | |
|---|---|
| `now` | Right away, in front of everyone, with the `effect` |
| `away` | Once no player is within `radius` blocks (default 40). Nobody sees it, so no effect |
| `unseen` | Once no player is looking at it (out of view, behind a wall, or far away) |

| `effect` | |
|---|---|
| `door` | A Door-pathway door opens beside the NPC (the Apprentice door, glowing), the NPC stands up, walks through, and the door closes behind them. If there's no room for a door it shimmers away instead |
| `smoke` | A puff of smoke |
| `shadow` | Sinks into ink and soot, with a soul sound |
| `sparkle` (or `fade`) | Dissolves into motes of light |
| `{"particle": "minecraft:...", "count": 30, "sound": "minecraft:...", "pitch": 1}` | Your own |
| `none` | Just gone |

`"vanish": "door"` is short for `now` + that effect; `"vanish": "away"` / `"unseen"` for that `when`. The order also
reaches NPCs with that tag in unloaded chunks: they leave quietly the next time they load. It never reaches NPCs that
are spawned with the tag afterwards. NPCs on their way out can't be talked to, and `unique` spawns ignore them.

`spawn` takes `"replace"` for a character who moves: earlier NPCs with the same `tag` leave (`true` = once nobody is
near, or any `vanish` value), and the new one appears:
`{"type": "spawn", "location": "black_market.wren", "tag": "story_wren", "replace": "away", "npc": {...}}`.

`route` (a list of locations or `{"location", "dx", "dz"}`) walks them through several points in order; with
`"loop": true` they patrol them forever (guards, servants, a heretic being followed).

NPCs can also **walk**: `walk_to` (a location, plus `dx`/`dy`/`dz`) and `speed` (default 0.6). They pathfind there (or
walk in a straight line if there is no path), then snap onto the spot and take `pose` / `yaw` on arrival:

```json
{"type": "spawn", "location": "village.figure_entry", "tag": "story_figure", "unique": true,
 "npc": {"form": "player", "skin": "lotmcraft:hooded_figure", "look_at_players": false}},
{"type": "npc", "tag": "story_figure", "walk_to": "village.figure", "dz": 1, "dy": 0.5, "pose": "sit", "yaw": 180}
```

The hooded Figure's skin is painted by `tools/story/paint_skins.py`.

## NPCs and interactions

Spawn story NPCs with the `spawn` action (or a location's `entities`), give them a `tag`, then react to right-clicks:

```json
"interactions": [
  {"id": "neil_first_talk", "entity": {"tag": "story_neil"},
   "if": {"type": "quest_active", "quest": "meet_neil"},
   "once": false, "cancel": true,
   "actions": [ {"type": "dialogue", "speaker": "Old Neil", "lines": ["..."]} ]},
  {"id": "neil_idle", "entity": {"tag": "story_neil"},
   "actions": [ {"type": "actionbar", "text": "Old Neil nods.", "target": "self"} ]}
]
```
- The **first** interaction whose entity and `if` match runs. Put specific ones first and a fallback last.
  `"priority"` (default 0; ids ending in `_idle` default to -5) orders them across files: higher goes first. Interactions
  without any `if` always come after all conditional ones (files are merged in no fixed order, so a fallback in one file
  can't swallow a conditional interaction in another).
- `cancel` (default true) stops the normal right-click, for example the villager trade screen.
- `once: true` makes it run only once per group.
- Interactions run before `talk` objectives are counted, so an interaction can check `quest_active` for the
  "talk to X" quest it belongs to.

You can also match an entity type (`"entity": "minecraft:villager"`) or a custom name (`"name": "Old Neil"`).
Tags and names may contain variables: `{"tag": "story_mentor_{var:church}"}` matches the mentor of the church the
group joined (works in interactions and in `talk` / `kill` objectives).
Entities that already exist in the world, such as structure NPCs, can be tagged with `/tag`.

**Block interactions** (clue spots, lecterns, doors) use `block` instead of `entity`:

```json
{"id": "clue_door", "block": {"location": "village.door", "radius": 1.6}, "once": true,
 "actions": [ {"type": "dialogue", "speaker": "You", "lines": ["One door. Not a scorch mark on it."]} ]}
```
`block` can also hold a block type: `{"block": "minecraft:lectern"}`.

---

## Commands

| Command | Permission | |
|---|---|---|
| `/story status [player]` | everyone (own) / OP (others) | Progress, objectives, variables |
| `/story decide` | everyone | Reopen your pending choice |
| `/story enable` / `disable` | OP | Toggle story mode |
| `/story list` / `select <id>` | OP | Loaded stories / pick this world's story |
| `/story validate` | OP | Show problems in the loaded story files |
| `/story location list` / `tp <id>` / `resolve <id>` / `forget <id>` | OP | Inspect, visit, build or re-place story locations |
| `/story path list` / `rebuild <id>` | OP | Walkway state / build one again |
| `/story world apply` | OP | Apply the story's `world` block again |
| `/story reset [player]` | OP | Restart the group's story |
| `/story quest start\|complete\|fail\|abandon <quest> [player]` | OP | Jump around while testing |
| `/story quest skip <quest> [player]` | OP | Finish the current step of a stuck quest (runs that step's `on_complete`; completes the quest if it was the last step) |
| `/story chapter <chapter> [player]` | OP | Set the chapter |
| `/story var set\|get <name> [value] [player]` | OP | Edit variables |
| `/story trigger <players> <id> [amount]` | OP / command blocks | Advance `trigger` objectives |

A typical testing loop: edit JSON → `/reload` → `/story validate` → `/story reset` → play.

---

## Java API

Everything lives in `de.jakob.lotm.story`.

```java
// Advance "trigger" objectives from mod code (e.g. when a ritual succeeds):
StoryManager.fireEvent(new StoryEvent.Trigger(player, "ritual_done", 1));

// New objective / action / condition types (register during mod construction):
StoryObjectives.register("drink_potion", MyPotionObjective::new);   // extends StoryObjective
StoryActions.register("grant_title", json -> ctx -> ...);            // StoryAction
StoryConditions.register("has_title", json -> ctx -> ...);           // StoryCondition
```

| Class | Role |
|---|---|
| `data/StoryLoader` | Data-pack reload listener (`lotm_stories`) |
| `data/StoryDefinition`, `StoryQuest` | Parsed story, chapters, quests, interactions |
| `objective/*`, `action/*`, `condition/*` | Type registries plus the built-in types |
| `engine/StoryManager` | Quest lifecycle, branching, choices, rewards, syncing |
| `engine/StoryProgress`, `StorySavedData` | Saved state per group (`data/lotmcraft_story.dat`) |
| `engine/StoryEvents` | Hooks game events into the engine |
| `network/*` | Packets and the `StoryView` the client draws |
| `client/*` | HUD tracker, journal, dialogue screen, toasts |
| `engine/StoryLocations` | Locations: locating, building (also in the background), markers |
| `engine/StoryBarriers`, `StoryAreas`, `client/StoryAmbience` | Barriers, mob-free areas, particles/fog/sound |
| `npc/StoryNpcEntity`, `npc/client/StoryNpcRenderer`, `StoryNpcSkins` | Story NPCs: forms, skins, sitting |
| `client/StoryUi`, `StoryButton` | Shared sprites, colours and the brass button |
| `util/mixin/CreateWorldGameTabMixin` | The Create World toggle (also turns off pathway selection) |

---

## Act 1: The Survivor

| File | Chapter |
|---|---|
| `main.json` | Act header: start, world settings, all locations, the village barrier, atmosphere areas |
| `main/ch1_ashes.json` | 1. Ashes: waking up, the five clues (door, symbol, locket, table, ash circle), two lore books. Once two clues are found **and the mother's locket is picked up**, the Figure walks in from the east and sits down at the center |
| `main/ch2_figure.json` | 2. The Figure at the Center: one conversation, built as a chain of choices (`fig_stage`, so walking away and back resumes it). Beyonders, the village, the mother, the pull - threaded with three small questions the player can't really answer (what did you hear, how did your mother sleep, what woke you) that are probes. One slip: "a degeneration that deep..." corrected to "a fire". The Figure never comes close (`keep_distance`) and its gaze keeps sliding off the player (the True Creator's concealment). Sets `probe_heard`, `probe_mother`, `probe_woke`, `mother_signs`, `noticed_slip` |
| `main/ch3_roads.json` | 3. The Three Roads: the Figure lays out all three roads (pitch, benefit, cost), you choose and receive a keepsake; the barrier lifts. The Figure (a Door-pathway Beyonder) leaves through a door it opens in the air - on the organization road you follow it through |
| `main/ch4a_organization.json` | 4A. Safehouse, test of nerve at the haunted ruin, then the Figure gives the Spectator / Seer / Marauder formula with its ingredients and a brewing cauldron; you brew and drink it; marked map |
| `main/ch4b_church.json` | 4B. Travel to the city and tell your story at the five churches (Evernight - Nighthawks, Lord of Storms - Mandated Punishers, Eternal Blazing Sun - Inquisition, Earth Mother - Fertility Order, God of Combat - Twilight Vanguard). Surviving a Beyonder incident gets you their division - but no church will look for your mother. The priest gives you the **address of the division's safe house**, a townhouse in the city with a basement (Blackthorn Security Company, 36 Zouteland Street / Harbour Salvage & Assurance, 9 Tidewater Row / St. Lucan's Lamp Society, 14 Candle Street / Greenhand Infirmary, 5 Orchard Close / The Iron Hall Boxing Club, 22 Anvil Lane). Mentor and squad meet you in the basement and send you to the Brennan farm (three clues, what lives in the barn); formula and ingredients; brew, drink. The mentor won't look for your mother, so you decide to (`own_search`). Sets `church`, `mentor_name`, `division`, `potion_name`, `div_address` |
| `main/ch4c_alone.json` | 4C. Scavenge the ruins (herbs, Ida's emeralds, the smith's brewing cauldron), go to the city, ask the east market's traders, meet Wren (a finder who offers help and keeps turning up) and get the password, find the black market under Crane's pawnshop: Lysander Crane (formulas: Hunter / Assassin / Corpse Collector), Mother Grisel (ingredients), Old Mott (spares), Pip (buys iron, gold, diamonds). Brew, drink; Wren brings your mother's torn letter. The black market stays open afterwards (`bm_found`) |
| `main/world_roads.json` | The Drowned Lantern inn (about halfway to the city, via `toward`) and its innkeeper: first night free, then 2 emeralds to heal and set your spawn point, plus road rumours. All walkway styles and paths: country road village - inn - city, cobbled streets from the city to the market, morgue, warehouse, silent house and the journalist's flat, a soul-lit gravel lane to the cemetery, overgrown trails cemetery - sunken chapel and safehouse - haunted ruin, a dirt trail to the trader's camp |

Background the player only ever sees the edges of: the Figure is a demigod of the Twilight Hermit Order (secretly
guided by Adam). The seed of degeneration in the mother was planted generations ago and woken on purpose; the Order
holds her and means to bring her to Sasrir in the Forsaken Land of the Gods. The True Creator noticed and hides the
player - which is why the Figure can't quite look at you. Grey coats are the Order's people on the road (the stranger
who sold Tom Brennan his potion, the riders who took the cart out of the valley).

New structures for Act 1 (`tools/story/build_structures.py`): `church_combat`, `incident_farm` (the Brennan farm,
markers `entry`, `clue_bed`, `clue_vial`, `clue_journal`, `barn`), `black_market` (underground hall under a
pawnshop shack, `ground_level` 9, markers `entrance`, `doorman`, `grisel`, `broker`, `mott`, `fence`, `wren`), and
three scavenging spots in the ashen village (`scav_herbs`, `scav_savings`, `scav_cauldron`).

## Act 2: The Initiate

Each path continues automatically a few seconds after "End of Act 1". Every path has the same skeleton:

1. **Arrival and hub** - a base, a contact who explains the board, acting (digestion) and sanity.
2. **The board** - jobs tagged by type; any **four** finish it. Only one job at a time (`board_busy`); failed jobs go
   back on the board (`repeatable`). Acting jobs digest the potion faster (`digest` 0.3 instead of 0.12).
3. **Midpoint** - after two jobs, `<path>_advance8` hands out the Sequence 8 formula and the mod's own ingredients
   (`brewing_kit`, `ingredients: "mod"`); the player gathers the vanilla ones, brews in a cauldron and drinks.
4. **Convergence mission** - the act's main mother clue.
5. **Closing** - the Figure (or a key NPC) and the hook into Act 3: the mother is far away, tied to the Twilight
   Hermit Order and to "the land the gods abandoned".

**Sequence 7**: earned at the end of the convergence by players with six or more jobs or a passed **Trial of the
Potion** (an optional fight against an Examiner one sequence stronger, of the player's own pathway). Failing or skipping
it costs nothing: `seq7_owed` is set and the formula comes at the start of Act 3. On the lone road the convergence
itself is the Sequence 7 attempt.

| File | Content |
|---|---|
| `main/act2_world.json` | Chapters and every Act 2 place: the old ones (east market, silent house, warehouse, cemetery, morgue, Pell's flat, sunken chapel) and the new builds below |
| `main/act2_organization.json` | **The Order.** Hub: the undercroft below a bookbinder's shop (Lieutenant Hester, who answers questions with questions). Jobs: The Quiet Delivery (stealth past patrolling constables, the package hums like the locket), A Debt Collected (threaten, pay or blackmail Lord Vance), The Hollow Chapel (spirits, three components, the anomaly), What the Mirror Saw (four mirrors in the order of a rhyme), Night Shipment (escort a wagon at night), The Witness (question, silence or protect Odo Pratt). The rival's Dusk Cauldron is left out. Convergence: The Sealed Ward - a lullaby through the stone, the lamps gutter when the player comes close, Hester cuts the visit short. Closing: the Figure praises the player, his eyes on the ward, and reassigns them |
| `main/act2_church.json` | **The churches.** The priest posts the duties; the mentor is matched with `story_mentor_{var:church}`. Shared: Initiation Trial (catechism + vigil), Patrol of the Quarter, The Archive Trail, A Parishioner in Trouble, Salvage the Relic (the anomaly: a beam that misses), The Hidden Heretic (follow him unseen), Scouring the Wilds. Signature duties (only for that church): Evernight - The Dreamless Child (a nightmare far above the land), Whispers in the Crypt; Combat - The Proving Ground (three bouts), Hunt the Marauders; Storms - Storm Run (a boat round three buoys in a storm), The Drowned Cargo (the Grey Heron's logbook); Earth - The Withering Field, Mending the Wounded; Sun - Cleansing the Tainted (spare or hand over the boy), The Public Sermon. Convergence: The Hidden Ledger in the Diocesan Archive's vault (an Order operative visited the valley; the details and the mother clue differ per church). Closing: the Figure watches from the edge and leaves through a door |
| `main/act2_solo.json` | **The lone road.** Hub: a rented room near the pawnshop; Wren's slate is the board. Jobs: Scavenger's Round (the old quarry), The Broker's Favor (wait at a grave for Crane's buyer), Ghost Light Marsh (sanity drains; too low and you run; the anomaly), Forgery and Fire (servants patrol; a three-number safe), The Failed Initiate (Teodor's notes: too little digestion, a cheap substitute), Midnight Duel (a Beyonder of the player's own pathway and sequence), Whispers Beneath the Mill (accept the bargain - all the ingredients, a chunk of sanity - or fight). Convergence: The Third Potion Gamble - genuine or substitute, careful or quick decide clean / messy (stronger, unstable) / failed; afterwards the vision through the concealment. Closing: letters from the Order, a church and Crane's ring |
| `main/act2_city.json` | The east market's side quests (Bertram, Ysolde, Holt, Tilly, Vane), open on every path once Act 2 has begun |

Shared moments: an **anomaly** in one dangerous job per path (`anomaly_events_seen`), and the **locket** reacting near
a key place (`locket_reactions`: the sealed ward, the archive vault, the mill cellar; also the Order's package and the
withering field's idol). Flags: `act2_quests_completed`, `done.<job>`, `order_trust` / `church_standing` /
`notoriety`, `sequence8_unlocked`, `sequence7_unlocked`, `seq7_owed`, `trial_passed`,
`convergence_mission_result` (clean / messy / failed), `clue.*` (per path, for Act 3), `act2_complete`.

New builds (`tools/story/build_act2.py`):

| Template | Markers |
|---|---|
| `order_undercroft` (`ground_level` 10) | `front`, `shop`, `lieutenant`, `board`, `vault`, `mirror_1`..`mirror_4`, `ledger`, `ward`, `inside` |
| `noble_manor` | `entry`, `noble`, `study`, `servant` |
| `nightmare_room` (placed with `y_offset` 70) | `arrive`, `bed`, `thing` |
| `combat_arena` | `entry`, `center`, `gate_a`, `gate_b`, `warden` |
| `marauder_camp` | `entry`, `fire`, `chief`, `token` |
| `storm_harbor` (`ground_level` 6) | `entry`, `boat`, `buoy_1`..`buoy_3`, `wreck`, `harbourmaster` |
| `withering_field` | `entry`, `roots`, `well`, `idol`, `farmer` |
| `church_archive` (`ground_level` 7) | `entry`, `archivist`, `shelf_1`..`shelf_3`, `vault_door`, `ledger` |
| `rented_room` | `door`, `desk`, `bed` |
| `ghost_marsh` | `start`, `mid`, `end`, `shrine` |
| `collector_house` | `entry`, `servant_a`..`servant_d`, `clue_1`..`clue_3`, `safe` |
| `old_mill` (`ground_level` 7) | `entry`, `cellar`, `spirit` |
| `old_quarry` (`ground_level` 13) | `entry`, `pit`, `cache_1`..`cache_3` |

`lost_camp` reuses the roadside `travelers_camp` template.

## Act 3: The Assassination

Each Act 2 closing starts its Act 3 opening a few seconds after "End of Act 2". `main/act3.json` holds all of it.

Lord Chancellor Aldric Harrow - who signed the valley's cordon and sealed its file, and has started reading it again -
speaks at the **Founders' Memorial** in three days. `act3_clock` shows the countdown (`store_day` / `days_since`) but
never fails (on the church and lone paths it only starts once the plot is known - see the rumours below): when it runs out the Memorial is "postponed" until the player is ready. Players still owed Sequence 7
get its formula and makings first (`act3_owed7`). The city tightens: constables patrol the east market.

| Path | Opening |
|---|---|
| Order | Hester names the target ("an obstacle"), gives the Sequence 6 formula and the doorman's word: gather the ingredients yourself |
| Church | A dead courier and one scrap of letter ("...when he takes the stage..."); your mentor sends you to listen to the city. Four of five **rumours** (below), report to the mentor, wait for the Church's answer (next morning, or 3 minutes), then the formula and the market as official missions (each church frames the defence its own way) |
| Alone | The city whispers about a dead courier. Four of six **rumours**; at the east market you can overhear Envoy Mireille Cask (Evernight) with a constable and offer your help, or - with two rumours - offer what you know at any church's door (`a3_church_door`). Either way: `alone-church`, the formula, an outsider. That night Hester waits at your desk: with the Church already chosen she only says goodbye; otherwise take the Order's offer (`alone-order`: the Figure watches at the Memorial), refuse her and go to the Church (`alone-church`), or neither (`alone-neutral`: +2 intel, buy or steal the formula from Crane) |

**Rumours** (`main/pacing.json`, written by `tools/story/gen_pacing.py`; `a3_rumours`, `a3_heard.<id>`, trigger
`a3_rumour`): Bargeman Tuck at the docks (the courier ran from the Memorial square; a grey coat on the bridge), the
bill on the east market's board (the Chancellor's face scratched out), Fitch in the backstreets (rooftop keys over the
square), Foreman Dunmore at the Memorial square (a steward from the Chancellor's house measuring the stage), Records
Clerk Abernathy at the city gate (the Chancellor reopened the sealed file of the player's valley) and, alone only, the
overheard envoy. At two and four the player thinks it through; the market favours then fill in the details.

**The black market** (`act3_market`): five favours, one per vendor, any three complete the Sequence 6 set (each
payout is a slot of the player's own recipe - main ingredient, then two pairs of supplementary ones). Every favour raises
the **intel meter** (`act3_intel`, 0-5); all five give a bonus (digestion, sanity, golden apples).

| Favour | Vendor | Clue |
|---|---|---|
| The Vanishing Merchant | Mother Grisel | Fennick's ledger page: nightshade and forged council seals |
| A Fair Price | Pip | someone from the Chancellor's household buys disguises |
| Down the Cistern | Kestrel | a map fragment of the Chancellor's route (new build `city_cistern`) |
| The Wrong Parcel | Lysander Crane | the code phrase: "When the bell rings twice, the candle goes out" |
| Dead Man's Auction | Old Mott | the inside contact: Under-steward Ellis Marrow (bid the right lot, or crash it) |

Skip rule: a player already at Sequence 6 or stronger goes straight to the plan. Otherwise `act3_advance6`
(hold the full set, brew, drink), then **the plan**:

- **Track A** (assassin): stealth / public strike / poison (needs the contact). Guards and escorts depending on the
  plan, then **Brother Calder, the Chancellor's Sentinel** (Twilight Giant 6) as the gatekeeper boss - intel 5 knows
  his old wound (weakness). Then the Chancellor himself: finish it, or lower the knife.
- **Track B** (defender): patrols (two companions) / wards / decoy. **Vesper** (Visionary 6, the Order's Hypnotist):
  phase 1 she strikes from concealment (invisible - unless intel 3+ or wards reveal her), phase 2 she presses for
  45 seconds, phase 3 she goes for the Chancellor and the player chooses: pursue (the Chancellor dies unless decoy or
  intel 5) or shield him (an anomaly: her strike slides off). Beaten, she wears an Order sigil; at intel 4+ the locket
  flares and she says "You are not supposed to be here" - then a door takes her (`act3_assassin_fate`: escaped).
- **Neutral**: at the Memorial - stop it (Track B), do it (Track A), or step aside (the Chancellor dies, and Vesper comes
  for the witness).

**Aftermath**: the Order's inner circle and a lie about the mother's safety; the Church's badge of rank and the sealed
village file (cordon order, the Order operative, a missing transfer route); or, alone, a transfer slip neither side has
and both sides hunting you. Every ending: the mother is on the move toward the Forsaken Land of the Gods.

Flags: `act3_side`, `act3_intel`, `done3.<favour>`, `act3_market_done`, `act3_sequence6_brewed`,
`act3_chancellor_alive`, `act3_boss_defeated`, `act3_church_id`, `act3_inner_circle`, `act3_village_file_obtained`,
`act3_church_hostile` (the Church may hunt the player later), `act3_hunted`, `act3_assassin_fate`, `act3_complete`.

New builds (`tools/story/build_act3.py`): `ceremony_ground` (markers `entry`, `rooftop`, `stage`, `chancellor`,
`decoy`, `guard_1`..`guard_4`, `escort_1`, `escort_2`, `ward_1`..`ward_3`, `hall_door`, `side_door`, `defender`,
`kitchen`, `crowd`) and `city_cistern` (`ground_level` 9; `entry`, `bottom`, `deep`, `lockbox`).

## Act 4: The Pursuit

A road story east of the city, in `main/act4.json`. It starts a few seconds after "End of Act 3" (`act4_bridge`). The
path is `a4_path`: `order` (Act 3 side `order` / `alone-order`), `church` (`church` / `alone-church`) or `alone`.
Abilities can't grief the world from Act 4 on (`allowAbilityGriefing` false; the main story's `world` block sets it too).

| Quest | |
|---|---|
| `act4_departure` | The path's contact (Hester; the mentor or, for `alone-church`, Envoy Cask; Wren) sends a companion along: **Nell Ashby** (Order initiate, keen, secretly reporting back), **Gideon Rook** (veteran of the player's church, pathway by church) or **Wren**. Companions are `unkillable` and follow the player across acts |
| `act4_withering` | **Hollowmere**, a town under quarantine, eaten by warped growth: three growth clues, Granny Wilmot ("the family tree goes back further than anyone remembers") and Dr. Quist, the Ashdown house (the locket reacts to the baby - a dormant carrier), the degenerates, then save / end / abandon Elias (`act4_withering_choice`). The Order's courier letter gives the convoy schedule |
| `act4_aurora_contact` | **Sister Lumen** of the Aurora Order at Hollowmere's chapel: accept a small favour, refuse, or walk on to the waystation without speaking (`act4_aurora_contact` accepted / refused / ignored) |
| `act4_fortress` | **The Order's waystation**, three layers - the gate, the yard, the keep - each by social, stealth or combat (path-flavoured options: the inner-circle ring and a doubt to hide, the Church's forged writ and Veil Incense, Crane's skeleton keys). Clean layers raise `a4_intel` (3 = one fewer escort at the yard). Records of the patient and the sealed chamber built to her measure. `act4_fortress_method` = the approach used most |
| `act4_harbor` | **Grey Haven**, the harbour of lost ships: the fog wears at sanity (the Last Bell's fire steadies it), Harbourmaster Moss, **Pilot Orla Teague**, at the end of the middle pier the drowned crawl out of the water (no Spirit World trip). `act4_rival`: Dace Morrow, the rival brewer from Act 2's Midnight Duel, chasing the same ship (ally / fight / ignore) |
| `act4_ambush` | **The convoy** at the rail yard: break three spirit wards (not on the Order path, where the player is officially part of the escort), a boarding clock (`act4_clock`, more escorts if it runs out), the sealed carriage, the mother's one line: *"You found me... Don't let them see you."* On the Order path: stay at your post or cut her loose. Then **Marek Sallow**, Enforcer of the Order (Red Priest 5): `unkillable`, no health bar - he takes every hit and never falls. A death guard on the player turns the killing blow into the anomaly ("the wound does not open"); after 45 seconds without one, the anomaly happens anyway. The Figure sees it and is shaken, and calls Sallow off. Escape: with the Aurora Order (if accepted), by Rook's sacrifice (Church), or through the Spirit World. Nell reveals she reported everything if you attacked; Wren runs |
| `act4_aftermath` | Waking at **Maud Teague's cottage** (the refuge): weakened for 30 minutes (fades over Act 5), Orla saw the black ship sail into the fog, the Sequence 5 formula (Hester, the Church, or Crane via Wren), the Sequence 6 potion fully digested |

Flags: `act4_companion_id`, `act4_companion_status` (with_player / wounded / lost / traitor / fled / returned),
`companion_name`, `act4_withering_choice`, `act4_fortress_method`, `act4_aurora_contact`, `act4_convoy_outcome`
(companion_lost / player_wounded), `act4_mother_seen`, `a4_mother_line`, `act4_figure_saw_anomaly`, `act4_figure_shaken`,
`act4_enforcer_weakness`, `act4_order_doubt`, `act4_order_suspects`, `act4_rival`, `act4_guide_secured`,
`figure_status`, `mother_clue_count`, `anomaly_events_seen`, `act4_complete`.

New builds (`tools/story/build_act4.py`; `ship()` there is shared by Act 5):

| Template | Markers |
|---|---|
| `withering_town` (64x64) | `entry`, `square`, `elder`, `doctor`, `family_house`, `patient`, `cradle`, `letter`, `post_door`, `chapel`, `aurora`, `tree`, `board`, `growth_1`..`growth_3` |
| `waystation_fortress` (56x56) | `approach`, `gatekeeper`, `gate`, `drain`, `drain_in`, `yard`, `barracks`, `patrol_1`..`patrol_4`, `keep_door`, `archive`, `records`, `chamber_door`, `chamber`, `warden`, `exit` |
| `lost_harbor` (`ground_level` 6) | `entry`, `quay`, `harbourmaster`, `tavern`, `rival`, `guide`, `spirit`, `ghost_ship`, `ship_deck`, `berth`, `lighthouse`, `aurora` |
| `convoy_yard` (`ground_level` 4) | `approach`, `ward_1`..`ward_3`, `guard_1`..`guard_4`, `carriage`, `mother`, `clock`, `figure`, `ship`, `enforcer`, `escape`, `task_force` |

## Act 5: The Ascent

`main/act5.json`, a few seconds after "End of Act 4" (`act5_bridge`).

| Quest | |
|---|---|
| `act5_recovery` | At the refuge, in any order: rest; **the Figure** - in person on the Order path, otherwise a letter (answer it under the hawthorn, or burn it). He reveals he is a door-keeper of the Twilight Hermit Order and why he can't believe you survived; asked whether he was told what she is for, he admits he wasn't (`figure_status` ally / uncertain / enemy, by the answer); the seed in the mother's line (Ada's family tree if Elias was saved, the copied records otherwise); **the Aurora Order's version** (a vessel for something that must not be completed); **the locket** opens by itself |
| `act5_trials` | Five trials, any three, like Act 3's market: each pays one slot of the player's own Sequence 5 recipe (main ingredient, then two pairs); more pay emeralds and digestion; all five give the **Fogbreaker Charm**. Trials start when the player reaches their site |
| `a5_library` | **The Drowned Library** (puzzle / Spirit World): the Drowned Librarian's riddle - wake the seals in the order *sinks, floats, remembers* (wrong order resets and drains sanity), cross into the Spirit World at the deep end, take the sealed text |
| `a5_beast` | **The Beast of the Salt Flats** (boss): Hunter Isolde Kade, arm three traps (they slow and weaken the beast), set the bait; she fights at your side |
| `a5_bargain` | **The Merchant Prince's Bargain** (social): Casimir Vell's poisoned welcome (an anomaly), then bluff (better with standing), pay 24 emeralds, or owe him a favour (`act5_prince_favor_owed`) |
| `a5_cathedral` | **The Ruined Cathedral** (dungeon): shades in the nave, the relic of an absent god, and the Hollow Saint in the crypt - confront it (a boss with a face from the same bloodline) or leave it sleeping (sanity) |
| `a5_storm` | **The Storm Eye** (survival): lightning and dread outside the stone shelters (a death guard turns the one strike that would kill into an anomaly), the cache at the eye - take what you came for, or stay for the heart of the storm (more reward, storm remnants) |
| `act5_advance5` | Brew and drink Sequence 5 (skipped at Sequence 5 or stronger); the yard's wounds close |
| `act5_passage` | Choose who takes you across: **the Order** (swear Hester's oath - the pretense of loyalty), **the Aurora** (light the dead lighthouse at Grey Haven with the Dawn Lamp), **the Church** (sign the Writ of Limits). Choosing outside your path costs standing; none of it decides Act 7 |
| `act5_crossing` | Aboard the crossing ship (`crossing_ship`, placed 90 blocks up, inside the fog): the Wall of Fog - the crew hear voices, and the fog parts around the player (an anomaly). **Marek Sallow returns - one fight**, boss bar, killable. He is weakened if you saw his weakness at the yard, slowed by the Fogbreaker Charm, lit up by the Aurora, and your companion fights with you. Lose (a death guard), and he leaves - it costs your companion (lost at sea) or your purse and nerves. Win or lose, the ship runs aground at the Giant King's Court (`forsaken_landfall`), and the act ends when the player walks into the Forsaken Land |

Flags: `act5_trials_done`, `done5.<trial>`, `act5_all_trials`, `act5_passage` (order / aurora / church),
`act5_enforcer_defeated`, `act5_companion_status`, `figure_status`, `figure_admitted`, `act5_seed_known`,
`act5_aurora_version`, `act5_locket_opened`, `act5_prince_deal`, `act5_prince_favor_owed`, `act5_cathedral`,
`act5_storm`, `act5_order_pretense`, `act5_church_writ`, `act5_lighthouse_lit`, `act5_complete`.

New builds (`tools/story/build_act5.py`):

| Template | Markers |
|---|---|
| `refuge` | `door`, `gate`, `bed`, `table`, `hearth`, `locket`, `companion`, `shrine`, `figure`, `aurora`, `messenger` |
| `drowned_library` (`ground_level` 13) | `entry`, `stairs`, `hall`, `keeper`, `seal_1`..`seal_3`, `deep`, `sealed_text` |
| `salt_flats` | `entry`, `camp`, `hunter`, `trap_1`..`trap_3`, `bait`, `overlook`, `lair` |
| `merchant_villa` | `gate`, `garden`, `steward`, `table`, `prince`, `guard_1`, `guard_2`, `vault` |
| `ruined_cathedral` (`ground_level` 6) | `entry`, `nave`, `side_chapel`, `altar`, `relic`, `crypt`, `thing` |
| `storm_eye` | `edge`, `mid`, `ring_1`..`ring_3`, `eye`, `cache` |
| `crossing_ship` (placed with `y_offset` 90) | `deck`, `bow`, `stern`, `helm`, `mast`, `captain`, `enforcer`, `cabin`, `companion`, `rail` |

## Act 6: The Forsaken Land

`main/act6.json`, the moment the player walks into the Forsaken Land at the end of Act 5 (`act6_bridge`). Everything is
laid out from `fl_arrival` (behind the Giant King's Court) in the `lotmcraft:forsaken_land` dimension.

| Quest | |
|---|---|
| `act6_culling` | The one forced sequence (`cutscene` + `player_walk`, HUD faded, music off, third person). The party leader of the passage the player chose (Captain Thorne / Sister Lumen / Admiral-Chaplain Strand) gives the **Ember Charm**; the party walks inland and is taken one by one, each differently: the sailor steps out of the light for a lantern, the veteran holds off something unseen and is cut off mid-sentence, the priest prays and walks into the dark, and the companion (or Pilot Orla, if the companion is gone) shoves the player into the light and is swallowed at its edge. With the Fogbreaker Charm (all five Act 5 trials) the companion is only *separated* and turns up again at the Stranger's Camp |
| `act6_wandering` | Open exploration: any two of three regions (the Ashen Plains, the Drowned Quarter, the Weeping Forest) and any four of eight quests, each paying one supplementary Sequence 4 ingredient. Sanity wears down slowly out here |
| Quests | **The Last Lantern** (escort the wanderer Ilka to the shrine inside your light), **The Hollow Choir** (ring the bells in the mourners' order: low, high, between), **Remnant of the Harvest** (two of five fruits are traps), **The Cartographer's Ghost** (three notes; the map marks the other sites and the City of Silver), **Trial of the Broken Idol** (boss), **The Bargain in the Dark** (a stronger charm for a favour, called in during Act 7), **Fire Under the Ash** (fire-ravens and the Ash-Smith; the charm grows stronger), **A Stranger's Camp** (three strangers, one of them the Order's; who keeps watch; Old Tamsin trades food). Hints of the Order: fresh ruts, a burned camp, a hooded figure far off |
| `act6_city` | **The City of Silver** (the world's own city, found with `locate`; the council ward is a story build by its gate): weapons drawn, then lowered; the six-member council and the city's history; one task - **The Lamp Engine** ("first the dark, then the touch, then the blaze"), **The Breach** (three waves at the east wall), **The Traitor in the Archive** (three clues, name the spy); the reveal (a bound woman taken to the Court), *the light that hides*, the Sequence 4 formula. Relation allied / neutral / hostile (Aurora +1, Order -1, task +2, a wrong accusation -2); allied cities send two scouts |
| `act6_chernobyl` | **Chernobyl** (the world's own, nearest to the city): silent wardens who answer only "Dawn.", the light flickers, then dims inside; the vision in the deepest chamber (the Ancient Sun God, the seed in a nameless villager and the line down to her, Adam's plan for Sasrir's palace, the True Creator hiding the player); the warden fight (the wardens are light-bane; a death guard keeps it from ending the act). Reward: the main Sequence 4 ingredient and a much stronger charm |
| `act6_ascend4`, `act6_road` | Brew and drink Sequence 4; walk back to the Giant King's Court and watch the convoy carry her through the palace gate. End of Act 6 at the gate |

Flags: `act6_culling_cast`, `act6_companion` (taken / separated / found / none), `act6_companion_alive`,
`act6_regions_explored`, `act6_wandering_quests_done`, `done6.<quest>`, `act6_silver_task`, `act6_silver_relation`,
`act6_light_that_hides`, `act6_truth_known`, `act6_dark_favor`, `act6_spotted`, `act6_trusted`, `act6_chernobyl_complete`,
`act6_sequence4_brewed`, `act6_complete`.

## Act 7: The Choice

`main/act7.json`, a few seconds after "End of Act 6".

| Quest | |
|---|---|
| `act7_ascension` | At the gate: the Sequence 3 formula and four ingredients; the locket and the charm in the lamp niche make the main one. Brew and drink |
| `act7_court` | Inside the palace: Order sentries, three braziers lit with the player's light, a second watch, allies by earlier choices (Silver scouts if allied, a knight on the Church expedition, Aurora operatives with their own aims), Sasrir asleep |
| `act7_mother` | Her Act 4 line, what she knew (the locket was a warning), the full truth (the Ancient Sun God's contingency, Adam, the merge, the concealment), the Ashdown baby (only with the dormant carrier from Act 4), what she wants. `mother_trust` grows with what the player found and said |
| `act7_confrontation` | The Figure by `figure_status`: ally - turns on the Order and holds a door shut at great cost; uncertain - asks the player what to do (help only if she trusts them); enemy - fights to the end. The vanguard in a shrinking arena, Marek Sallow (Sequence 4 if he lost in Act 5, else 3), then the Figure if an enemy. The well's favour comes due here |
| `act7_choice` | The scene freezes. **Kill her** (in peace or in fear, by `mother_trust`), **let it happen**, or - only with 10+ mother clues, the companion alive, the City of Silver allied and 6+ anomalies - **sever the seed**: the locket, the light and the concealment, given up together |
| `act7_epilogue` | Kill: the ruins, the Aurora's envoy and an offered alliance, the charm dims, the Order hunts the player. Allow: the sky changes, the Order kneels, Hester leads the player away. Sever: she stands, weakened; the charm is gone and the player is seen for the first time. A last word from a surviving companion. `end_story` with `kill` / `allow` / `sever` |

Flags: `act7_sequence3_brewed`, `mother_trust`, `act7_figure_outcome` (turned / sacrificed / helped / stood_aside /
fought / fell), `act7_choice`, `act7_exposed`, `act7_aurora_alliance`, `aurora_standing`, `order_standing`, `act7_complete`.

New builds (`tools/story/build_act6.py`):

| Template | Markers |
|---|---|
| `ashen_plains` | `entry`, `camp`, `books`, `mural`, `tracks`, `field`, `crop_1`..`crop_5`, `wanderer`, `herd`, `note`, `figure_far` |
| `drowned_quarter` (`ground_level` 5) | `entry`, `altar`, `choir_1`..`choir_3`, `statue`, `shrine`, `note`, `mural` |
| `weeping_forest` | `entry`, `fire`, `trader`, `stranger_1`..`stranger_3`, `companion`, `note`, `shrine` |
| `broken_idol` | `entry`, `idol` |
| `old_forge` (`ground_level` 11) | `entry`, `hall`, `furnace`, `smith`, `relic` |
| `dark_well` | `entry`, `well` |
| `silver_ward` | `outside`, `gate`, `watch`, `council`, `council_1`..`council_6`, `engine`, `engine_core`, `archive`, `records`, `clue_1`..`clue_3`, `suspect_1`..`suspect_3`, `breach`, `breach_out`, `escort` |
| `sasrir_palace` | `outside`, `gate`, `niche`, `inside`, `hall`, `brazier_1`..`brazier_3`, `sentry_1`..`sentry_4`, `aurora`, `scouts`, `sleeper`, `sleeper_view`, `ritual`, `mother`, `figure`, `enforcer`, `vanguard_1`..`vanguard_4`, `arena` |

The story JSON for Acts 4-7 is written by `tools/story/gen_act4.py` .. `gen_act7.py` (helpers in `storygen.py`);
`tools/story/validate_story.py` checks references, markers and triggers across all story files.

## Living world

- **Followers stay with you.** Any follower (story companions, subordinates in follow mode) that ends up more than 28
  blocks away - chasing something too far, left behind by a teleport, or in another dimension - is brought back beside
  its player. One fighting something close to the player is left alone up to 48 blocks.
- **Clickable story blocks sparkle.** Within 8 blocks, a block the player can click right now (an open block interaction
  or `inspect` objective) shows a faint glow, only to that player.
- `main/world_life.json` (from `tools/story/gen_world.py`, builds in `build_world.py`):
  - Hamlets: **Ferrow** (south of the city), **Brookhollow** (on the east road), **Saltmarsh** (by Grey Haven), each with
    villagers, a bounty board (repeatable hunts) and its own side quests: The Lamplighter's Round, The Miller's Daughter
    (the old tower), Nets in the Fog, The Widow's Candle (a ghost at the Grey Haven lighthouse), The Ferrow Pit (three
    bouts), A Song for the Drowned Lantern (a verse from each hamlet).
  - **Letters Never Sent**: eight unsent letters from a soldier who saw the village burn, along the whole road.
  - In the Forsaken Land: five shrine stones to light (Lamps for the Lost; the charm grows), four ruins with murals
    (Echoes of the Fallen), three abandoned camps.
  - Companion conversations in every act (`companion_bond`), and extra main beats: Night on the Road (Act 4), Letters
    from Home (Act 5), the Grey Patrol (Act 6).
  - The `lived_road` path style puts windmills, roadside graveyards, ruined towers, fishers' huts, farmsteads, camps and
    shrines along the roads of Acts 4-5 and the hamlet roads.
- Places of every act sit closer together than before (only affects places not yet placed in a world).

| Template | Markers |
|---|---|
| `hamlet_ferrow`, `hamlet_brookhollow`, `hamlet_saltmarsh` | `entry`, `green`, `well`, `board`, `elder`, `smith`, `kid`, `letter`, `pond`, `ring`, `lamp_1`..`lamp_4` |
| `windmill`, `roadside_graveyard`, `ruined_tower`, `fisher_hut` | road features (`ruined_tower`: `inside`, `letter`) |
| `fl_ruin`, `fl_camp`, `fl_shrine_stone` | `mural`, `statue` / `cache`, `fire` / `stone` |

## Pacing and potions

- **Every potion waits on digestion.** Each advancement (Acts 2-7) first asks the player to digest their current potion
  (`digestion` 0.95 - acting out its role). In Acts 2 and 3 (and Act 7) the formula and ingredients are only handed out
  once that's done.
- **Common ingredients are gathered by the player.** Overworld hand-outs and rewards (Acts 2-5) give only the mod's rare
  ingredients (`"ingredients": "mod"`, which now also filters `slots`). The Forsaken Land acts still give everything.
- **More work per potion.** Act 2: the Sequence 8 formula after three jobs (was two), the board needs five (was four).
  Act 3: four market favours (was three). Act 5: four trials (was three). Act 6: five of the land's quests (was four).
  Act 4 no longer digests the Sequence 6 potion for free.
- **Joining is a meeting.** On the Order's road, Hester takes the player inside the safehouse to meet the Figure, Ansel,
  Corin Vale and Odile Marsh before the first task (`org_meeting`). On the Church's road the mentor walks them into the
  church and introduces two squad-mates of that church's division (`church_meeting`) before the Brennan farm. In new
  worlds the welcome NPCs stand inside the safehouse and churches instead of on the doorstep.
- **Markers no longer leave stone behind.** A marker's cell is cleared when its place is built; in older worlds, natural
  stone or soil left at a marker is cleared once a player comes within 48 blocks.
- More roads: the city to every church, the Act 2 job sites and the Memorial; church spurs; the hamlets; and in the
  Forsaken Land the broken `god_road` between the shore, the three regions, the City of Silver and the palace.

## Other ways to a potion

The factions no longer simply hand the next potion over. Every way of getting a formula or its rare ingredients costs
something: a debt, emeralds, or exploring.

- **Offers you can refuse** (`tools/story/gen_offers.py`, patches Acts 2-3). When the digestion gate of
  `church_advance8/7`, `order_advance8/7`, `solo_advance8` or `act3_owed7` finishes, the mentor, Hester, Wren or a
  runner offers the formula and its rare ingredients (`offer_<quest>`). Accepting gives the kit and adds `faction_debt`.
  Refusing adds `independence`, and if the player hasn't found the black market yet, a note slips them the password
  and marks the pawnshop. Changing your mind: ask the same NPC again while you still lack the kit.
- **The black market exchange** (`main/secrets.json`, once `bm_found` or Act 3). Lysander Crane sells the formula for
  the next sequence; Mother Grisel sells its rare ingredients (`brewing_kit` with `sequence` -1 = one above the
  player's). Prices rise with the sequence: formulas 8/14/20/30/40 emeralds, ingredients 10/16/24/34/46 for
  Sequence 8/7/6/5/4. Each is sold once per sequence.
- **Wenzel the Hoarder** (`side_hoard`). A dead collector's five caches - buried cellars outside Ferrow and
  Brookhollow, a hollow oak east of the old village, a burned alchemist's tower south-west of the city, a smugglers'
  cove past the Storm harbour - each hold a piece of the next potion (a formula, the main ingredient or two
  supplementary ones) and a note with part of the vault's lever order. Any three open the way to his vault under a
  cairn near the safehouse: levers middle, right, left (a wrong order resets them and lets out vermin); the hoard is a
  full kit, emeralds and a grey ledger with the mother's name in it. The quest starts from a map piece: the catacomb's
  chest, or Pip the fence sells one.
- **Letters in her hand** (`side_mother_letters`). Five letters in the mother's handwriting, in the catacomb, the
  oak, the tower, the cove and the vault (`mother_notes`, each also a `mother_clue_count`). The locket hums when one
  is within 24 blocks. In Act 7, three or more raise `mother_trust`, and the mother has an answer about them (more
  with all five, or with Wenzel's ledger).
- **The saint under the city** (`side_catacomb`). A catacomb under a fallen grave at the city's edge; an emerald in
  the saint's bowl digests the current potion a little.
- **Rumours.** The inn, the hamlet elders and the harbourmaster each mention one of the secret places once (from Act 2)
  and mark it on the map.

The secret places are built by `tools/story/build_secrets.py` (`catacomb`, `hollow_oak`, `alchemist_tower`,
`smuggler_cove`, `secret_cellar_a/b`, `collector_vault`); all are lazy and blend into the terrain.

## Revisions (gen_revisions.py)

`tools/story/gen_revisions.py <lotm_stories dir>` patches the story files in place and writes `main/revisions.json`
(run it after `gen_act4..7`, `gen_world`, `gen_offers` and `gen_meetings`; running it twice changes nothing). Builds:
`tools/story/build_revisions.py` (`hermit_realm`, `berserk_ship`) and `tools/city/build_victorian_city_large.py`
(`Builder.story_houses`).

- **The locket** is required before the Figure arrives (Act 1).
- **Division safe houses.** Five townhouses of the large city have a basement (briefing room with the duty board, the
  mentor's office under a hatch and ladder, a records room) and a plate by the door. City markers `div_<church>_door`,
  `_entry`, `_hatch`, `_cellar`, `_mentor`, `_squad_a`, `_squad_b`, `_board`, `_table`; the city location spawns the
  mentors and squads there (the churches keep only their priests). Act 2's board is the lectern there (or the mentor).
  Needs a world whose city was placed after this change.
- **No Spirit World glimpse** from the mentor, Hester or Wren at the start of Act 2.
- **The Church gives no insight into the mother.** Its tasks are its own; the Act 2 vault mission is about the
  grey-coat potion buyers. `church_own_search` counts traces the player finds on their own (`mother_traces`,
  `trace.*`): a misfiled parish page (The Archive Trail), a symbol in the crypt (Salvage the Relic), the heretic's
  whisper, Tobin's carriage (Scouring the Wilds), Elsie's grandmother (A Parishioner in Trouble), the loose page in the
  seized ledger. At the end of Act 3 the player asks the mentor for leave (`act3_church_leave`, choice `church_leave`:
  ask, or show the traces - from two); Act 4's mentor briefing follows from it.
- **The Forsaken Land is not common knowledge.** Nobody names it before the player stands in it; the trail reads
  "east, to the coast" (Church, lone road) or, on the Order path, "the Berserk Sea".
- **The Order never says where she is.** After three jobs (`order_hermes`) a grey card brings the player to **No. 7
  Lantern Court** (city markers `hermit_door`, `hermit_entry`) after dark; the door opens onto the Order's dream, the
  dimension `lotmcraft:hermit_realm` (`data/lotmcraft/dimension/hermit_realm.json`): a floating roofless hall (location
  `hermit_realm`, barrier `hermit_realm_edge` radius 24, area `hermit_dream`). Hermes and ten of the circle; the name
  **Twilight Hermit Order** is spoken for the first time and must never be spoken again (choice `hermes_oath`,
  `order_name_known`). At the end of Act 3 on the Order path, **The Records Behind the Chair** (`act3_order_archive`):
  back through No. 7 uninvited, past Ansel's patrol (`seen_by`; caught = sent home, try another night), her file: the
  east road, Grey Haven, a black ship, the Berserk Sea (`order_archive_read`). `act3_close` ends Act 3 on every path.
- **The Berserk Sea.** `crossing_ship` uses the `berserk_ship` template on the water at `berserk_sea`; after the
  Enforcer the ship breaks up and the player rows the Jolly Boat through the storm (`a5_row`: lightning, sanity) to
  `isle_gap`, then walks through the Giant King's Court onto the isle. Without an isle (`forsaken_isle` false) the old
  landfall teleport is used.
- **Closed doors.** Each division house has a keep-out barrier (`div_keep_out_<church>`, round the basement, exit at
  the front door) for everyone not of that church; a squad member turns them away.
- **Hidden name tags.** Mentors, squads and priests have `name_through_walls: false`.
- **Your division on the tracker.** The objectives that send you to your division or your mentor point at
  `city.div_{var:church}_door` / `_mentor` / `_board`, so the tracker shows the way.
- **A quiet city.** Area `city_quiet` (radius 135, `no_mob_spawns`) keeps natural spawns out of the city; with the new
  dry-ground search the city no longer lands half in the sea.
- **Dialogue cutscenes end with their dialogue.** Every letterboxed dialogue cutscene (music on) gets `until_dialogue`,
  and lines spaced out with `delay`s inside it are queued at once (25 cutscenes across the story).
- **Delays survive a restart** (engine, see `delay`), so the twenty quests that are only started a few seconds after
  something else ("End of Act 1" -> Act 2, the Figure walking in, the Sequence 8 hand-outs...) can't be lost by quitting.
- **The Order's dream** is a 57x57 island; its border (radius 23) stays 5 blocks inside the edge, and a floor 18 blocks
  down catches anyone who falls and puts them back at the door.
- **The Berserk Sea.** Without a boat and not in one, the sea washes another ship's boat to you (every 4 s check).
- **The Order's records.** Seen by Ansel after reading the file, you keep what you read: he sends you home, the visit
  counts as done, and Order trust drops by one (`a3_caught_leaving`). Seen before, you try again another night.
- **The convoy cutscene** (Act 4, `a4_anomaly_watch`) keeps its original timing. Cutscenes whose lines are timed with
  events (an NPC leaving, a fight ending) are not turned into `until_dialogue` scenes.
- **Rogue Beyonders at night** (`city_night_rogues`, from the end of Act 1): every 15 s at night, a player in one of the
  city's rough corners - the docks (`city_docks`), the south terraces' back streets (`city_backstreets`), around the
  pawnshop (`black_market.entrance`) - has a 40 % chance of meeting one or two hostile Beyonders of their own sequence
  (at most one group per corner at a time). By day they are gone once nobody is near.

### Pacing pass (2026-11-22)

`tools/story/gen_pacing.py <lotm_stories dir>` (run after `gen_revisions.py`, before `gen_documents.py`; running it
twice changes nothing) gives Act 2 and the Act 3 openings more room:

- **Waits after taking a job.** Some jobs start with a free stretch: nightfall or a few minutes, whichever comes first
  (`wait_<quest>`) - The Hidden Heretic, Hunt the Marauders, The Witness, Night Shipment, Forgery and Fire - or a few
  minutes (A Debt Collected, Scavenger's Round). Storm Run has a time limit and keeps none.
- **Quiet days.** After the second job the board is empty for 4 minutes, after the fourth for 2.5 (`board_rest`; the
  board and the contact say so). The mentor's / Hester's / Wren's personal story is no longer pushed after the second
  job: talk to them while it's quiet (`<path>_quiet_talk`, `mentor_story_ready` / `mentor_story_heard`). The Sequence 8
  hand-out comes a minute after the third job.
- **Longer jobs.** The Hidden Heretic: wait for dark, tail Silas from the market to the backstreets, read his chalk
  mark, tail him on to the morgue - he spots you within 6 blocks (2 sneaking) and the job goes back on the board.
  Night Shipment: no forced night - wait for it, meet the wagon, a sheared axle pin near the safehouse and a fight while
  it's mended (`story_axle_raider`), then on to the chapel. Forgery and Fire: Hale dines out after dark; the text goes
  home to Wren, is copied overnight (next day or 3 minutes) and must be slipped back into the safe past the servants.
- **Act 3 rumours** (church and lone paths), see Act 3.

### Forsaken Land pass (2026-11-22)

`tools/story/gen_forsaken.py <lotm_stories dir>` (after `gen_pacing.py`, before `gen_documents.py`; idempotent) patches
Acts 5-6 and writes `main/orders.json`.

- **Cutscenes protect the player** (engine `StoryCutsceneGuard`): while a cutscene locks the controls nothing hurts the
  player and no mob targets them. During a scripted walk (`player_walk`) the view stays free - the body walks itself
  and the mouse looks around (in third person the camera swings round the body).
- **The crossing ship**: barrier `a5_ship_rail` (radius 21, floor 3 below the deck) keeps everyone aboard until the
  shipwreck; the storm scene is a short dialogue cutscene.
- **The survivors**: Jory, the veteran, the priest (and Orla without a companion) row through the gap after the player
  and walk with them (`npc` `follow`); in the Forsaken Land they come up the steps of the court's twin behind the
  player. **The Culling** starts at the sea end of the Forsaken Land's own Giant King's Court (`fl_court_steps`) and
  walks its length (`fl_walk_1..4`); the party walks at the player's pace.
- **The Vigil**: the campers (Mara, Oswin, Tamsin) and Ilka are survivors of the Church's lost ship. After you've
  helped them and come back, they've turned (`a6_camp_turned`, `a6_ilka_turned`).
- **The City of Silver** is the world's own city: story points are offsets from `silver_city` (south gate, central
  square and its lamp column, the terrace of the domed hall, the east gate). The city is wary (an inspection at the
  gate, a night in the gatehouse) and has never met either Order - one patrol watched the grey column from a ridge.
  The traitor task is **The Patrol's Report** (three scouts, three accounts). The story-built `silver_ward` is unused.
- **Chernobyl**: nobody stands at the door; "Go in" completes near the entrance or anywhere inside.
- **The Orders, earlier** (`main/orders.json`): *The Eye in the Wax* (Acts 2-3, the backstreets at night: a grey coat
  sinks forty years of western-valley baptism records - stop him or watch), *Dawn Pamphlets* (Acts 2-3, the Aurora
  Order preaches in the open and tries to 'light the Dawn' through a vagrant in the cemetery), *Two Lights on the Road*
  (Act 4, Brookhollow: a wounded grey coat and a wounded Aurora acolyte, each explaining what they want). The grey coats
  are never named there; rumours (`o_hook_*`) point at each.

### Buildings and dialogue pass (2026-11-29)

**Buildings.** Every story template was rebuilt with the toolkit changes above and passes `lint_structures.py`
(the Victorian city and the City of Silver were left alone). Quirks fixed on the way: the archive's vault stairs faced
backwards and stopped a block short of the floor (now a flight along the antechamber's back wall that comes up through
the archive floor); the bookbinder's stair to the undercroft stopped a block short too (it now runs along the shop's
back wall and a passage under the east wall leads to the hall), and five undercroft markers (`mirror_1..4`, `ledger`)
sat in the floor, leaving holes (raised to feet level); the warehouse loft was a slab layer with a free-standing ladder
(now a plank loft on beams, a railing and stairs up the east wall); the chapels' front steps stood higher than the door
sill; nave lanterns hung on chains from nothing (now tie beams); the lighthouse spiral had full blocks at its corners
(a jump at every turn); the secret cellars' ladder never reached the hatch; pillars stood right inside the records-room
doors of Hermes' lodge. Redesigned or enlarged: the Drowned Lantern (taproom with a fireplace, bar and kitchen, stairs,
three guest rooms, a roofed stable, well and kitchen garden), the storm harbour (a two-storey harbourmaster's house, a
boathouse over the basin, a beacon tower), the old mill's water wheel, the morgue's portico, the roadside watchtower's
roof, the chapels' cornices and string courses, the silent house's interior.

**Dialogue.** `tools/story/gen_voice.py` rewrites about 1,500 lines and choice options that read stiff or formulaic
(stock aphorisms, "not X - Y" turns, triplets, every character trading the same dry one-liners) from
`tools/story/voice_lines.json`, keeping every placeholder and plot fact. Run it last, after `gen_documents.py`: the
generators write the old wording back. `--check` lists rewrites whose line no longer exists.

