package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class FightTracker {
   public static final int TIMEOUT = 200;
   private static final Map<UUID, FightTracker.Fight> FIGHTS = new ConcurrentHashMap<>();
   private static final Map<UUID, FightTracker.Fight> LAST = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> PENDING_HITS = new ConcurrentHashMap<>();

   private FightTracker() {
   }

   public static FightTracker.Fight current(ServerPlayer p) {
      return FIGHTS.get(p.getUUID());
   }

   public static FightTracker.Fight currentOrLast(ServerPlayer p) {
      FightTracker.Fight f = FIGHTS.get(p.getUUID());
      return f != null ? f : LAST.get(p.getUUID());
   }

   public static boolean inFight(ServerPlayer p) {
      return FIGHTS.containsKey(p.getUUID());
   }

   private static FightTracker.Fight open(ServerPlayer p) {
      return FIGHTS.computeIfAbsent(p.getUUID(), k -> new FightTracker.Fight(p));
   }

   public static void dodged(ServerPlayer p, String how, @Nullable Entity attacker) {
      if (attacker instanceof LivingEntity enemy && enemy != p && !Relations.isAlly(enemy, p)) {
         FightTracker.Fight f = open(p);
         f.last = p.level().getGameTime();
         f.misses++;
         f.dodges.add(how);
         f.opponents.computeIfAbsent(enemy.getUUID(), k -> new FightTracker.Opponent(enemy)).entity = enemy;
         f.maxEnemies = Math.max(f.maxEnemies, f.opponents.size());
      }
   }

   @Nullable
   public static LivingEntity attackerOf(ServerPlayer p) {
      for (Projectile projectile : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(24.0))) {
         if (projectile.getOwner() instanceof LivingEntity owner && owner != p && !Relations.isAlly(owner, p)) {
            Vec3 velocity = projectile.getDeltaMovement();
            Vec3 toPlayer = p.getBoundingBox().getCenter().subtract(projectile.position());
            if (velocity.lengthSqr() > 0.01 && velocity.normalize().dot(toPlayer.normalize()) > 0.9) {
               return owner;
            }
         }
      }

      FightTracker.Fight f = FIGHTS.get(p.getUUID());
      LivingEntity nearest = null;

      for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32.0))) {
         if (e != p && e.isAlive() && !Relations.isAlly(e, p)) {
            boolean hostile = e instanceof Mob m ? m.getTarget() == p : f != null && f.opponents.containsKey(e.getUUID());
            if (hostile && (!(e.distanceTo(p) > 6.0F) || e.hasLineOfSight(p)) && (nearest == null || e.distanceToSqr(p) < nearest.distanceToSqr(p))) {
               nearest = e;
            }
         }
      }

      return nearest;
   }

   private static ServerPlayer sideOf(Entity attacker, ServerLevel level) {
      if (attacker instanceof ServerPlayer sp) {
         return sp;
      } else {
         UUID owner = Relations.ownerOf(attacker);
         return owner != null && level.getPlayerByUUID(owner) instanceof ServerPlayer sp ? sp : null;
      }
   }

   private static String kindOf(DamageSource src, Entity attacker, ServerPlayer player) {
      if (attacker != player) {
         if (Relations.isMarionetteOf(attacker, player)) {
            return "marionette";
         } else if (attacker instanceof TamableAnimal) {
            return "beast";
         } else {
            return attacker instanceof Player ? "ally" : "summon";
         }
      } else if (src.is(DamageTypeTags.IS_FIRE)) {
         return "fire";
      } else if (src.is(DamageTypes.LIGHTNING_BOLT)) {
         return "lightning";
      } else if (src.is(DamageTypeTags.IS_PROJECTILE) || src.getDirectEntity() instanceof Projectile) {
         return "ranged";
      } else if (!src.is(DamageTypes.INDIRECT_MAGIC) && !src.is(DamageTypes.WITHER) && !src.is(DamageTypes.MAGIC)) {
         if (src.is(DamageTypes.PLAYER_ATTACK) && src.getDirectEntity() == player) {
            return player.getMainHandItem().isEmpty() ? "fists" : "melee";
         } else {
            return "ability";
         }
      } else {
         return "curse";
      }
   }

   public static boolean isWeapon(ItemStack stack) {
      return stack.getItem() instanceof SwordItem
         || stack.getItem() instanceof AxeItem
         || stack.getItem() instanceof TridentItem
         || stack.getItem() instanceof CrossbowItem
         || stack.getItem() instanceof BowItem;
   }

   private static String weaponOf(ItemStack stack, DamageSource src) {
      if (src.getDirectEntity() instanceof Projectile) {
         return src.getDirectEntity() instanceof ThrownTrident ? "trident" : "bow";
      } else if (stack.isEmpty()) {
         return "fist";
      } else if (stack.getItem() instanceof SwordItem) {
         return "sword";
      } else if (stack.getItem() instanceof AxeItem) {
         return "axe";
      } else if (stack.getItem() instanceof TridentItem) {
         return "trident";
      } else if (stack.getItem() instanceof CrossbowItem) {
         return "crossbow";
      } else {
         return stack.getItem() instanceof BowItem ? "bow" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onIncoming(LivingIncomingDamageEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getSource().getEntity() instanceof LivingEntity) {
         PENDING_HITS.merge(p.getUUID(), 1, Integer::sum);
      }
   }

   @SubscribeEvent
   public static void onDamage(Post event) {
      LivingEntity victim = event.getEntity();
      if (victim.level() instanceof ServerLevel level) {
         Entity var11 = event.getSource().getEntity();
         float amount = event.getNewDamage();
         long now = level.getGameTime();
         if (var11 != null) {
            ServerPlayer side = sideOf(var11, level);
            if (side != null && victim != side && !Relations.isAlly(victim, side)) {
               FightTracker.Fight f = open(side);
               f.last = now;
               FightTracker.Opponent o = f.opponents.computeIfAbsent(victim.getUUID(), k -> {
                  FightTracker.Opponent op = new FightTracker.Opponent(victim);
                  op.firstHitUnaware = !(victim instanceof Mob m && m.getTarget() == side);
                  if (victim instanceof Mob mx && mx.getTarget() == null) {
                     op.firstHitUnaware = true;
                  }

                  if (victim instanceof Mob mx) {
                     Vec3 look = victim.getViewVector(1.0F);
                     Vec3 to = side.position().subtract(victim.position()).normalize();
                     if (look.dot(to) > 0.5 && mx.getTarget() == side) {
                        op.firstHitUnaware = false;
                     }
                  }

                  return op;
               });
               o.entity = victim;
               o.struck = true;
               String kind = kindOf(event.getSource(), var11, side);
               f.dealt.merge(kind, amount, Float::sum);
               f.totalDealt += amount;
               if (var11 == side) {
                  f.struckBack = true;
                  f.hits++;
                  if (!side.onGround() && !side.isInWater()) {
                     f.airborneHits++;
                  }

                  if (kind.equals("melee") || kind.equals("fists") || kind.equals("ranged")) {
                     f.weapons.add(weaponOf(side.getMainHandItem(), event.getSource()));
                  }
               }

               f.maxEnemies = Math.max(f.maxEnemies, f.opponents.size());
            }
         }

         if (victim instanceof ServerPlayer p && var11 instanceof LivingEntity la && la != p) {
            PENDING_HITS.computeIfPresent(p.getUUID(), (k, v) -> v > 1 ? v - 1 : null);
            FightTracker.Fight f = open(p);
            f.last = now;
            f.taken += amount;
            f.lastHitBy = la;
            f.lastHitTick = now;
            if (!f.struckBack) {
               f.hitsTakenBeforeStrike++;
            }

            if (!Relations.isAlly(la, p)) {
               f.opponents.computeIfAbsent(la.getUUID(), k -> new FightTracker.Opponent(la)).entity = la;
               f.maxEnemies = Math.max(f.maxEnemies, f.opponents.size());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity dead = event.getEntity();
      if (dead instanceof ServerPlayer p) {
         FIGHTS.remove(p.getUUID());
      } else {
         for (Entry<UUID, FightTracker.Fight> entry : FIGHTS.entrySet()) {
            FightTracker.Opponent o = entry.getValue().opponents.get(dead.getUUID());
            if (o != null) {
               o.dead = true;
               Entity killer = event.getSource().getEntity();
               if (killer != null && dead.level() instanceof ServerLevel level) {
                  ServerPlayer side = sideOf(killer, level);
                  if (side != null && side.getUUID().equals(entry.getKey())) {
                     o.killedByUs = true;
                     entry.getValue().kills++;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEat(Finish event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         FightTracker.Fight f = FIGHTS.get(p.getUUID());
         if (f != null) {
            UseAnim anim = event.getItem().getUseAnimation();
            if (anim == UseAnim.EAT || anim == UseAnim.DRINK) {
               f.healed = true;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onChat(ServerChatEvent event) {
      FightTracker.Fight f = FIGHTS.get(event.getPlayer().getUUID());
      if (f != null) {
         f.chatted = true;
      }
   }

   @SubscribeEvent
   public static void onAbility(AbilityUsedEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getAbility() != null) {
         FightTracker.Fight f = FIGHTS.get(p.getUUID());
         if (f != null) {
            f.abilities.add(event.getAbility().getId());
         }
      }
   }

   @SubscribeEvent
   public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         Integer var7 = PENDING_HITS.remove(p.getUUID());
         FightTracker.Fight f = FIGHTS.get(p.getUUID());
         if (f != null) {
            if (var7 != null && var7 > 0) {
               f.misses = f.misses + var7;
            }

            float hp = p.getHealth() / p.getMaxHealth();
            if (hp < f.minHealth) {
               f.minHealth = hp;
               if (hp < 0.25F && f.lowPos == null) {
                  f.lowPos = p.position();
               }
            }

            if (f.lowPos != null) {
               f.maxRetreat = Math.max(f.maxRetreat, p.position().distanceTo(f.lowPos));
            }

            if (hp < 0.25F) {
               for (FightTracker.Opponent o : f.opponents.values()) {
                  if (o.entity != null && o.entity.isAlive() && o.entity.getHealth() / o.entity.getMaxHealth() > 0.5F) {
                     f.wasLosing = true;
                  }
               }
            }

            if (!Places.inSunlight(p)) {
               f.sunlight = false;
            }

            if (!p.isUnderWater()) {
               f.underwater = false;
            }

            if (p.serverLevel().isRaining() != f.startRaining) {
               f.weatherChanged = true;
            }

            if (p.level().getGameTime() - f.last > 200L) {
               close(p, f);
            }
         }
      }
   }

   private static void close(ServerPlayer p, FightTracker.Fight f) {
      FIGHTS.remove(p.getUUID());
      LAST.put(p.getUUID(), f);
      if (!f.opponents.isEmpty() && p.isAlive()) {
         DayLog.add(p, "fights", 1.0F);
         DayLog.add(p, "kills", f.kills);
         boolean allGone = true;
         boolean anyAlive = false;

         for (FightTracker.Opponent o : f.opponents.values()) {
            LivingEntity e = o.entity;
            boolean alive = e != null && e.isAlive() && !o.dead;
            if (alive) {
               anyAlive = true;
               if (e instanceof Mob m && m.getTarget() == p) {
                  allGone = false;
               }
            }
         }

         if (allGone) {
            LivingEntity strongest = f.strongest();
            if (f.totalDealt <= 0.0F && anyAlive) {
               ActingCtx ctx = new ActingCtx(p, "escape");
               ctx.fight = f;
               ctx.target = strongest;
               ActingEngine.fire(ctx);
            } else {
               DayLog.add(p, "fights_won", 1.0F);
               if (f.weapons.stream().anyMatch(w -> !w.equals("fist"))) {
                  DayLog.add(p, "fights_won_melee", 1.0F);
               }

               f.weapons.forEach(w -> DayLog.addSet(p, "win_weapons", w));
               ActingCtx ctx = new ActingCtx(p, "fight_won");
               ctx.fight = f;
               ctx.target = strongest;
               ActingEngine.fire(ctx);
            }
         }
      }
   }

   public static final class Fight {
      public final long start;
      public long last;
      public final Map<UUID, FightTracker.Opponent> opponents = new HashMap<>();
      public final Map<String, Float> dealt = new HashMap<>();
      public float totalDealt;
      public float taken;
      public float minHealth = 1.0F;
      public boolean healed;
      public Vec3 lowPos;
      public double maxRetreat;
      public int hits;
      public int airborneHits;
      public final Set<String> weapons = new HashSet<>();
      public final Set<String> abilities = new HashSet<>();
      public int hitsTakenBeforeStrike;
      public boolean struckBack;
      public int misses;
      public final Set<String> dodges = new HashSet<>();
      public int kills;
      public boolean wasLosing;
      public boolean chatted;
      public boolean weatherChanged;
      public final boolean startRaining;
      public final boolean startNight;
      public final boolean startDawn;
      public final boolean startDusk;
      public boolean sunlight = true;
      public boolean underwater = true;
      public final Vec3 startPos;
      public int maxEnemies;
      public LivingEntity lastHitBy;
      public long lastHitTick;

      Fight(ServerPlayer p) {
         this.start = p.level().getGameTime();
         this.last = this.start;
         ServerLevel l = p.serverLevel();
         this.startRaining = l.isRaining();
         this.startNight = l.isNight();
         this.startDawn = Places.dawn(l);
         this.startDusk = Places.dusk(l);
         this.startPos = p.position();
      }

      public float share(String kind) {
         return this.totalDealt <= 0.0F ? 0.0F : this.dealt.getOrDefault(kind, 0.0F) / this.totalDealt;
      }

      public float ownedShare() {
         if (this.totalDealt <= 0.0F) {
            return 0.0F;
         } else {
            float own = this.dealt.getOrDefault("marionette", 0.0F)
               + this.dealt.getOrDefault("summon", 0.0F)
               + this.dealt.getOrDefault("beast", 0.0F)
               + this.dealt.getOrDefault("ally", 0.0F);
            return own / this.totalDealt;
         }
      }

      public LivingEntity strongest() {
         LivingEntity best = null;

         for (FightTracker.Opponent o : this.opponents.values()) {
            if (o.entity != null && (best == null || o.entity.getMaxHealth() > best.getMaxHealth())) {
               best = o.entity;
            }
         }

         return best;
      }

      public long duration() {
         return this.last - this.start;
      }
   }

   public static final class Opponent {
      public final UUID id;
      public LivingEntity entity;
      public boolean firstHitUnaware;
      public boolean struck;
      public boolean dead;
      public boolean killedByUs;
      public float startHealthFrac;

      Opponent(LivingEntity e) {
         this.id = e.getUUID();
         this.entity = e;
         this.startHealthFrac = e.getHealth() / e.getMaxHealth();
      }
   }
}
