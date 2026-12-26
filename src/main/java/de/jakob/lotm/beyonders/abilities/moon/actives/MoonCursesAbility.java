package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.beyonders.abilities.moon.curses.SharedDestiny;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class MoonCursesAbility extends SelectableAbility {
   private static final int CURSE_WINDOW = 50;
   private static final int LOCK_TICKS = 40;
   private static final int SEAL_TICKS = 400;
   private static final int NECK_TICKS = 80;
   private static final Map<UUID, UUID> LOCKING = new ConcurrentHashMap<>();

   public MoonCursesAbility(String id) {
      super(id, 20.0F, "curse");
      this.hasOptimalDistance = true;
      this.optimalDistance = 16.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 260.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.moon_curses.gaze",
         "ability.lotmcraft.moon_curses.sealing",
         "ability.lotmcraft.moon_curses.blood",
         "ability.lotmcraft.moon_curses.break_neck",
         "ability.lotmcraft.moon_curses.share_destiny"
      };
   }

   @Override
   public String[] getSequenceDependantAbilityNames(int sequence) {
      String[] all = this.getAllAbilityNames();
      return sequence <= 1 ? all : Arrays.copyOf(all, 3);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         switch (selected) {
            case 0:
               this.lockOn(server, entity, target -> this.gaze(server, entity, target));
               break;
            case 1:
               this.lockOn(server, entity, target -> this.sealingGaze(server, entity, target));
               break;
            case 2:
               this.bloodCurse(server, entity);
               break;
            case 3:
               this.lockOn(server, entity, target -> this.breakNeck(server, entity, target));
               break;
            case 4:
               this.shareDestiny(server, entity);
         }
      }
   }

   private boolean free(LivingEntity entity) {
      return AbilityUtil.getSeqWithArt(entity, this) <= 1;
   }

   private void hurt(LivingEntity entity, LivingEntity target, Runnable hit) {
      if (this.free(entity)) {
         SubstitutionHelper.bypass(target, hit);
      } else {
         hit.run();
      }
   }

   private void lockOn(ServerLevel level, LivingEntity entity, Consumer<LivingEntity> then) {
      LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 1.4F, true);
      if (target == null) {
         MoonUtil.fail(entity, this, "lotm.moon.no_target");
      } else if (!LOCKING.containsKey(entity.getUUID())) {
         LOCKING.put(entity.getUUID(), target.getUUID());
         MoonFx.send(level, MoonFx.Kind.EYE, target.position().add(0.0, target.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.4F, 655880, 40, target);
         int[] age = new int[]{0};
         boolean[] broken = new boolean[]{false};
         ServerScheduler.scheduleForDuration(0, 1, 40, () -> {
            if (!broken[0]) {
               age[0]++;
               if (entity.isAlive() && target.isAlive() && looking(entity, target)) {
                  if (age[0] % 10 == 0) {
                     AbilityUtil.sendActionBar(entity, Component.translatable("lotm.moon.curse.connecting").withColor(-6090721));
                  }
               } else {
                  broken[0] = true;
                  MoonUtil.fail(entity, this, "lotm.moon.curse.lost_sight");
               }
            }
         }, () -> {
            LOCKING.remove(entity.getUUID());
            if (!broken[0] && entity.isAlive() && target.isAlive()) {
               then.accept(target);
            }
         }, level);
      }
   }

   private static boolean looking(LivingEntity entity, LivingEntity target) {
      Vec3 to = target.getEyePosition().subtract(entity.getEyePosition());
      double dist = to.length();
      return !(dist > 40.0) && !(dist < 0.01) ? entity.getLookAngle().dot(to.scale(1.0 / dist)) > 0.93 && entity.hasLineOfSight(target) : dist < 0.01;
   }

   private void gaze(ServerLevel level, LivingEntity entity, LivingEntity target) {
      if (!this.free(entity)) {
         entity.hurt(level.damageSources().magic(), 10.0F);
         entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
      }

      MoonFx.send(level, MoonFx.Kind.EYE, target.position().add(0.0, target.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.7F, 14688314, 40, target);
      level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.5F, 0.5F);
      level.playSound(null, entity.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.5F, 1.4F);
      target.hurt(ModDamageTypes.source(level, ModDamageTypes.EVIL_BASED, entity), 40.0F * this.multiplier(entity) * this.damageScale(entity));
      target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 600, 0), entity);
      MoonActing.cursed(entity, target);
   }

   private void sealingGaze(ServerLevel level, LivingEntity entity, LivingEntity target) {
      if (!this.free(entity)) {
         entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
      }

      target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 400, 0), entity);
      MoonFx.send(level, MoonFx.Kind.EYE, target.position().add(0.0, target.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.7F, 655880, 40, target);
      level.playSound(null, target.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 0.8F, 0.4F);
      level.playSound(null, target.blockPosition(), (SoundEvent)SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.2F, 0.5F);
      BlockPos base = target.blockPosition();
      List<BlockPos> placed = new ArrayList<>();
      int half = target.getBbWidth() > 1.2F ? 2 : 1;
      int height = (int)Math.ceil(target.getBbHeight()) + 1;

      for (int dx = -half; dx <= half; dx++) {
         for (int dz = -half; dz <= half; dz++) {
            for (int dy = -1; dy <= height; dy++) {
               boolean shell = Math.abs(dx) == half || Math.abs(dz) == half || dy == -1 || dy == height;
               if (shell) {
                  BlockPos p = base.offset(dx, dy, dz);
                  BlockState state = level.getBlockState(p);
                  if (state.isAir() || state.canBeReplaced()) {
                     level.setBlock(p, Blocks.BARRIER.defaultBlockState(), 3);
                     placed.add(p);
                  }
               }
            }
         }
      }

      Vec3 center = Vec3.atBottomCenterOf(base);
      double r = half + 0.5;
      ServerScheduler.scheduleForDuration(
         0,
         4,
         400,
         () -> {
            for (int i = 0; i < 10; i++) {
               double ex = level.random.nextBoolean() ? r : -r;
               double ez = (level.random.nextDouble() * 2.0 - 1.0) * r;
               if (level.random.nextBoolean()) {
                  double t = ex;
                  ex = ez;
                  ez = t;
               }

               level.sendParticles(
                  MoonUtil.SHADOW_DUST, center.x + ex, center.y - 0.5 + level.random.nextDouble() * (height + 1.5), center.z + ez, 1, 0.0, 0.05, 0.0, 0.0
               );
            }

            level.sendParticles(ParticleTypes.SQUID_INK, center.x, center.y + height + 0.4, center.z, 2, r * 0.6, 0.05, r * 0.6, 0.0);
         },
         () -> {
            for (BlockPos px : placed) {
               if (level.getBlockState(px).is(Blocks.BARRIER)) {
                  level.setBlock(px, Blocks.AIR.defaultBlockState(), 3);
               }
            }

            level.playSound(null, base, (SoundEvent)SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 0.8F, 1.3F);
         },
         level
      );
      MoonActing.cursed(entity, target);
   }

   private void breakNeck(ServerLevel level, LivingEntity entity, LivingEntity target) {
      Vec3 hold = target.position().add(0.0, 1.6, 0.0);
      float dot = 4.0F * this.multiplier(entity);
      boolean lethal = !BeyonderData.isBeyonder(target) || BeyonderData.getSequence(target) > 4;
      float burst = 90.0F * this.multiplier(entity);
      MoonFx.send(level, MoonFx.Kind.EYE, target.position().add(0.0, target.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.7F, 14688314, 80, target);
      level.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.0F, 0.5F);
      int[] age = new int[]{0};
      ServerScheduler.scheduleForDuration(
         0,
         1,
         80,
         () -> {
            if (target.isAlive()) {
               age[0]++;
               target.teleportTo(hold.x, hold.y, hold.z);
               target.setDeltaMovement(Vec3.ZERO);
               target.hurtMarked = true;
               target.resetFallDistance();
               if (age[0] % 10 == 0) {
                  target.invulnerableTime = 0;
                  this.hurt(entity, target, () -> target.hurt(ModDamageTypes.source(level, ModDamageTypes.PHYSICAL_BASED, entity), dot));
                  level.playSound(null, target.blockPosition(), SoundEvents.SKELETON_STEP, SoundSource.HOSTILE, 1.0F, 0.5F + age[0] / 80.0F);
               }
            }
         },
         () -> {
            if (target.isAlive()) {
               target.invulnerableTime = 0;
               level.playSound(null, target.blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 1.4F, 1.6F);
               level.sendParticles(MoonUtil.BLOOD_DUST, target.getX(), target.getEyeY(), target.getZ(), 30, 0.2, 0.2, 0.2, 0.05);
               this.hurt(
                  entity,
                  target,
                  () -> target.hurt(
                     ModDamageTypes.source(level, ModDamageTypes.PHYSICAL_BASED, entity), lethal ? Math.max(burst, target.getMaxHealth() * 4.0F) : burst
                  )
               );
               if (lethal && target.isAlive() && !(target instanceof Player p && p.isCreative())) {
                  target.kill();
               }

               MoonActing.cursed(entity, target);
            }
         },
         level
      );
   }

   private void shareDestiny(ServerLevel level, LivingEntity entity) {
      UUID id = SharedDestiny.lastAttacker(entity);
      LivingEntity target = id == null ? null : find(level, id);
      if (target != null && target != entity) {
         float damage = SharedDestiny.recentDamage(entity, id) * this.multiplier(entity);
         if (!SharedDestiny.bind(entity, target, damage)) {
            MoonUtil.fail(entity, this, "lotm.moon.destiny.no_damage");
         } else {
            MoonFx.send(level, MoonFx.Kind.SIGIL, entity.position().add(0.0, 0.05, 0.0), 2.5F, 9046554, 30);
            if (target.level() instanceof ServerLevel tl) {
               MoonFx.send(tl, MoonFx.Kind.EYE, target.position().add(0.0, target.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.55F, 9059008, 60, target);
               tl.playSound(null, target.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.0F, 0.5F);
            }

            MoonActing.cursed(entity, target);
         }
      } else {
         MoonUtil.fail(entity, this, "lotm.moon.destiny.no_attacker");
      }
   }

   private void bloodCurse(ServerLevel level, LivingEntity entity) {
      ItemStack blood = entity.getOffhandItem();
      if (!MoonBlood.isBlood(blood)) {
         MoonUtil.fail(entity, this, "lotm.moon.curse.no_blood");
      } else {
         UUID id = MoonBlood.owner(blood);
         LivingEntity target = id == null ? null : find(level, id);
         if (!(entity instanceof Player p && p.getAbilities().instabuild)) {
            blood.shrink(1);
         }

         if (target != null && target != entity) {
            int seq = AbilityUtil.getSeqWithArt(entity, this);
            if (!this.free(entity)) {
               entity.igniteForSeconds(4.0F);
               entity.hurt(level.damageSources().onFire(), 6.0F);
               level.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY(0.5), entity.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
               level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
            }

            if (AbilityUtil.isTargetSignificantlyStronger(seq, BeyonderData.getSequence(target))) {
               entity.hurt(ModDamageTypes.source(level, ModDamageTypes.CURSE, entity), 12.0F);
               MoonUtil.msg(entity, -6090721, "lotm.moon.curse.backlash");
            } else {
               if (target.level() instanceof ServerLevel tl) {
                  MoonFx.send(tl, MoonFx.Kind.EYE, target.position().add(0.0, target.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.55F, 9046554, 60, target);
                  tl.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.2F, 0.6F);
               }

               MoonUtil.msg(entity, "lotm.moon.curse.descending", target.getDisplayName());
               if (target instanceof Player victim) {
                  MoonUtil.msg(victim, -6090721, "lotm.moon.curse.felt");
               }

               float damage = 18.0F * (1.0F + 0.35F * Math.max(0, 4 - seq)) * this.multiplier(entity);
               ServerScheduler.scheduleDelayed(
                  50,
                  () -> {
                     if (target.isAlive() && target.level() instanceof ServerLevel tl) {
                        Location var7x = new Location(target.position(), tl);
                        if (!target.hasEffect(ModEffects.PURIFICATION)
                           && !InteractionHandler.isInteractionPossible(var7x, "purification", seq)
                           && !InteractionHandler.isInteractionPossible(var7x, "cleansing", seq)) {
                           this.hurt(entity, target, () -> target.hurt(ModDamageTypes.source(tl, ModDamageTypes.CURSE, entity), damage));
                           target.addEffect(new MobEffectInstance(MobEffects.WITHER, 160, 1), entity);
                           target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1), entity);
                           target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1), entity);
                           MoonFx.send(tl, MoonFx.Kind.FLASH, target.position().add(0.0, target.getBbHeight() * 0.6, 0.0), 1.2F, 9046554, 14);
                           tl.playSound(null, target.blockPosition(), (SoundEvent)SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.5F, 0.5F);
                           MoonActing.cursed(entity, target);
                        } else {
                           MoonUtil.msg(entity, -6090721, "lotm.moon.curse.intercepted", target.getDisplayName());
                        }
                     }
                  },
                  level
               );
            }
         } else {
            MoonUtil.msg(entity, -6090721, "lotm.moon.curse.no_target");
         }
      }
   }

   @Nullable
   private static LivingEntity find(ServerLevel level, UUID id) {
      Player player = level.getServer().getPlayerList().getPlayer(id);
      if (player != null) {
         return player;
      } else {
         for (ServerLevel l : level.getServer().getAllLevels()) {
            if (l.getEntity(id) instanceof LivingEntity living && living.isAlive()) {
               return living;
            }
         }

         return null;
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      if (!NPCAI.attack(entity, 28.0)) {
         return -1;
      } else if (AbilityUtil.getSeqWithArt(entity, this) <= 1) {
         return entity.getRandom().nextBoolean() ? 3 : 1;
      } else {
         return entity.getHealth() > 16.0F ? 0 : 1;
      }
   }
}
