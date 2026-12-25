package de.jakob.lotm.beyonders.quest.dialogue;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.world.entity.Entity;

public final class NpcPersonality {
   private static final String[] FIRST = new String[]{
      "Albert",
      "Edwin",
      "Harold",
      "Cecil",
      "Oswald",
      "Rupert",
      "Silas",
      "Ambrose",
      "Frederick",
      "Lionel",
      "Matthias",
      "Percival",
      "Reginald",
      "Tobias",
      "Victor",
      "Walter",
      "Bertram",
      "Clement",
      "Desmond",
      "Gideon",
      "Agnes",
      "Beatrice",
      "Cordelia",
      "Edith",
      "Florence",
      "Harriet",
      "Imogen",
      "Josephine",
      "Lavinia",
      "Mabel",
      "Nora",
      "Ophelia",
      "Prudence",
      "Rosalind",
      "Theodora",
      "Winifred",
      "Adelaide",
      "Eleanor",
      "Henrietta",
      "Vivienne"
   };
   private static final String[] LAST = new String[]{
      "Ashcombe",
      "Blackwood",
      "Calloway",
      "Dunmore",
      "Elsworth",
      "Fairbanks",
      "Greaves",
      "Hartley",
      "Ingram",
      "Jessop",
      "Kingsley",
      "Lockhart",
      "Marlowe",
      "Netherby",
      "Orwin",
      "Pemberton",
      "Quill",
      "Ravensworth",
      "Sallow",
      "Thorne",
      "Underhill",
      "Vance",
      "Whitlock",
      "Yardley",
      "Holloway",
      "Crane",
      "Mercer",
      "Fenwick"
   };

   private NpcPersonality() {
   }

   private static long seed(UUID uuid) {
      long h = uuid.getMostSignificantBits() * -7046029254386353131L ^ uuid.getLeastSignificantBits();
      h ^= h >>> 31;
      h *= -4658895280553007687L;
      return h ^ h >>> 29;
   }

   public static String name(Entity entity) {
      long s = seed(entity.getUUID());
      String first = FIRST[(int)Math.floorMod(s, (long)FIRST.length)];
      String last = LAST[(int)Math.floorMod(s >>> 17, (long)LAST.length)];
      return first + " " + last;
   }

   public static NpcPersonality.Temper temper(Entity entity) {
      long s = seed(entity.getUUID());
      return NpcPersonality.Temper.values()[(int)Math.floorMod(s >>> 40, 4L)];
   }

   public static int variant(Entity entity, int salt, int count) {
      long s = seed(entity.getUUID()) ^ salt * 7146057691288625177L;
      return (int)Math.floorMod(s >>> 7, (long)count);
   }

   public static enum Temper {
      WARM,
      WARY,
      PROUD,
      WEARY;

      public String key() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
