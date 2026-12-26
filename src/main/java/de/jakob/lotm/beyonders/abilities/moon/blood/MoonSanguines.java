package de.jakob.lotm.beyonders.abilities.moon.blood;

import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.item.custom.SanguineLegacyItem;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.PlayableMythicalCreatures;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonSanguines {
   private static final String ROLLED = "lotm_sanguine_rolled";
   private static final String SANGUINE = "lotm_sanguine";
   private static final float CHANCE = 0.6F;

   private MoonSanguines() {
   }

   public static boolean isSanguine(LivingEntity e) {
      if (!MoonUtil.isMoon(e, 7)) {
         return false;
      } else if (PlayableMythicalCreatures.isMythical(e)) {
         return true;
      } else {
         if (e instanceof BeyonderNPCEntity npc && npc.isRogue() && !npc.getPersistentData().getBoolean("lotm_sanguine_rolled")) {
            npc.getPersistentData().putBoolean("lotm_sanguine_rolled", true);
            if (npc.getRandom().nextFloat() < 0.6F) {
               npc.getPersistentData().putBoolean("lotm_sanguine", true);
            }
         }

         return e.getPersistentData().getBoolean("lotm_sanguine");
      }
   }

   public static void markBlood(ItemStack blood, LivingEntity donor) {
      if (isSanguine(donor)) {
         CompoundTag root = blood.has(DataComponents.CUSTOM_DATA) ? ((CustomData)blood.get(DataComponents.CUSTOM_DATA)).copyTag() : new CompoundTag();
         root.putBoolean("lotm_sanguine", true);
         blood.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
         blood.set(
            DataComponents.LORE,
            new ItemLore(List.of(Component.translatable("item.lotmcraft.blood.sanguine").withStyle(s -> s.withItalic(false).withColor(12852786))))
         );
      }
   }

   public static boolean isSanguineBlood(ItemStack blood) {
      CustomData data = (CustomData)blood.get(DataComponents.CUSTOM_DATA);
      return data != null && data.copyTag().getBoolean("lotm_sanguine");
   }

   @SubscribeEvent
   public static void onDrops(LivingDropsEvent event) {
      LivingEntity e = event.getEntity();
      if (e.level().isClientSide || !(e instanceof BeyonderNPCEntity) || !isSanguine(e)) {
         return;
      }
      if (e.getPersistentData().getBoolean("lotm_moon_nodrop")) {
         return;
      }
      ItemStack legacy = SanguineLegacyItem.of(BeyonderData.getSequence(e));
      event.getDrops().add(new ItemEntity(e.level(), e.getX(), e.getY(0.5), e.getZ(), legacy));
   }
}
