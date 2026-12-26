package de.jakob.lotm.faction;

import de.jakob.lotm.villager.ModVillagers;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class VillagerReplacement {
   private static final String CHECKED = "lotm_faction_villager_checked";
   private static final Deque<Villager> PENDING = new ArrayDeque<>();
   private static final int PER_TICK = 8;

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Villager villager)) {
         return;
      }
      if (villager.getPersistentData().getBoolean("lotm_faction_villager_checked")) {
         return;
      }
      PENDING.add(villager);
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      for (int i = Math.min(PENDING.size(), 8); i > 0 && !PENDING.isEmpty(); i--) {
         Villager villager = PENDING.poll();
         if (!villager.isRemoved() && villager.level() instanceof ServerLevel level) {
            villager.getPersistentData().putBoolean("lotm_faction_villager_checked", true);
            replace(level, villager);
         }
      }
   }

   private static void replace(ServerLevel level, Villager villager) {
      BlockPos pos = villager.blockPosition();
      FactionGarrisons.Located base = FactionGarrisons.locate(level, pos);
      Faction faction = factionFor(villager.getVillagerData().getProfession(), base);
      if (faction == null) {
         return;
      }
      String garrison = base != null && base.faction() == faction ? base.key() : "";
      if (FactionGarrisons.spawn(level, faction, pos, garrison)) {
         villager.discard();
      }
   }

   private static Faction factionFor(VillagerProfession profession, FactionGarrisons.Located base) {
      if (profession == ModVillagers.EVERNIGHT_PROFESSION.value()) {
         return FactionManager.get("evernight_church");
      }
      if (profession == ModVillagers.BLAZING_SUN_PROFESSION.value()) {
         return FactionManager.get("eternal_blazing_sun_church");
      }
      if (base != null && profession == VillagerProfession.NONE) {
         return base.faction();
      }
      return null;
   }
}
