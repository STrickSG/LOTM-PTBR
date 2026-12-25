package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class StabilizationArtAbility extends Ability {
   public static final String ID = "stabilization_art_ability";
   public static final String KEY = "lotmcraft_stabilized_until";
   public static final int DURATION = 6000;
   public static final int RANGE = 16;
   public static final float FACTOR = 0.75F;

   public StabilizationArtAbility(String id) {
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
      return new HashMap<>(Map.of("white_tower", 5));
   }

   @Override
   protected float getSpiritualityCost() {
      return 80.0F;
   }

   public static float factor(LivingEntity entity) {
      return entity != null && entity.getPersistentData().getLong("lotmcraft_stabilized_until") > entity.level().getGameTime() ? 0.75F : 1.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         LivingEntity target = AbilityUtil.getTargetEntity(entity, 16, 1.5F);
         if (target == null || !AllyUtil.areAllies(entity, target)) {
            target = entity;
         }

         target.getPersistentData().putLong("lotmcraft_stabilized_until", serverLevel.getGameTime() + 6000L);
         WhiteTowerFx.on(target, 94, 44);
         serverLevel.playSound(null, target.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, 1.4F);
         if (entity instanceof ServerPlayer player) {
            AbilityUtil.sendActionBar(
               player, Component.translatable("ability.lotmcraft.stabilization_art.applied", new Object[]{target.getDisplayName(), 5}).withColor(9219583)
            );
         }

         if (target != entity && target instanceof ServerPlayer receiver) {
            AbilityUtil.sendActionBar(
               receiver, Component.translatable("ability.lotmcraft.stabilization_art.received", new Object[]{entity.getDisplayName(), 5}).withColor(9219583)
            );
         }
      }
   }
}
