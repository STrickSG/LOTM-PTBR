package de.jakob.lotm.faction;

import net.minecraft.network.chat.Component;

public enum Standing {
   HOSTILE(Integer.MIN_VALUE),
   DISLIKED(-499),
   NEUTRAL(-99),
   FRIENDLY(100),
   HONORED(500);

   private final int min;

   private Standing(int min) {
      this.min = min;
   }

   public static Standing of(int reputation) {
      Standing result = HOSTILE;

      for (Standing s : values()) {
         if (reputation >= s.min) {
            result = s;
         }
      }

      return result;
   }

   public boolean canTrade() {
      return this.ordinal() >= NEUTRAL.ordinal();
   }

   public boolean attacksOnSight() {
      return this == HOSTILE;
   }

   public Component title() {
      return Component.translatable("faction.lotmcraft.standing." + this.name().toLowerCase());
   }
}
