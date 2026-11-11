// LOTMCraft cinematic trailer — single source of truth for picture, score and shot list.
// Times are in beats (90 BPM, 4/4). One bar = 4 beats = 2.667 s.
const BPM = 90, BEAT = 60 / BPM;
const bt = n => n * BEAT;
const END_BEAT = 122;                // title card slam
const DURATION = bt(END_BEAT) + 9.5; // ~90.8 s
const FPS = 30;

const PW_RAW = {
  fool: [0x864ec7, "fool,attendant_of_mysteries,miracle_invoker,scholar_of_yore,bizarro_sorcerer,marionettist,faceless,magician,clown,seer"],
  error: [0x0018b8, "error,worm_of_time,trojan_horse_of_destiny,mentor_of_deceit,parasite,dream_stealer,prometheus,cryptologist,swindler,marauder"],
  door: [0x89f5f5, "door,key_of_stars,planeswalker,wanderer,secrets_sorcerer,traveler,scribe,astrologer,trickmaster,apprentice"],
  visionary: [0xe3ffff, "visionary,author,discerner,dream_weaver,manipulator,dreamwalker,hypnotist,psychiatrist,telepathist,spectator"],
  sun: [0xffad33, "sun,white_angel,lightseeker,justice_mentor,unshadowed,priest_of_light,notary,solar_high_priest,light_supplicant,bard"],
  tyrant: [0x336dff, "tyrant,thunder_god,calamity,sea_king,cataclysmic_interrer,ocean_songster,wind_blessed,seafarer,folk_of_rage,sailor"],
  white_tower: [0x8cadff, "white_tower,omniscient_eye,wisdom_angel,cognizer,prophet,mysticism_magister,polymath,detective,student_of_ratiocination,reader"],
  hanged_man: [0x8a0a0a, "hanged_man,dark_angel,profane_presbyter,trinity_templar,black_knight,shepherd,rose_bishop,shadow_ascetic,listener,secrets_supplicant"],
  darkness: [0x3300b5, "darkness,knight_of_misfortune,servant_of_concealment,horror_bishop,nightwatcher,spirit_warlock,soul_assurer,nightmare,midnight_poet,sleepless"],
  death: [0x334f23, "death,pale_emperor,death_consul,ferryman,undying,gatekeeper,spirit_guide,spirit_medium,gravedigger,corpse_collector"],
  twilight_giant: [0x944b16, "twilight_giant,hand_of_god,glory,silver_knight,demon_hunter,guardian,dawn_paladin,weapon_master,pugilist,warrior"],
  demoness: [0xc014c9, "demoness,demoness_of_apocalypse,demoness_of_catastrophe,demoness_of_unaging,demoness_of_despair,demoness_of_affliction,demoness_of_pleasure,witch,instigator,assassin"],
  red_priest: [0xb80000, "red_priest,conqueror,weather_warlock,war_bishop,iron_blooded_knight,reaper,conspirer,pyromaniac,provoker,hunter"],
  hermit: [0x832ed9, "hermit,knowledge_emperor,sage,clairvoyant,mysticologist,constellations_master,scrolls_professor,warlock,melee_scholar,mystery_pryer"],
  paragon: [0xf58e40, "paragon,illuminator,knowledge_master,arcane_scholar,alchemist,astronomer,artisan,appraiser,archeologist,savant"],
  wheel_of_fortune: [0xbad2f5, "wheel_of_fortune,snake_of_mercury,soothsayer,chaoswalker,misfortune_mage,winner,calamity_priest,lucky_one,robot,monster"],
  mother: [0x6bdb94, "mother,naturewalker,desolate_matriarch,pallbearer,classical_alchemist,druid,biologist,harvest_priest,doctor,planter"],
  moon: [0xf5384b, "moon,beauty_goddess,life-giver,high_summoner,shaman_king,scarlet_scholar,potions_professor,vampire,beast_tamer,apothecary"],
  abyss: [0xa3070c, "abyss,filthy_monarch,bloody_archduke,blatherer,demon,desire_apostle,devil,serial_killer,unwinged_angel,criminal"],
  chained: [0xb18fbf, "chained,abomination,ancient_bane,disciple_of_silence,puppet,wraith,zombie,werewolf,lunatic,prisoner"],
  black_emperor: [0x3d2a9c, "black_emperor,prince_of_abolition,duke_of_entropy,frenzied_mage,earl_of_the_fallen,mentor_of_disorder,baron_of_corruption,briber,barbarian,lawyer"],
  justiciar: [0xfcd99f, "justiciar,hand_of_order,balancer,chaos_hunter,imperative_mage,disciplinary_paladin,judge,interrogator,sheriff,arbiter"],
};
const SMALL = new Set(["of", "the", "to", "a"]);
function titleCase(s) {
  return s.split("_").map((w, i) => (i > 0 && SMALL.has(w)) ? w : w.split("-").map(p => p[0].toUpperCase() + p.slice(1)).join("-")).join(" ");
}
function hexStr(n) { return "#" + n.toString(16).padStart(6, "0"); }
function displayColor(n) { // brighten dark pathway colours so they glow on black
  let r = (n >> 16) & 255, g = (n >> 8) & 255, b = n & 255; r /= 255; g /= 255; b /= 255;
  const mx = Math.max(r, g, b), mn = Math.min(r, g, b); let h = 0, s = 0, l = (mx + mn) / 2;
  if (mx !== mn) { const d = mx - mn; s = l > .5 ? d / (2 - mx - mn) : d / (mx + mn); h = mx === r ? (g - b) / d + (g < b ? 6 : 0) : mx === g ? (b - r) / d + 2 : (r - g) / d + 4; h /= 6; }
  l = Math.max(l, 0.6); s = Math.max(s, s > 0.05 ? 0.65 : s);
  return `hsl(${(h * 360).toFixed(0)},${(s * 100).toFixed(0)}%,${(l * 100).toFixed(0)}%)`;
}
const PATHWAYS = {};
for (const [id, [col, seq]] of Object.entries(PW_RAW)) PATHWAYS[id] = { id, name: titleCase(id), color: hexStr(col), glow: displayColor(col), seqs: seq.split(",").map(titleCase) };
const PW_ORDER = ["fool", "error", "door", "visionary", "sun", "tyrant", "white_tower", "hanged_man", "darkness", "death",
  "twilight_giant", "demoness", "red_priest", "hermit", "paragon", "wheel_of_fortune", "mother", "moon", "abyss", "chained", "black_emperor", "justiciar"];

