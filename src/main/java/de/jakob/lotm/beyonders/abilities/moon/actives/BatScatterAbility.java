package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonBats;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class BatScatterAbility extends ToggleAbility {
   public static final String OWNER = "lotm_bat_scatter_owner";
   private static final int COUNT = 30;
   private static final double SPREAD = 30.0;
   private static final double LEASH = 50.0;
   private static final int FLY_OUT = 30;
   private static final int CONVERGE = 60;
   private static final Map<UUID, BatScatterAbility.Scatter> ACTIVE = new ConcurrentHashMap<>();

   public BatScatterAbility(String id) {
      super(id);
      this.clientTicks = false;
      this.tickRate = 1;
      this.canBeShared = false;
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 2.0F;
   }

   public static boolean scattered(LivingEntity entity) {
      return ACTIVE.containsKey(entity.getUUID());
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) {
         return;
      }
      if (ACTIVE.containsKey(player.getUUID())) {
         return;
      }
      BatScatterAbility.Scatter scatter = new BatScatterAbility.Scatter(player.position(), player.getAbilities().mayfly);
      Vec3 c = player.position().add(0.0, 1.0, 0.0);

      for (int i = 0; i < 30; i++) {
         Bat bat = (Bat)EntityType.BAT.create(server);
         if (bat == null) {
            continue;
         }
         double yaw = server.random.nextDouble() * Math.PI * 2.0;
         double pitch = (server.random.nextDouble() - 0.3) * 0.9;
         Vec3 dir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
         Vec3 spawn = c.add(dir.scale(0.6 + i % 5 * 0.35));
         bat.moveTo(spawn.x, spawn.y, spawn.z, (float)Math.toDegrees(yaw), 0.0F);
         bat.setNoAi(true);
         bat.setNoGravity(true);
         bat.setResting(false);
         bat.noPhysics = true;
         bat.getPersistentData().putUUID("lotm_bat_scatter_owner", player.getUUID());
         bat.getPersistentData().putBoolean("lotm_moon_nodrop", true);
         bat.getPersistentData().putLong("lotm_moon_expires", server.getGameTime() + 36000L);
         server.addFreshEntity(bat);
         scatter.bats.add(bat);
         scatter.anchors.add(c.add(dir.scale(30.0 * (0.35 + server.random.nextDouble() * 0.65))));
      }

      if (scatter.bats.isEmpty()) {
         return;
      }
      scatter.anchors.set(0, c.add(player.getLookAngle().scale(6.0)));
      ACTIVE.put(player.getUUID(), scatter);
      TransformationComponent t = (TransformationComponent)player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      t.setTransformedAndSync(true, player);
      t.setTransformationIndexAndSync(TransformationComponent.TransformationType.BAT_SCATTER, player);
      player.getAbilities().mayfly = true;
      player.getAbilities().flying = true;
      player.onUpdateAbilities();
      server.sendParticles(MoonUtil.SHADOW_DUST, c.x, c.y, c.z, 40, 0.6, 0.8, 0.6, 0.08);
      server.playSound(null, player.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 2.0F, 0.6F);
      MoonUtil.msg(player, -2562817, "lotm.moon.scatter.start");
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) {
         return;
      }
      BatScatterAbility.Scatter s = ACTIVE.get(player.getUUID());
      if (s == null || s.converging) {
         return;
      }
      s.age++;
      if (s.switchCooldown > 0) {
         s.switchCooldown--;
      }

      player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false, false));
      Bat before = s.current();

      for (int i = s.bats.size() - 1; i >= 0; i--) {
         if (!s.bats.get(i).isAlive()) {
            s.bats.remove(i);
            s.anchors.remove(i);
            if (i < s.controlled) {
               s.controlled--;
            }
         }
      }

      if (s.bats.isEmpty()) {
         ACTIVE.remove(player.getUUID());
         restore(player, s);
         player.setInvulnerable(false);
         player.kill();
         return;
      }
      if (before == null || !before.isAlive()) {
         s.controlled = Math.floorMod(s.controlled, s.bats.size());
         jumpTo(player, s.current());
         MoonUtil.msg(player, -6090721, "lotm.moon.scatter.lost", s.bats.size());
      }

      if (s.bats.size() == 1 && s.age > 30) {
         this.cancel(server, player);
         return;
      }
      Vec3 off = player.position().subtract(s.origin);
      if (off.length() > 50.0) {
         Vec3 back = s.origin.add(off.normalize().scale(50.0));
         player.teleportTo(back.x, back.y, back.z);
      }

      float t = Math.min(1.0F, s.age / 30.0F);

      for (int i = 0; i < s.bats.size(); i++) {
         Bat bat = s.bats.get(i);
         bat.setInvisible(i == s.controlled);
         if (i == s.controlled) {
            MoonBats.place(bat, player.position().add(0.0, 0.4, 0.0));
            bat.setYRot(player.getYRot());
         } else {
            Vec3 anchor = s.anchors.get(i);
            Vec3 target;
            if (t < 1.0F) {
               target = s.origin.add(0.0, 1.0, 0.0).lerp(anchor, ease(t));
            } else {
               double a = s.age * 0.15 + i;
               target = anchor.add(Math.cos(a) * 1.2, Math.sin(a * 1.7) * 0.4, Math.sin(a) * 1.2);
            }

            MoonBats.place(bat, target);
         }
      }

      player.resetFallDistance();
      if (s.age % 30 == 0) {
         server.playSound(null, player.blockPosition(), SoundEvents.BAT_AMBIENT, SoundSource.PLAYERS, 0.5F, 1.0F);
      }
   }

   public static void switchBat(ServerPlayer player) {
      BatScatterAbility.Scatter s = ACTIVE.get(player.getUUID());
      if (s == null || s.converging || s.switchCooldown > 0 || s.bats.size() <= 1) {
         return;
      }
      s.switchCooldown = 10;
      s.controlled = (s.controlled + 1) % s.bats.size();
      jumpTo(player, s.current());
   }

   private static float ease(float t) {
      return 1.0F - (1.0F - t) * (1.0F - t);
   }

   private static void jumpTo(ServerPlayer player, Bat bat) {
      if (bat == null) {
         return;
      }
      player.teleportTo(bat.getX(), bat.getY() - 0.4, bat.getZ());
      player.serverLevel().sendParticles(MoonUtil.SHADOW_DUST, bat.getX(), bat.getY(), bat.getZ(), 10, 0.2, 0.2, 0.2, 0.02);
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) {
         return;
      }
      BatScatterAbility.Scatter s = ACTIVE.get(player.getUUID());
      if (s == null || s.converging) {
         return;
      }
      s.converging = true;
      Bat lead = s.current();
      Vec3 meet = lead != null ? lead.position() : player.position();
      List<Bat> bats = new ArrayList<>(s.bats);
      List<Vec3> from = new ArrayList<>();

      for (Bat b : bats) {
         from.add(b.position());
      }

      int[] age = new int[]{0};
      MoonUtil.msg(player, -2562817, "lotm.moon.scatter.converge");
      ServerScheduler.scheduleForDuration(0, 1, 60, () -> {
         age[0]++;
         if (player.isRemoved()) {
            return;
         }
         float t = Math.min(1.0F, age[0] / 60.0F);
         player.teleportTo(meet.x, meet.y - 0.4, meet.z);
         player.setDeltaMovement(Vec3.ZERO);
         player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false, false));

         for (int i = 0; i < bats.size(); i++) {
            Bat b = bats.get(i);
            if (!b.isAlive()) {
               continue;
            }
            MoonBats.place(b, from.get(i).lerp(meet, ease(t)));
         }
      }, () -> {
         int alive = 0;

         for (Bat b : bats) {
            if (b.isAlive()) {
               alive++;
            }

            b.discard();
         }

         ACTIVE.remove(player.getUUID());
         restore(player, s);
         if (player.isRemoved()) {
            return;
         }
         if (alive <= 0) {
            player.kill();
            return;
         }
         player.setHealth(Math.max(1.0F, player.getMaxHealth() * Math.min(1.0F, alive / 30.0F)));
         server.sendParticles(MoonUtil.SHADOW_DUST, meet.x, meet.y, meet.z, 50, 0.5, 0.9, 0.5, 0.06);
         server.playSound(null, player.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 1.6F, 1.1F);
      }, server);
   }

   private static void restore(ServerPlayer player, BatScatterAbility.Scatter s) {
      TransformationComponent t = (TransformationComponent)player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      if (t.isTransformed() && t.getTransformationIndex() == TransformationComponent.TransformationType.BAT_SCATTER.getIndex()) {
         t.setTransformedAndSync(false, player);
      }

      if (!s.couldFly && !player.isCreative() && !player.isSpectator()) {
         player.getAbilities().mayfly = false;
         player.getAbilities().flying = false;
         player.onUpdateAbilities();
      }

      player.removeEffect(MobEffects.INVISIBILITY);
      player.resetFallDistance();

      for (Bat b : s.bats) {
         b.discard();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDamage(LivingIncomingDamageEvent event) {
      LivingEntity e = event.getEntity();
      if (e.level().isClientSide) {
         return;
      }
      if (scattered(e)) {
         event.setCanceled(true);
         return;
      }
      if (e instanceof Bat bat && bat.getPersistentData().hasUUID("lotm_bat_scatter_owner")) {
         Entity src = event.getSource().getEntity();
         if (src != null
            && (
               src.getUUID().equals(bat.getPersistentData().getUUID("lotm_bat_scatter_owner"))
                  || src.getPersistentData().hasUUID("lotm_bat_scatter_owner")
            )) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onAttack(AttackEntityEvent event) {
      if (scattered(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onUse(RightClickItem event) {
      if (scattered(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return false;
   }

   public static boolean blocksAbilities(LivingEntity entity) {
      return entity instanceof Player && scattered(entity);
   }

   private static final class Scatter {
      final Vec3 origin;
      final List<Bat> bats = new ArrayList<>();
      final List<Vec3> anchors = new ArrayList<>();
      final boolean couldFly;
      int controlled;
      int age;
      int switchCooldown;
      boolean converging;

      Scatter(Vec3 origin, boolean couldFly) {
         this.origin = origin;
         this.couldFly = couldFly;
      }

      Bat current() {
         return this.controlled >= 0 && this.controlled < this.bats.size() ? this.bats.get(this.controlled) : null;
      }
   }
}
