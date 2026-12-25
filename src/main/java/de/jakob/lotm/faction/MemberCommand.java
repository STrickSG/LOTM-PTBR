package de.jakob.lotm.faction;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.npc.FactionNPCEntity;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MemberCommand {
   public static final FactionRank MIN_RANK = FactionRank.HEAD;
   private static final String COMMANDED = "lotm_faction_commanded";
   private static final double RANGE = 32.0;
   private static final int MAX_COMMANDED = 6;

   private MemberCommand() {
   }

   private static String key(String suffix) {
      return "faction.lotmcraft.command." + suffix;
   }

   public static void command(ServerPlayer player) {
      FactionData data = PlayerFactions.get(player);
      Faction faction = PlayerFactions.factionOf(player);
      if (faction != null && data.getRank().atLeast(MIN_RANK)) {
         int commanded = commandedBy(player).size();
         if (commanded >= 6) {
            player.displayClientMessage(Component.translatable(key("full"), new Object[]{6}).withStyle(ChatFormatting.RED), true);
         } else {
            List<BeyonderNPCEntity> members = player.level()
               .getEntitiesOfClass(BeyonderNPCEntity.class, player.getBoundingBox().inflate(32.0), npcx -> eligible(npcx, faction));
            members.sort((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));
            int added = 0;

            for (BeyonderNPCEntity npc : members) {
               if (commanded + added >= 6) {
                  break;
               }

               if (SubordinateUtils.turnEntityIntoSubordinate(npc, player)) {
                  npc.setTarget(null);
                  npc.getPersistentData().putString("lotm_faction_commanded", faction.id());
                  added++;
               }
            }

            if (added == 0) {
               player.displayClientMessage(Component.translatable(key("none"), new Object[]{faction.displayName()}).withStyle(ChatFormatting.RED), true);
            } else {
               player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.6F, 0.8F);
               player.displayClientMessage(
                  Component.translatable(key("answered"), new Object[]{added, faction.displayName()}).withStyle(ChatFormatting.GOLD), true
               );
            }
         }
      } else {
         player.displayClientMessage(Component.translatable(key("rank")).withStyle(ChatFormatting.RED), true);
      }
   }

   private static boolean eligible(BeyonderNPCEntity npc, Faction faction) {
      return npc.isAlive()
         && !npc.isRogue()
         && faction.id().equals(npc.getFactionId())
         && !(npc instanceof FactionNPCEntity)
         && !CallForHelp.isHelper(npc)
         && !SubordinateUtils.isSubordinate(npc);
   }

   private static List<LivingEntity> commandedBy(ServerPlayer player) {
      return SubordinateUtils.getLoadedSubordinates(player).stream().filter(e -> e.getPersistentData().contains("lotm_faction_commanded")).toList();
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 100 == 13) {
         FactionData data = PlayerFactions.get(player);

         for (LivingEntity entity : commandedBy(player)) {
            String faction = entity.getPersistentData().getString("lotm_faction_commanded");
            if (!data.isMemberOf(faction) || !data.getRank().atLeast(MIN_RANK)) {
               entity.getPersistentData().remove("lotm_faction_commanded");
               SubordinateUtils.release(entity);
            }
         }
      }
   }
}
