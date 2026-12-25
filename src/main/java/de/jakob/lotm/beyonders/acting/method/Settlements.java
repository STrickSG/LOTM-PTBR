package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class Settlements {
   public static final int REP_THRESHOLD = 5;
   private static final Set<String> WITCHCRAFT = Set.of(
      "curse_ability",
      "black_flame_ability",
      "frost_ability",
      "frost_manipulation_ability",
      "disease_ability",
      "plague_ability",
      "blood_loss_ability",
      "curse_of_destiny_ability",
      "petrification_ability"
   );

   private Settlements() {
   }

   @SubscribeEvent
   public static void onKill(LivingDeathEvent event) {
      if (event.getSource().getEntity() instanceof ServerPlayer p && p.level() instanceof ServerLevel level) {
         String key = Places.settlementKey(level, event.getEntity().blockPosition());
         if (!key.isEmpty() && SeenTracker.seenByAnySubjectSince(p, level.getGameTime() - 40L)) {
            CompoundTag rep = ActingWorldData.get(level.getServer()).rep(key, p.getStringUUID());
            rep.putInt("fear", rep.getInt("fear") + (Relations.isNpcSubject(event.getEntity()) ? 3 : 1));
         }
      }
   }

   @SubscribeEvent
   public static void onAbility(AbilityUsedEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getAbility() != null && WITCHCRAFT.contains(event.getAbility().getId())) {
         ServerLevel level = p.serverLevel();
         String key = Places.settlementKey(level, p.blockPosition());
         if (!key.isEmpty() && !SeenTracker.disguised(p) && SeenTracker.seenByAnySubjectSince(p, level.getGameTime() - 40L)) {
            CompoundTag rep = ActingWorldData.get(level.getServer()).rep(key, p.getStringUUID());
            rep.putInt("witch", rep.getInt("witch") + 1);
         }
      }
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 21) {
         ServerLevel level = p.serverLevel();
         String key = Places.settlementKey(level, p.blockPosition());
         if (!key.isEmpty() && !SeenTracker.disguised(p)) {
            ActingWorldData data = ActingWorldData.get(level.getServer());
            if (data.reputation.getCompound(key).contains(p.getStringUUID())) {
               CompoundTag rep = data.reputation.getCompound(key).getCompound(p.getStringUUID());
               boolean fear = rep.getInt("fear") >= 5;
               boolean witch = rep.getInt("witch") >= 5;
               if (fear || witch) {
                  if (witch && SeenTracker.seenByAnySubjectSince(p, level.getGameTime() - 40L)) {
                     DayLog.add(p, "witch_recognised", 1.0F);
                  }

                  List<AbstractVillager> fleeing = level.getEntitiesOfClass(
                     AbstractVillager.class, p.getBoundingBox().inflate(12.0), v -> SeenTracker.canSee(v, p)
                  );

                  for (AbstractVillager v : fleeing) {
                     Vec3 away = v.position().subtract(p.position()).normalize().scale(12.0).add(v.position());
                     if (v instanceof Villager vil) {
                        vil.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(BlockPos.containing(away), 0.7F, 1));
                     }
                  }

                  if (fleeing.size() >= 3) {
                     int settlements = 0;

                     for (String s : data.reputation.getAllKeys()) {
                        CompoundTag r = data.reputation.getCompound(s).getCompound(p.getStringUUID());
                        if (r.getInt(witch ? "witch" : "fear") >= 5) {
                           settlements++;
                        }
                     }

                     ActingCtx ctx = new ActingCtx(p, "event");
                     ctx.event = "subjects_flee";
                     ctx.tag(witch ? "witch" : "fear");
                     ctx.num("count", fleeing.size());
                     ctx.num("settlements", settlements);
                     ctx.value("settlement", key);
                     ActingEngine.fire(ctx);
                  }
               }
            }
         }
      }
   }

   static void dayEnd(ServerPlayer p, ActingCtx end) {
      ServerLevel level = p.serverLevel();
      String visited = end.values.getOrDefault("settlements", "");
      if (!visited.isEmpty()) {
         ActingWorldData data = ActingWorldData.get(level.getServer());
         long day = Places.day(level);
         String dim = level.dimension().location().toString();

         for (String key : visited.split(",")) {
            if (key.startsWith(dim + "@")) {
               String[] xz = key.substring(key.indexOf(64) + 1).split(",");
               if (xz.length < 2) {
                  return;
               }

               BlockPos center = new BlockPos(Integer.parseInt(xz[0]), p.getBlockY(), Integer.parseInt(xz[1]));
               List<Villager> vs = level.getEntitiesOfClass(Villager.class, new AABB(center).inflate(64.0, 128.0, 64.0));
               int levels = 0;

               for (Villager v : vs) {
                  levels += v.getVillagerData().getLevel();
               }

               CompoundTag hist = data.prosperity.getCompound(key);
               CompoundTag today = new CompoundTag();
               today.putInt("levels", levels);
               today.putInt("pop", vs.size());
               CompoundTag yesterday = hist.getCompound(String.valueOf(day - 1L));
               CompoundTag week = hist.getCompound(String.valueOf(day - 7L));
               hist.put(String.valueOf(day), today);
               hist.remove(String.valueOf(day - 8L));
               data.prosperity.put(key, hist);
               data.setDirty();
               if (yesterday.contains("levels") && levels > yesterday.getInt("levels")) {
                  fire(p, "village_level_up", key);
               }

               if (yesterday.contains("pop") && vs.size() > yesterday.getInt("pop")) {
                  fire(p, "population_up", key);
               }

               if (week.contains("levels") && levels + vs.size() > week.getInt("levels") + week.getInt("pop")) {
                  fire(p, "prosperity_week", key);
               }
            }
         }
      }
   }

   private static void fire(ServerPlayer p, String id, String key) {
      ActingCtx ctx = new ActingCtx(p, "event");
      ctx.event = id;
      ctx.value("settlement", key);
      ActingEngine.fire(ctx);
   }
}
