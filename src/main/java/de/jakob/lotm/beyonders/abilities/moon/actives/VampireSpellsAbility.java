package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.BlackFlame;
import de.jakob.lotm.beyonders.abilities.moon.MoonBats;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class VampireSpellsAbility extends SelectableAbility {
   private static final double SHROUD_RADIUS = 2.6;
   private static final int SHROUD_PROJECTILES = 6;
   private static final double SWARM_RADIUS = 4.5;
   private static final int SWARM_TICKS = 160;
   private static final double COLLECT_RADIUS = 12.0;
   private static final Map<UUID, VampireSpellsAbility.Shroud> SHROUDS = new ConcurrentHashMap<>();

   public VampireSpellsAbility(String id) {
      super(id, 3.0F);
      this.hasOptimalDistance = true;
      this.optimalDistance = 10.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 60.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.vampire_spells.shroud", "ability.lotmcraft.vampire_spells.swarm", "ability.lotmcraft.vampire_spells.collect"};
   }

   @Override
   public String[] getSequenceDependantAbilityNames(int sequence) {
      String[] all = this.getAllAbilityNames();
      return sequence <= 6 ? all : Arrays.copyOf(all, 2);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         switch (selected) {
            case 0:
               this.toggleShroud(server, entity);
               break;
            case 1:
               this.swarm(server, entity);
               break;
            case 2:
               this.collect(server, entity);
         }
      }
   }

   public static boolean shrouded(LivingEntity entity) {
      return SHROUDS.containsKey(entity.getUUID());
   }

   private void toggleShroud(ServerLevel level, LivingEntity entity) {
      if (SHROUDS.remove(entity.getUUID()) != null) {
         dispel(level, entity, "lotm.moon.shroud.off");
      } else if (entity.hasEffect(ModEffects.PURIFICATION)) {
         MoonUtil.fail(entity, this, "lotm.moon.shroud.purified");
      } else {
         int seq = AbilityUtil.getSeqWithArt(entity, this);
         SHROUDS.put(entity.getUUID(), new VampireSpellsAbility.Shroud(seq, 3.0F * this.multiplier(entity), new int[]{0}));
         MoonFx.send(level, MoonFx.Kind.SPHERE, entity.position().add(0.0, 1.0, 0.0), Vec3.ZERO, 2.6F, 655880, 24, entity);
         level.playSound(null, entity.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.2F, 0.5F);
         level.playSound(null, entity.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1.0F, 0.5F);
         MoonUtil.msg(entity, "lotm.moon.shroud.on");
      }
   }

   private static void dispel(ServerLevel level, LivingEntity entity, String key) {
      SHROUDS.remove(entity.getUUID());
      level.sendParticles(MoonUtil.SHADOW_DUST, entity.getX(), entity.getY(0.5), entity.getZ(), 30, 1.0, 0.8, 1.0, 0.05);
      level.playSound(null, entity.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 1.0F, 0.6F);
      MoonUtil.msg(entity, -6090721, key);
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      if (!SHROUDS.isEmpty()) {
         long now = event.getServer().getTickCount();

         for (Entry<UUID, VampireSpellsAbility.Shroud> en : SHROUDS.entrySet()) {
            LivingEntity entity = find(event.getServer(), en.getKey());
            if (entity != null && entity.isAlive()) {
               ServerLevel level = (ServerLevel)entity.level();
               VampireSpellsAbility.Shroud shroud = en.getValue();
               if (entity.hasEffect(ModEffects.PURIFICATION)) {
                  dispel(level, entity, "lotm.moon.shroud.purified");
               } else {
                  Vec3 c = entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);

                  for (Projectile p : level.getEntitiesOfClass(
                     Projectile.class,
                     new AABB(c, c).inflate(2.6),
                     px -> px.isAlive() && px.getOwner() != entity && px.position().distanceToSqr(c) <= 6.760000000000001
                  )) {
                     level.sendParticles(MoonUtil.SHADOW_DUST, p.getX(), p.getY(), p.getZ(), 8, 0.15, 0.15, 0.15, 0.02);
                     p.discard();
                     if (++shroud.eaten()[0] >= 6) {
                        dispel(level, entity, "lotm.moon.shroud.saturated");
                        break;
                     }
                  }

                  if (SHROUDS.containsKey(en.getKey())) {
                     if (now % 20L == 0L) {
                        MoonFx.send(level, MoonFx.Kind.SPHERE, c, Vec3.ZERO, 2.6F, 655880, 24, entity);
                        if (entity instanceof Player player && !player.isCreative()) {
                           float upkeep = BeyonderData.getMaxSpirituality(player) * 0.012F;
                           if (BeyonderData.getSpirituality(player) < upkeep) {
                              dispel(level, entity, "lotm.moon.shroud.off");
                              continue;
                           }

                           BeyonderData.reduceSpirituality(player, upkeep);
                        }
                     }

                     if (now % 4L == 0L) {
                        double a = level.random.nextDouble() * Math.PI * 2.0;
                        level.sendParticles(
                           MoonUtil.SHADOW_DUST,
                           c.x + Math.cos(a) * 2.6 * 0.8,
                           c.y + (level.random.nextDouble() - 0.4) * 1.6,
                           c.z + Math.sin(a) * 2.6 * 0.8,
                           1,
                           0.1,
                           0.1,
                           0.1,
                           0.0
                        );
                     }

                     if (now % 10L == 0L) {
                        for (LivingEntity e : level.getEntitiesOfClass(
                           LivingEntity.class,
                           new AABB(c, c).inflate(2.6),
                           ex -> ex != entity
                              && ex.isAlive()
                              && ex.position().distanceToSqr(entity.position()) <= 6.760000000000001
                              && AbilityUtil.mayTarget(entity, ex)
                              && !AllyUtil.areAllies(entity, ex)
                        )) {
                           e.hurt(ModDamageTypes.source(level, ModDamageTypes.DARKNESS, entity), shroud.damage());
                        }
                     }
                  }
               }
            } else {
               SHROUDS.remove(en.getKey());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onIncoming(LivingIncomingDamageEvent event) {
      LivingEntity e = event.getEntity();
      if (e.level().isClientSide || !shrouded(e)) {
         return;
      }
      if (event.getSource().is(ModDamageTypes.PURIFICATION)) {
         dispel((ServerLevel)e.level(), e, "lotm.moon.shroud.purified");
      }
   }

   private static LivingEntity find(MinecraftServer server, UUID id) {
      Player player = server.getPlayerList().getPlayer(id);
      if (player != null) {
         return player;
      } else {
         for (ServerLevel l : server.getAllLevels()) {
            if (l.getEntity(id) instanceof LivingEntity living) {
               return living;
            }
         }

         return null;
      }
   }

   private void swarm(ServerLevel level, LivingEntity entity) {
      Vec3 target = AbilityUtil.getTargetLocation(entity, 24, 1.4F);
      Vec3 c = new Vec3(target.x, Math.floor(target.y), target.z);
      int seq = AbilityUtil.getSeqWithArt(entity, this);
      boolean burning = seq <= 6;
      float damage = 4.0F * this.multiplier(entity);
      MoonFx.send(level, MoonFx.Kind.SPHERE, c.add(0.0, 1.2, 0.0), 4.5F, 655880, 160);
      MoonBats.swarm(level, c, 4.5, 14, 160);
      level.playSound(null, entity.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 1.5F, 0.6F);
      int[] tick = new int[]{0};
      ServerScheduler.scheduleForDuration(
         0,
         1,
         160,
         () -> {
            int turn = tick[0]++ % 10;
            if (turn == 0 && level.random.nextInt(3) == 0) {
               level.playSound(null, c.x, c.y + 1.0, c.z, SoundEvents.BAT_AMBIENT, SoundSource.PLAYERS, 1.0F, 0.7F + level.random.nextFloat() * 0.4F);
            }

            for (LivingEntity e : level.getEntitiesOfClass(
               LivingEntity.class,
               new AABB(c, c).inflate(4.5, 3.5, 4.5),
               ex -> ex.getId() % 10 == turn
                  && ex != entity
                  && ex.isAlive()
                  && !MoonBats.isDisplay(ex)
                  && ex.position().distanceToSqr(c.x, ex.getY(), c.z) <= 20.25
                  && AbilityUtil.mayTarget(entity, ex)
                  && !AllyUtil.areAllies(entity, ex)
            )) {
               e.invulnerableTime = 0;
               if (burning) {
                  e.hurt(ModDamageTypes.source(level, ModDamageTypes.BLACK_FLAME, entity), damage * 1.25F);
                  BlackFlame.ignite(e, entity, 80, damage * 0.5F, seq);
               } else {
                  e.hurt(ModDamageTypes.source(level, ModDamageTypes.PHYSICAL_BASED, entity), damage);
               }

               level.sendParticles(MoonUtil.BLOOD_DUST, e.getX(), e.getY(0.6), e.getZ(), 3, 0.3, 0.3, 0.3, 0.01);
            }
         },
         level
      );
   }

   private void collect(ServerLevel level, LivingEntity entity) {
      List<ItemEntity> items = level.getEntitiesOfClass(
         ItemEntity.class, entity.getBoundingBox().inflate(12.0), i -> i.isAlive() && !i.hasPickUpDelay() && i.distanceTo(entity) <= 12.0
      );
      if (items.isEmpty()) {
         MoonUtil.fail(entity, this, "lotm.moon.collect.nothing");
      } else {
         level.playSound(null, entity.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 1.2F, 0.9F);
         int n = 0;

         for (ItemEntity item : items) {
            if (n++ >= 24) {
               break;
            }

            ItemStack stack = item.getItem().copy();
            Vec3 at = item.position().add(0.0, 0.3, 0.0);
            item.discard();
            level.sendParticles(MoonUtil.SHADOW_DUST, at.x, at.y, at.z, 6, 0.15, 0.15, 0.15, 0.02);
            Bat bat = MoonBats.display(level, at, 80);
            Runnable give = () -> {
               if (entity instanceof Player p) {
                  if (!p.getInventory().add(stack)) {
                     p.drop(stack, false);
                  }
               } else {
                  level.addFreshEntity(new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), stack));
               }
            };
            if (bat == null) {
               give.run();
            } else {
               MoonBats.fly(level, bat, entity, 16 + level.random.nextInt(14), give);
            }
         }
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      if (!NPCAI.attack(entity, 20.0)) {
         return -1;
      } else {
         return !shrouded(entity) && NPCAI.attack(entity, 6.0) ? 0 : 1;
      }
   }

   private record Shroud(int seq, float damage, int[] eaten) {
   }
}
