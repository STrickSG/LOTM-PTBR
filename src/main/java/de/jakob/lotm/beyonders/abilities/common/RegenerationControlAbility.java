package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class RegenerationControlAbility extends ToggleAbility {
   public static final String ID = "regeneration_control_ability";

   public RegenerationControlAbility(String id) {
      super(id);
      this.hasOptimalDistance = false;
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.cannotBeStolen = true;
      this.doesNotIncreaseDigestion = true;
   }

   public static boolean suppressed(LivingEntity entity) {
      return LOTMCraft.abilityHandler.getById("regeneration_control_ability") instanceof RegenerationControlAbility ability
         && ability.isActiveForEntity(entity);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      Map<String, Integer> requirements = new HashMap<>();

      for (String pathway : BeyonderData.implementedPathways) {
         requirements.put(pathway, 4);
      }

      return requirements;
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!level.isClientSide()) {
         MobEffectInstance regen = entity.getEffect(MobEffects.REGENERATION);
         if (regen != null && !regen.isVisible() && !regen.showIcon()) {
            entity.removeEffect(MobEffects.REGENERATION);
         }

         if (entity instanceof ServerPlayer player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.regeneration_control.off"));
         }
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (level.isClientSide()) {
         return;
      }
      if (entity instanceof ServerPlayer player) {
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.regeneration_control.on"));
      }
   }
}
