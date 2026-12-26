package de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway;

import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.level.Level;

public class SubconsciousProjectionEntity extends Mob {
   private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(
      SubconsciousProjectionEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );

   public SubconsciousProjectionEntity(EntityType<? extends SubconsciousProjectionEntity> type, Level level) {
      super(type, level);
      this.setNoAi(true);
      this.setNoGravity(true);
      this.setPersistenceRequired();
      this.setSilent(true);
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes();
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(OWNER, Optional.empty());
   }

   public void setOwner(@Nullable UUID uuid) {
      this.entityData.set(OWNER, Optional.ofNullable(uuid));
   }

   @Nullable
   public UUID getOwnerId() {
      return (UUID)((Optional)this.entityData.get(OWNER)).orElse(null);
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(0.0, 0.0, 0.0);
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
   }

   public void readAdditionalSaveData(CompoundTag tag) {
   }
}
