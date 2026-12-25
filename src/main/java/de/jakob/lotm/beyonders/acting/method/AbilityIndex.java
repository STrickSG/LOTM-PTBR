package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class AbilityIndex {
   private static final Set<String> AREA_WORDS = Set.of(
      "storm",
      "tsunami",
      "earthquake",
      "hurricane",
      "domain",
      "aura",
      "field",
      "area",
      "downpour",
      "tornado",
      "torrential",
      "ocean_of",
      "calamity",
      "apocalypse",
      "disaster",
      "plague",
      "kingdom",
      "world",
      "nation",
      "cataclysm",
      "whirlpool",
      "halo",
      "tide"
   );
   private static final Set<String> DIVINING = Set.of(
      "divination_ability",
      "danger_premonition_divination_ability",
      "prophecy_ability",
      "revelation_of_fate_ability",
      "astronomy_ability",
      "clairvoyance_ability",
      "lucky_sense_ability",
      "luck_perception_ability",
      "eyes_of_mystery_ability",
      "information_sight_ability",
      "spirit_communication_ability",
      "eye_of_order_ability",
      "spectating_ability",
      "telepathy_ability",
      "medical_inspection_ability",
      "appraisal_ability",
      "evil_detection_ability",
      "superior_observation_focus_ability",
      "dimension_sight_ability",
      "knowledge_paragon_ability",
      "survival_knowledge_ability",
      "aura_sensing_ability",
      "listening_ability",
      "pale_eye_ability",
      "eye_of_death_ability",
      "spirit_vision_ability",
      "recognition_ability",
      "holy_eye_ability",
      "discernment_ability",
      "eye_of_demon_hunting_ability",
      "connection_of_fate_ability",
      "danger_premonition_ability"
   );
   private static final String[] LIGHT = new String[]{
      "holy_light", "sun_", "light", "solar", "flaring", "halo", "dawn", "unshadowed", "praise_the_sun", "supernova", "daytime", "holy_song"
   };
   private static final String[] TRAVEL = new String[]{
      "travel", "blink", "teleport", "traversal", "door_opening", "shuttle", "world_step", "flight", "float", "waypoint", "wandering", "travelers_door"
   };
   private static final String[] STAR = new String[]{"star", "stellar", "constellation"};
   private static final String[] LUCK = new String[]{
      "luck", "fortune", "misfortune", "fate", "probability", "murphys", "reboot", "cycle_of", "prophecy", "blessing"
   };

   private AbilityIndex() {
   }

   public static Set<String> categories(String id) {
      Set<String> out = new HashSet<>();
      if (id == null) {
         return out;
      } else {
         for (String w : LIGHT) {
            if (id.contains(w)) {
               out.add("light");
            }
         }

         for (String wx : TRAVEL) {
            if (id.contains(wx)) {
               out.add("travel");
            }
         }

         for (String wxx : STAR) {
            if (id.contains(wxx)) {
               out.add("star");
            }
         }

         for (String wxxx : LUCK) {
            if (id.contains(wxxx)) {
               out.add("luck");
            }
         }

         if (id.contains("authority")) {
            out.add("authority");
         }

         if (isOf(id, "visionary", -1)) {
            out.add("mind");
         }

         if (isOf(id, "door", -1)) {
            out.add("door");
         }

         if (isArea(id)) {
            out.add("area");
         }

         return out;
      }
   }

   public static boolean isOf(String abilityId, String pathway, int seq) {
      if (abilityId != null && !abilityId.isEmpty() && LOTMCraft.abilityHandler != null) {
         Ability ability = LOTMCraft.abilityHandler.getById(abilityId);
         if (ability == null) {
            return false;
         } else {
            Map<String, Integer> req = ability.getRequirements();
            Integer s = req.get(pathway);
            return s == null ? false : seq < 0 || s == seq;
         }
      } else {
         return false;
      }
   }

   public static boolean isArea(String abilityId) {
      if (abilityId == null) {
         return false;
      } else {
         for (String w : AREA_WORDS) {
            if (abilityId.contains(w)) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean isDivining(String abilityId) {
      return abilityId != null && DIVINING.contains(abilityId);
   }
}
