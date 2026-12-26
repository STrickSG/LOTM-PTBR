package de.jakob.lotm.events;

import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class CorrosionArmorHandler {
   private static final int EXTRA_WEAR = 3;

   @SubscribeEvent
   public static void onDamage(Post event) {
      if (event.getSource().is(ModDamageTypes.CORROSION)) {
         LivingEntity entity = event.getEntity();
         if (!entity.level().isClientSide) {
            int wear = Math.max(1, (int)(event.getOriginalDamage() / 4.0F)) * 3;

            for (EquipmentSlot slot : EquipmentSlot.values()) {
               if (slot.isArmor()) {
                  ItemStack stack = entity.getItemBySlot(slot);
                  if (!stack.isEmpty() && stack.isDamageableItem()) {
                     stack.hurtAndBreak(wear, entity, slot);
                  }
               }
            }
         }
      }
   }
}
