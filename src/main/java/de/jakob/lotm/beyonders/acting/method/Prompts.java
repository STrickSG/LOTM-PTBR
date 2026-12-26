package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class Prompts {
   private Prompts() {
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 1200 == 600 && BeyonderData.isBeyonder(p)) {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         long now = p.level().getGameTime();
         if (st.misc.contains("prompt")) {
            CompoundTag pr = st.misc.getCompound("prompt");
            if (now - pr.getLong("t") > 1200L) {
               st.misc.remove("prompt");
               answer(p, pr.getString("kind"), "ignored");
            }
         } else {
            String pathway = BeyonderData.getPathway(p);
            int seq = BeyonderData.getSequence(p);
            float r = p.getRandom().nextFloat();
            switch (pathway) {
               case "hanged_man":
                  if (seq <= 1 && r < 0.05F) {
                     offer(p, "sacrifice", Component.translatableWithFallback("lotmcraft.msg.prompts.sacrifice", "Something offers you strength - and asks for a life in return."));
                  } else if ((p.level().isNight() || Places.inDarkness(p)) && r < 0.15F) {
                     BlockPos pos = LuckCaches.create(p, "whisper");
                     if (pos != null) {
                        st.misc.put("whisper_pos", NbtUtils.writeBlockPos(pos));
                        offer(
                           p,
                           "whisper",
                           Component.translatableWithFallback("lotmcraft.msg.prompts.whisper", "A whisper: \"Go %s, %s paces, and dig. What you need is there.\"", LuckCaches.direction(p, pos), String.valueOf((int)Math.sqrt(pos.distSqr(p.blockPosition()))))
                        );
                     }
                  }
                  break;
               case "hermit":
                  if (seq <= 3 && r < 0.06F) {
                     offer(p, "vision", Component.translatableWithFallback("lotmcraft.msg.prompts.vision", "A vision presses at the edge of your sight. Look into it?"));
                  }
                  break;
               case "abyss":
                  if (r < 0.1F) {
                     offer(p, "temptation", Component.translatableWithFallback("lotmcraft.msg.prompts.temptation", "A voice at the back of your mind: \"Take what you want. Who would stop you?\""));
                  }
                  break;
               case "black_emperor":
                  if (r < 0.08F && StateTracker.company(p, 16.0, false) > 0) {
                     offer(p, "bribe", Component.translatableWithFallback("lotmcraft.msg.prompts.bribe", "Someone presses coins into your hand: \"For looking the other way.\""));
                  }
                  break;
               case "wheel_of_fortune":
                  boolean newDay = !st.misc.contains("hunch_day") || st.misc.getLong("hunch_day") != Places.day(p.serverLevel());
                  if (newDay && r < 0.12F) {
                     BlockPos pos = LuckCaches.create(p, "hunch");
                     if (pos != null) {
                        st.misc.putLong("hunch_day", Places.day(p.serverLevel()));
                        p.displayClientMessage(
                           Component.translatableWithFallback("lotmcraft.msg.prompts.hunch", "A hunch pulls you %s.", LuckCaches.direction(p, pos))
                              .withStyle(new ChatFormatting[]{ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC}),
                           false
                        );
                     }
                  }
            }
         }
      }
   }

   public static void offer(ServerPlayer p, String kind, Component text) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      CompoundTag pr = new CompoundTag();
      pr.putString("kind", kind);
      pr.putLong("t", p.level().getGameTime());
      st.misc.put("prompt", pr);
      DayLog.add(p, kind + "_offered", 1.0F);
      p.sendSystemMessage(text.copy().withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC}));
      MutableComponent line = Component.literal("");
      line.append(
         Component.translatableWithFallback("lotmcraft.text.accept_2", "[Accept]").append(" ")
            .withStyle(Style.EMPTY.withColor(ChatFormatting.RED).withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/acting prompt accept")))
      );
      line.append(
         Component.translatableWithFallback("lotmcraft.text.refuse_bracket", "[Refuse]")
            .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/acting prompt refuse")))
      );
      p.sendSystemMessage(line);
   }

   public static void respond(ServerPlayer p, boolean accept) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      if (st.misc.contains("prompt")) {
         String kind = st.misc.getCompound("prompt").getString("kind");
         st.misc.remove("prompt");
         SanityComponent sanity = (SanityComponent)p.getData(ModAttachments.SANITY_COMPONENT);
         if (accept) {
            switch (kind) {
               case "temptation":
                  p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, 1));
                  sanity.decreaseSanityAndSync(0.05F, p);
                  break;
               case "bribe":
                  p.getInventory().add(new ItemStack(Items.EMERALD, 3));
                  sanity.decreaseSanityAndSync(0.03F, p);
                  break;
               case "sacrifice":
                  p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 6000, 2));
                  p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 1));
                  sanity.decreaseSanityAndSync(0.1F, p);
                  break;
               case "vision":
                  p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0));
                  sanity.decreaseSanityAndSync(0.02F, p);
                  break;
               case "whisper":
                  AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.prompts.you_follow_the_whisper", "You follow the whisper.").withStyle(ChatFormatting.DARK_PURPLE));
            }
         } else if (kind.equals("whisper") && st.misc.contains("whisper_pos")) {
            st.misc.remove("whisper_pos");
         }

         answer(p, kind, accept ? "accepted" : "refused");
      }
   }

   private static void answer(ServerPlayer p, String kind, String how) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      DayLog.add(p, kind + "_" + how, 1.0F);
      int streak = how.equals("accepted") ? 0 : st.misc.getInt("prompt_streak_" + kind) + 1;
      st.misc.putInt("prompt_streak_" + kind, streak);
      ActingCtx ctx = new ActingCtx(p, "event");
      ctx.event = kind + "_" + how;
      ctx.num("streak", streak);
      ActingEngine.fire(ctx);
   }
}
