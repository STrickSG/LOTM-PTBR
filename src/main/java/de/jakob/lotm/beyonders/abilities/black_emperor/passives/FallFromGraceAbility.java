package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import de.jakob.lotm.util.BeyonderData;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber
public class FallFromGraceAbility extends PassiveAbility {
   public static final String ID = "fall_from_grace_ability";
   private static final String PUNISHED_UNTIL = "FALL_FROM_GRACE_UNTIL";
   private static final int PUNISH_TICKS = 120;
   private static final int REPEAT_TICKS = 160;

   public FallFromGraceAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return Map.of("black_emperor", 4);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity emperor = event.getEntity();
      if (emperor.level().isClientSide()) {
         return;
      }
      if (!ErrorUtil.hasPassive(emperor, "fall_from_grace_ability")) {
         return;
      }
      if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) {
         return;
      }
      if (attacker == emperor) {
         return;
      }
      if (event.getAmount() <= 0.0F) {
         return;
      }
      if (BeyonderData.getSequence(attacker) < BeyonderData.getSequence(emperor)) {
         return;
      }
      long now = emperor.level().getGameTime();
      if (attacker.getPersistentData().getLong("FALL_FROM_GRACE_UNTIL") > now) {
         return;
      }
      attacker.getPersistentData().putLong("FALL_FROM_GRACE_UNTIL", now + 160L);

      for (MobEffectInstance instance : AuthoritySupport.effectsOf(attacker, MobEffectCategory.BENEFICIAL)) {
         attacker.removeEffect(instance.getEffect());
      }

      attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1, false, true, true));
      attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 0, false, true, true));
      if (attacker instanceof ServerPlayer player && BeyonderData.isBeyonder(player)) {
         BeyonderData.reduceSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.05F);
      }

      AuthoritySupport.negationBurst(attacker);
      AuthoritySupport.bar(attacker, "lotm.black_emperor.fall_from_grace.your_blow_drags_you_down");
   }
}
