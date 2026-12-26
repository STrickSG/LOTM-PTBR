package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class AbyssShacklesAbility extends Ability {
   public AbyssShacklesAbility(String id) {
      super(id, 12.0F);
      this.hasOptimalDistance = true;
      this.optimalDistance = 10.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 45.0F;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (level instanceof ServerLevel server) {
         LivingEntity target = AbilityUtil.getTargetEntity(entity, 18, 1.6F);
         if (target == null) {
            MoonUtil.fail(entity, this, "lotm.moon.no_target");
         } else if (MoonShackles.isBound(target)) {
            MoonUtil.fail(entity, this, "lotm.moon.shackles.already");
         } else {
            int seq = AbilityUtil.getSeqWithArt(entity, this);
            MoonShackles.bind(server, entity, target, seq, MoonShackles.duration(seq, target), 6);
         }
      }
   }
}
