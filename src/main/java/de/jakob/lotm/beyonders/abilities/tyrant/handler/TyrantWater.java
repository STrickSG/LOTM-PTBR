package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import com.zigythebird.playeranimcore.math.Vec3f;
import de.jakob.lotm.attachments.FogComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class TyrantWater {
   public static final int WATER_RANGE = 10;
   private static final int ZONE_INTERVAL = 20;
   private static final int FOG_MS = 5000;
   private static final Vec3f FOG_COLOR = new Vec3f(0.35F, 0.42F, 0.5F);
   private static final List<TyrantWater.Zone> ZONES = new CopyOnWriteArrayList<>();

   private TyrantWater() {
   }

   public static void addZone(ServerLevel level, LivingEntity owner, Vec3 center, double radius, int ticks, float damage) {
      ZONES.add(new TyrantWater.Zone(level, center, radius, 3.0, level.getGameTime() + ticks, owner.getUUID(), damage, false));
   }

   public static void addDownpour(ServerLevel level, LivingEntity owner, Vec3 center, double radius, double height, int ticks) {
      ZONES.add(new TyrantWater.Zone(level, center, radius, height, level.getGameTime() + ticks, owner.getUUID(), 0.0F, true));
   }

   public static List<Vec3> sourcesNear(Level level, Vec3 center, double radius, double spacing) {
      List<Vec3> sources = new ArrayList<>();
      long now = level.getGameTime();

      for (TyrantWater.Zone zone : ZONES) {
         if (zone.until >= now && zone.level == level) {
            double reach = zone.radius + radius;
            if (!(zone.center.distanceToSqr(center) > reach * reach)) {
               double x = -zone.radius;

               while (x <= zone.radius) {
                  for (double z = -zone.radius; z <= zone.radius; z += spacing) {
                     if (!(x * x + z * z > zone.radius * zone.radius)) {
                        Vec3 point = zone.center.add(x, 0.2, z);
                        if (point.distanceToSqr(center) <= radius * radius) {
                           sources.add(point);
                        }
                     }
                  }

                  x += spacing;
               }
            }
         }
      }

      return sources;
   }

   public static void drainNear(Level level, Vec3 center, double radius) {
      for (TyrantWater.Zone zone : ZONES) {
         if (zone.level == level && zone.center.distanceToSqr(center) <= radius * radius) {
            ZONES.remove(zone);
         }
      }
   }

   public static Vec3 surfaceAt(Level level, Vec3 position) {
      long now = level.getGameTime();

      for (TyrantWater.Zone zone : ZONES) {
         if (zone.until >= now && zone.level == level) {
            Vec3 offset = position.subtract(zone.center);
            if (offset.horizontalDistanceSqr() <= zone.radius * zone.radius && Math.abs(offset.y) <= zone.height + 4.0) {
               return new Vec3(position.x, zone.center.y + 0.2, position.z);
            }
         }
      }

      return null;
   }

   public static boolean inZone(LivingEntity entity) {
      long now = entity.level().getGameTime();

      for (TyrantWater.Zone zone : ZONES) {
         if (zone.until >= now && zone.contains(entity)) {
            return true;
         }
      }

      return false;
   }

   public static boolean inWater(LivingEntity entity) {
      return entity.isInWaterOrBubble() || inZone(entity);
   }

   public static boolean nearWater(Level level, LivingEntity entity) {
      long now = level.getGameTime();

      for (TyrantWater.Zone zone : ZONES) {
         if (zone.until >= now && zone.near(entity, 10.0)) {
            return true;
         }
      }

      BlockPos center = entity.blockPosition();

      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, -10, -10), center.offset(10, 10, 10))) {
         if (level.getFluidState(pos).is(FluidTags.WATER)) {
            return true;
         }
      }

      return false;
   }

   @SubscribeEvent
   public static void onLevelTick(Post event) {
      if (event.getLevel() instanceof ServerLevel level && !ZONES.isEmpty()) {
         long now = level.getGameTime();

         for (TyrantWater.Zone zone : ZONES) {
            if (zone.until < now) {
               ZONES.remove(zone);
            } else if (zone.level == level) {
               if (now % 4L == 0L) {
                  particles(level, zone);
               }

               if (now % 20L == 0L) {
                  LivingEntity owner = level.getEntity(zone.owner) instanceof LivingEntity living ? living : null;

                  for (LivingEntity target : level.getEntitiesOfClass(
                     LivingEntity.class, new AABB(zone.center, zone.center).inflate(zone.radius, zone.height, zone.radius)
                  )) {
                     if (zone.contains(target)) {
                        target.clearFire();
                        MobEffectInstance grace = target.getEffect(MobEffects.DOLPHINS_GRACE);
                        if (zone.downpour && grace != null) {
                           target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, grace.getAmplifier(), false, false, true));
                        }

                        if (owner != null && target != owner && AbilityUtil.mayDamage(owner, target)) {
                           if (zone.downpour) {
                              ((FogComponent)target.getData(ModAttachments.FOG_COMPONENT)).showFor(FogComponent.FOG_TYPE.DOWNPOUR, FOG_COLOR, 5000L, target);
                           }

                           if (!(zone.damage <= 0.0F)) {
                              target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, owner), zone.damage);
                              target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, true, true));
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void particles(ServerLevel level, TyrantWater.Zone zone) {
      RandomSource random = level.getRandom();

      for (int i = 0; i < 16; i++) {
         double r = zone.radius * Math.sqrt(random.nextDouble());
         double a = random.nextDouble() * Math.PI * 2.0;
         double x = zone.center.x + Math.cos(a) * r;
         double z = zone.center.z + Math.sin(a) * r;
         level.sendParticles(i % 3 == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, x, zone.center.y + 0.1, z, 1, 0.0, 0.05, 0.0, 0.0);
      }
   }

   private record Zone(Level level, Vec3 center, double radius, double height, long until, UUID owner, float damage, boolean downpour) {
      boolean contains(LivingEntity entity) {
         Vec3 offset = entity.position().subtract(this.center);
         return entity.level() == this.level && offset.horizontalDistanceSqr() <= this.radius * this.radius && Math.abs(offset.y) <= this.height;
      }

      boolean near(LivingEntity entity, double range) {
         double reach = this.radius + range;
         return entity.level() == this.level && entity.position().distanceToSqr(this.center) <= reach * reach;
      }
   }
}
