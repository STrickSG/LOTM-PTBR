package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.Ability;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class SelfSealAbility extends Ability {
   public static final String ID = "self_seal_ability";
   public static final String KEY = "lotmcraft_self_sealed_until";
   public static final int DURATION = 8400;
   public static final float COST = 0.5F;

   public SelfSealAbility(String id) {
      super(id, 60.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   public static boolean sealed(LivingEntity entity) {
      return entity != null && entity.getPersistentData().getLong("lotmcraft_self_sealed_until") > entity.level().getGameTime();
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         float cost = BeyonderData.getMaxSpirituality(player) * 0.5F;
         if (!player.hasInfiniteMaterials()) {
            if (BeyonderData.getSpirituality(player) < cost) {
               AbilityUtil.sendActionBar(
                  player, Component.translatable("ability.lotmcraft.self_seal.no_spirituality", new Object[]{Math.round(cost)}).withStyle(ChatFormatting.GRAY)
               );
               return;
            }

            BeyonderData.reduceSpirituality(player, cost);
         }

         player.getPersistentData().putLong("lotmcraft_self_sealed_until", serverLevel.getGameTime() + 8400L);
         WhiteTowerFx.on(player, 97, 48);
         serverLevel.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.6F);
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.self_seal.sealed", new Object[]{7}).withColor(9219583));
      }
   }
}
