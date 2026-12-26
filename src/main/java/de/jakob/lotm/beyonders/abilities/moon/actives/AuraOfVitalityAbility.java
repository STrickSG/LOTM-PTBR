package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.moon.field.MoonFields;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class AuraOfVitalityAbility extends ToggleAbility {
   private static final double RADIUS = 48.0;
   private static final int REFRESH = 60;

   public AuraOfVitalityAbility(String id) {
      super(id);
      this.canBeShared = false;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 20.0F;
   }

   @Override
   public void start(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         MoonFields.removeOwned(server, entity.getUUID(), MoonFields.Type.VITALITY);
         MoonFields.add(server, entity, entity.position(), 48.0, MoonFields.Type.VITALITY, 60, true);
         server.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 0.8F);
      }
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         MoonFields.Field aura = MoonFields.owned(server, entity.getUUID(), MoonFields.Type.VITALITY);
         if (aura == null) {
            aura = MoonFields.add(server, entity, entity.position(), 48.0, MoonFields.Type.VITALITY, 60, true);
         }

         aura.expires = server.getGameTime() + 60L;
      }
   }

   @Override
   public void stop(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         MoonFields.removeOwned(server, entity.getUUID(), MoonFields.Type.VITALITY);
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return entity.getHealth() < entity.getMaxHealth() * 0.6F;
   }
}
