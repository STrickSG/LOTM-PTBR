package de.jakob.lotm.beyonders.abilities.moon.field;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.death.handlers.SpiritHandler;
import de.jakob.lotm.beyonders.abilities.moon.MoonState;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.blood.MoonEffects;
import de.jakob.lotm.beyonders.abilities.moon.symbolism.MoonSymbolism;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonFieldEffects {
   private static final Map<UUID, Map<UUID, Vec3>> DOME_INSIDE = new HashMap<>();

   private MoonFieldEffects() {
   }

   static void tick(ServerLevel level, MoonFields.Field f, long now) {
      if (f.type == MoonFields.Type.BAT_DOME) {
         domeTick(level, f);
      } else if (now % 10L == 0L) {
         boolean daylight = f.type.lunar() && MoonFields.daylightAt(level, f.center);
         if (!daylight) {
            List<LivingEntity> inside = level.getEntitiesOfClass(
               LivingEntity.class, new AABB(f.center, f.center).inflate(f.radius), e -> e.isAlive() && f.contains(level, e.position())
            );
            switch (f.type) {
               case FULL_MOON:
                  fullMoon(level, f, inside);
                  break;
               case ECLIPSE:
                  eclipse(level, f, inside);
               case CONSUMPTION:
               default:
                  break;
               case VITALITY:
                  vitality(level, f, inside);
                  break;
               case SILVER_MOON:
                  silver(level, f, inside);
                  break;
               case BLOOD_MOON:
                  bloodMoon(level, f, inside);
            }
         }
      }
   }

   public static boolean empoweredByMoon(LivingEntity e) {
      String path = BeyonderData.getPathway(e);
      return BeyonderData.isBeyonder(e) && ("moon".equals(path) || "death".equals(path)) || AbilityUtil.isUndead(e);
   }

   private static void fullMoon(ServerLevel level, MoonFields.Field f, List<LivingEntity> inside) {
      boolean seq2 = f.ownerSeq <= 2;
      Entity owner = level.getEntity(f.owner);

      for (LivingEntity e : inside) {
         boolean friend = MoonFields.friendly(level, f, e);
         if (friend && BeyonderData.isBeyonder(e)) {
            float max = e instanceof Player p ? BeyonderData.getMaxSpirituality(p) : 0.0F;
            if (max > 0.0F) {
               BeyonderData.incrementSpirituality(e, max * 0.025F);
            }
         }

         if (empoweredByMoon(e)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, true, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30, 0, true, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, true, false, true));
         }

         if (seq2 && !friend && owner instanceof ServerPlayer viewer) {
            SubordinateUtils.highlightFor(e, viewer, 20);
         }
      }

      if (level.random.nextInt(3) == 0) {
         Vec3 p = f.center
            .add((level.random.nextDouble() - 0.5) * f.radius * 1.6, 6.0 + level.random.nextDouble() * 6.0, (level.random.nextDouble() - 0.5) * f.radius * 1.6);
         level.sendParticles(MoonUtil.MOON_DUST, p.x, p.y, p.z, 2, 0.4, 2.0, 0.4, 0.0);
      }
   }

   private static void eclipse(ServerLevel level, MoonFields.Field f, List<LivingEntity> inside) {
      for (LivingEntity e : inside) {
         if (!MoonFields.friendly(level, f, e)) {
            if (BeyonderData.isBeyonder(e) && e instanceof Player p) {
               float max = BeyonderData.getMaxSpirituality(p);
               BeyonderData.reduceSpirituality(e, Math.max(4.0F, max * 0.02F));
            }

            if (SpiritHandler.isSpirit(e)) {
               e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 3, true, false, true));
               e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3, true, false, true));
               e.hurt(ModDamageTypes.source(level, ModDamageTypes.SPIRITUAL, level.getEntity(f.owner)), 2.0F);
            }
         }
      }
   }

   public static boolean premonitionDisabled(LivingEntity entity) {
      if (!(entity.level() instanceof ServerLevel level)) {
         return false;
      } else {
         MoonFields.Field f = MoonFields.fieldAt(level, entity.position(), MoonFields.Type.ECLIPSE);
         return f != null && !f.owner.equals(entity.getUUID()) && !MoonFields.daylightAt(level, entity.position());
      }
   }

   public static float premonitionBonus(LivingEntity entity) {
      if (entity.level() instanceof ServerLevel level) {
         float bonus = MoonFields.typeAt(level, entity.position()) == MoonFields.Type.FULL_MOON ? 0.1F : 0.0F;
         return bonus + MoonSymbolism.premonitionBonus(level);
      } else {
         return 0.0F;
      }
   }

   private static void domeTick(ServerLevel level, MoonFields.Field f) {
      Map<UUID, Vec3> known = DOME_INSIDE.computeIfAbsent(f.id, k -> new HashMap<>());
      LivingEntity owner = level.getEntity(f.owner) instanceof LivingEntity l ? l : null;

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(f.center, f.center).inflate(f.radius + 3.0), LivingEntity::isAlive)) {
         if (!MoonFields.friendly(level, f, e)) {
            double d = e.position().distanceTo(f.center);
            if (Math.abs(d - f.radius) <= 2.2 && e.invulnerableTime <= 0 && level.getGameTime() % 10L == 0L) {
               e.hurt(ModDamageTypes.source(level, ModDamageTypes.PHYSICAL_BASED, owner), 4.0F + Math.max(0, 4 - f.ownerSeq) * 2.0F);
               level.sendParticles(MoonUtil.SHADOW_DUST, e.getX(), e.getY(0.6), e.getZ(), 8, 0.3, 0.4, 0.3, 0.04);
            }

            if (d <= f.radius - 0.6) {
               known.put(e.getUUID(), e.position());
            } else if (known.containsKey(e.getUUID()) && d <= f.radius + 3.0) {
               Vec3 back = f.center.subtract(e.position()).normalize().scale(0.9);
               e.setDeltaMovement(back.x, 0.25, back.z);
               e.hurtMarked = true;
               e.teleportTo(known.get(e.getUUID()).x, known.get(e.getUUID()).y, known.get(e.getUUID()).z);
               if (e.invulnerableTime <= 0) {
                  e.hurt(ModDamageTypes.source(level, ModDamageTypes.PHYSICAL_BASED, owner), 6.0F + Math.max(0, 4 - f.ownerSeq) * 2.0F);
               }

               level.sendParticles(MoonUtil.SHADOW_DUST, e.getX(), e.getY(1.0), e.getZ(), 12, 0.4, 0.6, 0.4, 0.05);
            }
         }
      }

      if (level.getGameTime() % 4L == 0L) {
         for (int i = 0; i < 10; i++) {
            double yaw = level.random.nextDouble() * Math.PI * 2.0;
            double pitch = level.random.nextDouble() * Math.PI * 0.5;
            Vec3 p = f.center.add(Math.cos(yaw) * Math.cos(pitch) * f.radius, Math.sin(pitch) * f.radius, Math.sin(yaw) * Math.cos(pitch) * f.radius);
            level.sendParticles(MoonUtil.SHADOW_DUST, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
         }
      }

      if (level.getGameTime() + 1L >= f.expires) {
         DOME_INSIDE.remove(f.id);
      }
   }

   private static void vitality(ServerLevel level, MoonFields.Field f, List<LivingEntity> inside) {
      for (LivingEntity e : inside) {
         boolean ally = MoonFields.friendly(level, f, e);
         boolean neutralMob = e instanceof Mob mob && !(mob instanceof Enemy) && mob.getTarget() == null;
         if (ally || neutralMob) {
            if (e.getHealth() < e.getMaxHealth()) {
               e.heal(Math.max(1.0F, e.getMaxHealth() * 0.04F));
            }

            if (f.ownerSeq <= 0 && (ally || e.getUUID().equals(f.owner))) {
               MoonEffects.grantDivineHealing(e);
            }
         }
      }

      if (level.random.nextInt(2) == 0) {
         Vec3 p = f.center.add((level.random.nextDouble() - 0.5) * 6.0, 0.2, (level.random.nextDouble() - 0.5) * 6.0);
         level.sendParticles(MoonUtil.CRIMSON_DUST, p.x, p.y, p.z, 1, 0.1, 0.4, 0.1, 0.01);
      }
   }

   private static void silver(ServerLevel level, MoonFields.Field f, List<LivingEntity> inside) {
      for (LivingEntity e : inside) {
         if (!e.getUUID().equals(f.owner) && MoonUtil.isMoon(e)) {
            MoonState.endBlessing(e);
         }
      }
   }

   private static void bloodMoon(ServerLevel level, MoonFields.Field f, List<LivingEntity> inside) {
      for (LivingEntity e : inside) {
         boolean friend = MoonFields.friendly(level, f, e);
         if (friend && e instanceof Player p && BeyonderData.isBeyonder(e)) {
            BeyonderData.incrementSpirituality(e, BeyonderData.getMaxSpirituality(p) * 0.05F);
         }

         if (!friend) {
            e.addEffect(new MobEffectInstance(ModEffects.MUTATED, 40, 1, true, true, true));
         }

         if (!friend && e instanceof Player) {
            SanityComponent sanity = (SanityComponent)e.getData(ModAttachments.SANITY_COMPONENT);
            sanity.increaseSanityAndSync(-0.004F, e);
         }
      }
   }

   public static float costMultiplier(LivingEntity caster) {
      if (!(caster.level() instanceof ServerLevel level)) {
         return 1.0F;
      } else {
         float var5 = 1.0F;

         for (MoonFields.Field f : MoonFields.all()) {
            if (f.type == MoonFields.Type.CONSUMPTION && f.contains(level, caster.position()) && !MoonFields.friendly(level, f, caster)) {
               var5 = 2.0F;
               break;
            }
         }

         return var5 * MoonState.spiritualForcesCostMultiplier(caster);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onDamage(LivingIncomingDamageEvent event) {
      if (!event.getSource().is(ModDamageTypes.NATURE)) {
         return;
      }
      if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !(attacker.level() instanceof ServerLevel level)) {
         return;
      }
      float var6 = 1.0F;
      if (MoonUtil.isMoon(attacker, 3)) {
         MoonFields.Field f = MoonFields.fieldAt(level, attacker.position(), MoonFields.Type.FULL_MOON);
         if (f != null && f.owner.equals(attacker.getUUID()) && !MoonFields.daylightAt(level, attacker.position())) {
            var6 += 0.2F;
         }
      }

      var6 += MoonSymbolism.natureBonus(level);
      if (var6 != 1.0F) {
         event.setAmount(event.getAmount() * var6);
      }
   }

   private static boolean isAnimal(LivingEntity e) {
      return e instanceof Animal || e.getType().getCategory() == MobCategory.CREATURE;
   }
}
