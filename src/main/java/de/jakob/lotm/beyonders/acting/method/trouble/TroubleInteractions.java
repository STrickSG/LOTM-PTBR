package de.jakob.lotm.beyonders.acting.method.trouble;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.acting.method.AbilityIndex;
import de.jakob.lotm.beyonders.acting.method.ActingCtx;
import de.jakob.lotm.beyonders.acting.method.ActingEngine;
import de.jakob.lotm.beyonders.acting.method.ActingState;
import de.jakob.lotm.beyonders.acting.method.DayLog;
import de.jakob.lotm.beyonders.acting.method.Relations;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Added;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class TroubleInteractions {
   private static final Map<String, Long> LAST_REVEAL = new ConcurrentHashMap<>();
   private static final Set<String> DREAM = Set.of("dream_traversal_ability", "nightmare_spectator_ability", "nightmare_ability", "sleep_inducement_ability");
   private static final Set<String> SPIRIT = Set.of("spirit_communication_ability", "spirit_channeling_ability", "word_of_spirit_ability", "requiem_ability");
   private static final Set<String> PRAYER = Set.of("mystic_rites_ability", "answer_prayer_ability", "devil_worship_ability");
   private static final Set<String> HEALING = Set.of(
      "healing_ability",
      "medical_treatment_ability",
      "hand_of_life_ability",
      "giving_life_ability",
      "cleanse_ability",
      "holy_water_ability",
      "purification_ability",
      "purification_halo_ability",
      "life_aura_ability",
      "maternal_embrace_ability",
      "black_flame_cleanse_ability",
      "light_of_holiness_ability"
   );
   private static final Set<String> SUGGEST = Set.of("manipulation_ability", "psychological_cue_ability", "virtual_persona_ability", "story_writing_ability");
   private static final Set<String> FATE = Set.of("fate_ability", "steal_fate_ability", "tamper_fate_ability", "fate_siphoning_ability");
   private static final Set<String> DECEIVE = Set.of(
      "deceive_minds_ability",
      "error_eloquence_ability",
      "mental_disruption_ability",
      "deceit_ability",
      "blackemperor_eloquence_ability",
      "false_information_ability",
      "mind_fog_ability"
   );
   private static final Set<String> CLUE_ITEMS = Set.of("map", "filled_map", "written_book", "writable_book", "paper", "compass", "book");

   private TroubleInteractions() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onInteract(EntityInteract event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || event.getHand() != InteractionHand.MAIN_HAND) {
         return;
      }

      if (event.getTarget() instanceof LivingEntity target) {
         ServerLevel level = p.serverLevel();
         long var14 = level.getGameTime();
         if (target instanceof AbstractVillager && target.getPersistentData().getLong("lotm_shaken_until") > var14 && !p.isShiftKeyDown()) {
            AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.they_are_too_shaken", "They are too shaken to trade today.").withStyle(ChatFormatting.GRAY));
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
         }

         if (p.isShiftKeyDown() && Relations.isNpcSubject(target)) {
            LivingEntity s = TroubleManager.disputeOwner(level, target);
            Trouble t = TroubleManager.of(s);
            ItemStack held = p.getMainHandItem();
            boolean handled = false;
            if (t != null && !held.isEmpty()) {
               handled = give(p, s, t, held);
            }

            if (!handled && t != null && t.type == Trouble.Type.STRANDED && t.following == null) {
               t.following = p.getUUID();
               t.touch(p.getUUID(), "escort", var14);
               AbilityUtil.sendActionBar(p, Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.they_follow_you", "They follow you.").withStyle(ChatFormatting.GRAY));
               handled = true;
            }

            if (!handled) {
               TroubleDialogue.open(p, target);
            }

            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
         }
         return;
      }

      if (event.getTarget() instanceof ItemFrame frame) {
         ItemStack held = p.getMainHandItem();
         if (frame.getItem().isEmpty() && isClueItem(held)) {
            registerClue(p, frame.blockPosition(), "item_frame", held);
         }
      }
   }

   private static String itemSource(ServerPlayer p, ItemStack stack) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
      if (st.miscSet("brewed_items").contains(id)) {
         return "brewed";
      } else if (st.miscSet("grown_items").contains(id)) {
         return "grown";
      } else {
         return st.miscSet("crafted_items").contains(id) ? "crafted" : "other";
      }
   }

   private static boolean give(ServerPlayer p, LivingEntity s, Trouble t, ItemStack held) {
      ServerLevel level = p.serverLevel();
      long now = level.getGameTime();
      String source = itemSource(p, held);
      boolean ok = false;
      switch (t.type) {
         case LOST:
            ok = TroubleManager.isLostItemOf(held, s.getUUID());
            break;
         case WANTING:
            if (held.is(t.item.getItem())) {
               ok = true;
            } else if (BuiltInRegistries.ITEM.getKey(held.getItem()).toString().equals(t.info.getString("lower"))
               && t.info.hasUUID("deceived_by")
               && t.info.getUUID("deceived_by").equals(p.getUUID())
               && now - t.info.getLong("deceived_at") < 1200L) {
               ok = true;
               t.info.putBoolean("lower_tier", true);
            }
            break;
         case SICK:
            for (Item cure : TroubleManager.CURES) {
               if (held.is(cure)) {
                  ok = true;
               }
            }

            if (held.is(Items.POTION) || held.is(Items.SPLASH_POTION)) {
               source = "potion".equals(source) ? source : itemSource(p, held);
            }
      }

      if (!ok) {
         return false;
      } else {
         t.info.putString("item_source", source);
         t.info.putString("given", BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
         boolean potion = held.is(Items.POTION) || held.is(Items.SPLASH_POTION);
         t.touch(p.getUUID(), t.info.getBoolean("lower_tier") ? "swindle" : (potion ? "potion" : "item"), now);
         if (!p.getAbilities().instabuild) {
            if (held.is(Items.MILK_BUCKET)) {
               p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            } else {
               held.shrink(1);
            }
         }

         TroubleManager.resolve(level, s, t, true);
         return true;
      }
   }

   private static boolean isClueItem(ItemStack stack) {
      return !stack.isEmpty() && CLUE_ITEMS.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
   }

   @SubscribeEvent
   public static void onPlace(EntityPlaceEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getPlacedBlock().is(BlockTags.ALL_SIGNS)) {
         registerClue(p, event.getPos(), "sign", ItemStack.EMPTY);
      }
   }

   @SubscribeEvent
   public static void onUseBlock(RightClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ItemStack var3 = event.getItemStack();
         if (p.level().getBlockState(event.getPos()).is(Blocks.LECTERN) && (var3.is(Items.WRITTEN_BOOK) || var3.is(Items.WRITABLE_BOOK))) {
            registerClue(p, event.getPos(), "lectern", var3);
         }
      }
   }

   @SubscribeEvent
   public static void onToss(ItemTossEvent event) {
      if (event.getPlayer() instanceof ServerPlayer p && isClueItem(event.getEntity().getItem())) {
         registerClue(p, event.getEntity().blockPosition(), "dropped", event.getEntity().getItem());
      }
   }

   public static void registerClue(ServerPlayer p, BlockPos pos, String kind, ItemStack stack) {
      ServerLevel level = p.serverLevel();
      long now = level.getGameTime();

      for (LivingEntity s : TroubleManager.activeNear(level, Vec3.atCenterOf(pos), 64.0)) {
         Trouble t = TroubleManager.of(s);
         if (t != null) {
            boolean nearAnswer = t.answerPos.distSqr(pos) <= 36.0;
            boolean nearSubject = s.blockPosition().distSqr(pos) <= 36.0;
            if (nearAnswer || nearSubject) {
               t.clues.put(p.getUUID(), now);
               t.cluePos = nearSubject && t.type == Trouble.Type.LOST ? t.answerPos : pos;
               t.info.remove("clueReached");
               t.info.putString("clue_kind", kind);
               if (stack.is(Items.WRITTEN_BOOK)) {
                  WrittenBookContent content = (WrittenBookContent)stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
                  if (content != null && content.author().equals(p.getGameProfile().getName())) {
                     t.info.putBoolean("poem", true);
                  }
               }

               t.touch(p.getUUID(), "clue", now);
               ActingCtx ctx = new ActingCtx(p, "event");
               ctx.event = "clue_placed";
               ctx.target = s;
               ctx.subject = s;
               ctx.trouble = t;
               ActingEngine.fire(ctx);
            }
         }
      }
   }

   public static LivingEntity lookedAt(ServerPlayer p, double range) {
      Vec3 eye = p.getEyePosition();
      Vec3 end = eye.add(p.getViewVector(1.0F).scale(range));
      AABB box = p.getBoundingBox().expandTowards(p.getViewVector(1.0F).scale(range)).inflate(1.0);
      EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, end, box, e -> e instanceof LivingEntity && e != p, range * range);
      if (hit == null) {
         return null;
      } else {
         HitResult block = p.level().clip(new ClipContext(eye, hit.getLocation(), Block.COLLIDER, Fluid.NONE, p));
         return block.getType() == Type.BLOCK && block.getLocation().distanceToSqr(eye) < hit.getLocation().distanceToSqr(eye)
            ? null
            : (LivingEntity)hit.getEntity();
      }
   }

   private static LivingEntity subjectFor(ServerPlayer p, LivingEntity abilityTarget) {
      if (abilityTarget != null && TroubleManager.of(TroubleManager.disputeOwner(p.serverLevel(), abilityTarget)) != null) {
         return TroubleManager.disputeOwner(p.serverLevel(), abilityTarget);
      } else {
         LivingEntity look = lookedAt(p, 24.0);
         if (look != null && TroubleManager.of(TroubleManager.disputeOwner(p.serverLevel(), look)) != null) {
            return TroubleManager.disputeOwner(p.serverLevel(), look);
         } else {
            LivingEntity best = null;

            for (LivingEntity s : TroubleManager.activeNear(p.serverLevel(), p.position(), 8.0)) {
               if (best == null || s.distanceTo(p) < best.distanceTo(p)) {
                  best = s;
               }
            }

            return best;
         }
      }
   }

   @SubscribeEvent
   public static void onAbility(AbilityUsedEvent event) {
      if (!(event.getEntity() instanceof ServerPlayer p) || event.getAbility() == null) {
         return;
      }

      String id = event.getAbility().getId();
      ServerLevel level = p.serverLevel();
      long now = level.getGameTime();
      if (id.equals("miracle_creation_ability")) {
         for (LivingEntity s : TroubleManager.activeNear(level, p.position(), 16.0)) {
            Trouble t = TroubleManager.of(s);
            if (t != null) {
               t.touch(p.getUUID(), "miracle", now);
               TroubleManager.resolve(level, s, t, true);
               return;
            }
         }
      }

      LivingEntity s = subjectFor(p, event.getAbilityTarget());
      if (s == null) {
         return;
      }
      Trouble t = TroubleManager.of(s);
      if (t == null) {
         return;
      }

      if (DREAM.contains(id) && s.isSleeping()) {
         t.dreamEntered.add(p.getUUID());
         if (id.equals("nightmare_ability") && t.type == Trouble.Type.SICK) {
            t.touch(p.getUUID(), "nightmare", now);
            TroubleManager.resolve(level, s, t, true);
         } else {
            reveal(p, s, t, "dream", id);
         }
         return;
      }

      if (id.equals("dream_weave_ability") && s.isSleeping() && t.type == Trouble.Type.SICK) {
         t.dreamEntered.add(p.getUUID());
         t.info.putUUID("dreamcure", p.getUUID());
         AbilityUtil.sendActionBar(
            p, Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.you_weave_them_a_healing_dream", "You weave them a healing dream. They will wake cured.").withStyle(ChatFormatting.LIGHT_PURPLE)
         );
         return;
      }

      if (SPIRIT.contains(id)) {
         reveal(p, s, t, "spirit", id);
         return;
      }

      if (PRAYER.contains(id)) {
         reveal(p, s, t, "prayer", id);
         return;
      }

      if (AbilityIndex.isDivining(id)) {
         reveal(p, s, t, "divine", id);
         return;
      }

      if (HEALING.contains(id) && t.type == Trouble.Type.SICK) {
         t.touch(p.getUUID(), "heal", now);
         TroubleManager.resolve(level, s, t, true);
         return;
      }

      if (SUGGEST.contains(id)) {
         t.suggested.add(p.getUUID());
         t.touch(p.getUUID(), "suggest", now);
         t.info.putBoolean("self_solve", true);
         return;
      }

      if (FATE.contains(id)) {
         t.touch(p.getUUID(), "fate", now);
         t.info.putBoolean("fate_stolen", true);
         t.selfResolve = true;
         return;
      }

      if (DECEIVE.contains(id)) {
         t.info.putUUID("deceived_by", p.getUUID());
         t.info.putLong("deceived_at", now);
         return;
      }

      if (event.getAbilityTarget() == s) {
         t.touch(p.getUUID(), "ability", now);
      }
   }

   @SubscribeEvent
   public static void onEffect(Added event) {
      LivingEntity s = event.getEntity();
      if (s.level() instanceof ServerLevel level) {
         Trouble t = TroubleManager.of(s);
         if (t != null && t.type == Trouble.Type.SICK) {
            Holder<MobEffect> effect = event.getEffectInstance().getEffect();
            if (effect == MobEffects.HEAL || effect == MobEffects.REGENERATION) {
               Entity src = event.getEffectSource();
               if (src instanceof Projectile proj) {
                  src = proj.getOwner();
               }

               if (src instanceof ServerPlayer p) {
                  t.touch(p.getUUID(), "potion", level.getGameTime());
                  t.info.putString("item_source", "brewed");
                  TroubleManager.resolve(level, s, t, true);
               }
            }
         }
      }
   }

   public static void reveal(ServerPlayer p, LivingEntity s, Trouble t, String how, String ability) {
      ServerLevel level = p.serverLevel();
      long now = level.getGameTime();
      String key = p.getUUID() + ":" + s.getUUID();
      Long last = LAST_REVEAL.get(key);
      if (last == null || now - last >= 200L) {
         LAST_REVEAL.put(key, now);
         if (LAST_REVEAL.size() > 4096) {
            LAST_REVEAL.values().removeIf(at -> now - at >= 200L);
         }

         boolean first = !t.divined.containsKey(p.getUUID());
         if (!how.equals("watch") && !how.equals("read")) {
            t.divined.put(p.getUUID(), now);
            t.predictions.put(p.getUUID(), t.selfResolve);
         }

         t.answers.putIfAbsent(p.getUUID(), how);
         p.sendSystemMessage(answerText(level, s, t).withStyle(new ChatFormatting[]{ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC}));
         if (!how.equals("watch") && !how.equals("read")) {
            p.sendSystemMessage(
               (t.selfResolve ? Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.left_alone_this_ends_well", "Left alone, this ends well.") : Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.left_alone_this_ends_badly", "Left alone, this ends badly."))
                  .withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC})
            );
         }

         if (t.type == Trouble.Type.LOST) {
            level.sendParticles(
               p, ParticleTypes.END_ROD, true, t.answerPos.getX() + 0.5, t.answerPos.getY() + 1.2, t.answerPos.getZ() + 0.5, 20, 0.2, 0.6, 0.2, 0.01
            );
         }

         if (first) {
            DayLog.addSet(p, "divined_subjects", s.getUUID().toString());
         }

         ActingCtx ctx = new ActingCtx(p, "trouble_divined");
         ctx.trouble = t;
         ctx.subject = s;
         ctx.target = s;
         ctx.ability = ability == null ? "" : ability;
         ctx.tag(how);
         ActingEngine.fire(ctx);
      }
   }

   static MutableComponent answerText(ServerLevel level, LivingEntity s, Trouble t) {
      Vec3 to = Vec3.atCenterOf(t.answerPos).subtract(s.position());
      Component dir = direction(to);
      int dist = (int)Math.round(Math.sqrt(to.x * to.x + to.z * to.z));
      Component item = t.item.isEmpty() ? Component.empty() : t.item.getHoverName();

      return switch (t.type) {
         case LOST -> t.info.getBoolean("buried")
            ? Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.lost_buried", "The %s lies %s blocks to the %s, buried in a chest.", item, dist, dir)
            : Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.lost_in_chest", "The %s lies %s blocks to the %s, in a chest.", item, dist, dir);
         case WANTING -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.they_long_for", "They long for %s.", item);
         case SICK -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.only_will_cure_them", "Only %s will cure them (or a healer's hand).", item);
         case THREATENED -> {
            long in = Math.max(0L, t.threatAt - level.getGameTime());
            String mob = t.info.getString("mob");
            Component mobs = Component.translatableWithFallback("lotmcraft.text.trouble_interactions.mobs." + mob, mob + "s");
            yield in > 0L
               ? Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.threat_will_come", "%s %s will come from the %s in about %s minutes.", t.info.getInt("count"), mobs, dir, Math.max(1L, in / 1200L))
               : Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.threat_already_here", "%s %s will come from the %s - they are already here.", t.info.getInt("count"), mobs, dir);
         }
         case STRANDED -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.home_lies", "Home lies %s blocks to the %s.", dist, dir);
         case DISPUTE -> "subject".equals(t.info.getString("strong"))
            ? Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.has_the_better_claim", "%s has the better claim.", s.getName())
            : Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.the_other_one_has_the_better_claim", "the other one has the better claim.");
      };
   }

   private static Component direction(Vec3 v) {
      double a = Math.toDegrees(Math.atan2(-v.x, v.z));
      String[] dirs = new String[]{"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
      int i = (int)Math.round((a % 360.0 + 360.0) % 360.0 / 45.0) % 8;
      return Component.translatableWithFallback("lotm.hermit.direction." + dirs[i].replace('-', '_'), dirs[i]);
   }

   static void watchTick(ServerLevel level, LivingEntity s, Trouble t) {
      if (t.active()) {
         for (ServerPlayer p : level.players()) {
            if (!(p.distanceTo(s) > 16.0F) && !t.answers.containsKey(p.getUUID()) && lookedAt(p, 16.0) == s) {
               int w = t.watched.merge(p.getUUID(), 20, Integer::sum);
               if (w >= 1200) {
                  p.sendSystemMessage((switch (t.type) {
                     case LOST -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.worked_out_lost", "You've worked it out: they are looking for something they lost.");
                     case WANTING -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.worked_out_wanting", "You've worked it out: they are wishing for %s.", t.item.getHoverName());
                     case SICK -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.worked_out_sick", "You've worked it out: they are ill.");
                     case THREATENED -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.worked_out_threatened", "You've worked it out: they are afraid of something coming tonight.");
                     case STRANDED -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.worked_out_stranded", "You've worked it out: they are lost, far from home.");
                     case DISPUTE -> Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.worked_out_dispute", "You've worked it out: they are quarrelling with a neighbour.");
                  }).withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.ITALIC}));
                  t.answers.put(p.getUUID(), "watch");
                  ActingCtx ctx = new ActingCtx(p, "trouble_divined");
                  ctx.trouble = t;
                  ctx.subject = s;
                  ctx.target = s;
                  ctx.tag("watch");
                  ActingEngine.fire(ctx);
               }
            }
         }
      }
   }

   public static void readNearby(ServerPlayer p) {
      for (LivingEntity s : TroubleManager.activeNear(p.serverLevel(), p.position(), 16.0)) {
         Trouble t = TroubleManager.of(s);
         if (t != null && !t.answers.containsKey(p.getUUID())) {
            p.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.trouble_interactions.between_the_lines_you_find", "Between the lines you find what %s needs:", s.getName()).withStyle(ChatFormatting.AQUA));
            reveal(p, s, t, "read", "");
            return;
         }
      }
   }

   static boolean isPlayerNear(ServerLevel level, LivingEntity s, Player p, double r) {
      return p.level() == level && p.distanceTo(s) <= r;
   }

   static boolean villager(LivingEntity e) {
      return e instanceof Villager;
   }
}