// ---------------------------------------------------------------------------------------------
// SHOTS. kind "gen" = generated in the renderer, kind "game" = in-game footage (footage/<id>.mp4).
// Game shots carry the capture brief used to build SHOTLIST.md. The renderer shows a slate
// for any game shot whose footage is missing, so the cut always renders end to end.
//   grade: colour treatment applied to the footage   zoom: digital push [start, end]
//   rec:   seconds to record (includes handles)        st: stinger beats (pathway flash on top)
// ---------------------------------------------------------------------------------------------
const SHOTS = [
  // ===== ACT I — THE CRIMSON MOON =====
  { id: "S01", kind: "gen", a: 0, b: 16, scene: "moon", title: "Crimson moon over the city" },
  { id: "G01", kind: "game", speed: 0.75, a: 16, b: 22, title: "A city of fog and gaslight", grade: "bloodmoon", zoom: [1.0, 1.07],
    where: "Victorian City structure (/locate structure lotmcraft:victorian_city) at night",
    setup: ["/time set 18000", "/weather clear", "/gamerule doDaylightCycle false", "/gamerule doWeatherCycle false", "Render distance 24+, F1 to hide the HUD, spectator mode"],
    camera: "Slow drone glide 20-30 blocks above the rooftops toward the tallest spire/church, sinking slightly. Constant speed, no turning. Moon in frame if possible.",
    action: "None, pure establishing shot. Lit windows / lanterns help a lot.", rec: 14 },
  { id: "G02", kind: "game", a: 22, b: 28, title: "The church", grade: "candle", zoom: [1.04, 1.0],
    where: "Inside an Evernight Church (/locate structure lotmcraft:evernight_church or big_evernight_church)",
    setup: ["Light the interior with candles", "/time set 18000", "Actor in a dark outfit (black leather armour or a coat skin)"],
    camera: "Camera client behind the actor at chest height, static or very slow follow. The actor walks away from camera up the aisle toward the altar.",
    action: "Actor walks slowly (no sprint) and stops before the altar. 2-client setup: actor + spectator camera.", rec: 10 },

  // ===== ACT II — TWENTY-TWO PATHWAYS =====
  { id: "S06", kind: "gen", a: 28, b: 32, scene: "pathways", title: "Twenty-two pathways" },
  { id: "P1", kind: "game", a: 32, b: 36, st: 0.75, pw: "sun", ability: "Wings of Light · Flaring Sun · Spear of Light", seq: 2, grade: "gold", zoom: [1.0, 1.05],
    where: "Open plains or a mountain top at sunset (/time set 12500)",
    camera: "Camera client 8-12 blocks away, low angle looking up at the actor.",
    action: "Activate Wings of Light, take off, call down Flaring Sun and throw a Spear of Light.", rec: 8 },
  { id: "P2", kind: "game", a: 36, b: 40, st: 0.75, pw: "tyrant", ability: "Lightning Storm · Tornado", seq: 3, grade: "storm", zoom: [1.0, 1.04],
    where: "Ocean coastline or cliff over water",
    setup: ["/weather thunder"],
    camera: "Wide shot from behind the actor standing on a cliff, sea in front.",
    action: "Cast Lightning Storm over the water, with tornados forming.", rec: 8 },
  { id: "P3", kind: "game", a: 40, b: 44, st: 0.75, pw: "door", ability: "Space Fragmentation · Blink", seq: 1, grade: "cosmic", zoom: [1.0, 1.05],
    where: "Open field",
    camera: "Wide static shot.",
    action: "Blink across the frame, then shatter space with Space Fragmentation.", rec: 10 },
  { id: "P4", kind: "game", a: 44, b: 48, st: 0.75, pw: "red_priest", ability: "Pyrokinesis · Flame Clones", seq: 5, grade: "fire", zoom: [1.0, 1.05],
    where: "Ruined village / Red Priest Castle (/locate structure lotmcraft:red_priest_castle) at night",
    camera: "Medium shot from the side, actor in the left third.",
    action: "Summon Flame Clones, then all of them unleash Pyrokinesis at enemies.", rec: 8 },
  { id: "P5", kind: "game", a: 48, b: 52, st: 0.75, pw: "darkness", ability: "Nightmare · Sword of Darkness", seq: 3, grade: "night", zoom: [1.0, 1.06],
    where: "Village or plains",
    camera: "Wide shot, actor in the centre.",
    action: "Pull the area into a Nightmare, then strike with Sword of Darkness.", rec: 10 },
  { id: "P6", kind: "game", a: 52, b: 56, st: 0.75, pw: "demoness", ability: "Ice Age", seq: 2, grade: "frost", zoom: [1.0, 1.05],
    where: "Forest clearing or plains",
    camera: "Wide shot.",
    action: "Disaster Manifestation: Ice Age freezes the landscape.", rec: 8 },
  { id: "P7", kind: "game", a: 56, b: 60, st: 0.75, pw: "death", ability: "Door to the Underworld", seq: 5, grade: "sickly", zoom: [1.0, 1.06],
    where: "Graveyard / dark forest at night",
    camera: "Low wide shot; the gate should fill the frame.",
    action: "Open the Door to the Underworld and let it pull enemies in.", rec: 8 },
  // rapid fire
  { id: "Q1", kind: "game", a: 60, b: 62, pw: "twilight_giant", ability: "Giantification", seq: 2, grade: "gold", zoom: [1.0, 1.03],
    where: "Open plains", camera: "Very low angle near the actor's feet looking up.", action: "Transform with Giantification, swing the Twilight Sword.", rec: 6 },
  { id: "Q2", kind: "game", a: 62, b: 64, pw: "mother", ability: "Plant Manipulation", seq: 7, grade: "lush", zoom: [1.0, 1.04],
    where: "Forest / jungle edge", camera: "Wide shot.", action: "Vines burst from the ground and grab a group of mobs.", rec: 6 },
  { id: "Q4", kind: "game", a: 64, b: 66, pw: "error", ability: "Time Manipulation", seq: 1, grade: "cosmic", zoom: [1.0, 1.04],
    where: "Battlefield with moving mobs / projectiles", camera: "Wide shot.", action: "Freeze or rewind time mid-fight; frozen arrows/mobs read best.", rec: 6 },
  { id: "Q5", kind: "game", a: 66, b: 68, pw: "black_emperor", ability: "Gigantification", seq: 3, grade: "violet", zoom: [1.0, 1.04],
    where: "Plains", camera: "Low angle.", action: "Gigantification, or Distortion warping a target.", rec: 6 },
  { id: "Q6", kind: "game", a: 68, b: 70, pw: "wheel_of_fortune", ability: "Cycle of Fate", seq: 1, grade: "storm", zoom: [1.0, 1.05],
    where: "Open area with a target", camera: "Wide shot.", action: "Create a Cycle of Fate and trigger it.", rec: 6 },
  { id: "S07", kind: "gen", a: 70, b: 74, scene: "abilities", title: "450+ abilities" },

  // ===== ACT III — WORLDS =====
  { id: "S08", kind: "gen", a: 74, b: 78, scene: "veil", title: "Beyond the veil" },
  { id: "W1", kind: "game", speed: 0.75, a: 78, b: 82, realm: ["The Spirit World", "A shifting plane layered over our own"], grade: "ether", zoom: [1.0, 1.06],
    where: "Spirit World (enter with Spirit World Traversal, Death Seq 4, or /execute in lotmcraft:spirit_world run tp @s ~ 120 ~)",
    camera: "Spectator glide over the most colourful biome (crystalline peaks / void gardens), slow and level.", action: "None, landscape.", rec: 12 },
  { id: "W2", kind: "game", a: 82, b: 86, realm: ["The Forsaken Land", "Never let your light go out"], grade: "forsaken", zoom: [1.0, 1.06],
    where: "Forsaken Land: sail to the Forsaken Isle and pass through the gap in the fog wall",
    camera: "Into the dark woods; Six-Winged Gargoyles approaching.", action: "Walk forward slowly.", rec: 12 },
  { id: "W3", kind: "game", speed: 0.75, a: 86, b: 90, realm: ["City of Silver", "Home of the People of the Dark"], grade: "silver", zoom: [1.0, 1.06],
    where: "City of Silver inside the Forsaken Land (/locate structure lotmcraft:city_of_silver)",
    camera: "Drone push toward the city from outside its walls, revealing the skyline.", action: "None.", rec: 12 },
  { id: "W4", kind: "game", speed: 0.75, a: 90, b: 94, realm: ["Sefirah Castle", "An ancient palace above the gray fog"], grade: "fog", zoom: [1.0, 1.05],
    where: "Sefirah Castle dimension (claim a Sefirot, or /execute in lotmcraft:sefirah_castle run tp @s 0 100 0)",
    camera: "Walk the long hall toward the throne.", action: "None.", rec: 12 },
  { id: "W5", kind: "game", speed: 0.75, a: 94, b: 98, realm: ["The Underworld", "Where the dead keep their court"], grade: "sickly", zoom: [1.0, 1.06],
    where: "Underworld (Door to the Underworld, or /execute in lotmcraft:underworld run tp @s ~ 100 ~)",
    camera: "Slow drone shot over the landscape and structures.", action: "None.", rec: 12 },

  // ===== ACT IV — ASCENSION =====
  { id: "B1", kind: "gen", a: 98, b: 104, scene: "bestiary", title: "Bestiary: every custom mob" },
  { id: "C3", kind: "game", a: 104, b: 106, title: "Mythical creature form", grade: "gold", zoom: [1.06, 1.0],
    where: "Mountain top", setup: ["/beyonder sun 2 (any pathway at Sequence 2 or above)"],
    camera: "Very wide shot; the creature must fit in frame.", action: "Transform into the Mythical Creature Form.", rec: 8 },
  { id: "C5", kind: "game", a: 106, b: 108, title: "Chaos Vortex", pw: "demoness", ability: "Chaos Vortex", seq: 0, grade: "violet", zoom: [1.0, 1.06],
    where: "Open area", camera: "Wide shot.", action: "Chaos Authority: Chaos Vortex.", rec: 8 },
  { id: "C6", kind: "game", a: 108, b: 110, title: "Calamity Creation", pw: "tyrant", ability: "Tornados · Volcano", seq: 2, grade: "fire", zoom: [1.0, 1.05],
    where: "Open area", camera: "Very wide shot.", action: "Calamity Creation: tornados and a volcano.", rec: 8 },
  { id: "C7", kind: "game", a: 110, b: 112, title: "Starfall", pw: "door", ability: "Starfall", seq: 1, grade: "cosmic", zoom: [1.0, 1.06],
    where: "Open area", camera: "Wide shot, sky in frame.", action: "Space Fragmentation: Starfall.", rec: 8 },
  { id: "C8", kind: "game", a: 112, b: 114, title: "Space-Time Storm", pw: "door", ability: "Space-Time Storm", seq: 0, grade: "cosmic", zoom: [1.0, 1.1],
    where: "Open area", camera: "Wide shot; push toward the storm centre.", action: "Space-Time Storm (Door Sequence 0).", rec: 8 },
  { id: "S09", kind: "gen", a: 114, b: 122, scene: "god", title: "Become a god" },
  { id: "S10", kind: "gen", a: 122, b: END_BEAT + 9.5 / BEAT, scene: "end", title: "Title card" },
];

// Text over footage: [beatStart, beatEnd, text, style]
const LINES = [
  [16.5, 21.6, "In a city of fog and gaslight,", "line"],
  [22.4, 27.5, "some will seek them out.", "line"],
];

// Music accents: [beat, flash, shake]
const HITS = [];
(function () {
  HITS.push([16, 0.15, 0.25], [28, 1.1, 1.6]);
  for (let b = 32; b < 60; b += 4) HITS.push([b, 0.55, 0.7]);
  for (let b = 60; b < 70; b += 2) HITS.push([b, 0.35, 0.5]);
  HITS.push([70, 0.9, 1.2], [74, 0.3, 0.2]);
  for (let b = 78; b < 98; b += 4) HITS.push([b, 0.25, 0.25]);
  HITS.push([98, 0.8, 1.0], [100, 0.35, 0.45]);
  for (let b = 102; b < 114; b += 2) HITS.push([b, 0.4, 0.6]);
  HITS.push([114, 0.6, 0.6], [118, 0.6, 0.8], [122, 1.6, 2.4]);
})();

if (typeof module !== "undefined") module.exports = { BPM, BEAT, bt, DURATION, FPS, PATHWAYS, PW_ORDER, SHOTS, LINES, HITS, END_BEAT };
