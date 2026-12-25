package de.jakob.lotm.faction.shop;

import de.jakob.lotm.faction.FactionRank;

public final class ShopPrices {
   public static final int MONEY_MIN_SEQUENCE = 6;
   private static final int[] POUNDS = new int[]{1000, 120, 50, 35, 29, 18, 14, 11, 8, 4};
   private static final int[] QUESTS = new int[]{-1, -1, -1, -1, -1, -1, 3, 2, 1, 1};
   private static final int[] POINTS = new int[]{-1, 1200, 800, 500, 300, 150, 60, 30, 15, 8};
   public static final int ARTIFACT_LOW_POINTS = 200;
   public static final int ARTIFACT_HIGH_POINTS = 600;

   private ShopPrices() {
   }

   private static int factor(ShopPrices.Kind kind) {
      return kind == ShopPrices.Kind.CHARACTERISTIC ? 2 : 1;
   }

   private static boolean valid(int sequence) {
      return sequence >= 0 && sequence <= 9;
   }

   public static int money(ShopPrices.Kind kind, int sequence) {
      return valid(sequence) && sequence >= 6 ? POUNDS[sequence] * 20 * factor(kind) : -1;
   }

   public static int quests(ShopPrices.Kind kind, int sequence) {
      return valid(sequence) && QUESTS[sequence] >= 0 ? QUESTS[sequence] * factor(kind) : -1;
   }

   public static int points(ShopPrices.Kind kind, int sequence) {
      return valid(sequence) && POINTS[sequence] >= 0 ? POINTS[sequence] * factor(kind) : -1;
   }

   public static FactionRank pointsRank(int sequence) {
      if (sequence >= 9) {
         return FactionRank.INFORMANT;
      } else if (sequence >= 7) {
         return FactionRank.MEMBER;
      } else if (sequence >= 5) {
         return FactionRank.OFFICER;
      } else if (sequence == 4) {
         return FactionRank.SENIOR;
      } else {
         return sequence >= 2 ? FactionRank.SAINT : FactionRank.HEAD;
      }
   }

   public static enum Kind {
      INGREDIENT,
      FORMULA,
      CHARACTERISTIC;
   }
}
