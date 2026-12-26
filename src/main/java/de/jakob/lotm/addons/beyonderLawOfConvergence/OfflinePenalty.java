package de.jakob.lotm.addons.beyonderLawOfConvergence;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.Config;
import de.jakob.lotm.util.playerMap.StoredData;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.component.DataComponents;
import de.jakob.lotm.util.LotmText;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class OfflinePenalty {
   private static final long DAY = 86400000L;

   private OfflinePenalty() {
   }

   static void onLogout(ServerPlayer player) {
      CharacteristicTracker tracker = CharacteristicTracker.get(player.server);
      tracker.loggedOut.put(player.getUUID(), System.currentTimeMillis());
      tracker.loggedOutSequence.put(player.getUUID(), BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player, false, true) : 9);
      tracker.setDirty();
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         CharacteristicTracker var6 = CharacteristicTracker.get(player.server);
         UUID id = player.getUUID();
         var6.loggedOut.remove(id);
         var6.loggedOutSequence.remove(id);
         Integer steps = var6.penaltySteps.remove(id);
         boolean stripped = strip(var6, player.getInventory()) | strip(var6, player.getEnderChestInventory());
         var6.setDirty();
         if (steps != null && steps > 0 || stripped) {
            player.sendSystemMessage(Component.translatable("lotmcraft.offline_penalty").withColor(16733525));
         }
      }
   }

   private static boolean strip(CharacteristicTracker tracker, Container container) {
      if (tracker.confiscated.isEmpty()) {
         return false;
      } else {
         boolean any = false;

         for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            UUID tracked = (UUID)stack.get(ModDataComponents.TRACKED_ID);
            if (tracked != null && tracker.confiscated.remove(tracked)) {
               container.setItem(i, ItemStack.EMPTY);
               any = true;
            } else {
               any |= stripNested(tracker, stack);
            }
         }

         return any;
      }
   }

   private static boolean stripNested(CharacteristicTracker tracker, ItemStack stack) {
      boolean[] any = new boolean[]{false};
      ItemContainerContents contents = (ItemContainerContents)stack.get(DataComponents.CONTAINER);
      if (contents != null) {
         List<ItemStack> items = contents.stream().map(innerx -> taken(tracker, innerx, any) ? ItemStack.EMPTY : innerx).toList();
         if (any[0]) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
         }
      }

      BundleContents bundle = (BundleContents)stack.get(DataComponents.BUNDLE_CONTENTS);
      if (bundle != null) {
         boolean[] bundled = new boolean[]{false};
         List<ItemStack> items = new ArrayList<>();

         for (ItemStack inner : bundle.itemsCopy()) {
            if (!taken(tracker, inner, bundled)) {
               items.add(inner);
            }
         }

         if (bundled[0]) {
            stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(items));
            any[0] = true;
         }
      }

      return any[0];
   }

   private static boolean taken(CharacteristicTracker tracker, ItemStack stack, boolean[] any) {
      UUID tracked = (UUID)stack.get(ModDataComponents.TRACKED_ID);
      if (tracked != null && tracker.confiscated.remove(tracked)) {
         any[0] = true;
         return true;
      } else {
         return false;
      }
   }

   public static List<String> describe(MinecraftServer server, UUID id) {
      CharacteristicTracker tracker = CharacteristicTracker.get(server);
      List<String> lines = new ArrayList<>();
      Long logout = tracker.loggedOut.get(id);
      if (logout == null) {
         lines.add(server.getPlayerList().getPlayer(id) != null ? LotmText.k("lotmcraft.msg.offline_penalty.no_logout_record_online", "No logout record (player is online).") : LotmText.k("lotmcraft.msg.offline_penalty.no_logout_record", "No logout record."));
      } else {
         long offline = System.currentTimeMillis() - logout;
         int sequence = tracker.loggedOutSequence.getOrDefault(id, 9);
         lines.add(LotmText.k("lotmcraft.msg.offline_penalty.offline_for", "Offline for: %s d %s h %s min", offline / 86400000L, offline % 86400000L / 3600000L, offline % 3600000L / 60000L));
         lines.add(LotmText.k("lotmcraft.msg.offline_penalty.sequence_at_logout", "Sequence at logout: %s, allowed days: %s", sequence, Config.offlinePenaltyDays(sequence)));
      }

      lines.add(LotmText.k("lotmcraft.msg.offline_penalty.penalty_steps_applied", "Penalty steps applied: %s", tracker.penaltySteps.getOrDefault(id, 0)));
      int artifacts = 0;

      for (CharacteristicTracker.Entry entry : tracker.entries.values()) {
         if (entry.kind == CharacteristicTracker.Kind.ARTIFACT && entry.state == CharacteristicTracker.State.PLAYER && id.equals(entry.holder)) {
            artifacts++;
         }
      }

      lines.add(LotmText.k("lotmcraft.msg.offline_penalty.held_artifacts", "Held artifacts: %s, confiscated on server: %s", artifacts, tracker.confiscated.size()));
      lines.add(LotmText.k("lotmcraft.msg.offline_penalty.enabled_dedicated_server", "Enabled: %s, dedicated server: %s", Config.OFFLINE_PENALTY_ENABLED.get(), server.isDedicatedServer()));
      return lines;
   }

   public static void setOffline(MinecraftServer server, UUID id, double days) {
      CharacteristicTracker tracker = CharacteristicTracker.get(server);
      tracker.loggedOut.put(id, System.currentTimeMillis() - (long)(days * 8.64E7));
      if (!tracker.loggedOutSequence.containsKey(id)) {
         Optional<StoredData> stored = BeyonderData.playerMap == null ? Optional.empty() : BeyonderData.playerMap.get(id);
         tracker.loggedOutSequence.put(id, stored.isPresent() && !stored.get().pathway().equals("none") ? stored.get().sequence() : 9);
      }

      tracker.setDirty();
   }

   public static void clear(MinecraftServer server, UUID id) {
      CharacteristicTracker tracker = CharacteristicTracker.get(server);
      tracker.loggedOut.remove(id);
      tracker.loggedOutSequence.remove(id);
      tracker.penaltySteps.remove(id);
      tracker.setDirty();
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 1200 == 0 && server.isDedicatedServer() && (Boolean)Config.OFFLINE_PENALTY_ENABLED.get() && BeyonderData.playerMap != null) {
         evaluate(server);
      }
   }

   public static void evaluate(MinecraftServer server) {
      if (BeyonderData.playerMap != null) {
         CharacteristicTracker tracker = CharacteristicTracker.get(server);
         long now = System.currentTimeMillis();

         for (Entry<UUID, Long> e : new ArrayList<>(tracker.loggedOut.entrySet())) {
            UUID id = e.getKey();
            if (server.getPlayerList().getPlayer(id) == null) {
               long days = (now - e.getValue()) / 86400000L;
               int limit = Config.offlinePenaltyDays(tracker.loggedOutSequence.getOrDefault(id, 9));
               if (days >= limit) {
                  int steps = (int)(days - limit + 1L);
                  int applied = tracker.penaltySteps.getOrDefault(id, 0);
                  if (steps > applied) {
                     List<UUID> artifacts = new ArrayList<>();

                     for (Entry<UUID, CharacteristicTracker.Entry> t : tracker.entries.entrySet()) {
                        CharacteristicTracker.Entry entry = t.getValue();
                        if (entry.kind == CharacteristicTracker.Kind.ARTIFACT && entry.state == CharacteristicTracker.State.PLAYER && id.equals(entry.holder)) {
                           artifacts.add(t.getKey());
                        }
                     }

                     Optional<StoredData> stored = BeyonderData.playerMap.get(id);
                     boolean beyonder = stored.isPresent() && !stored.get().pathway().equals("none") && stored.get().sequence() <= 9;
                     boolean high = beyonder && stored.get().sequence() <= 4;
                     if (applied != 0 || !artifacts.isEmpty() || high) {
                        for (UUID artifact : artifacts) {
                           tracker.confiscated.add(artifact);
                           tracker.remove(artifact);
                        }

                        if (beyonder) {
                           StoredData data = stored.get();
                           int sequence = data.sequence() + steps - applied;
                           if (sequence > 9) {
                              BeyonderData.playerMap
                                 .put(
                                    id,
                                    StoredData.builder
                                       .copyFrom(data)
                                       .pathway("none")
                                       .sequence(LOTMCraft.NON_BEYONDER_SEQ)
                                       .clearCharStack()
                                       .nonAdjPathway("none")
                                       .nonAdjStacks(new int[10])
                                       .modified(true)
                                       .build()
                                 );
                           } else if (sequence != data.sequence()) {
                              BeyonderData.playerMap.put(id, StoredData.builder.copyFrom(data).sequence(sequence).modified(true).build());
                           }
                        }

                        tracker.penaltySteps.put(id, steps);
                        tracker.setDirty();
                     }
                  }
               }
            }
         }
      }
   }
}
