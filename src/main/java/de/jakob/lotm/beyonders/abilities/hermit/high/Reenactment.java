package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;

public enum Reenactment {
   FEAST_OF_BETRAYAL("feast_of_betrayal", Reenactment.Source.DIVINE, 1200, 1, 4, true, 13214778),
   CHESS_GAME_OF_TIME("chess_game_of_time", Reenactment.Source.DIVINE, 1000, 2, 4, false, 13809919),
   AVALON("avalon", Reenactment.Source.FAIRY, 0, 0, 4, false, 16770984),
   SPEAR_OF_LONGINUS("spear_of_longinus", Reenactment.Source.FAIRY, 0, 1, 4, false, 16762976),
   UGLY_DUCKLING("ugly_duckling", Reenactment.Source.FAIRY, 0, 1, 4, false, 16777215),
   SNOW_WHITE("snow_white", Reenactment.Source.FAIRY, 0, 1, 4, false, 13754613),
   EMPERORS_NEW_CLOTHES("emperors_new_clothes", Reenactment.Source.FAIRY, 0, 2, 4, false, 15259647),
   ARIADNES_THREAD("ariadnes_thread", Reenactment.Source.FAIRY, 0, 2, 4, false, 16732738),
   JACK_AND_THE_BEANSTALK("jack_and_the_beanstalk", Reenactment.Source.FAIRY, 0, 1, 4, false, 7596907),
   LITTLE_MERMAID("little_mermaid", Reenactment.Source.FAIRY, 0, 2, 4, false, 8308968),
   PEACH_BLOSSOMS_SOURCE("peach_blossoms_source", Reenactment.Source.FAIRY, 0, 1, 4, false, 16752327),
   SLEEPING_BEAUTY("sleeping_beauty", Reenactment.Source.FAIRY, 0, 2, 4, false, 14231120),
   BOYS_MAGIC_HORN("boys_magic_horn", Reenactment.Source.FAIRY, 0, 1, 4, false, 9202250),
   HADES_HELMET("hades_helmet", Reenactment.Source.FAIRY, 0, 1, 4, false, 5917306),
   LITTLE_MATCH_GIRL("little_match_girl", Reenactment.Source.FAIRY, 0, 2, 4, false, 16747566),
   CINDERELLA("cinderella", Reenactment.Source.FAIRY, 0, 1, 4, false, 11065599),
   NINE_SUNS("nine_suns", Reenactment.Source.KNOWLEDGE, 1600, 1, 3, false, 16757560),
   SUN_AND_SHADOW("sun_and_shadow", Reenactment.Source.DIVINE, 2400, 1, 2, true, 16765024),
   LOSS_OF_CONTROL_GAZE("loss_of_control_gaze", Reenactment.Source.DIVINE, 2600, 1, 2, true, 12521247),
   HIDDEN_REVIVAL("hidden_revival", Reenactment.Source.KNOWLEDGE, 2800, 1, 2, false, 10181872);

   public final String id;
   public final Reenactment.Source source;
   public final int knowledge;
   private final int charges;
   public final int minSequence;
   public final boolean retaliation;
   public final int color;

   private Reenactment(String id, Reenactment.Source source, int knowledge, int charges, int minSequence, boolean retaliation, int color) {
      this.id = id;
      this.source = source;
      this.knowledge = knowledge;
      this.charges = charges;
      this.minSequence = minSequence;
      this.retaliation = retaliation;
      this.color = color;
   }

   public int charges(LivingEntity caster) {
      return this.charges == 0 ? 0 : this.charges + (HermitUtil.atLeast(caster, 3) ? 1 : 0);
   }

   public boolean passive() {
      return this == HIDDEN_REVIVAL;
   }

   public String key() {
      return "ability.lotmcraft.mystical_reenactment." + this.id;
   }

   public static Reenactment byId(String id) {
      for (Reenactment r : values()) {
         if (r.id.equals(id)) {
            return r;
         }
      }

      return null;
   }

   public static List<Reenactment> fairyTales() {
      return Arrays.stream(values()).filter(r -> r.source == Reenactment.Source.FAIRY).toList();
   }

   public static enum Source {
      FAIRY,
      DIVINE,
      KNOWLEDGE;
   }
}
