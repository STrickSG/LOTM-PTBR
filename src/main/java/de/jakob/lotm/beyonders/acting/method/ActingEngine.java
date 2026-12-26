package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayActingEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class ActingEngine {
   public static final int REALIZE_AT = 5;
   private static final Set<UUID> DIRTY = new HashSet<>();

   private ActingEngine() {
   }

   public static void event(ServerPlayer player, String id) {
      ActingCtx ctx = new ActingCtx(player, "event");
      ctx.event = id;
      fire(ctx);
   }

   public static void fire(ActingCtx ctx) {
      ServerPlayer p = ctx.player;
      if (p != null && !p.level().isClientSide && BeyonderData.isBeyonder(p)) {
         String pathway = BeyonderData.getPathway(p);
         int seq = BeyonderData.getSequence(p);
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         PrincipleRegistry.PathwayActing pa = PrincipleRegistry.pathway(pathway);
         if (pa != null) {
            for (PrincipleRegistry.Deed d : pa.anchors()) {
               if (d.trigger().equals(ctx.trigger) && matches(ctx, d)) {
                  Anchors.use(p, "pathway", 0.2F);
               }
            }
         }

         boolean any = false;

         for (PrincipleRegistry.Principle pr : PrincipleRegistry.principles(pathway, seq)) {
            any |= tryPrinciple(ctx, st, pr);
         }

         if (any) {
            markDirty(p);
         }
      }
   }

   private static boolean tryPrinciple(ActingCtx ctx, ActingState st, PrincipleRegistry.Principle pr) {
      List<PrincipleRegistry.Deed> deeds;
      if (pr.hasReadings() && st.realized.contains(pr.id()) && st.readings.containsKey(pr.id())) {
         deeds = pr.deedsFor(st.readings.get(pr.id()));
      } else {
         deeds = pr.allDeeds();
      }

      for (PrincipleRegistry.Deed d : deeds) {
         if (d.trigger().equals(ctx.trigger) && matches(ctx, d)) {
            if (d.base() <= 0.0F) {
               return false;
            }

            reward(ctx, st, pr, d);
            return true;
         }
      }

      return false;
   }

   public static boolean matches(ActingCtx ctx, PrincipleRegistry.Deed d) {
      List<String> effectful = new ArrayList<>();

      for (String c : d.when()) {
         if (Conditions.isEffectful(c)) {
            effectful.add(c);
         } else if (!Conditions.test(ctx, c)) {
            return false;
         }
      }

      for (String cx : effectful) {
         if (!Conditions.test(ctx, cx)) {
            return false;
         }
      }

      return true;
   }

   public static float contextMultiplier(ActingCtx ctx) {
      ServerPlayer p = ctx.player;
      float m = 1.0F;
      if (SeenTracker.audience(p) >= 3 || hasPlayerAudience(p)) {
         m *= 1.5F;
      }

      if (p.getHealth() / p.getMaxHealth() < 0.5F || Places.inDangerous(p)) {
         m *= 1.3F;
      }

      LivingEntity strong = ctx.target != null ? ctx.target : (ctx.fight != null ? ctx.fight.strongest() : null);
      if (strong != null && strong != p && Relations.isStronger(strong, p) && !Relations.isAlly(strong, p)) {
         m *= 3.0F;
         if (BeyonderData.isBeyonder(strong) && BeyonderData.getPathway(strong).equals(BeyonderData.getPathway(p))) {
            m *= 2.0F;
         }
      }

      if (((ActingState)p.getData(ModAttachments.ACTING_STATE)).immersion > 0.5F) {
         m *= 1.25F;
      }

      return m;
   }

   private static boolean hasPlayerAudience(ServerPlayer p) {
      long now = p.level().getGameTime();

      for (ServerPlayer other : p.serverLevel().players()) {
         if (other != p && other.distanceTo(p) <= 16.0F && SeenTracker.canSee(other, p)) {
            return true;
         }
      }

      return false;
   }

   public static float sequenceFactor(int seq) {
      return 0.4F + 0.6F * (Math.max(0, seq) / 9.0F);
   }

   private static void reward(ActingCtx ctx, ActingState st, PrincipleRegistry.Principle pr, PrincipleRegistry.Deed d) {
      ServerPlayer p = ctx.player;
      long day = Places.day(p.serverLevel());
      int used = st.novelty(d.key(), day);
      float novelty = (float)Math.pow(0.5, used);
      st.use(d.key(), day);
      boolean realizedBefore = st.realized.contains(pr.id());
      float yield = d.base()
         * Math.abs(pr.tier().yield)
         * 0.01F
         * sequenceFactor(pr.sequence())
         * contextMultiplier(ctx)
         * novelty
         * (realizedBefore ? 2.0F : 1.0F);
      int ev = st.evidence.merge(pr.id(), 1, Integer::sum);
      if (!realizedBefore && ev >= 5) {
         realize(p, st, pr);
      }

      float immersionDelta = Float.isNaN(d.immersion())
         ? (pr.tier() == PrincipleRegistry.Tier.HOLD ? -pr.tier().immersion : pr.tier().immersion)
         : d.immersion();
      st.immersion = Math.clamp(st.immersion + immersionDelta * Math.max(0.25F, novelty), minImmersion(p), 1.0F);
      if (pr.tier() == PrincipleRegistry.Tier.HOLD) {
         hold(p, yield);
      } else {
         digestCapped(p, st, yield);
      }

      feedback(p, pr, st, yield);
   }

   private static void hold(ServerPlayer p, float amount) {
      float cur = BeyonderData.getDigestionProgress(p);
      if (cur > 0.8F) {
         BeyonderData.setDigestionProgress(p, Math.max(0.8F, cur - amount));
      } else if (cur < 0.6F) {
         BeyonderData.digest(p, Math.min(amount, 0.6F - cur), true);
      }

      PacketHandler.syncBeyonderDataToPlayer(p);
   }

   public static float tierCap(ServerPlayer p, ActingState st) {
      String pathway = BeyonderData.getPathway(p);
      int seq = BeyonderData.getSequence(p);
      float cap = PrincipleRegistry.Tier.SURFACE.unlocksTo;

      for (PrincipleRegistry.Principle pr : PrincipleRegistry.principles(pathway, seq)) {
         if (st.realized.contains(pr.id())) {
            if (pr.tier() == PrincipleRegistry.Tier.DEEPER) {
               cap = Math.max(cap, seq <= 1 ? 1.0F : PrincipleRegistry.Tier.DEEPER.unlocksTo);
            }

            if (pr.tier() == PrincipleRegistry.Tier.CORE || pr.tier() == PrincipleRegistry.Tier.HOLD) {
               cap = 1.0F;
            }
         }
      }

      if (PrincipleRegistry.principles(pathway, seq).isEmpty()) {
         cap = 1.0F;
      }

      return cap;
   }

   private static void digestCapped(ServerPlayer p, ActingState st, float amount) {
      float cap = tierCap(p, st);
      float before = BeyonderData.getDigestionProgress(p);
      if (!(before >= cap)) {
         BeyonderData.digest(p, amount, true);
         float after = BeyonderData.getDigestionProgress(p);
         if (after > cap && cap < 1.0F) {
            BeyonderData.setDigestionProgress(p, cap);
            PacketHandler.syncBeyonderDataToPlayer(p);
         }
      }
   }

   public static float minImmersion(ServerPlayer p) {
      return BeyonderData.isBeyonder(p) && BeyonderData.getSequence(p) == 0 ? 0.4F : 0.0F;
   }

   private static void realize(ServerPlayer p, ActingState st, PrincipleRegistry.Principle pr) {
      st.realized.add(pr.id());
      p.sendSystemMessage(
         (pr.realization().isEmpty() ? ActingText.name(pr) : ActingText.realization(pr))
            .withStyle(new ChatFormatting[]{ChatFormatting.ITALIC, ChatFormatting.LIGHT_PURPLE})
      );
      p.sendSystemMessage(
         Component.translatableWithFallback("lotmcraft.msg.acting_engine.principle_realized", "Principle realized: %s", ActingText.name(pr).withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GOLD)
      );
      PacketHandler.sendToPlayer(p, new PlayActingEffectPacket());
      if (pr.hasReadings()) {
         promptReading(p, pr);
      }
   }

   public static void promptReading(ServerPlayer p, PrincipleRegistry.Principle pr) {
      MutableComponent msg = Component.translatableWithFallback("lotmcraft.msg.acting_engine.choose_your_reading", "Choose your reading: ").withStyle(ChatFormatting.GRAY);

      for (int i = 0; i < pr.readings().size(); i++) {
         Component name = ActingText.reading(pr, i);
         msg.append(
            Component.literal("[").append(name).append("]")
               .withStyle(
                  Style.EMPTY
                     .withColor(i == 0 ? ChatFormatting.AQUA : ChatFormatting.RED)
                     .withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/acting reading " + pr.id() + " " + i))
                     .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, name))
               )
         );
         if (i == 0) {
            msg.append(Component.literal("  "));
         }
      }

      p.sendSystemMessage(msg);
   }

   public static boolean chooseReading(ServerPlayer p, String principleId, int reading) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      if (!st.realized.contains(principleId)) {
         return false;
      } else {
         Integer current = st.readings.get(principleId);
         if (current != null && current == reading) {
            return true;
         } else {
            if (current != null) {
               if (st.readingChanged.contains(principleId)) {
                  return false;
               }

               st.readingChanged.add(principleId);
            }

            st.readings.put(principleId, reading);
            markDirty(p);
            return true;
         }
      }
   }

   private static void feedback(ServerPlayer p, PrincipleRegistry.Principle pr, ActingState st, float yield) {
      Component name = st.realized.contains(pr.id()) ? ActingText.name(pr) : Component.literal("???");
      String pct = String.format("%.1f", yield * 100.0F);
      Component bar = Component.translatableWithFallback("lotmcraft.msg.acting_engine.acting_progress", "Acting: %s  +%s%%", name, pct).withStyle(ChatFormatting.LIGHT_PURPLE);
      AbilityUtil.sendActionBar(p, bar);
   }

   public static void storyDeed(ServerPlayer p, String principleId, String scene) {
      if (BeyonderData.isBeyonder(p)) {
         String pathway = BeyonderData.getPathway(p);
         int seq = BeyonderData.getSequence(p);
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         if (principleId != null && !principleId.isEmpty()) {
            for (PrincipleRegistry.Principle pr : PrincipleRegistry.principles(pathway, seq)) {
               if (pr.id().equals(principleId)) {
                  ActingCtx ctx = new ActingCtx(p, "story");
                  ctx.event = scene == null ? principleId : scene;
                  reward(ctx, st, pr, new PrincipleRegistry.Deed(pr.id() + "#story", "story", List.of(), 1.0F, Float.NaN, ""));
                  markDirty(p);
                  return;
               }
            }
         }

         ActingCtx ctx = new ActingCtx(p, "story");
         ctx.event = scene == null ? "" : scene;
         fire(ctx);
      }
   }

   public static void storyDeedTimes(ServerPlayer p, String principleId, int n) {
      for (int i = 0; i < n; i++) {
         storyDeed(p, principleId, "debug");
      }
   }

   public static void onBeyonderChanged(ServerPlayer p, String oldPathway, int oldSeq, String pathway, int seq) {
      ActingSync.send(p);
   }

   public static void onSequenceUp(ServerPlayer p, String pathway, int seq) {
      markDirty(p);
   }

   public static float controlFactor(LivingEntity e) {
      if (e instanceof Player p && BeyonderData.isBeyonder(p)) {
         float d = BeyonderData.getDigestionProgress(p);
         int steps = (d >= 0.25F ? 1 : 0) + (d >= 0.5F ? 1 : 0) + (d >= 0.75F ? 1 : 0);
         return 1.0F - 0.05F * steps;
      } else {
         return 1.0F;
      }
   }

   public static void markDirty(ServerPlayer p) {
      DIRTY.add(p.getUUID());
   }

   static Set<UUID> dirty() {
      return DIRTY;
   }
}
