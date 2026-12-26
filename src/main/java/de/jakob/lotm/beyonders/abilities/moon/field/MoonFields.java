package de.jakob.lotm.beyonders.abilities.moon.field;

import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.life.MoonLifeBody;
import de.jakob.lotm.beyonders.abilities.moon.symbolism.MoonSymbolism;
import de.jakob.lotm.beyonders.abilities.sun.EternalDaytimeData;
import de.jakob.lotm.beyonders.abilities.sun.UnshadowedDomainAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.moon.MoonFieldsPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent.Post;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonFields {
   private static final List<MoonFields.Field> FIELDS = new CopyOnWriteArrayList<>();
   private static final Set<String> CRIMSON_ABILITIES = Set.of(
      "miracle_creation_ability", "grafting_ability", "grafting_abilities_ability", "miracle_of_resurrection_ability"
   );

   private MoonFields() {
   }

   public static MoonFields.Field add(ServerLevel level, LivingEntity owner, Vec3 center, double radius, MoonFields.Type type, int ticks, boolean follow) {
      MoonFields.Field field = new MoonFields.Field(
         owner.getUUID(), BeyonderData.getSequence(owner), level.dimension(), center, radius, type, level.getGameTime() + ticks, follow ? owner.getId() : -1
      );
      FIELDS.add(field);
      sync(level);
      return field;
   }

   public static void remove(ServerLevel level, MoonFields.Field field) {
      if (FIELDS.remove(field)) {
         sync(level);
      }
   }

   public static void removeOwned(ServerLevel level, UUID owner, MoonFields.Type type) {
      if (FIELDS.removeIf(f -> f.owner.equals(owner) && f.type == type)) {
         sync(level);
      }
   }

   @Nullable
   public static MoonFields.Field owned(Level level, UUID owner, MoonFields.Type type) {
      for (MoonFields.Field f : FIELDS) {
         if (f.owner.equals(owner) && f.type == type && f.dimension == level.dimension()) {
            return f;
         }
      }

      return null;
   }

   public static List<MoonFields.Field> all() {
      return FIELDS;
   }

   public static List<MoonFields.Field> at(Level level, Vec3 pos) {
      List<MoonFields.Field> out = new ArrayList<>();

      for (MoonFields.Field f : FIELDS) {
         if (f.contains(level, pos)) {
            out.add(f);
         }
      }

      return out;
   }

   @Nullable
   public static MoonFields.Type typeAt(Level level, Vec3 pos) {
      MoonFields.Type found = null;

      for (MoonFields.Field f : FIELDS) {
         if (f.type.lunar() && f.contains(level, pos)) {
            found = f.type;
         }
      }

      return found != null && daylightAt(level, pos) ? null : found;
   }

   @Nullable
   public static MoonFields.Field fieldAt(Level level, Vec3 pos, MoonFields.Type type) {
      for (MoonFields.Field f : FIELDS) {
         if (f.type == type && f.contains(level, pos)) {
            return f;
         }
      }

      return null;
   }

   public static float abilityBoost(LivingEntity entity, String abilityId) {
      if (entity.level().isClientSide) {
         return 1.0F;
      } else {
         float boost = 1.0F;
         Vec3 pos = entity.position();
         if (MoonUtil.isMoon(entity) && fieldAt(entity.level(), pos, MoonFields.Type.BLOOD_MOON) != null) {
            boost *= 1.15F;
         }

         if ("mother".equals(BeyonderData.getPathway(entity)) && BeyonderData.isBeyonder(entity)) {
            for (MoonFields.Field f : FIELDS) {
               if (f.type == MoonFields.Type.FULL_MOON && f.ownerSeq <= 3 && f.contains(entity.level(), pos)) {
                  boost *= 1.15F;
                  break;
               }
            }
         }

         boost *= MoonLifeBody.powerFactor(entity);
         if (CRIMSON_ABILITIES.contains(abilityId)) {
            boost *= MoonSymbolism.crimsonBoost(entity);
         }

         return boost;
      }
   }

   public static boolean daylightAt(Level level, Vec3 pos) {
      if (level instanceof ServerLevel serverLevel) {
         return UnshadowedDomainAbility.isInDomain(level, pos)
            ? true
            : EternalDaytimeData.get(serverLevel.getServer()).getAffectingDomain(level, pos, 9) != null;
      } else {
         return false;
      }
   }

   public static boolean silverSeals(ServerLevel level, LivingEntity entity) {
      if (!MoonUtil.isMoon(entity)) {
         return false;
      } else {
         for (MoonFields.Field f : FIELDS) {
            if (f.type == MoonFields.Type.SILVER_MOON && !f.owner.equals(entity.getUUID()) && f.contains(level, entity.position())) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean friendly(ServerLevel level, MoonFields.Field field, LivingEntity entity) {
      return entity.getUUID().equals(field.owner)
         ? true
         : level.getEntity(field.owner) instanceof LivingEntity living
            && (AllyUtil.areAllies(living, entity) || SubordinateUtils.isSubordinateOf(entity, field.owner));
   }

   @SubscribeEvent
   public static void onLevelTick(Post event) {
      if (event.getLevel() instanceof ServerLevel level && !FIELDS.isEmpty()) {
         long now = level.getGameTime();
         boolean changed = false;

         for (MoonFields.Field f : FIELDS) {
            if (f.dimension == level.dimension()) {
               if (f.expires <= now) {
                  FIELDS.remove(f);
                  changed = true;
               } else {
                  if (f.follow >= 0) {
                     Entity e = level.getEntity(f.follow);
                     if (e == null || !e.isAlive()) {
                        FIELDS.remove(f);
                        changed = true;
                        continue;
                     }

                     f.center = e.position();
                  }

                  MoonFieldEffects.tick(level, f, now);
               }
            }
         }

         if (changed || now % 40L == 0L) {
            sync(level);
         }
      }
   }

   public static void sync(ServerLevel level) {
      List<MoonFieldsPacket.Entry> entries = new ArrayList<>();
      long now = level.getGameTime();

      for (MoonFields.Field f : FIELDS) {
         if (f.dimension == level.dimension()) {
            Entity owner = level.getEntity(f.owner);
            entries.add(
               new MoonFieldsPacket.Entry(
                  f.type.ordinal(),
                  f.center.x,
                  f.center.y,
                  f.center.z,
                  (float)f.radius,
                  f.follow,
                  owner == null ? -1 : owner.getId(),
                  (int)Math.max(0L, f.expires - now)
               )
            );
         }
      }

      PacketHandler.sendToAllPlayersInSameLevel(new MoonFieldsPacket(entries), level);
   }

   @SubscribeEvent
   public static void onChangeDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sync(player.serverLevel());
      }
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent event) {
      FIELDS.clear();
   }

   public static final class Field {
      public final UUID id = UUID.randomUUID();
      public final UUID owner;
      public final int ownerSeq;
      public final ResourceKey<Level> dimension;
      public Vec3 center;
      public double radius;
      public final MoonFields.Type type;
      public long expires;
      public final int follow;

      public Field(UUID owner, int ownerSeq, ResourceKey<Level> dimension, Vec3 center, double radius, MoonFields.Type type, long expires, int follow) {
         this.owner = owner;
         this.ownerSeq = ownerSeq;
         this.dimension = dimension;
         this.center = center;
         this.radius = radius;
         this.type = type;
         this.expires = expires;
         this.follow = follow;
      }

      public boolean contains(Level level, Vec3 pos) {
         return level.dimension() == this.dimension && pos.distanceToSqr(this.center) <= this.radius * this.radius;
      }
   }

   public static enum Type {
      FULL_MOON(15214142),
      ECLIPSE(2756122),
      BAT_DOME(1312784),
      CONSUMPTION(8006298),
      VITALITY(16070731),
      SILVER_MOON(15265535),
      BLOOD_MOON(9046554);

      public final int color;

      private Type(int color) {
         this.color = color;
      }

      public boolean lunar() {
         return this == FULL_MOON || this == ECLIPSE || this == SILVER_MOON || this == BLOOD_MOON;
      }
   }
}
