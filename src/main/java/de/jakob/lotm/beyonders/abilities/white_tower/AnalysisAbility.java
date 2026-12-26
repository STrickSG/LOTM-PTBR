package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.AnalysisHandler;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class AnalysisAbility extends ToggleAbility {
   private static final Map<UUID, UUID> AURAS = new ConcurrentHashMap<>();
   public static final String ID = "white_tower_analysis_ability";
   public static final double RANGE = 20.0;

   public AnalysisAbility(String id) {
      super(id);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
      this.tickRate = 20;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 6));
   }

   @Override
   public float getSpiritualityCost() {
      return 3.0F;
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel) {
         serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
         WhiteTowerFx.cancel(entity, AURAS.remove(entity.getUUID()));
         UUID aura = WhiteTowerFx.onInfinite(entity, 93);
         if (aura != null) {
            AURAS.put(entity.getUUID(), aura);
         }
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      AnalysisHandler.forget(entity);
      WhiteTowerFx.cancel(entity, AURAS.remove(entity.getUUID()));
   }
}
