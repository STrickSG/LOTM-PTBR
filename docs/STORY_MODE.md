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
| `trigger` | `id` | `/story trigger <players> <id>` is run, a `trigger` action fires, or Java code calls it. Good for command blocks. In a `sequential` quest a trigger that arrives before its step is up is kept and counts when the step comes up |
| `condition` | `condition` / `conditions` | the conditions hold. Give it a `description` |
| `wait` | `seconds` | that much time has passed since the quest started |

`collect`, `reach`, `dimension`, `structure`, `biome`, `sequence`, `advancement`, `condition` and `wait` are
checked once per second. The others react to events immediately.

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
| `delay` | `ticks`, `actions` (runs later; lost if the server stops before then) |
| `give` | `item`, `count`, `components` (or a full `stack` object) |
| `take` | `item`, `count` |
| `xp` | `amount`, `levels` |
| `effect` | `effect`, `duration` (ticks), `amplifier` |
| `teleport` | `location` (+ `dx/dy/dz`) **or** `x`, `y`, `z`, `dimension`; `yaw`, `pitch`, `surface` (land on the ground at the target) |
| `spawn` | `entity` (or an `npc` block, see **Story NPCs**), `location` (+ `dx/dy/dz`) **or** `x/y/z` **or** `dx/dy/dz` relative to the player; `dimension`, `nbt` (SNBT), `tag`, `name`, `invulnerable`, `no_ai`, `yaw`, `persistent` (default true), `unique` (skip if an entity with that tag is loaded) |
| `give_item` | `item`, `count`, `name`, `lore` (list): an item with a display name, e.g. a keepsake |
| `give_book` | `title`, `author`, `pages` (list of text), `lore`: a readable written book (lore items, letters) |
| `waypoint` | `location`, `id` (default: the location), `name`, `announce` (default true: "Marked on your map: ..." in the action bar): marks a place on the group's story map for good ("places you know") |
| `remove_waypoint` | `id` (or `"all"`) |
| `give_compass` | `location`, `name`, `lore`: a compass item that points at a story location. The main story uses map waypoints instead |
| `show_choice` | `choice`: shows a choice again, e.g. to loop back to a question hub |
| `npc` | `tag` + any of `form`, `form_nbt`, `skin`, `slim`, `pose`, `look_at_players`, `keep_distance`, `name`, `walk_to` (+ `dx/dy/dz`, `speed`, `yaw`): changes or moves story NPCs that are already in the world |
| `resolve_location` | `location` / `locations`: finds/builds them now instead of on first use |
| `command` | `command` (no `/`, supports `{player}`), `as`: `player` (default, once per target) or `server` (once) |
| `set_beyonder` | `pathway`, `sequence` |
| `beyonder` | Spawns the mod's Beyonder NPCs: `pathway` (empty = random, `"player"` = the nearest player's), `sequence` (default 9; `0` = the nearest player's, `-1` = one stronger), `hostile` (default true), `skin` (an NPC skin name from `textures/entity/npc/`, e.g. `victorian_4`), `name`, `tag`, `count`, `spread`, `unique`, and `location` (+ `dx/dy/dz`) or `dx/dy/dz` relative to the player |
| `companion` | A friendly Beyonder that **follows the player and fights with them** (the mod's subordinate system) and is added as their **ally** (no friendly fire). Same fields as `beyonder`, plus `target` (`all` = one per online member, `self`) |
| `dismiss_companions` | `tag`: companions with that tag leave (released, un-allied, removed) |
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
| `near` | `location` **or** `x`, `y`, `z`, `dimension`; `radius` |
| `day_time` | `min`, `max` (0–24000) |
| `advancement` | `advancement` |
| `members_online` | `min`, `max` |
| `random` | `chance` (0–1) |
| `has_brewing_kit` | `sequence`, `pathway` (default: the player's), `recipe` (default true): holds the formula and every ingredient |
| `sanity` / `digestion` | `min`, `max` (0-1) / `min` |
| `near_entity` | `tag`, `radius`: an entity with that tag is close (escorts) |
| `seen_by` | `tag`, `radius` (default 10), `sneak_radius` (default 4): a watcher with that tag can see the player - facing them with a clear line of sight (stealth; use it in `fail_when`) |
| `riding` | `entity` (optional; `minecraft:boat` matches every boat) |
| `is_night` | - |
| `days_since` | `name`, `min` (default 1): whole in-game days since `store_day` |
| `built` | `location`: the structure has been placed (e.g. before teleporting someone into it) |

Player-related conditions check the player who triggered the action. When there's none (timers, automatic
checks), they check whether **any** online member qualifies.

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
| `toward`, `fraction` (default 0.5) or `distance`, `side` | With `relative_to`: on the way towards another location, e.g. halfway between the village and the city, `side` blocks to the right of the line. Good for places "on the road" when the other end isn't at a fixed spot |
| `locate`, `search_radius`, `max_distance`, `fallback` | Find a naturally generated structure (id or `#tag`) no further than `max_distance` blocks; otherwise use `fallback` |
| `structure` | Structure template to build there (centered on the spot). Its height is the median of the terrain across the whole footprint, like worldgen structures |
| `ground_level` (default 0) | How many bottom layers of the template are ground, the same value as a worldgen structure's `ground_level`: layer `ground_level` ends up level with the first air block above the terrain, and blending eases the land towards the layer below it. Story builds (`tools/story`) have their ground on layer 0, so use `1`; `0` for a template that stands on top of the terrain (evernight / blazing sun church); bigger for templates that bring a soil slab (harvest church `7`, Victorian city `9`). Values for the worldgen templates are in their `worldgen/structure/*.json` |
| `y_offset` | Extra blocks up/down on top of `ground_level` (normally not needed) |
| `exclude_entities` | Entity ids the template brings along that the story doesn't want, e.g. `["lotmcraft:beyonder_spawner", "lotmcraft:beyonder_npc"]` on the city so story mode has no Beyonder gathering there. They are skipped when placing and removed from the box afterwards |
| `flatten` (default true), `foundation` | Clear trees/terrain above and fill holes below the template with `foundation` |
| `blend` (default false), `blend_margin` (default 10, 2-24) | **Set this on every location that builds a structure.** Blend into the terrain instead of sitting on a cut-out pad: around the footprint the ground is eased from the structure's ground level back to its natural height over `blend_margin` blocks (cut down or built up, with a little noise so the edge isn't a perfect rectangle), using each column's own surface and soil (sand in a desert, snow stays snowy, trees on cut ground are removed). The footprint is filled with local soil instead of a foundation pillar, and the template's own ground near its edge is dressed in the local surface, fading towards the middle (template grass turns into sand/snow where grass doesn't belong). Replaces `flatten` |
| `avoid_water` (default true) | Try nearby spots if the chosen one is water or a cliff |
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

`/story location list` shows what is resolved, `/story location tp <id>` takes you there, `/story location forget <id>`
makes it get placed again next time (the old blocks stay).

**Story builds** are generated by `tools/story/build_structures.py` (toolkit: `buildlib.py`) into
`data/lotmcraft/structure/story/`: `python tools/story/build_structures.py [names...]`. `tools/story/preview.py <names>`
renders a quick isometric view plus a floor plan (markers in magenta) without starting the game. To replace a build
with a hand-made one, save it with a structure block under the same name and keep the marker names:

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
| `main/ch1_ashes.json` | 1. Ashes: waking up, the five clues (door, symbol, locket, table, ash circle), two lore books. After two clues the Figure walks in from the east and sits down at the center |
| `main/ch2_figure.json` | 2. The Figure at the Center: one conversation, built as a chain of choices (`fig_stage`, so walking away and back resumes it). Beyonders, the village, the mother, the pull - threaded with three small questions the player can't really answer (what did you hear, how did your mother sleep, what woke you) that are probes. One slip: "a degeneration that deep..." corrected to "a fire". The Figure never comes close (`keep_distance`) and its gaze keeps sliding off the player (the True Creator's concealment). Sets `probe_heard`, `probe_mother`, `probe_woke`, `mother_signs`, `noticed_slip` |
| `main/ch3_roads.json` | 3. The Three Roads: the Figure lays out all three roads (pitch, benefit, cost), you choose and receive a keepsake; the barrier lifts. The Figure (a Door-pathway Beyonder) leaves through a door it opens in the air - on the organization road you follow it through |
| `main/ch4a_organization.json` | 4A. Safehouse, test of nerve at the haunted ruin, then the Figure gives the Spectator / Seer / Marauder formula with its ingredients and a brewing cauldron; you brew and drink it; marked map |
| `main/ch4b_church.json` | 4B. Travel to the city and tell your story at the five churches (Evernight - Nighthawks, Lord of Storms - Mandated Punishers, Eternal Blazing Sun - Inquisition, Earth Mother - Fertility Order, God of Combat - Twilight Vanguard). Surviving a Beyonder incident gets you their division and a file opened on your village. Your mentor sends you to the Brennan farm (investigate three clues, put down what lives in the barn), then gives the formula and ingredients; brew, drink, and the file's first lead. Sets `church`, `mentor_name`, `division`, `potion_name` |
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

1. **Arrival and hub** - a base, a contact who explains the board, acting (digestion) and sanity, and a first guided
   trip into the Spirit World (`spirit_world` action).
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
never fails: when it runs out the Memorial is "postponed" until the player is ready. Players still owed Sequence 7
get its formula and makings first (`act3_owed7`). The city tightens: constables patrol the east market.

| Path | Opening |
|---|---|
| Order | Hester names the target ("an obstacle"), gives the Sequence 6 formula and the doorman's word: gather the ingredients yourself |
| Church | A dead courier and a torn letter; your mentor orders you to stop it, gives the formula and treats the market jobs as official missions (each church frames the defence its own way) |
| Alone | Envoy Mireille Cask (Evernight) at your door, then Hester at your desk that night. Take the Order's offer (`alone-order`: the Figure watches at the Memorial), the Church's (`alone-church`, as an outsider), or neither (`alone-neutral`: +2 intel, buy or steal the formula from Crane) |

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
