// Shared timing + data for visuals and music
const BPM = 96, BEAT = 60 / BPM; // 0.625s
const bt = n => n * BEAT;
const DURATION = bt(160) + 8.5; // 108.5s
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
// brighten dark pathway colours so they glow on black
function displayColor(n) {
  let r = (n >> 16) & 255, g = (n >> 8) & 255, b = n & 255;
  r /= 255; g /= 255; b /= 255;
  const mx = Math.max(r, g, b), mn = Math.min(r, g, b);
  let h = 0, s = 0, l = (mx + mn) / 2;
  if (mx !== mn) {
    const d = mx - mn;
    s = l > .5 ? d / (2 - mx - mn) : d / (mx + mn);
    h = mx === r ? (g - b) / d + (g < b ? 6 : 0) : mx === g ? (b - r) / d + 2 : (r - g) / d + 4;
    h /= 6;
  }
  l = Math.max(l, 0.58); s = Math.max(s, s > 0.05 ? 0.65 : s);
  return `hsl(${(h * 360).toFixed(0)},${(s * 100).toFixed(0)}%,${(l * 100).toFixed(0)}%)`;
}
const PATHWAYS = {};
for (const [id, [col, seq]] of Object.entries(PW_RAW)) {
  const seqs = seq.split(",").map(titleCase); // index 0 = Sequence 0
  PATHWAYS[id] = { id, name: titleCase(id), color: hexStr(col), glow: displayColor(col), seqs };
}
const PW_ORDER = ["fool", "error", "door", "visionary", "sun", "tyrant", "white_tower", "hanged_man", "darkness", "death",
  "twilight_giant", "demoness", "red_priest", "hermit", "paragon", "wheel_of_fortune", "mother", "moon", "abyss", "chained", "black_emperor", "justiciar"];
const MONTAGE = ["error", "sun", "door", "red_priest", "visionary", "demoness", "tyrant", "mother", "hanged_man", "white_tower",
  "twilight_giant", "darkness", "moon", "hermit", "paragon", "death", "abyss", "wheel_of_fortune", "chained", "justiciar", "black_emperor"];

// Section boundaries (beats)
const SEC = {
  open: [0, 24], brew: [24, 36], digest: [36, 44], ladder: [44, 56], fool: [56, 60], title22: [60, 64],
  montage: [64, 106], ring: [106, 112], abilities: [112, 128], worlds: [128, 148], more: [148, 152], climax: [152, 160], end: [160, 160 + 8.5 / BEAT]
};

// Visual impacts: [beat, flash, shake]
const HITS = [];
(function () {
  HITS.push([24, 0.9, 1.0], [40, 0.5, 1.6], [56, 1.2, 1.8], [60, 0.25, 0.3]);
  for (let k = 0; k < 9; k++) HITS.push([44 + k, 0.18, 0.45]);
  for (let b = 64; b < 106; b += 2) HITS.push([b, b === 64 ? 0.6 : 0.32, 0.45]);
  HITS.push([106, 0.6, 0.6], [112, 0.8, 0.9]);
  for (let k = 0; k < 9; k++) HITS.push([119 + k, 0.1, 0.25]);
  for (let b = 128; b < 148; b += 4) HITS.push([b, 0.55, 0.6]);
  HITS.push([148, 0.3, 0.3], [152, 0.5, 0.5], [160, 1.6, 2.2]);
})();

const FEATURED = [
  ["black_hole", "Black Hole"], ["lightning_storm", "Lightning Storm"], ["tsunami", "Tsunami"], ["nightmare", "Nightmare"],
  ["door_opening", "Door Opening"], ["pure_white_light", "Pure White Light"], ["time_manipulation", "Time Manipulation"],
  ["plague", "Plague"], ["divine_kingdom", "Divine Kingdom"]
];
