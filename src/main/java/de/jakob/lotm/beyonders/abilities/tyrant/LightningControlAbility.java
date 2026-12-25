package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class LightningControlAbility extends SelectableAbility {
   private static final int COLOR = 1157341;
   private static final int BRANCH = 0;
   private static final int CAGE = 1;
   private static final float[] BRANCH_COST = new float[]{5000.0F, 2000.0F, 1200.0F, 900.0F};
   private static final int BRANCH_COOLDOWN = 100;
   private static final double BRANCH_RANGE = 24.0;
   private static final double BRANCH_CONE = 0.7;
   private static final int BRANCH_STUN = 120;
   private static final float BRANCH_FACTOR = 1.2F;
   private static final float[] CAGE_COST = new float[]{6000.0F, 3000.0F, 2000.0F};
   private static final int CAGE_TICKS = 200;
   private static final int CAGE_COOLDOWN = 300;
   private static final int CAGE_RANGE = 32;

   public LightningControlAbility(String id) {
      super(id, 5.0F, "purification");
      this.optimalDistance = 12.0F;
      this.hasDynamicSpirituality = true;
      this.dynamicSpirituality = new LinkedList<>(List.of(4000.0F, 1330.0F, 670.0F, 330.0F));
      this.baseDamage = 31.2F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 3));
   }

   @Override
   public float getSpiritualityCost() {
      return 330.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.lightning_manipulation.lightning_branch", "ability.lotmcraft.lightning_manipulation.lightning_cage"};
   }

   @Override
   public String[] getSequenceDependantAbilityNames(int sequence) {
      return sequence <= 2 ? (String[])this.getAllAbilityNames().clone() : Arrays.copyOf(this.getAllAbilityNames(), 1);
   }

   private static float cost(float[] costs, int sequence) {
      return costs[Math.max(0, Math.min(sequence, costs.length - 1))];
   }

   @Override
   public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
      if (!(entity instanceof Player)) {
         return super.getInflatedSpiritualityCost(entity, level, seq);
      } else {
         return this.getCastSubAbilityIndex(entity) == 1 ? cost(CAGE_COST, seq) : cost(BRANCH_COST, seq);
      }
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
      if (level instanceof ServerLevel serverLevel) {
         switch (abilityIndex) {
            case 0:
               this.lightningBranch(serverLevel, entity);
               break;
            case 1:
               this.lightningCage(serverLevel, entity);
         }
      }
   }

   private void setCooldown(LivingEntity entity, int ticks) {
      ((AbilityCooldownComponent)entity.getData(ModAttachments.COOLDOWN_COMPONENT)).setCooldown(this.getId(), ticks);
      AbilityCooldownComponent.syncToClient(entity);
   }

   private void lightningBranch(ServerLevel level, LivingEntity entity) {
      Vec3 eye = entity.getEyePosition();
      Vec3 look = entity.getLookAngle().normalize();
      Vec3 origin = eye.add(look.scale(1.2)).add(0.0, -0.2, 0.0);
      float damage = this.baseDamage * 1.2F;
      this.setCooldown(entity, 100);
      Vec3 end = origin.add(look.scale(24.0));
      EffectManager.playEffect(
         81,
         origin.x,
         origin.y,
         origin.z,
         level,
         entity,
         false,
         EffectParams.directionWithParams(null, origin.x, origin.y, origin.z, end.x, end.y, end.z, this.random.nextFloat() * 1000.0F, 0.0F)
      );
      level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.LIGHTNING_BOLT_IMPACT, entity.getSoundSource(), 2.5F, 1.2F);
      level.playSound(null, origin.x, origin.y, origin.z, (SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), entity.getSoundSource(), 1.5F, 1.4F);

      for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, eye, 24.0)) {
         if (AbilityUtil.mayDamage(entity, target)) {
            Vec3 to = target.position().add(0.0, target.getBbHeight() / 2.0F, 0.0).subtract(eye);
            if (!(to.lengthSqr() < 1.0E-4) && !(to.normalize().dot(look) <= 0.7)) {
               Vec3 hitAt = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
               EffectManager.playEffect(
                  81,
                  origin.x,
                  origin.y,
                  origin.z,
                  level,
                  entity,
                  false,
                  EffectParams.directionWithParams(
                     null, origin.x, origin.y, origin.z, hitAt.x, hitAt.y, hitAt.z, this.random.nextFloat() * 1000.0F, 1.0F, target.getBbHeight()
                  )
               );
               LightningAbility.smite(level, entity, target, damage);
               LightningAbility.stun(target, 120);
            }
         }
      }
   }

   private void lightningCage(ServerLevel level, LivingEntity entity) {
      LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 2.0F);
      if (target == null) {
         AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.lightning_manipulation.no_target").withColor(1157341));
      } else {
         this.setCooldown(entity, 300);
         int halfWidth = (int)Math.ceil(target.getBbWidth() / 2.0F) + 1;
         int height = (int)Math.ceil(target.getBbHeight()) + 1;
         BlockPos base = target.blockPosition();
         List<BlockPos> placed = new ArrayList<>();

         for (int dx = -halfWidth; dx <= halfWidth; dx++) {
            for (int dy = -1; dy <= height; dy++) {
               for (int dz = -halfWidth; dz <= halfWidth; dz++) {
                  boolean shell = Math.abs(dx) == halfWidth || Math.abs(dz) == halfWidth || dy == -1 || dy == height;
                  if (shell) {
                     BlockPos pos = base.offset(dx, dy, dz);
                     if (level.getBlockState(pos).canBeReplaced()) {
                        level.setBlockAndUpdate(pos, Blocks.BARRIER.defaultBlockState());
                        placed.add(pos);
                     }
                  }
               }
            }
         }

         target.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
         LightningAbility.stun(target, 20);
         LightningAbility.pillar(level, target.position());
         level.playSound(null, base, SoundEvents.LIGHTNING_BOLT_THUNDER, entity.getSoundSource(), 3.0F, 1.3F);
         EffectManager.playEffect(
            88, base.getX() + 0.5, base.getY() - 0.5, base.getZ() + 0.5, level, EffectParams.of(200, halfWidth, height + 1, this.random.nextFloat() * 1000.0F)
         );
         ServerScheduler.scheduleForDuration(
            0, 20, 200, () -> level.playSound(null, base, (SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), entity.getSoundSource(), 0.6F, 1.8F), () -> {
               for (BlockPos posx : placed) {
                  if (level.getBlockState(posx).is(Blocks.BARRIER)) {
                     level.setBlockAndUpdate(posx, Blocks.AIR.defaultBlockState());
                  }
               }
            }, level
         );
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      if (!NPCAI.attack(entity, NPCAI.castRange(entity))) {
         return -1;
      } else {
         int pick = this.npcPick(entity, new int[]{0, 1});
         return pick >= 0 ? pick : 0;
      }
   }
}
