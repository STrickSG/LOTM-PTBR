package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class SpiritWorldMentorAbility extends PassiveAbility {
   public SpiritWorldMentorAbility(String id) {
      super(id);
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 0));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   public static boolean isSpirit(LivingEntity e) {
      String name = e.getClass().getName();
      return name.contains(".spirits.") || e.getClass().getSimpleName().startsWith("Spirit");
   }

   @SubscribeEvent
   public static void onTarget(LivingChangeTargetEvent event) {
      LivingEntity next = event.getNewAboutToBeSetTarget();
      if (next != null && isSpirit(event.getEntity()) && HermitUtil.atLeast(next, 0)) {
         event.setNewAboutToBeSetTarget(null);
      }
   }
}
