package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class KnowledgeEmperorAbility extends PassiveAbility {
   private static final Map<UUID, Integer> CROUCHING = new ConcurrentHashMap<>();

   public KnowledgeEmperorAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 1));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         consult(serverLevel, player);
         if (HermitUtil.atLeast(player, 0) && player.tickCount % 40 < 5) {
            arrangements(serverLevel, player);
         }
      }
   }

   private static void consult(ServerLevel level, ServerPlayer player) {
      if (!player.isShiftKeyDown()) {
         CROUCHING.remove(player.getUUID());
      } else {
         List<SevenLightEntity> lights = level.getEntitiesOfClass(SevenLightEntity.class, player.getBoundingBox().inflate(6.0));
         if (lights.isEmpty()) {
            CROUCHING.remove(player.getUUID());
         } else {
            int ticks = CROUCHING.merge(player.getUUID(), 5, Integer::sum);
            if (ticks >= 60) {
               CROUCHING.remove(player.getUUID());
               HermitComponent data = HermitUtil.data(player);
               long day = HermitHigh.day(level) + 1L;
               if (data.lastConsult() == day) {
                  HermitUtil.warn(player, "lotm.hermit.emperor.consulted_today");
               } else {
                  data.setLastConsult(day);
                  boolean fighting = false;

                  for (SevenLightEntity l : level.getEntitiesOfClass(SevenLightEntity.class, player.getBoundingBox().inflate(48.0))) {
                     if (l.getTarget() != null) {
                        fighting = true;
                        l.setTarget(null);
                        l.getNavigation().stop();
                        FxHandler.playOnBody(level, "hermit_knowledge_settle", l);
                     }
                  }

                  if (fighting) {
                     HermitUtil.sync(player);
                     level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 0.6F);
                     HermitUtil.message(player, "lotm.hermit.emperor.calmed");
                  } else {
                     HermitUtil.addKnowledge(player, 100);
                     HermitUtil.sync(player);
                     FxHandler.playOnBody(level, "hermit_knowledge_settle", player);
                     level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.4F);
                     HermitUtil.message(player, "lotm.hermit.emperor.consulted");
                  }
               }
            }
         }
      }
   }

   private static void arrangements(ServerLevel level, ServerPlayer player) {
      for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(32.0))) {
         boolean show = InformationSightAbility.isBarrier(e);
         String label = e.getName().getString();
         if (e instanceof LivingEntity l && l != player) {
            boolean hiddenByOther = HermitHigh.HIDDEN.containsKey(l.getUUID()) && !player.getUUID().equals(HermitHigh.HIDDEN.get(l.getUUID()));
            if (hiddenByOther) {
               continue;
            }

            show |= InformationSightAbility.concealed(l);
            if (show && BeyonderData.isBeyonder(l)) {
               label = label + " · " + BeyonderData.getPathway(l) + " " + BeyonderData.getSequence(l);
            }
         }

         if (show) {
            PacketHandler.sendToPlayer(player, new HermitHighPacket((byte)4, e.getId(), 50, 3.0F, 0.0, 0.0, 0.0, label));
         }
      }
   }

   @SubscribeEvent
   public static void onTarget(LivingChangeTargetEvent event) {
      if (event.getEntity() instanceof SevenLightEntity && event.getNewAboutToBeSetTarget() != null && HermitUtil.atLeast(event.getNewAboutToBeSetTarget(), 1)) {
         event.setNewAboutToBeSetTarget(null);
      }
   }
}
