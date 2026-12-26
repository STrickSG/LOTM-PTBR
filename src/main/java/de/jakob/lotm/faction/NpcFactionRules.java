package de.jakob.lotm.faction;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class NpcFactionRules {
   private NpcFactionRules() {
   }

   public static FactionRank rankOf(BeyonderNPCEntity npc) {
      return rankFor(npc.get_sequence());
   }

   public static FactionRank rankFor(int sequence) {
      if (sequence >= 9 || sequence < 0) {
         return FactionRank.INFORMANT;
      } else if (sequence == 8) {
         return FactionRank.MEMBER;
      } else if (sequence >= 6) {
         return FactionRank.OFFICER;
      } else if (sequence == 5) {
         return FactionRank.SENIOR;
      } else if (sequence >= 3) {
         return FactionRank.SAINT;
      } else {
         return sequence >= 1 ? FactionRank.HEAD : FactionRank.GOD;
      }
   }

   public static boolean enemies(BeyonderNPCEntity a, BeyonderNPCEntity b) {
      return a != b && !a.isRogue() && !b.isRogue() ? FactionManager.areEnemies(a.getFactionId(), b.getFactionId()) : false;
   }

   public static boolean hostileTo(BeyonderNPCEntity npc, Player player) {
      if (!npc.isRogue() && !npc.level().isClientSide) {
         String faction = npc.getFactionId();
         FactionData data = PlayerFactions.get(player);
         return data.getStanding(faction).attacksOnSight() ? true : data.isMember() && FactionManager.areEnemies(faction, data.getFaction());
      } else {
         return false;
      }
   }

   public static boolean shieldsFromSplash(BeyonderNPCEntity npc, LivingEntity target) {
      if (!npc.isRogue() && !npc.level().isClientSide) {
         if (npc.getTarget() == target) {
            return false;
         } else {
            String faction = npc.getFactionId();
            if (target instanceof Player player) {
               if (hostileTo(npc, player)) {
                  return false;
               } else {
                  FactionData data = PlayerFactions.get(player);
                  return !data.isMember() ? false : data.isMemberOf(faction) || FactionManager.areAllies(faction, data.getFaction());
               }
            } else if (target instanceof BeyonderNPCEntity other && !other.isRogue()) {
               String otherFaction = other.getFactionId();
               return faction.equals(otherFaction) || FactionManager.areAllies(faction, otherFaction);
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static boolean spares(BeyonderNPCEntity npc, Player player) {
      if (!npc.isRogue() && !npc.level().isClientSide) {
         FactionData data = PlayerFactions.get(player);
         if (!data.isMember()) {
            return false;
         } else {
            String faction = npc.getFactionId();
            if (FactionManager.areAllies(faction, data.getFaction())) {
               return true;
            } else {
               return !data.isMemberOf(faction) ? false : rankOf(npc).ordinal() - data.getRank().ordinal() < 2;
            }
         }
      } else {
         return false;
      }
   }
}
