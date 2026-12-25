package de.jakob.lotm.cutscene;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class CutsceneManager {
   private static final Gson GSON = new GsonBuilder().create();
   private static volatile Map<ResourceLocation, CutsceneDefinition> definitions = Map.of();
   private static final Map<UUID, CutsceneManager.Session> WATCHING = new ConcurrentHashMap<>();
   private static final List<CutsceneManager.Showing> SHOWINGS = new ArrayList<>();
   private static int nextSession = 1;
   private static final int GRACE = 40;

   private CutsceneManager() {
   }

   @Nullable
   public static CutsceneDefinition get(ResourceLocation id) {
      return definitions.get(id);
   }

   public static Set<ResourceLocation> ids() {
      return definitions.keySet();
   }

   @SubscribeEvent
   public static void onAddReload(AddReloadListenerEvent event) {
      event.addListener(new CutsceneManager.Loader());
   }

   public static List<ServerPlayer> play(ResourceLocation id, ServerPlayer player) {
      return play(id, player.serverLevel(), player.position(), player.getYRot(), player);
   }

   public static List<ServerPlayer> play(ResourceLocation id, ServerLevel level, Vec3 pos, float yaw, @Nullable ServerPlayer subject) {
      CutsceneDefinition def = get(id);
      if (def == null) {
         LOTMCraft.LOGGER.warn("Unknown cutscene {}", id);
         return List.of();
      } else {
         return play(id, def, level, pos, yaw, subject, def.audience(), def.radius());
      }
   }

   public static List<ServerPlayer> play(
      ResourceLocation id, ServerLevel level, Vec3 pos, float yaw, @Nullable ServerPlayer subject, CutsceneDefinition.Audience audience, double radius
   ) {
      CutsceneDefinition def = get(id);
      if (def == null) {
         LOTMCraft.LOGGER.warn("Unknown cutscene {}", id);
         return List.of();
      } else {
         return play(id, def, level, pos, yaw, subject, audience, radius);
      }
   }

   public static List<ServerPlayer> play(
      ResourceLocation id,
      CutsceneDefinition def,
      ServerLevel level,
      Vec3 pos,
      float yaw,
      @Nullable ServerPlayer subject,
      CutsceneDefinition.Audience audience,
      double radius
   ) {
      List<ServerPlayer> viewers = audience(level, pos, subject, audience, radius);
      if (viewers.isEmpty()) {
         return viewers;
      } else {
         int session = nextSession++;
         int seed = level.random.nextInt(1024);
         long end = level.getServer().getTickCount() + def.duration() + 40;
         CutsceneNetwork.Play packet = new CutsceneNetwork.Play(session, id, def, pos.x, pos.y, pos.z, yaw, subject == null ? -1 : subject.getId(), seed);

         for (ServerPlayer p : viewers) {
            WATCHING.put(p.getUUID(), new CutsceneManager.Session(session, id, end, def.invulnerable(), def.skippable()));
            if (def.invulnerable()) {
               dropTargets(p);
            }

            PacketDistributor.sendToPlayer(p, packet, new CustomPacketPayload[0]);
         }

         if (!def.commands().isEmpty()) {
            CutsceneManager.Showing sh = new CutsceneManager.Showing(
               id,
               def,
               level,
               pos,
               yaw,
               subject == null ? null : subject.getUUID(),
               viewers.stream().<UUID>map(Entity::getUUID).toList(),
               level.getServer().getTickCount()
            );
            SHOWINGS.add(sh);
            runDue(sh, level.getServer());
         }

         return viewers;
      }
   }

   public static List<ServerPlayer> audience(ServerLevel level, Vec3 pos, @Nullable ServerPlayer subject, CutsceneDefinition.Audience audience, double radius) {
      List<ServerPlayer> out = new ArrayList<>();
      switch (audience) {
         case SUBJECT:
            if (subject != null && subject.serverLevel() == level) {
               out.add(subject);
            }
            break;
         case RADIUS:
            double r = Math.min(Math.max(radius, 1.0), 512.0);

            for (ServerPlayer p : level.players()) {
               if (p.position().distanceToSqr(pos) <= r * r) {
                  out.add(p);
               }
            }
            break;
         case DIMENSION:
            out.addAll(level.players());
      }

      out.removeIf(Entity::isRemoved);
      return out;
   }

   public static void stop(ServerPlayer player) {
      WATCHING.remove(player.getUUID());
      PacketDistributor.sendToPlayer(player, new CutsceneNetwork.Stop(-1), new CustomPacketPayload[0]);
   }

   public static boolean isWatching(ServerPlayer player) {
      return WATCHING.containsKey(player.getUUID());
   }

   @Nullable
   public static ResourceLocation watching(ServerPlayer player) {
      CutsceneManager.Session s = WATCHING.get(player.getUUID());
      return s == null ? null : s.cutscene();
   }

   static void onSkip(ServerPlayer player, int session) {
      CutsceneManager.Session s = WATCHING.get(player.getUUID());
      if (s != null && s.id() == session && s.skippable()) {
         WATCHING.remove(player.getUUID());
      }
   }

   private static void dropTargets(ServerPlayer p) {
      for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32.0), m -> m.getTarget() == p)) {
         mob.setTarget(null);
      }
   }

   private static boolean protectedNow(ServerPlayer p) {
      CutsceneManager.Session s = WATCHING.get(p.getUUID());
      return s != null && s.invulnerable();
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      if (!SHOWINGS.isEmpty()) {
         for (CutsceneManager.Showing sh : new ArrayList<>(SHOWINGS)) {
            runDue(sh, server);
         }

         SHOWINGS.removeIf(sh -> sh.next >= sh.def.commands().size());
      }

      if (WATCHING.isEmpty()) {
         return;
      }
      long now = server.getTickCount();
      WATCHING.values().removeIf(s -> now > s.endTick());
   }

   private static void runDue(CutsceneManager.Showing sh, MinecraftServer server) {
      List<CutsceneDefinition.Command> cmds = sh.def.commands();
      long elapsed = server.getTickCount() - sh.start;

      while (sh.next < cmds.size() && cmds.get(sh.next).t() <= elapsed) {
         CutsceneDefinition.Command c = cmds.get(sh.next++);
         String text = c.command().startsWith("/") ? c.command().substring(1) : c.command();

         try {
            switch (c.as()) {
               case SERVER -> server.getCommands()
                     .performPrefixedCommand(
                        server.createCommandSourceStack()
                           .withLevel(sh.level)
                           .withPosition(sh.pos)
                           .withRotation(new Vec2(0.0F, sh.yaw))
                           .withPermission(2)
                           .withSuppressedOutput(),
                        text
                     );
               case SUBJECT -> {
                  ServerPlayer p = sh.subject == null ? null : server.getPlayerList().getPlayer(sh.subject);
                  if (p != null) {
                     server.getCommands().performPrefixedCommand(asPlayer(p), text);
                  }
               }
               case VIEWERS -> {
                  for (UUID u : sh.viewers) {
                     ServerPlayer p = server.getPlayerList().getPlayer(u);
                     if (p != null) {
                        server.getCommands().performPrefixedCommand(asPlayer(p), text);
                     }
                  }
               }
            }
         } catch (RuntimeException e) {
            LOTMCraft.LOGGER.error("Cutscene {}: command at tick {} failed: {}", sh.id, c.t(), e.getMessage());
         }
      }
   }

   private static CommandSourceStack asPlayer(ServerPlayer p) {
      return p.createCommandSourceStack().withPermission(2).withSuppressedOutput();
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDamage(LivingIncomingDamageEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && protectedNow(p) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAbilityUse(AbilityUseEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && isWatching(p)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onTarget(LivingChangeTargetEvent event) {
      if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer p && protectedNow(p)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && isWatching(p)) {
         stop(p);
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && isWatching(p)) {
         stop(p);
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      SHOWINGS.clear();
      WATCHING.clear();
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      WATCHING.remove(event.getEntity().getUUID());
   }

   private static final class Loader extends SimpleJsonResourceReloadListener {
      Loader() {
         super(CutsceneManager.GSON, "cutscenes");
      }

      protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
         Map<ResourceLocation, CutsceneDefinition> out = new HashMap<>();
         files.forEach((id, json) -> {
            try {
               out.put(id, CutsceneDefinition.fromJson(json.getAsJsonObject()));
            } catch (RuntimeException e) {
               LOTMCraft.LOGGER.error("Bad cutscene {}: {}", id, e.getMessage());
            }
         });
         CutsceneManager.definitions = Collections.unmodifiableMap(out);
         LOTMCraft.LOGGER.info("Loaded {} cutscene(s)", out.size());
      }
   }

   private record Session(int id, ResourceLocation cutscene, long endTick, boolean invulnerable, boolean skippable) {
   }

   private static final class Showing {
      final ResourceLocation id;
      final CutsceneDefinition def;
      final ServerLevel level;
      final Vec3 pos;
      final float yaw;
      @Nullable
      final UUID subject;
      final List<UUID> viewers;
      final long start;
      int next;

      Showing(ResourceLocation id, CutsceneDefinition def, ServerLevel level, Vec3 pos, float yaw, @Nullable UUID subject, List<UUID> viewers, long start) {
         this.id = id;
         this.def = def;
         this.level = level;
         this.pos = pos;
         this.yaw = yaw;
         this.subject = subject;
         this.viewers = viewers;
         this.start = start;
      }
   }
}
