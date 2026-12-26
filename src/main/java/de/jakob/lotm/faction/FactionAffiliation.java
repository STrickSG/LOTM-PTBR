package de.jakob.lotm.faction;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

public final class FactionAffiliation {
   public static final String CONVERGENCE_TARGET = "lotm_convergence_target";

   private FactionAffiliation() {
   }

   public static String roll(ServerLevel level, BeyonderNPCEntity npc) {
      Faction faction = FactionManager.forPathway(npc.getPathway());
      if (faction == null) {
         return "rogue";
      } else {
         if (npc.getPersistentData().hasUUID("lotm_convergence_target")) {
            UUID target = npc.getPersistentData().getUUID("lotm_convergence_target");
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(target);
            if (player != null && PlayerFactions.get(player).isMemberOf(faction.id())) {
               return "rogue";
            }
         }

         float chance = membershipChance(level, npc.blockPosition(), faction);
         return npc.getRandom().nextFloat() < chance ? faction.id() : "rogue";
      }
   }

   public static float membershipChance(ServerLevel level, BlockPos pos, Faction faction) {
      List<Holder<Structure>> structures = structureHolders(level, faction);
      if (structures.isEmpty()) {
         return 0.2F;
      } else if (StructureLookup.startAt(level, pos, s -> structures.stream().anyMatch(h -> h.value() == s)) != null) {
         return 1.0F;
      } else {
         double distance = FactionStructureIndex.distanceToNearest(level, pos, faction);
         if (distance < 256.0) {
            return 0.8F;
         } else {
            return distance < 1000.0 ? 0.5F : 0.2F;
         }
      }
   }

   public static double distanceToNearest(ServerLevel level, BlockPos pos, Faction faction) {
      return FactionStructureIndex.distanceToNearest(level, pos, faction);
   }

   private static List<Holder<Structure>> structureHolders(ServerLevel level, Faction faction) {
      Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
      List<Holder<Structure>> out = new ArrayList<>();

      for (ResourceLocation id : faction.structures()) {
         registry.getHolder(ResourceKey.create(Registries.STRUCTURE, id)).ifPresent(out::add);
      }

      return out;
   }

   @Nullable
   public static Faction factionOf(BeyonderNPCEntity npc) {
      return FactionManager.get(npc.getFactionId());
   }
}
