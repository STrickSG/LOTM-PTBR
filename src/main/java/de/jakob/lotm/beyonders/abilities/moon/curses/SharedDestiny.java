package de.jakob.lotm.beyonders.abilities.moon.curses;

import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Added;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class SharedDestiny {
   private static final long WINDOW_MS = 10000L;
   private static final int LIFT_WINDOW = 200;
   private static final int COOLDOWN = 200;
   private static final Map<UUID, Deque<SharedDestiny.Hit>> HITS = new ConcurrentHashMap<>();
   private static final Map<UUID, SharedDestiny.Destiny> DESTINIES = new ConcurrentHashMap<>();

   private SharedDestiny() {
   }

   @Nullable
   public static UUID lastAttacker(LivingEntity victim) {
      Deque<SharedDestiny.Hit> hits = HITS.get(victim.getUUID());
      return hits != null && !hits.isEmpty() ? hits.peekLast().attacker() : null;
   }

   public static float recentDamage(LivingEntity victim, UUID attacker) {
      Deque<SharedDestiny.Hit> hits = HITS.get(victim.getUUID());
      if (hits == null) {
         return 0.0F;
      } else {
         long now = System.currentTimeMillis();
         float sum = 0.0F;

         for (SharedDestiny.Hit h : hits) {
            if (h.attacker().equals(attacker) && now - h.at() <= 10000L) {
               sum += h.amount();
            }
         }

         return sum;
      }
   }

   public static boolean bind(LivingEntity caster, LivingEntity target, float damage) {
      if (damage <= 0.0F) {
         return false;
      } else {
         SharedDestiny.Trigger trigger = SharedDestiny.Trigger.values()[caster.getRandom().nextInt(SharedDestiny.Trigger.values().length)];
         DESTINIES.put(target.getUUID(), new SharedDestiny.Destiny(caster.getUUID(), trigger, damage));
         Component verse = Component.translatable(
            "lotm.moon.destiny.verse." + trigger.name().toLowerCase(), new Object[]{target.getName(), String.format("%.0f", damage)}
         );
         Component rule = Component.translatable("lotm.moon.destiny.rule." + trigger.name().toLowerCase(), new Object[]{String.format("%.0f", damage)});
         MoonUtil.msg(caster, -6090721, "lotm.moon.destiny.cast", verse);
         if (caster instanceof Player p) {
            p.sendSystemMessage(rule.copy().withStyle(s -> s.withColor(9071226).withItalic(true)));
         }

         if (target instanceof Player p) {
            p.sendSystemMessage(Component.translatable("lotm.moon.destiny.felt", new Object[]{verse}).withStyle(s -> s.withColor(-6090721)));
            p.sendSystemMessage(rule.copy().withStyle(s -> s.withColor(9071226).withItalic(true)));
         }

         return true;
      }
   }

   public static boolean bound(LivingEntity entity) {
      return DESTINIES.containsKey(entity.getUUID());
   }

   public static void liftCurse(LivingEntity entity) {
      SharedDestiny.Destiny d = DESTINIES.get(entity.getUUID());
      if (d != null) {
         d.curseLifted = entity.level().getGameTime();
         check(entity, d);
      }
   }

   public static void liftProphecy(LivingEntity entity) {
      SharedDestiny.Destiny d = DESTINIES.get(entity.getUUID());
      if (d != null) {
         d.prophecyLifted = entity.level().getGameTime();
         check(entity, d);
      }
   }

   private static void check(LivingEntity entity, SharedDestiny.Destiny d) {
      if (d.curseLifted >= 0L && d.prophecyLifted >= 0L && Math.abs(d.curseLifted - d.prophecyLifted) <= 200L) {
         DESTINIES.remove(entity.getUUID());
         MoonUtil.msg(entity, -2562817, "lotm.moon.destiny.lifted");
         if (entity.level() instanceof ServerLevel level) {
            Entity caster = level.getServer().getPlayerList().getPlayer(d.caster);
            if (caster instanceof LivingEntity c) {
               MoonUtil.msg(c, -6090721, "lotm.moon.destiny.broken", entity.getName());
            }
         }
      }
   }

   private static void fire(LivingEntity entity, SharedDestiny.Trigger trigger) {
      if (!entity.level().isClientSide) {
         SharedDestiny.Destiny d = DESTINIES.get(entity.getUUID());
         if (d != null && d.trigger == trigger) {
            long now = entity.level().getGameTime();
            if (d.lastFired < 0L || now - d.lastFired >= 200L) {
               d.lastFired = now;
               ServerLevel level = (ServerLevel)entity.level();
               Entity casterEntity = level.getServer().getPlayerList().getPlayer(d.caster);
               if (casterEntity == null) {
                  casterEntity = level.getEntity(d.caster);
               }

               LivingEntity caster = casterEntity instanceof LivingEntity l ? l : null;
               MoonFx.send(level, MoonFx.Kind.EYE, entity.position().add(0.0, entity.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.6F, 9046554, 30, entity);
               level.playSound(null, entity.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.6F, 0.6F);
               SubstitutionHelper.bypass(
                  entity,
                  () -> {
                     entity.invulnerableTime = 0;
                     entity.hurt(
                        caster != null ? ModDamageTypes.source(level, ModDamageTypes.CURSE, caster) : ModDamageTypes.source(level, ModDamageTypes.CURSE),
                        d.damage
                     );
                  }
               );
               MoonUtil.msg(entity, -6090721, "lotm.moon.destiny.fulfilled");
               if (caster != null) {
                  MoonUtil.msg(caster, -6090721, "lotm.moon.destiny.fulfilled_caster", entity.getName());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onDamage(Post event) {
      LivingEntity victim = event.getEntity();
      if (victim.level().isClientSide) {
         return;
      }
      if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) {
         return;
      }
      if (MoonUtil.isMoon(victim, 1)) {
         Deque<SharedDestiny.Hit> hits = HITS.computeIfAbsent(victim.getUUID(), k -> new ArrayDeque<>());
         long now = System.currentTimeMillis();
         hits.addLast(new SharedDestiny.Hit(attacker.getUUID(), event.getNewDamage(), now));

         while (!hits.isEmpty() && now - hits.peekFirst().at() > 10000L) {
            hits.pollFirst();
         }
      }

      fire(attacker, SharedDestiny.Trigger.ATTACK);
   }

   @SubscribeEvent
   public static void onAbility(AbilityUsedEvent event) {
      fire(event.getEntity(), SharedDestiny.Trigger.ABILITY);
   }

   @SubscribeEvent
   public static void onJump(LivingJumpEvent event) {
      fire(event.getEntity(), SharedDestiny.Trigger.JUMP);
   }

   @SubscribeEvent
   public static void onEat(Finish event) {
      if (event.getItem().has(DataComponents.FOOD)) {
         fire(event.getEntity(), SharedDestiny.Trigger.EAT);
      }
   }

   @SubscribeEvent
   public static void onWake(PlayerWakeUpEvent event) {
      fire(event.getEntity(), SharedDestiny.Trigger.SLEEP);
   }

   @SubscribeEvent
   public static void onBreak(BreakEvent event) {
      fire(event.getPlayer(), SharedDestiny.Trigger.BREAK);
   }

   @SubscribeEvent
   public static void onEffect(Added event) {
      if (event.getEffectInstance().getEffect().equals(ModEffects.PURIFICATION)) {
         liftCurse(event.getEntity());
      }
   }

   private static final class Destiny {
      final UUID caster;
      final SharedDestiny.Trigger trigger;
      final float damage;
      long curseLifted = -1L;
      long prophecyLifted = -1L;
      long lastFired = -1L;

      Destiny(UUID caster, SharedDestiny.Trigger trigger, float damage) {
         this.caster = caster;
         this.trigger = trigger;
         this.damage = damage;
      }
   }

   private record Hit(UUID attacker, float amount, long at) {
   }

   public static enum Trigger {
      ATTACK,
      ABILITY,
      JUMP,
      EAT,
      SLEEP,
      BREAK;
   }
}
