package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemSmeltedEvent;
import net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class Anchors {
   private Anchors() {
   }

   public static boolean use(ServerPlayer p, String id, float amount) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      long day = Places.day(p.serverLevel());
      Long last = st.anchors.get(id);
      if (last != null && last == day) {
         return false;
      } else {
         st.anchors.put(id, day);
         float before = st.immersion;
         st.immersion = Math.max(ActingEngine.minImmersion(p), st.immersion - amount);
         if (before - st.immersion > 0.001F) {
            AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.anchors.you_feel_more_like_yourself", "You feel more like yourself.").withStyle(ChatFormatting.GRAY));
         }

         ActingEngine.markDirty(p);
         return true;
      }
   }

   @SubscribeEvent
   public static void onPlace(EntityPlaceEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getPlacedBlock().getBlock() instanceof BedBlock) {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         st.misc.put("bed", NbtUtils.writeBlockPos(event.getPos()));
         st.misc.putLong("bed_placed", p.level().getGameTime());
      }
   }

   @SubscribeEvent
   public static void onWake(PlayerWakeUpEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         BlockPos bed = (BlockPos)NbtUtils.readBlockPos(st.misc, "bed").orElse(null);
         BlockPos sleepPos = p.getSleepingPos().orElse(p.blockPosition());
         if (bed != null && bed.distManhattan(sleepPos) <= 2) {
            use(p, "bed", 0.1F);
         }

         ActingDetectors.onWake(p, bed != null && bed.distManhattan(sleepPos) <= 2);
      }
   }

   @SubscribeEvent
   public static void onSmelt(ItemSmeltedEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getSmelting().has(DataComponents.FOOD)) {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         st.miscAdd("cooked", BuiltInRegistries.ITEM.getKey(event.getSmelting().getItem()).toString());
      }
   }

   @SubscribeEvent
   public static void onEat(Finish event) {
      if (!(event.getEntity() instanceof ServerPlayer p)) return;
      if (!event.getItem().has(DataComponents.FOOD)) return;
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      String id = BuiltInRegistries.ITEM.getKey(event.getItem().getItem()).toString();
      if (st.miscSet("cooked").contains(id)) {
         use(p, "cooked", 0.1F);
      }
   }

   static void nearAllies(ServerPlayer p) {
      use(p, "allies", 0.1F);
   }
}
