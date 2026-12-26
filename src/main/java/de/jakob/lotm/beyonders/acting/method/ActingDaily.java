package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ActingDaily {
   private static final float[] PASSIVE = new float[]{0.0F, 0.001F, 0.0015F, 0.0025F, 0.004F, 0.006F, 0.009F, 0.0125F, 0.016F, 0.02F};

   private ActingDaily() {
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) {
         if (!BeyonderData.isBeyonder(p)) {
            flush(p);
         } else {
            ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
            long day = Places.day(p.serverLevel());
            if (st.lastDay < 0L) {
               st.lastDay = day;
            }

            if (day > st.lastDay) {
               rollover(p, st, (int)Math.min(3L, day - st.lastDay));
               st.lastDay = day;
            }

            StateTracker.tick(p);
            if (p.tickCount % 1200 == 0) {
               minute(p, st);
            }

            flush(p);
         }
      }
   }

   private static void rollover(ServerPlayer p, ActingState st, int days) {
      ActingCtx end = DayLog.close(p, st);
      ActingEngine.fire(end);
      BleedEffects.dayEnd(p, end);
      Settlements.dayEnd(p, end);
      StateTracker.rollRoutine(st);
      int seq = BeyonderData.getSequence(p);
      float amount = PASSIVE[Math.max(0, Math.min(9, seq))] * days;
      float cur = BeyonderData.getDigestionProgress(p);
      if (amount > 0.0F && cur < 1.0F) {
         if (seq <= 1) {
            amount = Math.max(0.0F, Math.min(amount, 0.8F - cur));
         }

         if (amount > 0.0F) {
            BeyonderData.digest(p, amount, true);
            PacketHandler.syncBeyonderDataToPlayer(p);
         }
      }

      st.immersion = Math.max(ActingEngine.minImmersion(p), st.immersion - 0.05F * days);
      ActingEngine.markDirty(p);
   }

   private static boolean godhoodPressure(ServerPlayer p) {
      return BeyonderData.getSequence(p) <= 1 && BeyonderData.getDigestionProgress(p) > 0.8F;
   }

   private static void minute(ServerPlayer p, ActingState st) {
      ActingEngine.fire(new ActingCtx(p, "minute"));
      boolean pressure = godhoodPressure(p);
      if (pressure) {
         st.immersion = Math.min(1.0F, st.immersion + 0.01F);
         ActingEngine.markDirty(p);
      }

      float imm = st.immersion;
      SanityComponent sanity = (SanityComponent)p.getData(ModAttachments.SANITY_COMPONENT);
      if (imm >= 0.75F) {
         sanity.decreaseSanityAndSync(pressure ? 0.008F : 0.004F, p);
         if (p.getRandom().nextFloat() < 0.35F) {
            thought(p);
         }
      }

      float loc = pressure ? 0.85F : 0.95F;
      if (imm >= loc && p.getRandom().nextFloat() < 0.25F) {
         sanity.decreaseSanityAndSync(0.05F, p);
         AbilityUtil.sendActionBar(
            p, Component.translatableWithFallback("lotmcraft.msg.acting_daily.for_a_moment_you_forget_who", "For a moment you forget who is acting.").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.ITALIC})
         );
      }

      if (imm >= 0.9F) {
         BleedEffects.minute(p);
      }
   }

   private static void thought(ServerPlayer p) {
      PrincipleRegistry.PathwayActing pa = PrincipleRegistry.pathway(BeyonderData.getPathway(p));
      if (pa != null) {
         List<String> lines = pa.bleed().thoughts();
         if (!lines.isEmpty()) {
            int i = p.getRandom().nextInt(lines.size());
            p.sendSystemMessage(ActingText.bleed(pa.pathway(), i, lines.get(i)).withStyle(new ChatFormatting[]{ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC}));
         }
      }
   }

   private static void flush(ServerPlayer p) {
      if (ActingEngine.dirty().remove(p.getUUID())) {
         ActingSync.send(p);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ActingSync.send(p);
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && !event.isEndConquered()) {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         st.immersion = ActingEngine.minImmersion(p);
         st.misc.putLong("m_respawned", p.level().getGameTime());
         st.misc.putLong("m_died", p.level().getGameTime());
         ActingSync.send(p);
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ActingSync.send(p);
      }
   }
}
