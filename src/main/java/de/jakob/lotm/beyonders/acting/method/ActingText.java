package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.util.LotmText;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Translation keys of the acting data texts (data/lotmcraft/acting/*.json). The data keeps the English text, which
 * the logic uses as is; these helpers only translate where a text is shown, with the English text as the fallback.
 * Components are translated on the client of whoever reads them, so they are safe on a dedicated server; the
 * String helpers are for client-side drawing (the Role Journal panel).
 */
public final class ActingText {
   private static final String P = "acting.lotmcraft.";

   private ActingText() {
   }

   // ---- keys

   public static String threadKey(String pathway) {
      return P + pathway + ".thread";
   }

   public static String nameKey(String principleId) {
      return P + principleId + ".name";
   }

   public static String hintKey(String principleId) {
      return P + principleId + ".hint";
   }

   public static String ruleKey(String principleId) {
      return P + principleId + ".rule";
   }

   public static String realizationKey(String principleId) {
      return P + principleId + ".realization";
   }

   public static String readingKey(String principleId, int reading) {
      return P + principleId + ".reading" + reading + ".name";
   }

   public static String bleedKey(String pathway, int index) {
      return P + pathway + ".bleed" + index;
   }

   /**
    * Key of a deed's text, from the deed key built by PrincipleRegistry: "id#j" (principle deed), "id#r<r>#j"
    * (reading deed) or "pathway_anchor#j" (pathway anchor). Null for deeds that are not from the data (e.g. "#story").
    */
   public static String deedKey(PrincipleRegistry.Deed d) {
      String k = d.key();
      int hash = k.indexOf('#');
      if (hash < 0) return null;
      String owner = k.substring(0, hash);
      String rest = k.substring(hash + 1);
      try {
         if (rest.startsWith("r")) {
            int second = rest.indexOf('#');
            if (second < 0) return null;
            return P + owner + ".reading" + Integer.parseInt(rest.substring(1, second)) + ".deed" + Integer.parseInt(rest.substring(second + 1));
         }
         int j = Integer.parseInt(rest);
         if (owner.endsWith("_anchor")) return P + owner.substring(0, owner.length() - "_anchor".length()) + ".anchor" + j;
         return P + owner + ".deed" + j;
      } catch (NumberFormatException e) {
         return null;
      }
   }

   // ---- Components (any side)

   private static MutableComponent c(String key, String english) {
      if (english == null || english.isEmpty()) return Component.literal(english == null ? "" : english);
      return Component.translatableWithFallback(key, english);
   }

   public static MutableComponent thread(PrincipleRegistry.PathwayActing pa) {
      return c(threadKey(pa.pathway()), pa.thread());
   }

   public static MutableComponent name(PrincipleRegistry.Principle pr) {
      return c(nameKey(pr.id()), pr.name());
   }

   public static MutableComponent hint(PrincipleRegistry.Principle pr) {
      return c(hintKey(pr.id()), pr.hint());
   }

   public static MutableComponent rule(PrincipleRegistry.Principle pr) {
      return c(ruleKey(pr.id()), pr.rule());
   }

   public static MutableComponent realization(PrincipleRegistry.Principle pr) {
      return c(realizationKey(pr.id()), pr.realization());
   }

   public static MutableComponent reading(PrincipleRegistry.Principle pr, int reading) {
      return c(readingKey(pr.id(), reading), pr.readings().get(reading).name());
   }

   public static MutableComponent bleed(String pathway, int index, String english) {
      return c(bleedKey(pathway, index), english);
   }

   public static MutableComponent deed(PrincipleRegistry.Deed d) {
      String key = deedKey(d);
      return key == null ? Component.literal(d.text()) : c(key, d.text());
   }

   // ---- Strings (client side: looks the key up in the active language)

   public static String t(String key, String english) {
      if (english == null || english.isEmpty()) return english;
      return LotmText.t(key, english);
   }
}
