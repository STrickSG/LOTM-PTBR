package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtZones;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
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

public class BodyOfHeartAndMindAbility extends Ability {
   public static final String ID = "body_of_heart_and_mind_ability";
   public static final int RANGE = 32;
   public static final int DURATION = 300;
   public static final int STRONG_DURATION = 100;
   public static final float FAILURE = 0.3F;
   public static final float SANITY = 0.05F;

   public BodyOfHeartAndMindAbility(String id) {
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
      return new HashMap<>(Map.of("white_tower", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 600.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F);
         if (target == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.deduction.no_target").withStyle(ChatFormatting.GRAY));
         } else {
            boolean strong = BeyonderData.isBeyonder(target) && BeyonderData.getSequence(target) <= 1;
            int ticks = strong ? 100 : 300;
            ArtZones.daze(target, 0.3F, ticks);
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ticks + 40, 0), player);
            ((SanityComponent)target.getData(ModAttachments.SANITY_COMPONENT))
               .decreaseSanityWithSequenceDifference(0.05F, target, BeyonderData.getSequence(player), BeyonderData.getSequence(target));
            WhiteTowerFx.on(target, 104, ticks);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.6F, 1.5F);
            AbilityUtil.sendActionBar(
               player,
               Component.translatable("ability.lotmcraft.body_of_heart_and_mind.cast", new Object[]{target.getDisplayName(), ticks / 20}).withColor(9219583)
            );
            if (target instanceof ServerPlayer victim) {
               AbilityUtil.sendActionBar(
                  victim, Component.translatable("ability.lotmcraft.body_of_heart_and_mind.victim").withStyle(ChatFormatting.DARK_PURPLE)
               );
            }
         }
      }
   }
}
