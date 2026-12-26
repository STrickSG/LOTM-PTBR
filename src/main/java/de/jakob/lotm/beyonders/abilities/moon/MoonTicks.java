package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.beyonders.abilities.moon.actives.AdvanceAnimalAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.AnimalSensesAbility;
import de.jakob.lotm.beyonders.abilities.moon.actives.MoonLifeAuthorityAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonTicks {
   public static final String EXPIRES = "lotm_moon_expires";

   private MoonTicks() {
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      if (event.getServer().getTickCount() % 20 == 0) {
         AnimalSensesAbility.tick(event.getServer());
      }
   }

   @SubscribeEvent
   public static void onEntityTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
      if (event.getEntity() instanceof LivingEntity living && !living.level().isClientSide && living.tickCount % 20 == 0) {
         MoonLifeAuthorityAbility.tickAggravated(living);
         MoonLifeAuthorityAbility.tickEvolved(living);
         if (living instanceof Mob mob) {
            AnimalSensesAbility.tickMob(mob);
            AdvanceAnimalAbility.tickDecline(mob);
            long expires = mob.getPersistentData().getLong("lotm_moon_expires");
            if (expires > 0L && mob.level().getGameTime() >= expires && mob.level() instanceof ServerLevel level) {
               level.sendParticles(MoonUtil.SHADOW_DUST, mob.getX(), mob.getY(0.5), mob.getZ(), 14, 0.3, 0.5, 0.3, 0.02);
               mob.discard();
            }
         }
      }
   }
}
