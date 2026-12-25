package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MoonBats {
   public static final String DISPLAY = "lotm_moon_display_bat";

   private MoonBats() {
   }

   @Nullable
   public static Bat display(ServerLevel level, Vec3 at, int life) {
      Bat bat = (Bat)EntityType.BAT.create(level);
      if (bat == null) {
         return null;
      } else {
         bat.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360.0F, 0.0F);
         bat.setNoAi(true);
         bat.setNoGravity(true);
         bat.setInvulnerable(true);
         bat.setSilent(true);
         bat.setResting(false);
         bat.noPhysics = true;
         bat.getPersistentData().putBoolean("lotm_moon_display_bat", true);
         bat.getPersistentData().putBoolean("lotm_moon_nodrop", true);
         bat.getPersistentData().putLong("lotm_moon_expires", level.getGameTime() + life + 40L);
         level.addFreshEntity(bat);
         return bat;
      }
   }

   public static boolean isDisplay(Entity e) {
      return e.getPersistentData().getBoolean("lotm_moon_display_bat");
   }

   public static void place(Bat bat, Vec3 pos) {
      Vec3 d = pos.subtract(bat.position());
      bat.setDeltaMovement(d);
      if (d.lengthSqr() > 1.0E-4) {
         bat.setYRot((float)(Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F);
      }

      bat.setYHeadRot(bat.getYRot());
      bat.moveTo(pos.x, pos.y, pos.z, bat.getYRot(), 0.0F);
   }

   public static List<Bat> swarm(ServerLevel level, Vec3 center, double radius, int count, int ticks) {
      List<Bat> bats = new ArrayList<>();
      double[] phase = new double[count];
      double[] height = new double[count];
      double[] dist = new double[count];
      double[] speed = new double[count];

      for (int i = 0; i < count; i++) {
         phase[i] = level.random.nextDouble() * Math.PI * 2.0;
         height[i] = 0.4 + level.random.nextDouble() * 2.4;
         dist[i] = radius * (0.3 + level.random.nextDouble() * 0.7);
         speed[i] = (0.12 + level.random.nextDouble() * 0.1) * (level.random.nextBoolean() ? 1 : -1);
         Bat bat = display(level, center.add(Math.cos(phase[i]) * dist[i], height[i], Math.sin(phase[i]) * dist[i]), ticks);
         if (bat != null) {
            bats.add(bat);
         }
      }

      int[] age = new int[]{0};
      ServerScheduler.scheduleForDuration(0, 1, ticks, () -> {
         age[0]++;

         for (int i = 0; i < bats.size(); i++) {
            Bat bat = bats.get(i);
            if (!bat.isAlive()) {
               continue;
            }
            double a = phase[i] + speed[i] * age[0];
            double bob = Math.sin(age[0] * 0.3 + i) * 0.35;
            place(bat, center.add(Math.cos(a) * dist[i], height[i] + bob, Math.sin(a) * dist[i]));
         }
      }, () -> bats.forEach(Entity::discard), level);
      return bats;
   }

   public static void fly(ServerLevel level, Bat bat, Entity to, int ticks, Runnable onArrive) {
      Vec3 start = bat.position();
      double side = (level.random.nextDouble() - 0.5) * 3.0;
      int[] age = new int[]{0};
      boolean[] done = new boolean[]{false};
      ServerScheduler.scheduleForDuration(0, 1, ticks, () -> {
         if (done[0] || !bat.isAlive()) {
            return;
         }
         age[0]++;
         float t = Math.min(1.0F, (float)age[0] / ticks);
         Vec3 end = to.position().add(0.0, to.getBbHeight() * 0.6, 0.0);
         Vec3 line = start.lerp(end, t);
         Vec3 dir = end.subtract(start);
         Vec3 perp = new Vec3(-dir.z, 0.0, dir.x);
         if (perp.lengthSqr() > 1.0E-4) {
            perp = perp.normalize();
         }

         double arc = Math.sin(t * Math.PI);
         place(bat, line.add(perp.scale(side * arc)).add(0.0, arc * 1.5, 0.0));
         if (t >= 1.0F || bat.position().distanceToSqr(end) < 0.6) {
            done[0] = true;
            bat.discard();
            onArrive.run();
         }
      }, () -> {
         if (!done[0]) {
            bat.discard();
            onArrive.run();
         }
      }, level);
   }
}
