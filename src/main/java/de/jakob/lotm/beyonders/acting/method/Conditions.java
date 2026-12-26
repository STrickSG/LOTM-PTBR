package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.acting.method.trouble.Trouble;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleHolder;
import de.jakob.lotm.util.BeyonderData;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

public final class Conditions {
   public static final Set<String> EFFECTFUL = Set.of("daily", "daily_distinct", "count", "distinct", "streak", "mark", "first", "consume");

   private Conditions() {
   }

   public static boolean isEffectful(String cond) {
      String c = cond.startsWith("!") ? cond.substring(1) : cond;
      int i = c.indexOf(58);
      return EFFECTFUL.contains(i < 0 ? c : c.substring(0, i));
   }

   public static boolean test(ActingCtx ctx, String cond) {
      boolean neg = cond.startsWith("!");
      String c = neg ? cond.substring(1) : cond;
      String[] a = c.split(":");

      boolean r;
      try {
         r = eval(ctx, a);
      } catch (Exception e) {
         r = false;
      }

      return neg != r;
   }

   private static boolean any(String options, String value) {
      if (value == null) {
         return false;
      } else {
         for (String o : options.split("\\|")) {
            if (o.equals(value)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean anyContains(String options, String value) {
      if (value != null && !value.isEmpty()) {
         for (String o : options.split("\\|")) {
            if (value.contains(o)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static float f(String s) {
      return Float.parseFloat(s);
   }

   private static float pct(String s) {
      float v = Float.parseFloat(s);
      return v > 1.0F ? v / 100.0F : v;
   }

   private static int i(String s) {
      return Integer.parseInt(s);
   }

   private static boolean eval(ActingCtx ctx, String[] a) {
      ServerPlayer p = ctx.player;
      ServerLevel level = p.serverLevel();
      long now = level.getGameTime();
      long day = Places.day(level);
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      FightTracker.Fight fight = ctx.fight;
      LivingEntity t = ctx.target;
      Trouble tr = ctx.trouble;
      String name = a[0];
      switch (name) {
         case "event":
            return any(a[1], ctx.event);
         case "ability":
            return any(a[1], ctx.ability);
         case "ability_kw":
            return anyContains(a[1], ctx.ability);
         case "ability_of":
            return AbilityIndex.isOf(ctx.ability, a[1], a.length > 2 ? i(a[2]) : -1);
         case "ability_area":
            return AbilityIndex.isArea(ctx.ability);
         case "divining":
            return AbilityIndex.isDivining(ctx.ability);
         case "ability_cat":
            return AbilityIndex.categories(ctx.ability).stream().anyMatch(c -> any(a[1], c));
         case "day_num_at_least":
            return DayLog.get(p, a[1]) >= f(a[2]);
         case "day_num_below":
            return DayLog.get(p, a[1]) < f(a[2]);
         case "day_set_at_least":
            return DayLog.set(p, a[1]).size() >= i(a[2]);
         case "answer_by":
            return tr != null && any(a[1], tr.answers.get(p.getUUID()));
         case "target_unseen_last":
            return t != null && !SeenTracker.seenBy(t, p, now - i(a[1]));
         case "target_owned":
            return t != null && p.getUUID().equals(Relations.ownerOf(t));
         case "target_tamed":
            return t instanceof TamableAnimal ta && ta.isTame();
         case "stronger_than_me":
            return t != null && Relations.isStronger(t, p);
         case "transformed":
            return Forms.transformed(p);
         case "demonic_form":
            return Forms.demonic(p);
         case "in_host":
            return Forms.inHost(p);
         case "vow_active":
            return st.misc.contains("vow");
         case "state_ticks":
            return StateTracker.ticks(p, a[1]) >= i(a[2]);
         case "has_mark":
            return st.misc.contains("m_" + a[1]);
         case "consume":
            if (!st.misc.contains("m_" + a[1])) {
               return false;
            }

            st.misc.remove("m_" + a[1]);
            return true;
         case "far_from": {
            Optional<BlockPos> pos = NbtUtils.readBlockPos(st.misc, "m_" + a[1] + "_pos");
            return pos.isPresent() && pos.get().distSqr(p.blockPosition()) >= (double)i(a[2]) * i(a[2]);
         }
         case "not_hit_since":
            return p.getPersistentData().getLong("lotm_last_hit_t") < st.misc.getLong("m_" + a[1]);
         case "value_contains":
            return anyContains(a[2], ctx.values.getOrDefault(a[1], ""));
         case "fight_used_foreign":
            return fight != null && fight.abilities.stream().anyMatch(x -> !AbilityIndex.isOf(x, BeyonderData.getPathway(p), -1));
         case "tag":
            return ctx.tags.stream().anyMatch(x -> any(a[1], x));
         case "value":
            return any(a[2], ctx.values.get(a[1]));
         case "num_at_least":
            return ctx.nums.getOrDefault(a[1], 0.0F) >= f(a[2]);
         case "num_below":
            return ctx.nums.getOrDefault(a[1], 0.0F) < f(a[2]);
         case "state":
            return any(a[1], ctx.state);
         case "held":
            return ctx.state.equals(a[1]) && ctx.stateTicks >= i(a[2]);
         case "night":
            return level.isNight();
         case "day":
            return level.isDay();
         case "dawn":
            return Places.dawn(level);
         case "dusk":
            return Places.dusk(level);
         case "noon":
            return Places.noon(level);
         case "full_moon":
            return Places.fullMoon(level);
         case "raining":
            return level.isRaining();
         case "thunder":
            return level.isThundering();
         case "in_sunlight":
            return Places.inSunlight(p);
         case "in_darkness":
            return Places.inDarkness(p);
         case "underwater":
            return p.isUnderWater();
         case "in_water":
            return p.isInWater();
         case "airborne":
            return !p.onGround() && !p.isInWater();
         case "at_sea":
            return Places.atSea(p);
         case "high_altitude":
            return p.getY() > (a.length > 1 ? i(a[1]) : 100);
         case "in_settlement":
            return Places.inSettlement(level, p.blockPosition());
         case "in_dangerous":
            return Places.inDangerous(p);
         case "in_church":
            return Places.inStructure(level, p.blockPosition(), Places.CHURCH);
         case "in_structure":
            return a.length > 1 ? anyContains(a[1], Places.structureAt(level, p.blockPosition())) : !Places.structureAt(level, p.blockPosition()).isEmpty();
         case "in_dimension":
            return anyContains(a[1], Places.dimension(p));
         case "in_biome": {
            Optional<ResourceKey<Biome>> key = level.getBiome(p.blockPosition()).unwrapKey();
            return key.isPresent() && anyContains(a[1], key.get().location().getPath());
         }
         case "open_sky":
            return Places.openSky(p, a.length > 1 ? i(a[1]) : 3);
         case "alone":
            return p.level()
               .getEntitiesOfClass(
                  LivingEntity.class,
                  p.getBoundingBox().inflate(32.0),
                  e -> e != p && (Relations.isSubject(e, p) && !(e instanceof Player) || Relations.isAlly(e, p) || e instanceof Player)
               )
               .isEmpty();
         case "audience":
            return SeenTracker.audience(p) >= i(a[1]);
         case "subjects_near":
            return p.level()
                  .getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(a.length > 2 ? i(a[2]) : 16.0), e -> Relations.isNpcSubject(e))
                  .size()
               >= i(a[1]);
         case "allies_near":
            return p.level()
                  .getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(a.length > 2 ? i(a[2]) : 16.0), e -> Relations.isAlly(e, p))
                  .size()
               >= i(a[1]);
         case "unseen_now":
            return !SeenTracker.seenByAnySubjectSince(p, now - 20L);
         case "low_health":
            return p.getHealth() / p.getMaxHealth() < f(a[1]);
         case "full_health":
            return p.getHealth() >= p.getMaxHealth();
         case "disguised":
            return SeenTracker.disguised(p);
         case "invisible":
            return p.isInvisible();
         case "sneaking":
            return p.isShiftKeyDown();
         case "starving":
            return p.getFoodData().getFoodLevel() <= 0;
         case "spirituality_below":
            return BeyonderData.getSpirituality(p) < BeyonderData.getMaxSpirituality(p) * f(a[1]);
         case "sanity_above":
            return ((SanityComponent)p.getData(ModAttachments.SANITY_COMPONENT)).getSanity() > pct(a[1]);
         case "sanity_below":
            return ((SanityComponent)p.getData(ModAttachments.SANITY_COMPONENT)).getSanity() < pct(a[1]);
         case "immersion_above":
            return st.immersion > pct(a[1]);
         case "empty_hands":
            return p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty();
         case "holding":
            return anyContains(a[1], BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).getPath());
         case "no_armor":
            for (ItemStack s : p.getArmorSlots()) {
               if (!s.isEmpty()) {
                  return false;
               }
            }

            return true;
         case "has_item":
            return p.getInventory().items.stream().anyMatch(s -> !s.isEmpty() && anyContains(a[1], BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()));
         case "pathway_seq":
            return BeyonderData.getSequence(p) <= i(a[1]);
         case "target":
            return t != null && kindAny(t, a[1], p);
         case "target_stronger":
            return t != null && Relations.isStronger(t, p);
         case "target_boss":
            return t != null && Relations.isBoss(t);
         case "target_low":
            return t != null && t.getHealth() / t.getMaxHealth() < f(a[1]);
         case "target_unaware":
            return t != null && (fight == null || fight.opponents.get(t.getUUID()) == null || fight.opponents.get(t.getUUID()).firstHitUnaware);
         case "target_unseen": {
            if (t == null) {
               return false;
            }

            long since = fight != null ? fight.start - (a.length > 1 ? i(a[1]) : 0) : now - (a.length > 1 ? i(a[1]) : 1200);
            return !SeenTracker.seenBy(t, p, since);
         }
         case "target_fleeing":
            return t instanceof Mob m && m.getTarget() != p && t.getHealth() / t.getMaxHealth() < 0.25F;
         case "target_attacking_subject":
            return t instanceof Mob m
               && m.getTarget() != null
               && m.getTarget() != p
               && (Relations.isSubject(m.getTarget(), p) || Relations.isAlly(m.getTarget(), p));
         case "target_targeting_me":
            return t instanceof Mob m && m.getTarget() == p;
         case "target_sleeping":
            return t != null && t.isSleeping();
         case "target_tagged":
            return t != null && t.getPersistentData().getBoolean(a[1]);
         case "target_has_trouble":
            return t != null
               && ((TroubleHolder)t.getData(ModAttachments.TROUBLE)).trouble != null
               && ((TroubleHolder)t.getData(ModAttachments.TROUBLE)).trouble.active();
         case "target_pathway":
            return t != null && BeyonderData.isBeyonder(t) && any(a[1], BeyonderData.getPathway(t));
         case "target_corrupted":
            return t != null && (t.getPersistentData().getBoolean("lotm_corrupted") || t.getPersistentData().getFloat("lotm_frenzy") > 0.3F);
         case "fight":
            return fight != null;
         case "fight_min_health":
            return fight != null && fight.minHealth < f(a[1]);
         case "fight_no_heal":
            return fight != null && !fight.healed;
         case "fight_no_retreat":
            return fight != null && fight.maxRetreat < f(a[1]);
         case "fight_damage_only":
            if (fight != null && !(fight.totalDealt <= 0.0F)) {
               float sum = 0.0F;

               for (String k : a[1].split("\\|")) {
                  sum += fight.share(k);
               }

               return sum >= 0.99F;
            }

            return false;
         case "fight_damage_share": {
            if (fight == null) {
               return false;
            }

            float sum = 0.0F;

            for (String k : a[1].split("\\|")) {
               sum += fight.share(k);
            }

            return sum >= f(a[2]);
         }
         case "fight_owned_share":
            return fight != null && fight.ownedShare() >= f(a[1]);
         case "fight_no_damage_dealt":
            return fight != null
               && fight.dealt.getOrDefault("melee", 0.0F)
                     + fight.dealt.getOrDefault("fists", 0.0F)
                     + fight.dealt.getOrDefault("ranged", 0.0F)
                     + fight.dealt.getOrDefault("ability", 0.0F)
                     + fight.dealt.getOrDefault("fire", 0.0F)
                     + fight.dealt.getOrDefault("curse", 0.0F)
                     + fight.dealt.getOrDefault("lightning", 0.0F)
                  <= 0.0F;
         case "fight_no_damage_taken":
            return fight != null && fight.taken <= 0.0F;
         case "fight_taken_at_least":
            return fight != null && fight.taken >= p.getMaxHealth() * f(a[1]);
         case "fight_enemies":
            return fight != null && fight.maxEnemies >= i(a[1]);
         case "fight_kills":
            return fight != null && fight.kills >= i(a[1]);
         case "fight_airborne_share":
            return fight != null && fight.hits > 0 && (float)fight.airborneHits / fight.hits >= f(a[1]);
         case "fight_weapons":
            return fight != null && fight.weapons.size() >= i(a[1]);
         case "fight_weapon":
            return fight != null && !fight.weapons.isEmpty() && fight.weapons.stream().allMatch(w -> any(a[1], w));
         case "fight_ambush":
            return fight != null && fight.opponents.values().stream().anyMatch(o -> o.firstHitUnaware);
         case "fight_unseen":
            return fight != null && fight.opponents.values().stream().allMatch(o -> o.entity == null || !SeenTracker.seenBy(o.entity, p, fight.start));
         case "fight_abilities":
            return fight != null && fight.abilities.size() >= i(a[1]);
         case "fight_used":
            return fight != null && fight.abilities.stream().anyMatch(x -> anyContains(a[1], x));
         case "fight_no_area":
            return fight != null && fight.abilities.stream().noneMatch(AbilityIndex::isArea);
         case "fight_no_abilities":
            return fight != null && fight.abilities.isEmpty();
         case "fight_dodged":
            return fight != null && fight.dodges.stream().anyMatch(x -> any(a[1], x));
         case "fight_misses":
            return fight != null && fight.misses >= i(a[1]);
         case "fight_hits_before_strike":
            return fight != null && fight.hitsTakenBeforeStrike >= i(a[1]);
         case "fight_was_losing":
            return fight != null && fight.wasLosing;
         case "fight_silent":
            return fight != null && !fight.chatted;
         case "fight_weather_changed":
            return fight != null && fight.weatherChanged;
         case "fight_in_sunlight":
            return fight != null && fight.sunlight;
         case "fight_underwater":
            return fight != null && fight.underwater;
         case "fight_at_night":
            return fight != null && fight.startNight;
         case "fight_dawn":
            return fight != null && fight.startDawn;
         case "fight_dusk":
            return fight != null && fight.startDusk;
         case "fight_duration":
            return fight != null && fight.duration() >= i(a[1]);
         case "fight_stronger":
            return fight != null && fight.opponents.values().stream().anyMatch(o -> o.entity != null && Relations.isStronger(o.entity, p));
         case "fight_target":
            return fight != null && fight.opponents.values().stream().anyMatch(o -> o.entity != null && kindAny(o.entity, a[1], p));
         case "fight_stayed_near":
            return fight != null && p.position().distanceTo(fight.startPos) <= f(a[1]);
         case "fight_allies_near":
            return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16.0), e -> Relations.isAlly(e, p)).size() >= i(a[1]);
         case "success":
            return tr != null && tr.state == Trouble.State.SUCCESS;
         case "fail":
            return tr != null && tr.state == Trouble.State.FAIL;
         case "credit":
            return tr != null && p.getUUID().equals(tr.credit);
         case "nobody_credit":
            return tr != null && tr.credit == null;
         case "credit_kind":
            return tr != null && p.getUUID().equals(tr.credit) && any(a[1], tr.creditKind);
         case "prediction":
            return tr != null && tr.predictions.containsKey(p.getUUID());
         case "predicted_true":
            return tr != null && tr.predictions.containsKey(p.getUUID()) && tr.predictions.get(p.getUUID()) == (tr.state == Trouble.State.SUCCESS);
         case "divined":
            return tr != null && tr.divined.containsKey(p.getUUID());
         case "unseen_since_divine":
            if (tr != null && ctx.subject != null) {
               Long d = tr.divined.get(p.getUUID());
               return d != null && !SeenTracker.seenBy(ctx.subject, p, d);
            }

            return false;
         case "unseen_since_touch":
            if (tr != null && ctx.subject != null) {
               Long c = tr.clues.getOrDefault(p.getUUID(), tr.creditTick);
               return !SeenTracker.seenBy(ctx.subject, p, c - 20L);
            }

            return false;
         case "subject_unseen":
            return ctx.subject != null && !SeenTracker.seenBy(ctx.subject, p, tr != null ? tr.created : now - 24000L);
         case "no_interference":
            return tr != null && !tr.touched.contains(p.getUUID()) && ctx.subject != null && p.distanceTo(ctx.subject) <= 48.0F;
         case "trouble_type":
            return tr != null && any(a[1], tr.typeName());
         case "clue_by_me":
            return tr != null && tr.clues.containsKey(p.getUUID());
         case "dreamed":
            return tr != null && tr.dreamEntered.contains(p.getUUID());
         case "suggested":
            return tr != null && tr.suggested.contains(p.getUUID());
         case "trouble_night":
            return tr != null && tr.type == Trouble.Type.THREATENED;
         case "subject_slept":
            return ctx.subject != null && ctx.subject.getPersistentData().getBoolean("lotm_acting_slept_through");
         case "subject":
            return ctx.subject != null && kindAny(ctx.subject, a[1], p);
         case "daily":
            return st.dailyCount("d_" + a[1], day, 1) == i(a[2]);
         case "daily_distinct": { {
            String v = field(ctx, a[3]);
            if (v.isEmpty()) {
               return false;
            }

            int before = st.misc.getLong("dd_" + a[1] + "_day") == day ? st.miscSet("dd_" + a[1]).size() : 0;
            int size = st.dailySet("dd_" + a[1], day, v);
            return size >= i(a[2]) && before < i(a[2]);
         }
         }
         case "count": { {
            int v = st.misc.getInt("c_" + a[1]) + 1;
            st.misc.putInt("c_" + a[1], v);
            return v % Math.max(1, i(a[2])) == 0;
         }
         }
         case "distinct": { {
            String v = field(ctx, a[3]);
            if (v.isEmpty()) {
               return false;
            }

            boolean added = st.miscAdd("ds_" + a[1], v);
            return added && st.miscSet("ds_" + a[1]).size() >= i(a[2]);
         }
         }
         case "first": { {
            String v = field(ctx, a[2]);
            return !v.isEmpty() && st.miscAdd("f_" + a[1], v);
         }
         }
         case "streak":
            return st.streak(a[1], day) >= i(a[2]) && st.dailyCount("sk_" + a[1], day, 1) == 1;
         case "mark":
            st.misc.putLong("m_" + a[1], now);
            st.misc.put("m_" + a[1] + "_pos", NbtUtils.writeBlockPos(p.blockPosition()));
            return true;
         case "within":
            for (String m : a[1].split("\\|")) {
               if (st.misc.contains("m_" + m) && now - st.misc.getLong("m_" + m) <= i(a[2])) {
                  return true;
               }
            }

            return false;
         case "not_within":
            for (String m : a[1].split("\\|")) {
               if (st.misc.contains("m_" + m) && now - st.misc.getLong("m_" + m) <= i(a[2])) {
                  return false;
               }
            }

            return true;
         case "has_count":
            return st.misc.getInt("c_" + a[1]) >= i(a[2]);
         case "has_distinct":
            return st.miscSet("ds_" + a[1]).size() >= i(a[2]);
         case "realized":
            return st.realized.contains(a[1]);
         default:
            return false;
      }
   }

   private static boolean kindAny(LivingEntity e, String kinds, ServerPlayer p) {
      for (String k : kinds.split("\\|")) {
         if (Relations.isKind(e, k, p)) {
            return true;
         }
      }

      return false;
   }

   private static String field(ActingCtx ctx, String name) {
      ServerPlayer p = ctx.player;

      return switch (name) {
         case "event" -> ctx.event;
         case "ability" -> ctx.ability;
         case "target_type" -> ctx.target == null ? "" : Relations.typeKey(ctx.target);
         case "target" -> ctx.target == null ? "" : ctx.target.getUUID().toString();
         case "subject" -> ctx.subject == null ? "" : ctx.subject.getUUID().toString();
         case "weapon" -> ctx.fight != null && !ctx.fight.weapons.isEmpty() ? String.join(",", ctx.fight.weapons) : "";
         case "biome" -> (String)p.serverLevel().getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("");
         case "dimension" -> Places.dimension(p);
         case "structure" -> Places.structureAt(p.serverLevel(), p.blockPosition());
         case "settlement" -> Places.settlementKey(p.serverLevel(), p.blockPosition());
         case "chunk" -> p.chunkPosition().toString();
         case "pathway" -> ctx.target != null && BeyonderData.isBeyonder(ctx.target) ? BeyonderData.getPathway(ctx.target) : "";
         case "day" -> String.valueOf(Places.day(p.serverLevel()));
         case "pos" -> {
            Vec3 v = p.position();
            yield ((int)v.x >> 6) + "," + ((int)v.z >> 6);
         }
         default -> (String)ctx.values.getOrDefault(name, "");
      };
   }
}
