package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MoonLife {
   public static final int DURATION = 200;
   private static final float YEARS_PER_PERSON = 20.0F;
   private static final double RADIUS = 1.8;

   private MoonLife() {
   }

   public static boolean spawnBlessing(ServerLevel level, LivingEntity caster, Vec3 pos) {
      if (MoonState.poolEmpty(caster)) {
         MoonUtil.msg(caster, -6090721, "lotm.moon.lifespan.empty");
         return false;
      } else {
         MoonFx.send(level, MoonFx.Kind.SIGIL, pos, 2.2F, 15755904, 200);
         level.playSound(null, BlockPos.containing(pos), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.4F);
         Set<UUID> blessed = new HashSet<>();
         ServerScheduler.scheduleForDuration(
            0,
            5,
            200,
            () -> {
               for (LivingEntity e : level.getEntitiesOfClass(
                  LivingEntity.class,
                  new AABB(pos, pos).inflate(1.8, 2.0, 1.8),
                  ex -> ex.isAlive() && ex.position().distanceToSqr(pos.x, ex.getY(), pos.z) <= 3.24
               )) {
                  if (!blessed.contains(e.getUUID())) {
                     float age = TwilightAging.years(e);
                     if (!(age <= 0.01F)) {
                        float granted = MoonState.takeYears(caster, Math.min(age, 20.0F));
                        if (granted <= 0.0F) {
                           MoonUtil.msg(caster, -6090721, "lotm.moon.lifespan.empty");
                           return;
                        }

                        blessed.add(e.getUUID());
                        TwilightAging.setYears(e, age - granted);
                        MoonFx.send(level, MoonFx.Kind.FLASH, e.position().add(0.0, e.getBbHeight() * 0.5, 0.0), 0.9F, 15755904, 16);
                        level.playSound(null, e.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.6F);
                        MoonUtil.msg(e, "lotm.moon.lifespan.granted", Math.round(granted));
                     }
                  }
               }
            },
            level
         );
         return true;
      }
   }
}
