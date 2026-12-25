package de.jakob.lotm.beyonders.abilities.moon.blood;

import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonEffects {
   private static final String DIVINE_COOLDOWN = "lotm_moon_divine_heal_at";
   private static final long DIVINE_COOLDOWN_TICKS = 12000L;

   private MoonEffects() {
   }

   public static void grantDivineHealing(LivingEntity entity) {
      long readyAt = entity.getPersistentData().getLong("lotm_moon_divine_heal_at");
      if (entity.level().getGameTime() >= readyAt) {
         entity.addEffect(new MobEffectInstance(ModEffects.DIVINE_HEALING, 60, 0, true, true, true));
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity entity = event.getEntity();
      if (!(entity.level() instanceof ServerLevel level) || !entity.hasEffect(ModEffects.DIVINE_HEALING)) {
         return;
      }
      if (level.getGameTime() >= entity.getPersistentData().getLong("lotm_moon_divine_heal_at")) {
         event.setCanceled(true);
         entity.removeAllEffects();
         entity.setHealth(entity.getMaxHealth());
         entity.getPersistentData().putLong("lotm_moon_divine_heal_at", level.getGameTime() + 12000L);
         FxHandler.playOnBody(level, "giving_life", entity);
         level.sendParticles(MoonUtil.CRIMSON_DUST, entity.getX(), entity.getY(0.5), entity.getZ(), 40, 0.5, 0.8, 0.5, 0.05);
         level.playSound(null, entity.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 0.6F);
         MoonUtil.msg(entity, "lotm.moon.divine_healing");
      }
   }
}
