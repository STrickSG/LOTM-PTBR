package de.jakob.lotm.entity.custom.ability_entities.moon;

import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class MoonBoltEntity extends Projectile {
   private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(MoonBoltEntity.class, EntityDataSerializers.BYTE);
   private BiConsumer<MoonBoltEntity, LivingEntity> onHit;
   private int maxLife = 60;

   public MoonBoltEntity(EntityType<? extends MoonBoltEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
   }

   public static MoonBoltEntity shoot(
      ServerLevel level,
      LivingEntity owner,
      MoonBoltEntity.Kind kind,
      Vec3 from,
      Vec3 direction,
      double speed,
      int life,
      BiConsumer<MoonBoltEntity, LivingEntity> onHit
   ) {
      MoonBoltEntity bolt = new MoonBoltEntity(ModEntities.MOON_BOLT.get(), level);
      bolt.setOwner(owner);
      bolt.entityData.set(KIND, (byte)kind.ordinal());
      bolt.setPos(from);
      bolt.setDeltaMovement(direction.normalize().scale(speed));
      bolt.maxLife = life;
      bolt.onHit = onHit;
      level.addFreshEntity(bolt);
      return bolt;
   }

   public MoonBoltEntity.Kind kind() {
      return MoonBoltEntity.Kind.values()[Math.floorMod((Byte)this.entityData.get(KIND), MoonBoltEntity.Kind.values().length)];
   }

   protected void defineSynchedData(Builder builder) {
      builder.define(KIND, (byte)0);
   }

   public void tick() {
      super.tick();
      Vec3 motion = this.getDeltaMovement();
      if (!this.level().isClientSide) {
         if (this.tickCount > this.maxLife || this.onHit == null) {
            this.discard();
            return;
         }

         HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
         if (hit.getType() != Type.MISS) {
            this.onHit(hit);
            if (this.isRemoved()) {
               return;
            }
         }

         if (this.kind() == MoonBoltEntity.Kind.BLOOD_ARROW && this.tickCount % 2 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(MoonUtil.CRIMSON_DUST, this.getX(), this.getY(), this.getZ(), 1, 0.05, 0.05, 0.05, 0.0);
         }
      }

      this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
      if (motion.horizontalDistanceSqr() > 1.0E-6) {
         this.setYRot((float)(Math.atan2(motion.x, motion.z) * 180.0 / Math.PI));
         this.setXRot((float)(Math.atan2(motion.y, motion.horizontalDistance()) * 180.0 / Math.PI));
      }
   }

   protected boolean canHitEntity(Entity target) {
      if (target instanceof LivingEntity living && super.canHitEntity(target)) {
         Entity owner = this.getOwner();
         return this.kind() == MoonBoltEntity.Kind.CONVERSION ? living != owner : !(owner instanceof LivingEntity o && !AbilityUtil.mayTarget(o, living));
      } else {
         return false;
      }
   }

   protected void onHitEntity(EntityHitResult result) {
      if (result.getEntity() instanceof LivingEntity living && this.onHit != null) {
         this.onHit.accept(this, living);
      }

      this.impact();
   }

   protected void onHitBlock(BlockHitResult result) {
      this.impact();
   }

   private void impact() {
      if (this.level() instanceof ServerLevel sl) {
         if (this.kind() == MoonBoltEntity.Kind.BLOOD_ARROW) {
            sl.sendParticles(MoonUtil.CRIMSON_DUST, this.getX(), this.getY(), this.getZ(), 14, 0.25, 0.25, 0.25, 0.02);
            sl.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 0.6F);
         } else {
            sl.sendParticles(MoonUtil.BLOOD_DUST, this.getX(), this.getY(), this.getZ(), 6, 0.1, 0.1, 0.1, 0.01);
            sl.sendParticles(ParticleTypes.FALLING_DRIPSTONE_LAVA, this.getX(), this.getY(), this.getZ(), 2, 0.1, 0.1, 0.1, 0.0);
         }
      }

      this.discard();
   }

   public boolean isPickable() {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public static enum Kind {
      BLOOD_ARROW,
      CONVERSION;
   }
}
