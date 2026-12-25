package de.jakob.lotm.entity.custom.ability_entities.hermit_pathway;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public class HermitFieldEntity extends Entity {
   public static final int CHESS = 0;
   public static final int PEACH = 1;
   public static final int AVALON_GATE = 2;
   public static final int SPEAR = 3;
   public static final int MIRROR = 4;
   public static final int THREAD = 5;
   public static final int MATCH = 6;
   public static final int HORN = 7;
   public static final int NINE_SUNS = 8;
   public static final int SUN_FIELD = 9;
   public static final int GAZE_FIGURE = 10;
   public static final int APPARITION = 11;
   public static final int DIGITAL_WORLD = 12;
   public static final int HIDDEN_AREA = 13;
   public static final int KINGDOM = 14;
   public static final int ORB = 15;
   public static final int EYE_TORRENT = 16;
   public static final int BACKUP = 17;
   public static final int PLANTED_EYE = 18;
   public static final int NUMBER = 19;
   public static final int CONSTRUCT = 20;
   public static final int BRIEF_LUCK = 21;
   public static final int PROPHECY = 22;
   public static final int ZERO = 23;
   public static final int PILLAR_LOCK = 24;
   public static final int BEANSTALK = 25;
   public static final int DUCKLING = 26;
   public static final int CARD = 27;
   public static final int SLEEP = 28;
   public static final int KNOWLEDGE_STORM = 29;
   public static final int EYE_OPEN = 30;
   private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(HermitFieldEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(HermitFieldEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(HermitFieldEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(HermitFieldEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(HermitFieldEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA = SynchedEntityData.defineId(HermitFieldEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Vector3f> DEST = SynchedEntityData.defineId(HermitFieldEntity.class, EntityDataSerializers.VECTOR3);
   public static final Set<HermitFieldEntity> LIVE = ConcurrentHashMap.newKeySet();
   public Consumer<HermitFieldEntity> ticker;
   public Consumer<HermitFieldEntity> onEnd;
   public Entity follow;
   public double followYOffset;
   private boolean ended;

   public HermitFieldEntity(EntityType<?> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public HermitFieldEntity(Level level, int kind, Vec3 at, float radius, int life) {
      this(ModEntities.HERMIT_FIELD.get(), level);
      this.setPos(at);
      this.xo = at.x;
      this.yo = at.y;
      this.zo = at.z;
      this.entityData.set(KIND, kind);
      this.entityData.set(RADIUS, radius);
      this.entityData.set(LIFE, life);
   }

   public static HermitFieldEntity spawn(Level level, int kind, Vec3 at, float radius, int life) {
      HermitFieldEntity field = new HermitFieldEntity(level, kind, at, radius, life);
      level.addFreshEntity(field);
      return field;
   }

   protected void defineSynchedData(Builder builder) {
      builder.define(KIND, 0);
      builder.define(RADIUS, 4.0F);
      builder.define(LIFE, 200);
      builder.define(OWNER, -1);
      builder.define(TARGET, -1);
      builder.define(DATA, 0);
      builder.define(DEST, new Vector3f());
   }

   public int kind() {
      return (Integer)this.entityData.get(KIND);
   }

   public float radius() {
      return (Float)this.entityData.get(RADIUS);
   }

   public void setRadius(float r) {
      this.entityData.set(RADIUS, r);
   }

   public int life() {
      return (Integer)this.entityData.get(LIFE);
   }

   public void setLife(int life) {
      this.entityData.set(LIFE, life);
   }

   public int ownerId() {
      return (Integer)this.entityData.get(OWNER);
   }

   public int targetId() {
      return (Integer)this.entityData.get(TARGET);
   }

   public int data() {
      return (Integer)this.entityData.get(DATA);
   }

   public void setData(int data) {
      this.entityData.set(DATA, data);
   }

   public Vector3f dest() {
      return (Vector3f)this.entityData.get(DEST);
   }

   public void setDest(Vec3 v) {
      this.entityData.set(DEST, new Vector3f((float)v.x, (float)v.y, (float)v.z));
   }

   public static void openEye(Level level, Entity owner, int style, float size, int ticks) {
      spawn(level, 30, owner.position(), size, ticks).owner(owner).data(style).follow(owner, 0.0);
   }

   public HermitFieldEntity owner(Entity owner) {
      this.entityData.set(OWNER, owner == null ? -1 : owner.getId());
      return this;
   }

   public HermitFieldEntity target(Entity target) {
      this.entityData.set(TARGET, target == null ? -1 : target.getId());
      return this;
   }

   public HermitFieldEntity data(int data) {
      this.setData(data);
      return this;
   }

   public HermitFieldEntity follow(Entity entity, double yOffset) {
      this.follow = entity;
      this.followYOffset = yOffset;
      return this;
   }

   public HermitFieldEntity tick(Consumer<HermitFieldEntity> ticker) {
      this.ticker = ticker;
      return this;
   }

   public HermitFieldEntity end(Consumer<HermitFieldEntity> onEnd) {
      this.onEnd = onEnd;
      return this;
   }

   public boolean inside(Vec3 pos) {
      return pos.distanceToSqr(this.position()) <= this.radius() * this.radius();
   }

   public boolean insideDome(Vec3 pos) {
      return this.inside(pos) && pos.y >= this.getY() - 2.0;
   }

   public float age(float partial) {
      return this.tickCount + partial;
   }

   public void onAddedToLevel() {
      super.onAddedToLevel();
      if (!this.level().isClientSide) {
         LIVE.add(this);
      }
   }

   public void onRemovedFromLevel() {
      super.onRemovedFromLevel();
      LIVE.remove(this);
      RemovalReason reason = this.getRemovalReason();
      if ((reason == null || !reason.shouldDestroy()) && this.level() instanceof ServerLevel serverLevel) {
         ServerScheduler.scheduleDelayed(1, this::finish, serverLevel);
      } else {
         this.finish();
      }
   }

   public boolean shouldBeSaved() {
      return false;
   }

   private void finish() {
      if (!this.ended && !this.level().isClientSide) {
         this.ended = true;
         if (this.onEnd != null) {
            this.onEnd.accept(this);
         }
      }
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         return;
      }

      if (this.follow != null) {
         if (!this.follow.isAlive() || this.follow.level() != this.level()) {
            this.discard();
            return;
         }

         this.setPos(this.follow.getX(), this.follow.getY() + this.followYOffset, this.follow.getZ());
      }

      if (this.tickCount >= this.life()) {
         this.discard();
         return;
      }

      if (this.ticker != null) {
         this.ticker.accept(this);
      }
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 36864.0;
   }

   public boolean isPickable() {
      return false;
   }

   protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
   }

   protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
   }
}
