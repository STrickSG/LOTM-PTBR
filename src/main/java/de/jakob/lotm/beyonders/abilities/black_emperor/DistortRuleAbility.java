package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.RuleContest;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber
public class DistortRuleAbility extends Ability {
   private static final double RANGE = 20.0;
   private static final String UNTIL = "DISTORTED_RULE_UNTIL";
   private static final String CHARGES = "DISTORTED_RULE_CHARGES";
   private static final String PLAYER_TAG = "DISTORTED_RULE_CASTER";

   public DistortRuleAbility(String id) {
      super(id, 0.0F);
      this.hasDynamicCooldown = true;
      this.hasDynamicSpirituality = true;
      this.canBeImitated = false;
      this.dynamicSpirituality = new LinkedList<>(List.of(700.0F, 900.0F, 1200.0F, 1200.0F, 1200.0F, 1200.0F, 1200.0F));
      this.dynamicCooldown = new LinkedList<>(List.of(8, 10, 12, 12, 12, 12, 12));
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 2);
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         LivingEntity target = AbilityUtil.getTargetEntity(player, 20, 3.0F);
         if (target == null || target == player || !AbilityUtil.mayTarget(player, target)) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.distort_rule.no_rule_to_distort").withColor(16733525));
            AbilityUtil.refund(player, this, true, false);
         } else if (isDistorted(target)) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.distort_rule.their_rule_is_already_distorted").withColor(16733525));
            AbilityUtil.refund(player, this, true, false);
         } else if (!RuleContest.overcomes(player, RuleContest.sequenceOf(target))) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.distort_rule.their_rule_holds_against_you").withColor(16733525));
            AbilityUtil.refund(player, this, true, false);
         } else {
            int sequence = BeyonderData.getSequence(player);
            int ticks = 20 * (20 + Math.max(0, 2 - sequence) * 10);
            int charges = 3 + Math.max(0, 2 - sequence);
            target.getPersistentData().putLong("DISTORTED_RULE_UNTIL", serverLevel.getGameTime() + ticks);
            target.getPersistentData().putInt("DISTORTED_RULE_CHARGES", charges);
            target.getPersistentData().putString("DISTORTED_RULE_CASTER", player.getUUID().toString());
            FxHandler.playAtFeet(serverLevel, "distort_rule", target);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
            if (target instanceof ServerPlayer) {
               target.sendSystemMessage(
                  Component.translatable("lotm.black_emperor.distort_rule.the_rule_behind_your_authorities").withStyle(ChatFormatting.DARK_PURPLE)
               );
            }

            AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.distort_rule.their_authority_s_rule_is").withColor(11163135));
         }
      }
   }

   private static boolean isDistorted(LivingEntity entity) {
      return entity.getPersistentData().getInt("DISTORTED_RULE_CHARGES") <= 0
         ? false
         : entity.getPersistentData().getLong("DISTORTED_RULE_UNTIL") > entity.level().getGameTime();
   }

   private static boolean isAuthority(Ability ability) {
      if (ability == null) {
         return false;
      } else {
         String id = ability.getId();
         return id.contains("authority") || id.equals("order_proxy_ability");
      }
   }

   public static boolean abolishDistortion(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         CompoundTag data = entity.getPersistentData();
         boolean active = isDistorted(entity);
         if (data.getInt("DISTORTED_RULE_CHARGES") <= 0 && !data.contains("DISTORTED_RULE_UNTIL")) {
            return false;
         } else {
            data.remove("DISTORTED_RULE_UNTIL");
            data.remove("DISTORTED_RULE_CHARGES");
            data.remove("DISTORTED_RULE_CASTER");
            return active;
         }
      }
   }

   @SubscribeEvent
   public static void onAbilityUse(AbilityUseEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level().isClientSide()) return;
      if (!isDistorted(entity)) return;
      if (!isAuthority(event.getAbility())) return;
      event.setCanceled(true);
      String author = entity.getPersistentData().getString("DISTORTED_RULE_CASTER");
      int charges = entity.getPersistentData().getInt("DISTORTED_RULE_CHARGES") - 1;
      entity.getPersistentData().putInt("DISTORTED_RULE_CHARGES", charges);
      if (charges <= 0) {
         entity.getPersistentData().remove("DISTORTED_RULE_UNTIL");
         entity.getPersistentData().remove("DISTORTED_RULE_CASTER");
      }

      if (entity instanceof ServerPlayer player && BeyonderData.isBeyonder(player)) {
         BeyonderData.reduceSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.06F);
      }

      ServerPlayer player = null;
      if (entity.level() instanceof ServerLevel level && !author.isEmpty()) {
         player = level.getServer().getPlayerList().getPlayer(UUID.fromString(author));
      }

      AuthoritySupport.brokenLaw(entity, player);
      if (entity.level() instanceof ServerLevel level) {
         FxHandler.playOnBody(level, "distort_rule_fail", entity);
      }

      AbilityUtil.sendActionBar(entity, Component.translatable("lotm.black_emperor.distort_rule.the_rule_of_your_authority").withColor(11163135));
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return false;
   }
}
