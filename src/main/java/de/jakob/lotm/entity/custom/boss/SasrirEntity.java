package de.jakob.lotm.entity.custom.boss;

import de.jakob.lotm.dimension.forsaken_land.isle.court.SasrirEncounter;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.goals.AbilityUseGoal;
import de.jakob.lotm.entity.goals.MultiPathwayAbilityGoal;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SasrirEntity extends BeyonderNPCEntity {
   public static final Map<String, Integer> POWERS = new LinkedHashMap<>();
   private static final double SPEECH_RANGE = 48.0;
   private static final double SIZE = 1.35;
   private static final EntityDataAccessor<Boolean> SEATED = SynchedEntityData.defineId(SasrirEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> CORRUPTED = SynchedEntityData.defineId(SasrirEntity.class, EntityDataSerializers.BOOLEAN);
   private boolean throneBound;
   private boolean awakened;
   private int degenerationTimer;

   public SasrirEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
      super(entityType, level, true, "sasrir", "hanged_man", 2, false, false);
      this.setPersistenceRequired();
      this.setShouldDrop(true);
   }

   public static Builder createAttributes() {
      return BeyonderNPCEntity.createAttributes()
         .add(Attributes.MAX_HEALTH, 160.0)
         .add(Attributes.SCALE, 1.35)
         .add(Attributes.FOLLOW_RANGE, 64.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
         .add(Attributes.ATTACK_DAMAGE, 8.0);
   }

   @Override
   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.removeAllGoals(goal -> goal instanceof AbilityUseGoal);
      this.goalSelector.addGoal(3, new MultiPathwayAbilityGoal(this, POWERS, 1.5F));
   }

   @Override
   protected boolean wanders() {
      return false;
   }

   @Override
   public boolean canConverse() {
      return false;
   }

   @Override
   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(SEATED, false);
      builder.define(CORRUPTED, false);
   }

   public boolean isSeated() {
      return (Boolean)this.entityData.get(SEATED);
   }

   public boolean isCorrupted() {
      return (Boolean)this.entityData.get(CORRUPTED);
   }

   public boolean isThroneBound() {
      return this.throneBound;
   }

   public void bindToThrone() {
      this.throneBound = true;
      AttributeInstance scale = this.getAttribute(Attributes.SCALE);
      if (scale != null) {
         scale.setBaseValue(1.35);
      }
   }

   public void returnToThrone(Vec3 seat, float yaw) {
      super.setTarget(null);
      this.awakened = false;
      this.degenerationTimer = 0;
      this.entityData.set(CORRUPTED, false);
      this.entityData.set(SEATED, true);
      this.setAggressive(false);
      this.removeAllEffects();
      this.clearFire();
      this.setHealth(this.getMaxHealth());
      this.getNavigation().stop();
      this.stopRiding();
      this.setDeltaMovement(Vec3.ZERO);
      this.moveTo(seat.x, seat.y, seat.z, yaw, 0.0F);
      this.setYHeadRot(yaw);
      this.setYBodyRot(yaw);
   }

   public void rise(@Nullable Player intruder, Vec3 to) {
      this.entityData.set(SEATED, false);
      this.teleportTo(to.x, to.y, to.z);
      if (intruder != null) {
         this.setTarget(intruder);
      }
   }

   @Override
   public boolean hurt(DamageSource source, float amount) {
      if (this.throneBound
         && !this.level().isClientSide
         && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
         && (this.isSeated() || !SasrirEncounter.canHurt(this, source.getEntity()))) {
         return false;
      }
      return super.hurt(source, amount);
   }

   protected BodyRotationControl createBodyControl() {
      return new BodyRotationControl(this) {
         public void clientTick() {
            if (!SasrirEntity.this.isSeated()) {
               super.clientTick();
            } else {
               SasrirEntity.this.yBodyRot = SasrirEntity.this.getYRot();
               SasrirEntity.this.yHeadRot = Mth.rotateIfNecessary(SasrirEntity.this.yHeadRot, SasrirEntity.this.yBodyRot, 60.0F);
            }
         }
      };
   }

   public boolean isPushable() {
      return !this.isSeated() && super.isPushable();
   }

   public void setTarget(@Nullable LivingEntity target) {
      if (!this.throneBound || target == null || this.level().isClientSide || !this.isSeated() && SasrirEncounter.isFighting(this, target)) {
         if (target instanceof Player player && !this.awakened && !this.level().isClientSide) {
            this.awaken(player);
         }

         super.setTarget(target);
      }
   }

   private void awaken(Player by) {
      this.awakened = true;
      this.speak("wake", ChatFormatting.DARK_PURPLE);
      if (this.level() instanceof ServerLevel level) {
         level.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6F, 0.6F);
         level.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 1.2, this.getZ(), 60, 0.6, 1.0, 0.6, 0.04);
      }
   }

   @Override
   public void tick() {
      super.tick();
      if (this.level().isClientSide || !(this.level() instanceof ServerLevel level)) {
         return;
      }
      if (this.isSeated()) {
         return;
      }
      this.setAggressive(this.getTarget() != null);
      boolean corrupted = this.isCorrupted();
      if (!corrupted && this.awakened && this.getHealth() <= this.getMaxHealth() * 0.5F) {
         corrupted = true;
         this.entityData.set(CORRUPTED, true);
         this.speak("corrupt", ChatFormatting.DARK_RED);
         this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, false));
         this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 36000, 1, false, false));
         this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 36000, 0, false, false));
         level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 0.8F, 0.5F);

         for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(24.0))) {
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
         }
      }

      if (corrupted && this.getTarget() != null && ++this.degenerationTimer >= 240) {
         this.degenerationTimer = 0;
         boolean hit = false;

         for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(10.0))) {
            if (!player.isCreative() && !player.isSpectator()) {
               player.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0));
               player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
               hit = true;
            }
         }

         if (hit) {
            level.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 0.2, this.getZ(), 40, 4.0, 0.1, 4.0, 0.01);
            level.playSound(null, this.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 1.0F, 0.5F);
         }
      }
   }

   public void die(DamageSource source) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.dead) {
         this.speak("death", ChatFormatting.DARK_PURPLE);
         SasrirEncounter.onDefeated(this);
      }

      super.die(source);
   }

   public boolean killedEntity(ServerLevel level, LivingEntity entity) {
      if (entity instanceof Player) {
         this.speak("kill", ChatFormatting.DARK_PURPLE);
      }

      return super.killedEntity(level, entity);
   }

   private void speak(String line, ChatFormatting color) {
      if (this.level() instanceof ServerLevel level) {
         MutableComponent var7 = Component.translatable(
            "entity.lotmcraft.sasrir.speech",
            new Object[]{
               Component.translatable("entity.lotmcraft.sasrir").withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD}),
               Component.translatable("entity.lotmcraft.sasrir.line." + line).withStyle(new ChatFormatting[]{color, ChatFormatting.ITALIC})
            }
         );

         for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0))) {
            player.sendSystemMessage(var7);
         }
      }
   }

   public boolean isAwakened() {
      return this.awakened;
   }

   @Override
   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   @Override
   public boolean requiresCustomPersistence() {
      return true;
   }

   @Override
   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putBoolean("Awakened", this.awakened);
      compound.putBoolean("Corrupted", this.isCorrupted());
      compound.putBoolean("ThroneBound", this.throneBound);
      compound.putBoolean("Seated", this.isSeated());
   }

   @Override
   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      this.awakened = compound.getBoolean("Awakened");
      this.throneBound = compound.getBoolean("ThroneBound");
      this.entityData.set(CORRUPTED, compound.getBoolean("Corrupted"));
      this.entityData.set(SEATED, compound.getBoolean("Seated"));
   }

   static {
      POWERS.put("hanged_man", 2);
      POWERS.put("tyrant", 2);
      POWERS.put("visionary", 2);
      POWERS.put("sun", 2);
   }
}
