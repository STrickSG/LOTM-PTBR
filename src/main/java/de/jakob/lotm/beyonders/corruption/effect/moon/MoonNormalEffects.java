package de.jakob.lotm.beyonders.corruption.effect.moon;

import de.jakob.lotm.beyonders.abilities.moon.MoonCorruption;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class MoonNormalEffects implements CorruptionEffectProvider {
   @Override
   public String getPathway() {
      return "moon";
   }

   @Override
   public CorruptionTier minimumTier() {
      return CorruptionTier.NORMAL;
   }

   @Override
   public void tick(ServerPlayer player, CorruptionTier tier) {
   }

   @SubscribeEvent
   public static void onEat(Finish event) {
      if (!(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      if (event.getItem().getFoodProperties(player) == null) {
         return;
      }
      if (MoonCorruption.tier(player).level() < CorruptionTier.NORMAL.level()) {
         return;
      }
      if (player.getRandom().nextFloat() < 0.05F) {
         player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600, 1));
         MoonUtil.msg(player, "lotm.moon.corruption.hunger");
      }
   }
}
