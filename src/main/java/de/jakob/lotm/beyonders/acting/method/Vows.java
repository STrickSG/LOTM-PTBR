package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.acting.method.trouble.Trouble;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleInteractions;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class Vows {
   public static final List<String> RULES = List.of("no_sprint", "no_armor", "stay_area", "no_kill", "no_abilities", "silence", "promise", "no_retreat");

   private Vows() {
   }

   private static Component ruleName(String rule) {
      return Component.translatableWithFallback("lotmcraft.text.vow_rule." + rule, rule.replace('_', ' '));
   }

   private static CompoundTag vow(ServerPlayer p) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      return st.misc.contains("vow") ? st.misc.getCompound("vow") : null;
   }

   public static boolean swear(ServerPlayer p, String rule, int days) {
      if (!RULES.contains(rule)) {
         return false;
      } else {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         CompoundTag v = new CompoundTag();
         long now = p.level().getGameTime();
         v.putString("rule", rule);
         v.putInt("days", Math.max(1, days));
         v.putLong("start", Places.day(p.serverLevel()));
         v.putLong("lastDay", Places.day(p.serverLevel()));
         v.putDouble("x", p.getX());
         v.putDouble("z", p.getZ());
         long notar = st.misc.getLong("m_ability_notarization_ability");
         if (notar > 0L && now - notar <= 400L) {
            v.putBoolean("notarised", true);
         }

         if (rule.equals("promise")) {
            LivingEntity look = TroubleInteractions.lookedAt(p, 8.0);
            if (look == null || !Relations.isNpcSubject(look) && !Relations.isAlly(look, p)) {
               return false;
            }

            v.putUUID("to", look.getUUID());
         }

         st.misc.put("vow", v);
         p.sendSystemMessage(
            (days > 1
               ? Component.translatableWithFallback("lotmcraft.msg.vows.you_swear_days", "You swear: %s for %s days.", ruleName(rule), String.valueOf(days))
               : Component.translatableWithFallback("lotmcraft.msg.vows.you_swear_day", "You swear: %s for %s day.", ruleName(rule), String.valueOf(days))).withStyle(ChatFormatting.GOLD)
         );
         ActingCtx ctx = new ActingCtx(p, "event");
         ctx.event = "vow_sworn";
         ctx.value("rule", rule);
         if (v.getBoolean("notarised")) {
            ctx.tag("notarised");
         }

         ActingEngine.fire(ctx);
         return true;
      }
   }

   public static void release(ServerPlayer p) {
      if (vow(p) != null) {
         broken(p, "released");
      }
   }

   private static void broken(ServerPlayer p, String why) {
      CompoundTag v = vow(p);
      if (v != null) {
         ((ActingState)p.getData(ModAttachments.ACTING_STATE)).misc.remove("vow");
         p.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.vows.you_broke_your_vow", "You broke your vow.").withStyle(ChatFormatting.RED));
         ActingCtx ctx = new ActingCtx(p, "vow_broken");
         ctx.value("rule", v.getString("rule"));
         ctx.value("why", why);
         ctx.num("days", (float)(Places.day(p.serverLevel()) - v.getLong("start")));
         if (p.getHealth() < p.getMaxHealth() * 0.25F) {
            ctx.tag("low_health");
         }

         if (subjectNeedsYou(p)) {
            ctx.tag("saving");
         }

         if (v.getBoolean("notarised")) {
            ctx.tag("notarised");
         }

         ctx.fight = FightTracker.current(p);
         ActingEngine.fire(ctx);
      }
   }

   private static boolean subjectNeedsYou(ServerPlayer p) {
      for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16.0), Relations::isNpcSubject)) {
         Trouble t = TroubleManager.of(e);
         if (t != null && t.type == Trouble.Type.THREATENED) {
            return true;
         }

         if (!p.level().getEntitiesOfClass(Mob.class, e.getBoundingBox().inflate(8.0), m -> m.getTarget() == e).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 9) {
         CompoundTag v = vow(p);
         if (v != null) {
            String rule = v.getString("rule");
            boolean armour = false;

            for (ItemStack s : p.getArmorSlots()) {
               if (!s.isEmpty()) {
                  armour = true;
               }
            }

            double dx = p.getX() - v.getDouble("x");
            double dz = p.getZ() - v.getDouble("z");
            if ((!rule.equals("no_sprint") || !p.isSprinting())
               && (!rule.equals("no_armor") || !armour)
               && (!rule.equals("stay_area") || !(dx * dx + dz * dz > 4096.0))) {
               if (rule.equals("no_retreat")) {
                  FightTracker.Fight f = FightTracker.current(p);
                  if (f != null && f.maxRetreat > 16.0) {
                     broken(p, rule);
                     return;
                  }
               }

               FightTracker.Fight f = FightTracker.current(p);
               if (f != null && p.getHealth() < p.getMaxHealth() * 0.25F && !v.getBoolean("heldLow_" + f.start)) {
                  v.putBoolean("heldLow_" + f.start, true);
                  ActingCtx ctx = new ActingCtx(p, "event");
                  ctx.event = "vow_held_low";
                  ctx.value("rule", rule);
                  ctx.fight = f;
                  ActingEngine.fire(ctx);
               }

               long day = Places.day(p.serverLevel());
               if (day > v.getLong("lastDay")) {
                  v.putLong("lastDay", day);
                  long kept = day - v.getLong("start");
                  ActingCtx ctx = new ActingCtx(p, "vow_kept");
                  ctx.value("rule", rule);
                  ctx.num("days", (float)kept);
                  if (v.getBoolean("notarised")) {
                     ctx.tag("notarised");
                  }

                  if (kept >= v.getInt("days")) {
                     ctx.tag("complete");
                  }

                  ActingEngine.fire(ctx);
                  if (kept >= v.getInt("days")) {
                     ((ActingState)p.getData(ModAttachments.ACTING_STATE)).misc.remove("vow");
                     p.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.vows.your_vow_is_fulfilled", "Your vow is fulfilled.").withStyle(ChatFormatting.GOLD));
                  }
               }
            } else {
               broken(p, rule);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onKill(LivingDeathEvent event) {
      if (event.getSource().getEntity() instanceof ServerPlayer p) {
         CompoundTag v = vow(p);
         if (v != null && v.getString("rule").equals("no_kill")) {
            broken(p, "no_kill");
         }
      }
   }

   @SubscribeEvent
   public static void onAbility(AbilityUsedEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         CompoundTag v = vow(p);
         if (v != null && v.getString("rule").equals("no_abilities")) {
            broken(p, "no_abilities");
         }
      }
   }

   @SubscribeEvent
   public static void onChat(ServerChatEvent event) {
      CompoundTag v = vow(event.getPlayer());
      if (v != null && v.getString("rule").equals("silence")) {
         broken(event.getPlayer(), "silence");
      }
   }

   @SubscribeEvent
   public static void onHarm(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
      if (event.getSource().getEntity() instanceof ServerPlayer p) {
         CompoundTag v = vow(p);
         if (v != null && v.getString("rule").equals("promise") && v.hasUUID("to") && v.getUUID("to").equals(event.getEntity().getUUID())) {
            broken(p, "promise");
         }
      }
   }
}
