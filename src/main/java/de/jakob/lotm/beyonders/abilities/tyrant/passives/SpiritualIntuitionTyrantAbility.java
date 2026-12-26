package de.jakob.lotm.beyonders.abilities.tyrant.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class SpiritualIntuitionTyrantAbility extends PassiveAbility {
   public static final String ID = "spiritual_intuition_tyrant_ability";
   private static final double RANGE = 10.0;
   private static final double FAR_RANGE = 50.0;
   private static final int COOLDOWN = 1200;
   private static final int COLOR = 4161496;
   private static final Map<String, Long> SENSED = new ConcurrentHashMap<>();

   public SpiritualIntuitionTyrantAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 5));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity.tickCount % 20 < 5) {
         int sequence = BeyonderData.getSequence(entity);
         double range = sequence <= 4 ? 50.0 : 10.0;
         long now = serverLevel.getGameTime();

         for (LivingEntity other : serverLevel.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(range))) {
            if (other != entity
               && other.isAlive()
               && BeyonderData.isBeyonder(other)
               && !(other.distanceTo(entity) > range)
               && BeyonderData.getSequence(other) <= sequence
               && !AllyUtil.areAllies(entity, other)) {
               String key = entity.getUUID() + "/" + other.getUUID();
               if (now - SENSED.getOrDefault(key, -2400L) >= 1200L) {
                  SENSED.put(key, now);
                  if (RageHandler.hasRage(entity)) {
                     RageHandler.add(entity, 100.0F);
                  }

                  AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.spiritual_intuition_tyrant.sensed").withColor(4161496));
                  if (entity instanceof ServerPlayer player) {
                     player.playNotifySound(SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.4F, 1.6F);
                  }
               }
            }
         }
      }
   }
}
