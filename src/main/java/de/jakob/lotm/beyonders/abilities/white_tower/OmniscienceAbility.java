package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import de.jakob.lotm.network.packets.toClient.OpenPlayerDivinationScreenPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PlayerInfo;
import de.jakob.lotm.util.data.PlayerSelectionWorkType;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class OmniscienceAbility extends Ability {
   public static final String ID = "omniscience_ability";
   public static final int REMEMBERED = 3;
   private static final Map<UUID, Deque<String>> RECENT = new HashMap<>();

   public OmniscienceAbility(String id) {
      super(id, 30.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 1000.0F;
   }

   public static boolean blocked(LivingEntity target) {
      if (!BeyonderData.isBeyonder(target)) {
         return false;
      } else {
         int sequence = BeyonderData.getSequence(target);
         return sequence == 0 && ConcealmentAbility.shrouded(target) || "fool".equals(BeyonderData.getPathway(target)) && sequence <= 1;
      }
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel) || !(entity instanceof ServerPlayer player)) {
         return;
      }

      List<PlayerInfo> players = new ArrayList<>();
      for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
         if (other == player) continue;
         players.add(new PlayerInfo(other.getUUID(), other.getGameProfile().getName()));
      }

      if (players.isEmpty()) {
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.omniscience.none").withStyle(ChatFormatting.GRAY));
         return;
      }

      PendingSelectionRequests.arm(player, "omniscience", 2400, players.stream().map(info -> info.uuid().toString()).toList());
      PacketHandler.sendToPlayer(player, new OpenPlayerDivinationScreenPacket(players, PlayerSelectionWorkType.OMNISCIENCE));
   }

   public static void reveal(ServerPlayer player, UUID targetId) {
      if (WhiteTowerUtil.isWhiteTower(player, 1)) {
         ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
         if (target != null) {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 0.8F, 0.6F);
            WhiteTowerFx.on(player, 105, 70);
            player.sendSystemMessage(Component.translatable("ability.lotmcraft.omniscience.header", new Object[]{target.getDisplayName()}).withColor(9219583));
            if (blocked(target)) {
               player.sendSystemMessage(Component.translatable("ability.lotmcraft.omniscience.blocked").withStyle(ChatFormatting.DARK_GRAY));
            } else {
               Vec3 pos = target.position();
               player.sendSystemMessage(
                  Component.translatable(
                        "ability.lotmcraft.omniscience.location",
                        new Object[]{Math.round(pos.x), Math.round(pos.y), Math.round(pos.z), target.level().dimension().location().toString()}
                     )
                     .withStyle(ChatFormatting.GRAY)
               );
               player.sendSystemMessage(
                  Component.translatable(
                        "ability.lotmcraft.omniscience.state",
                        new Object[]{
                           String.format(Locale.ROOT, "%.1f", target.getHealth()),
                           String.format(Locale.ROOT, "%.1f", target.getMaxHealth()),
                           target.getActiveEffects().size(),
                           BeyonderData.isBeyonder(target)
                              ? WhiteTowerUtil.pathwayName(BeyonderData.getPathway(target))
                              : Component.translatable("gui.lotmcraft.deduction.mundane"),
                           BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : "-"
                        }
                     )
                     .withStyle(ChatFormatting.GRAY)
               );
               MutableComponent recent = Component.empty();
               Deque<String> casts = RECENT.getOrDefault(target.getUUID(), new ArrayDeque<>());
               int i = 0;

               for (String id : casts) {
                  if (i++ > 0) {
                     recent.append(", ");
                  }

                  recent.append(Component.translatable("lotmcraft." + id));
               }

               player.sendSystemMessage(
                  Component.translatable("ability.lotmcraft.omniscience.recent", new Object[]{casts.isEmpty() ? Component.literal("-") : recent})
                     .withStyle(ChatFormatting.GRAY)
               );
               player.sendSystemMessage(
                  Component.translatable("ability.lotmcraft.omniscience.prophecy", new Object[]{prophecy(target)})
                     .withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC})
               );
            }
         }
      }
   }

   private static Component prophecy(ServerPlayer target) {
      if (target.getHealth() < target.getMaxHealth() * 0.3F) {
         return Component.translatable("ability.lotmcraft.omniscience.prophecy.flee");
      } else if (target.getLastHurtMob() != null && target.tickCount - target.getLastHurtMobTimestamp() < 200) {
         return Component.translatable("ability.lotmcraft.omniscience.prophecy.fight");
      } else {
         Vec3 motion = target.getDeltaMovement();
         if (motion.horizontalDistance() < 0.05) {
            return Component.translatable("ability.lotmcraft.omniscience.prophecy.stay");
         } else {
            String[] directions = new String[]{"south", "west", "north", "east"};
            int index = Math.floorMod(Math.round((float)(Math.toDegrees(Math.atan2(-motion.x, motion.z)) / 90.0)), 4);
            return Component.translatable(
               "ability.lotmcraft.omniscience.prophecy.travel",
               new Object[]{Component.translatable("ability.lotmcraft.omniscience.direction." + directions[index])}
            );
         }
      }
   }

   @SubscribeEvent
   public static void onAbilityUsed(AbilityUsedEvent event) {
      if (event.getEntity() != null && event.getAbility() != null) {
         Deque<String> casts = RECENT.computeIfAbsent(event.getEntity().getUUID(), uuid -> new ArrayDeque<>());
         casts.addFirst(event.getAbility().getId());

         while (casts.size() > 3) {
            casts.removeLast();
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      RECENT.clear();
   }
}
