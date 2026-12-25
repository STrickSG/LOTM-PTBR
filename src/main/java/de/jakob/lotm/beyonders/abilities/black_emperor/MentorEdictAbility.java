package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.AbilityWheelComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionRules;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.RuleContest;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.util.helper.AbilityId;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class MentorEdictAbility extends Ability {
   private static final double RANGE = 20.0;
   private static final int BUFF_TICKS = 400;
   private static final int PUNISH_TICKS = 200;

   public MentorEdictAbility(String id) {
      super(id, 18.0F, "edict");
      this.hasOptimalDistance = true;
      this.optimalDistance = 10.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 5);
   }

   @Override
   protected float getSpiritualityCost() {
      return 900.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
         return;
      }
      LivingEntity target = AbilityUtil.getTargetEntity(player, 20, 3.0F, false, true);
      if (target == null) {
         AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.mentor_edict.no_one_to_instruct").withColor(16733525));
         AbilityUtil.refund(player, this, true, false);
         return;
      }
      if (target == player || AllyUtil.areAllies(player, target)) {
         this.guide(serverLevel, player, target);
      } else {
         this.correct(serverLevel, player, target);
      }
   }

   private void guide(ServerLevel level, ServerPlayer player, LivingEntity target) {
      DefinitionRules.defineRegen(target, 2.0F, 400);
      shortenCooldowns(target, 0.7F);
      target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1, false, true, true));
      target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 0, false, true, true));
      FxHandler.playAtFeet(level, "mentor_guide", target);
      level.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.3F);
      if (target instanceof ServerPlayer student) {
         student.sendSystemMessage(Component.translatable("lotm.black_emperor.mentor_edict.the_emperor_s_edict_guides").withStyle(ChatFormatting.GOLD));
      }

      AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.mentor_edict.your_edict_guides_them").withColor(16767370));
   }

   private void correct(ServerLevel level, ServerPlayer player, LivingEntity target) {
      if (!RuleContest.overcomes(player, RuleContest.sequenceOf(target))) {
         AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.mentor_edict.their_standing_does_not_accept").withColor(16733525));
         AbilityUtil.refund(player, this, true, false);
         return;
      }
      strainCooldowns(target, 1.6F);
      randomizeSelectedMode(target);
      target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1, false, true, true));
      FxHandler.playAtFeet(level, "mentor_correct", target);
      level.playSound(null, target.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6F, 1.4F);
      if (target instanceof ServerPlayer fool) {
         fool.sendSystemMessage(Component.translatable("lotm.black_emperor.mentor_edict.an_edict_corrects_you_your").withStyle(ChatFormatting.DARK_PURPLE));
      }

      AbilityUtil.sendActionBar(player, Component.translatable("lotm.black_emperor.mentor_edict.your_edict_corrects_them").withColor(11163135));
   }

   private static void strainCooldowns(LivingEntity target, float factor) {
      if (!(target instanceof ServerPlayer player) || factor <= 1.0F) {
         return;
      }
      AbilityCooldownComponent component = (AbilityCooldownComponent)player.getData(ModAttachments.COOLDOWN_COMPONENT);
      Map<String, Integer> current = component.getCooldowns();
      if (current.isEmpty()) {
         return;
      }
      Map<String, Integer> strained = new HashMap<>();

      for (Entry<String, Integer> entry : current.entrySet()) {
         strained.put(entry.getKey(), Math.max(1, Math.round(entry.getValue().intValue() * factor)));
      }

      component.setCooldowns(strained);
      AbilityCooldownComponent.syncToClient(player);
   }

   private static void randomizeSelectedMode(LivingEntity target) {
      if (!(target instanceof ServerPlayer player)) {
         return;
      }
      AbilityWheelComponent wheel = (AbilityWheelComponent)player.getData(ModAttachments.ABILITY_WHEEL_COMPONENT);
      int selected = wheel.getSelectedAbility();
      if (selected < 0 || selected >= wheel.getAbilities().size()) {
         return;
      }
      Ability ability = AbilityId.parse(wheel.getAbilities().get(selected)).resolve();
      if (!(ability instanceof SelectableAbility selectable)) {
         return;
      }
      int modes = selectable.getSequenceDependantAbilityNames(selectable.listSequence(player)).length;
      if (modes < 2) {
         return;
      }
      selectable.setSelectedAbility(player, player.getRandom().nextInt(modes));
   }

   private static void shortenCooldowns(LivingEntity target, float factor) {
      if (!(target instanceof ServerPlayer player)) {
         return;
      }
      AbilityCooldownComponent component = (AbilityCooldownComponent)player.getData(ModAttachments.COOLDOWN_COMPONENT);
      Map<String, Integer> current = new HashMap<>(component.getCooldowns());
      if (current.isEmpty()) {
         return;
      }
      current.replaceAll((id, ticks) -> Math.max(0, Math.round(ticks.intValue() * factor)));
      current.entrySet().removeIf(entry -> entry.getValue() <= 0);
      component.setCooldowns(current);
      AbilityCooldownComponent.syncToClient(player);
   }
}
