package de.jakob.lotm.beyonders.abilities.core;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ActiveStatusHandler {
   private static final List<BiConsumer<ServerPlayer, List<ActiveStatusHandler.Entry>>> PROVIDERS = new CopyOnWriteArrayList<>();

   private ActiveStatusHandler() {
   }

   public static void register(BiConsumer<ServerPlayer, List<ActiveStatusHandler.Entry>> provider) {
      PROVIDERS.add(provider);
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
         List<ActiveStatusHandler.Entry> active = new ArrayList<>();

         for (BiConsumer<ServerPlayer, List<ActiveStatusHandler.Entry>> provider : PROVIDERS) {
            provider.accept(player, active);
         }

         if (!active.isEmpty()) {
            PathwayInfos info = BeyonderData.pathwayInfos.get(BeyonderData.getPathway(player));
            int color = info == null ? 14209212 : info.color();
            Component value = Component.translatable("lotmcraft.status.active");

            for (ActiveStatusHandler.Entry entry : active) {
               AbilityUtil.sendStatus(player, "active_" + entry.key(), entry.title(), value, -1.0F, 0, 0, color, 30);
            }
         }
      }
   }

   public record Entry(String key, Component title) {
   }
}
