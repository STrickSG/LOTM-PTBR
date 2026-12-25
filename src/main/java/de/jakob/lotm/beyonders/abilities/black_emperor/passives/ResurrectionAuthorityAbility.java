package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.MausoleumState;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.acting.ActingCapHelper;
import de.jakob.lotm.block.entity.MausoleumAnchorBlockEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.ReviveHelper;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class ResurrectionAuthorityAbility extends PassiveAbility {
   public static final String ID = "resurrection_authority_ability";
   public static final int RECHARGE_TICKS = 36000;
   public static final int MAX_CHARGES = 2;
   private static final int REFORM_TICKS = 400;

   public ResurrectionAuthorityAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 0);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!(entity instanceof ServerPlayer player)) {
         return;
      }
      if (player.tickCount % 100 != 0) {
         return;
      }
      if (!MausoleumState.hasAnchor(player)) {
         return;
      }

      int charges = MausoleumState.charges(player);
      if (charges < 2) {
         ServerLevel anchored = MausoleumState.level(player);
         if (anchored != null) {
            long now = anchored.getGameTime();
            long at = MausoleumState.chargeAt(player);
            if (at == 0L) {
               MausoleumState.setChargeAt(player, now + 36000L);
            } else if (now >= at) {
               MausoleumState.setCharges(player, charges + 1);
               MausoleumState.setChargeAt(player, now + 36000L);
               AuthoritySupport.bar(player, "lotm.black_emperor.resurrection_authority.another_return", charges + 1, 2);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDeath(LivingDeathEvent event) {
      if (event.isCanceled()) {
         return;
      }
      if (!(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      if (!AuthoritySupport.atCrown(player)) {
         return;
      }
      if (!(player.level() instanceof ServerLevel level)) {
         return;
      }
      if (!MausoleumState.hasAnchor(player)) {
         return;
      }
      if (ReviveHelper.isBlocked(player, ReviveHelper.ReviveOptions.create())) {
         return;
      }

      if (MausoleumState.charges(player) <= 0) {
         player.sendSystemMessage(
            Component.translatable("lotm.black_emperor.resurrection_authority.the_mausoleum_has_no_charge").withStyle(ChatFormatting.GRAY)
         );
      } else {
         ServerLevel anchorLevel = MausoleumState.level(player);
         if (anchorLevel != null) {
            BlockPos anchorPos = BlockPos.of(MausoleumState.anchor(player));
            anchorLevel.getChunkAt(anchorPos);
            if (!(anchorLevel.getBlockEntity(anchorPos) instanceof MausoleumAnchorBlockEntity anchor && anchor.isBoundTo(player))) {
               MausoleumState.clear(player, anchorPos);
            } else if (anotherCrown(player)) {
               player.sendSystemMessage(
                  Component.translatable("lotm.black_emperor.resurrection_authority.another_black_emperor_already_stands")
                     .withStyle(ChatFormatting.RED)
               );
            } else {
               MausoleumState.setCharges(player, MausoleumState.charges(player) - 1);
               MausoleumState.setReturning(player, true);
               ServerScheduler.scheduleDelayed(1, () -> {
                  if (!player.isRemoved() && player.isAlive() && MausoleumState.returning(player)) {
                     MausoleumState.setReturning(player, false);
                     MausoleumState.setCharges(player, Math.min(2, MausoleumState.charges(player) + 1));
                  }
               }, level);
               player.sendSystemMessage(
                  Component.translatable("lotm.black_emperor.resurrection_authority.you_die_as_anyone_dies")
                     .withStyle(ChatFormatting.DARK_PURPLE)
               );
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent event) {
      if (event.isEndConquered()) {
         return;
      }
      if (!(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      if (!MausoleumState.returning(player)) {
         return;
      }

      MausoleumState.setReturning(player, false);
      if (MausoleumState.hasAnchor(player)) {
         BlockPos anchorPos = BlockPos.of(MausoleumState.anchor(player));
         ServerLevel level = MausoleumState.level(player);
         if (level != null) {
            level.getChunkAt(anchorPos);
            if (level.getBlockEntity(anchorPos) instanceof MausoleumAnchorBlockEntity anchor && anchor.isBoundTo(player)) {
               player.teleportTo(level, anchorPos.getX() + 0.5, anchorPos.getY() + 1, anchorPos.getZ() + 0.5, player.getYRot(), player.getXRot());
               player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400, 0, false, false, true));
               player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3, false, false, true));
               player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 4, false, false, true));
               AuthoritySupport.bar(player, "lotm.black_emperor.resurrection_authority.the_mausoleum_holds_you_you");
               ServerScheduler.scheduleDelayed(
                  400,
                  () -> {
                     if (player.isAlive() && player.level() == level) {
                        player.setHealth(Math.max(1.0F, player.getMaxHealth() * 0.5F));
                        player.removeEffect(MobEffects.BLINDNESS);
                        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                        BeyonderData.setSpirituality(player, BeyonderData.getMaxSpirituality(player));
                        ((SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT))
                           .setSanityAndSync(ActingCapHelper.getEffectiveCap(player), player);
                        ((CorruptionComponent)player.getData(ModAttachments.CORRUPTION_COMPONENT)).clearTemporary();
                        FxHandler.playAtFeet(level, "emperor_revive", player);
                        AuthoritySupport.bar(player, "lotm.black_emperor.resurrection_authority.you_stand_again_in_the");
                     }
                  },
                  level
               );
            } else {
               MausoleumState.clear(player, anchorPos);
            }
         }
      }
   }

   private static boolean anotherCrown(ServerPlayer self) {
      for (ServerPlayer other : self.server.getPlayerList().getPlayers()) {
         if (other != self && AuthoritySupport.atCrown(other)) {
            return true;
         }
      }

      return false;
   }
}
