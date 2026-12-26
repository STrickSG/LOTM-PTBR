package de.jakob.lotm.beyonders.abilities.moon.blood;

import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.acting.method.MoonActing;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Start;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonBlood {
   public static final String MORTAL = "none";

   private MoonBlood() {
   }

   public static ItemStack bloodOf(LivingEntity donor) {
      ItemStack blood = new ItemStack((ItemLike)ModItems.BLOOD.get());
      boolean beyonder = BeyonderData.isBeyonder(donor);
      blood.set(ModDataComponents.BLOOD_OWNER, donor.getUUID().toString());
      blood.set(ModDataComponents.BLOOD_PATHWAY, beyonder ? BeyonderData.getPathway(donor) : "none");
      blood.set(ModDataComponents.BLOOD_SEQUENCE, beyonder ? BeyonderData.getSequence(donor) : 10);
      MoonSanguines.markBlood(blood, donor);
      return blood;
   }

   public static boolean isBlood(ItemStack stack) {
      return stack.is((Item)ModItems.BLOOD.get()) && stack.has(ModDataComponents.BLOOD_PATHWAY);
   }

   @Nullable
   public static String pathway(ItemStack stack) {
      return isBlood(stack) ? (String)stack.get(ModDataComponents.BLOOD_PATHWAY) : null;
   }

   public static int sequence(ItemStack stack) {
      Integer seq = (Integer)stack.get(ModDataComponents.BLOOD_SEQUENCE);
      return seq == null ? 10 : seq;
   }

   @Nullable
   public static UUID owner(ItemStack stack) {
      String s = (String)stack.get(ModDataComponents.BLOOD_OWNER);

      try {
         return s == null ? null : UUID.fromString(s);
      } catch (IllegalArgumentException var3) {
         return null;
      }
   }

   public static boolean isMoonBlood(ItemStack stack) {
      return "moon".equals(pathway(stack));
   }

   public static boolean isVampire(LivingEntity entity) {
      return MoonUtil.isMoon(entity, 7);
   }

   public static boolean canDrink(Player player, ItemStack stack) {
      return isBlood(stack) && !isMoonBlood(stack) ? isVampire(player) : false;
   }

   public static void drink(Player player, ItemStack stack) {
      if (player.level() instanceof ServerLevel level) {
         String var6 = pathway(stack);
         int seq = sequence(stack);
         if (!isMoonBlood(stack)) {
            if ("sun".equals(var6)) {
               player.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION), Math.max(1, 10 - seq));
               player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 400, 1));
               MoonUtil.msg(player, -14006, "lotm.moon.blood.sun");
            } else {
               int food = !"none".equals(var6) && seq < 10 ? 2 * (10 - seq) : 2;
               player.getFoodData().eat(food, 0.5F);
               level.sendParticles(MoonUtil.BLOOD_DUST, player.getX(), player.getEyeY() - 0.2, player.getZ(), 8, 0.2, 0.1, 0.2, 0.01);
               level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0F, 0.7F);
               MoonActing.drankBlood(player, stack);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onStartEating(Start event) {
      if (!(event.getEntity() instanceof Player player) || !isVampire(player)) return;
      ItemStack item = event.getItem();
      if (item.getFoodProperties(player) == null || isBlood(item) || item.is(Items.MILK_BUCKET)) return;
      if (item.is((Item)ModItems.SANGUINE_LEGACY.get())) return;
      event.setCanceled(true);
      if (!player.level().isClientSide) {
         player.displayClientMessage(Component.translatable("lotm.moon.blood.food_refused").withColor(-706485), true);
      }
   }
}
