package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class StateTracker {
   private static final Map<String, Predicate<ServerPlayer>> STATES = new LinkedHashMap<>();
   private static final double SCAN_RANGE = 64.0;
   private static ServerPlayer scanOwner;
   private static List<LivingEntity> scan;
   private static final Set<String> CUMULATIVE = Set.of("in_host", "summons_active", "transformed_total");

   private StateTracker() {
   }

   public static void reset(ServerPlayer p, String state) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      st.timers.remove(state);
      st.timerPaid.remove(state);
   }

   public static int ticks(ServerPlayer p, String state) {
      return ((ActingState)p.getData(ModAttachments.ACTING_STATE)).timers.getOrDefault(state, 0);
   }

   static void tick(ServerPlayer p) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      Map<String, Set<Integer>> thresholds = PrincipleRegistry.stateThresholds();
      scanOwner = p;
      scan = null;

      try {
         states(p, st, thresholds);
      } finally {
         scanOwner = null;
         scan = null;
      }

      dayTallies(p);
      routine(p);
   }

   private static void states(ServerPlayer p, ActingState st, Map<String, Set<Integer>> thresholds) {
      for (Entry<String, Predicate<ServerPlayer>> e : STATES.entrySet()) {
         String name = e.getKey();

         boolean holds;
         try {
            holds = e.getValue().test(p);
         } catch (Exception var14) {
            holds = false;
         }

         if (!holds) {
            if (!CUMULATIVE.contains(name)) {
               st.timers.remove(name);
               st.timerPaid.remove(name);
            }
         } else {
            int before = st.timers.getOrDefault(name, 0);
            int now = before + 20;
            st.timers.put(name, now);
            if (name.equals("near_ally") && before < 6000 && now >= 6000) {
               Anchors.nearAllies(p);
            }

            Set<Integer> ts = thresholds.get(name);
            if (ts != null) {
               for (int t : ts) {
                  boolean crossed = CUMULATIVE.contains(name) ? t > 0 && before / t < now / t : before < t && now >= t;
                  if (crossed) {
                     ActingCtx ctx = new ActingCtx(p, "state");
                     ctx.state = name;
                     ctx.stateTicks = now;
                     ctx.fight = FightTracker.current(p);
                     ActingEngine.fire(ctx);
                  }
               }
            }
         }
      }
   }

   private static List<LivingEntity> around(ServerPlayer p, double r, Predicate<LivingEntity> filter) {
      AABB box = p.getBoundingBox().inflate(r);
      if (scanOwner == p && !(r > 64.0)) {
         if (scan == null) {
            scan = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(64.0), ex -> ex != p);
         }

         List<LivingEntity> out = new ArrayList<>();

         for (LivingEntity e : scan) {
            if (e.isAlive() && e.getBoundingBox().intersects(box) && filter.test(e)) {
               out.add(e);
            }
         }

         return out;
      } else {
         return p.level().getEntitiesOfClass(LivingEntity.class, box, ex -> ex != p && filter.test(ex));
      }
   }

   private static void dayTallies(ServerPlayer p) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      Vec3 last = st.misc.contains("lastPosX") ? new Vec3(st.misc.getDouble("lastPosX"), p.getY(), st.misc.getDouble("lastPosZ")) : p.position();
      String lastDim = st.misc.getString("lastDim");
      double moved = lastDim.equals(Places.dimension(p)) ? Math.sqrt(Math.pow(p.getX() - last.x, 2.0) + Math.pow(p.getZ() - last.z, 2.0)) : 0.0;
      if (moved < 200.0) {
         DayLog.add(p, "travel", (float)moved);
         if (!p.onGround() && !p.isInWater() && p.getVehicle() == null) {
            DayLog.add(p, "air_travel", (float)moved);
         }

         if (p.level().isNight()) {
            DayLog.add(p, "night_travel", (float)moved);
         }

         if (Places.atSea(p)) {
            DayLog.add(p, "sea_travel", (float)moved);
         }
      }

      if (!lastDim.isEmpty() && !lastDim.equals(Places.dimension(p))) {
         DayLog.add(p, "dimension_changes", 1.0F);
      }

      st.misc.putDouble("lastPosX", p.getX());
      st.misc.putDouble("lastPosZ", p.getZ());
      st.misc.putString("lastDim", Places.dimension(p));
      if (Places.inSunlight(p)) {
         DayLog.add(p, "sunlight", 20.0F);
      }

      if (!p.getMainHandItem().isEmpty()
         && !p.getMainHandItem().getItem().builtInRegistryHolder().key().location().getPath().contains("air")
         && FightTracker.isWeapon(p.getMainHandItem())) {
         DayLog.add(p, "weapon_ticks", 20.0F);
      }

      if (Forms.transformed(p)) {
         DayLog.add(p, "transformed", 20.0F);
      } else {
         DayLog.add(p, "human", 20.0F);
      }

      if (SeenTracker.seenByAnySubjectSince(p, p.level().getGameTime() - 20L)) {
         DayLog.add(p, "seen_by_subjects", 20.0F);
      }

      if (Places.inSettlement(p.serverLevel(), p.blockPosition())) {
         DayLog.add(p, "in_settlement", 20.0F);
         DayLog.addSet(p, "settlements", Places.settlementKey(p.serverLevel(), p.blockPosition()));
      }

      if (company(p, 32.0, true) > 0) {
         DayLog.add(p, "near_ally", 20.0F);
      }

      if (p.isSprinting()) {
         DayLog.add(p, "sprint", 20.0F);
      }

      boolean armour = false;

      for (ItemStack s : p.getArmorSlots()) {
         if (!s.isEmpty()) {
            armour = true;
         }
      }

      if (armour) {
         DayLog.add(p, "armor", 20.0F);
      }

      if (p.level().isDay() && p.level().getBrightness(LightLayer.SKY, p.blockPosition()) <= 4) {
         DayLog.add(p, "out_of_skylight", 20.0F);
      }

      if (p.level().isDay() && Places.inSunlight(p)) {
         DayLog.add(p, "day_sunlight", 20.0F);
      }
   }

   private static void routine(ServerPlayer p) {
      long t = Places.timeOfDay(p.serverLevel());
      int slot = -1;

      for (int i = 0; i < 4; i++) {
         if (t >= i * 6000L + 1000L && t < i * 6000L + 1020L) {
            slot = i;
         }
      }

      if (slot >= 0) {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         String area = (p.getBlockX() >> 5) + "," + (p.getBlockZ() >> 5) + "@" + Places.dimension(p);
         String prev = st.misc.getString("routine_y_" + slot);
         if (area.equals(prev)) {
            DayLog.add(p, "routine_match", 1.0F);
            if (company(p, 16.0, false) > 0) {
               DayLog.add(p, "routine_match_company", 1.0F);
            }
         }

         st.misc.putString("routine_t_" + slot, area);
      }
   }

   static void rollRoutine(ActingState st) {
      for (int i = 0; i < 4; i++) {
         st.misc.putString("routine_y_" + i, st.misc.getString("routine_t_" + i));
      }
   }

   private static boolean still(ServerPlayer p) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      Vec3 anchor = new Vec3(st.misc.getDouble("stillX"), st.misc.getDouble("stillY"), st.misc.getDouble("stillZ"));
      if (st.misc.contains("stillX") && !(anchor.distanceTo(p.position()) > 1.5)) {
         return true;
      } else {
         st.misc.putDouble("stillX", p.getX());
         st.misc.putDouble("stillY", p.getY());
         st.misc.putDouble("stillZ", p.getZ());
         return false;
      }
   }

   private static boolean nearMobs(ServerPlayer p, double r) {
      return !around(p, r, e -> e instanceof Enemy).isEmpty();
   }

   private static boolean nearWater(ServerPlayer p, int r) {
      BlockPos c = p.blockPosition();

      for (BlockPos b : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 1, r))) {
         if (p.level().getFluidState(b).is(FluidTags.WATER)) {
            return true;
         }
      }

      return false;
   }

   public static int company(ServerPlayer p, double r, boolean allyOnly) {
      return around(p, r, e -> Relations.isAlly(e, p) || !allyOnly && Relations.isNpcSubject(e)).size();
   }

   public static int owned(ServerPlayer p, double r) {
      return around(p, r, e -> p.getUUID().equals(Relations.ownerOf(e))).size();
   }

   private static boolean enclosed(ServerPlayer p) {
      ServerLevel level = p.serverLevel();
      BlockPos start = p.blockPosition();
      if (!level.getBlockState(start.above(2)).isSolid() && !level.getBlockState(start.above(3)).isSolid()) {
         return false;
      } else {
         Set<BlockPos> seen = new HashSet<>();
         ArrayDeque<BlockPos> q = new ArrayDeque<>();
         q.add(start);
         seen.add(start);

         while (!q.isEmpty()) {
            BlockPos b = q.poll();
            if (seen.size() > 25) {
               return false;
            }

            for (Direction d : Plane.HORIZONTAL) {
               BlockPos n = b.relative(d);
               if (!seen.contains(n) && !level.getBlockState(n).isSolid() && !level.getBlockState(n.above()).isSolid()) {
                  seen.add(n);
                  q.add(n);
               }
            }
         }

         return true;
      }
   }

   @SubscribeEvent
   public static void onChat(ServerChatEvent event) {
      ServerPlayer p = event.getPlayer();
      if (ticks(p, "silent") >= 12000) {
         ((ActingState)p.getData(ModAttachments.ACTING_STATE)).misc.putLong("m_silence_broken", p.level().getGameTime());
      }

      reset(p, "silent");
      reset(p, "silent_still");
      DayLog.add(p, "chat", 1.0F);
   }

   @SubscribeEvent
   public static void onHurt(Post event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getNewDamage() > 0.0F) {
         reset(p, "disguised");
         reset(p, "storm_still");
         DayLog.add(p, "damage_taken", event.getNewDamage());
      }

      if (event.getSource().getEntity() instanceof ServerPlayer p
         && event.getEntity() != p
         && (Relations.isAlly(event.getEntity(), p) || Relations.isNpcSubject(event.getEntity()))) {
         reset(p, "transformed_company");
      }
   }

   @SubscribeEvent
   public static void onWake(PlayerWakeUpEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         reset(p, "disguised");
         DayLog.add(p, "slept", 1.0F);
      }
   }

   @SubscribeEvent
   public static void onAbility(AbilityUsedEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getAbility() != null) {
         reset(p, "recognised_settlement");
         String id = event.getAbility().getId();
         if (AbilityIndex.isOf(id, "visionary", -1)) {
            reset(p, "near_company_8");
         }
      }
   }

   static {
      STATES.put("disguised", SeenTracker::disguised);
      STATES.put("at_sea", Places::atSea);
      STATES.put("at_sea_storm", p -> Places.atSea(p) && p.level().isThundering());
      STATES.put("silent", p -> true);
      STATES.put("silent_still", p -> still(p) && (nearMobs(p, 16.0) || !Places.structureAt(p.serverLevel(), p.blockPosition()).isEmpty()));
      STATES.put("in_sunlight", Places::inSunlight);
      STATES.put("sun_open", p -> Places.inSunlight(p) && Places.openSky(p, 3));
      STATES.put("in_darkness", Places::inDarkness);
      STATES.put(
         "unseen_settlement",
         p -> Places.inSettlement(p.serverLevel(), p.blockPosition()) && !SeenTracker.seenByAnySubjectSince(p, p.level().getGameTime() - 20L)
      );
      STATES.put(
         "recognised_settlement",
         p -> Places.inSettlement(p.serverLevel(), p.blockPosition())
            && !SeenTracker.disguised(p)
            && SeenTracker.seenByAnySubjectSince(p, p.level().getGameTime() - 40L)
      );
      STATES.put("enclosed", StateTracker::enclosed);
      STATES.put("starving", p -> p.getFoodData().getFoodLevel() <= 0);
      STATES.put("spirit_world", p -> Places.dimension(p).equals("lotmcraft:spirit_world"));
      STATES.put("in_dream", p -> Places.dimension(p).contains("dream"));
      STATES.put("dangerous_night", p -> p.level().isNight() && Places.inDangerous(p) && p.getHealth() >= p.getMaxHealth() * 0.5F);
      STATES.put("near_ally", p -> company(p, 16.0, true) > 0);
      STATES.put("near_company_8", p -> company(p, 8.0, false) > 0);
      STATES.put("shade_company", p -> p.level().isDay() && !Places.inSunlight(p) && company(p, 4.0, false) > 0);
      STATES.put("water_night", p -> p.level().isNight() && nearWater(p, 4) && !FightTracker.inFight(p));
      STATES.put("out_of_skylight_day", p -> p.level().isDay() && p.level().getBrightness(LightLayer.SKY, p.blockPosition()) <= 4);
      STATES.put("transformed", Forms::transformed);
      STATES.put("transformed_total", Forms::transformed);
      STATES.put("transformed_company", p -> Forms.transformed(p) && company(p, 16.0, false) > 0);
      STATES.put("demonic", Forms::demonic);
      STATES.put("in_host", Forms::inHost);
      STATES.put("summons_active", p -> owned(p, 64.0) > 0);
      STATES.put("owned_near", p -> owned(p, 16.0) > 0);
      STATES.put("storm_still", p -> p.level().isRaining() && still(p) && nearMobs(p, 16.0));
      STATES.put(
         "light_in_dark_place",
         p -> (Places.dimension(p).equals("lotmcraft:forsaken_land") || Places.structureAt(p.serverLevel(), p.blockPosition()).contains("ancient_city"))
            && p.serverLevel().getBrightness(LightLayer.BLOCK, p.blockPosition()) >= 10
      );
      STATES.put("low_health", p -> p.getHealth() < p.getMaxHealth() * 0.25F);
   }
}
