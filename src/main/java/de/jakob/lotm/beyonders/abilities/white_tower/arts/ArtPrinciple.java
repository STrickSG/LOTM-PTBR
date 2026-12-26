package de.jakob.lotm.beyonders.abilities.white_tower.arts;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public enum ArtPrinciple {
   FIRE(9),
   FROST(9),
   WIND(9),
   LIGHT(9),
   SHADOW(9),
   HEALING(9),
   PURIFICATION(9),
   MIND(9),
   DECAY(9),
   PROTECTION(9),
   SPACE(9),
   STEEL(9),
   FATE(3),
   SEALING(3);

   public final int unlockSequence;
   private static final Map<String, List<ArtPrinciple>> PATHWAYS = Map.ofEntries(
      Map.entry("fool", List.of(FIRE, WIND, MIND)),
      Map.entry("error", List.of(MIND, SPACE, FATE)),
      Map.entry("door", List.of(SPACE, FROST, WIND)),
      Map.entry("visionary", List.of(MIND, HEALING)),
      Map.entry("sun", List.of(LIGHT, PURIFICATION, FIRE)),
      Map.entry("tyrant", List.of(WIND, FROST)),
      Map.entry("white_tower", List.of(MIND, PROTECTION)),
      Map.entry("hanged_man", List.of(SHADOW, DECAY)),
      Map.entry("darkness", List.of(SHADOW, MIND, SEALING)),
      Map.entry("death", List.of(DECAY, SHADOW)),
      Map.entry("twilight_giant", List.of(STEEL, PROTECTION, LIGHT)),
      Map.entry("demoness", List.of(DECAY, MIND, FROST)),
      Map.entry("red_priest", List.of(FIRE, STEEL)),
      Map.entry("hermit", List.of(MIND, SPACE)),
      Map.entry("paragon", List.of(STEEL, PROTECTION)),
      Map.entry("wheel_of_fortune", List.of(FATE, HEALING)),
      Map.entry("mother", List.of(HEALING, DECAY)),
      Map.entry("moon", List.of(HEALING, SHADOW)),
      Map.entry("abyss", List.of(FIRE, DECAY, MIND)),
      Map.entry("chained", List.of(DECAY, SEALING)),
      Map.entry("black_emperor", List.of(SEALING, MIND)),
      Map.entry("justiciar", List.of(SEALING, PROTECTION))
   );
   private static final Map<String, ArtPrinciple> FLAGS = Map.ofEntries(
      Map.entry("burning", FIRE),
      Map.entry("explosion", FIRE),
      Map.entry("soul_burn", FIRE),
      Map.entry("freezing", FROST),
      Map.entry("light_source", LIGHT),
      Map.entry("light_weak", LIGHT),
      Map.entry("light_strong", LIGHT),
      Map.entry("sun_halo", LIGHT),
      Map.entry("purification", PURIFICATION),
      Map.entry("purification_holy", PURIFICATION),
      Map.entry("cleansing", PURIFICATION),
      Map.entry("shadow", SHADOW),
      Map.entry("darkness", SHADOW),
      Map.entry("poison", DECAY),
      Map.entry("plague", DECAY),
      Map.entry("disease", DECAY),
      Map.entry("degeneration", DECAY),
      Map.entry("death", DECAY),
      Map.entry("corruption", DECAY),
      Map.entry("curse", DECAY),
      Map.entry("calming", MIND),
      Map.entry("words", MIND),
      Map.entry("blink_escape", SPACE),
      Map.entry("space_warp", SPACE),
      Map.entry("unluck", FATE),
      Map.entry("sealing", SEALING),
      Map.entry("imprison", SEALING)
   );

   private ArtPrinciple(int unlockSequence) {
      this.unlockSequence = unlockSequence;
   }

   public String id() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public String key() {
      return "gui.lotmcraft.grimoire.principle." + this.id();
   }

   public ArtPrinciple opposite() {
      return switch (this) {
         case FIRE -> FROST;
         case FROST -> FIRE;
         default -> null;
         case LIGHT -> SHADOW;
         case SHADOW -> LIGHT;
         case HEALING -> DECAY;
         case DECAY -> HEALING;
      };
   }

   public static ArtPrinciple byId(String id) {
      for (ArtPrinciple principle : values()) {
         if (principle.id().equals(id)) {
            return principle;
         }
      }

      return null;
   }

   public static List<ArtPrinciple> ofPathway(String pathway) {
      return pathway == null ? List.of() : PATHWAYS.getOrDefault(pathway, List.of());
   }

   public static Set<ArtPrinciple> of(Ability ability) {
      Set<ArtPrinciple> out = EnumSet.noneOf(ArtPrinciple.class);
      String[] flags = ability.getInteractionFlags();
      if (flags != null) {
         for (String flag : flags) {
            ArtPrinciple principle = FLAGS.get(flag);
            if (principle != null) {
               out.add(principle);
            }
         }
      }

      for (String pathway : ability.getRequirements().keySet()) {
         out.addAll(ofPathway(pathway));
      }

      return out;
   }

   public static boolean tagged(String pathway, ArtPrinciple principle) {
      return ofPathway(pathway).contains(principle);
   }
}
