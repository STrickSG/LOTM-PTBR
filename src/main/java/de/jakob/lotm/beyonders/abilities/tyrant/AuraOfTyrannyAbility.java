package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class AuraOfTyrannyAbility extends ToggleAbility {
   private static final double RADIUS = 32.0;
   private static final int SEAL_TICKS = 20;
   private static final int WEAKER_COOLDOWN = 100;
   private static final int EQUAL_COOLDOWN = 40;
   private static final Map<UUID, LivingEntity> AURAS = new ConcurrentHashMap<>();
   private static final Map<UUID, UUID> FX = new ConcurrentHashMap<>();

   public AuraOfTyrannyAbility(String id) {
      super(id);
      this.tickRate = 10;
      this.canBeShared = false;
      this.interactionRadius = 32.0;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 40.0F;
   }

   private static int sequence(LivingEntity entity) {
      return BeyonderData.isBeyonder(entity) ? BeyonderData.getSequence(entity) : 10;
   }

   public static int extraCooldown(LivingEntity user) {
      int extra = 0;

      for (LivingEntity owner : AURAS.values()) {
         if (owner != user && owner.level() == user.level() && owner.isAlive() && !(owner.distanceToSqr(user) > 1024.0) && !AllyUtil.areAllies(owner, user)) {
            int difference = sequence(user) - sequence(owner);
            int ticks = difference == 1 ? 100 : (difference == 0 ? 40 : 0);
            extra = Math.max(extra, FearResistanceAbility.duration(user, ticks));
         }
      }

      return extra;
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         AURAS.put(entity.getUUID(), entity);
         UUID old = FX.put(entity.getUUID(), EffectManager.playMovableEffect(80, serverLevel, entity, EffectParams.ofParams(32.0F)));
         if (old != null) {
            EffectManager.cancelEffect(old, serverLevel);
         }

         serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 2.0F, 0.5F);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         AURAS.put(entity.getUUID(), entity);
         int casterSequence = sequence(entity);

         for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 32.0)) {
            if (!AllyUtil.areAllies(entity, target)) {
               if (sequence(target) > 2) {
                  int ticks = FearResistanceAbility.duration(target, 20);
                  target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 100, false, false, false));
                  target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
                  target.hurtMarked = true;
               }

               if (BeyonderData.isBeyonder(target) && sequence(target) - casterSequence >= 2) {
                  AbilityUtil.sealAllTargetAbilities(entity, target, "aura_of_tyranny", FearResistanceAbility.duration(target, 20));
               }
            }
         }
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      AURAS.remove(entity.getUUID());
      UUID fx = FX.remove(entity.getUUID());
      if (fx != null && level instanceof ServerLevel serverLevel) {
         EffectManager.cancelEffect(fx, serverLevel);
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return NPCAI.attack(entity, 32.0) && NPCAI.worthy(entity);
   }
}
