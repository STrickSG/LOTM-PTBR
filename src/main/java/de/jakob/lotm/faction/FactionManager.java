package de.jakob.lotm.faction;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import de.jakob.lotm.faction.shop.FactionShopCatalog;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public class FactionManager extends SimpleJsonResourceReloadListener {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static volatile Map<String, Faction> FACTIONS = Map.of();
   private static volatile Map<String, Set<String>> ENEMIES = Map.of();
   private static volatile Map<String, Set<String>> ALLIES = Map.of();
   private static volatile Map<String, Faction> BY_PATHWAY = Map.of();

   public FactionManager() {
      super(new Gson(), "factions");
   }

   protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
      Map<String, Faction> factions = new TreeMap<>();
      files.forEach(
         (id, json) -> Faction.CODEC
            .parse(JsonOps.INSTANCE, json)
            .resultOrPartial(err -> LOGGER.error("Bad faction {}: {}", id, err))
            .ifPresent(fx -> factions.put(id.getPath(), fx.withId(id.getPath())))
      );
      Map<String, Set<String>> enemies = new HashMap<>();
      Map<String, Set<String>> allies = new HashMap<>();
      Map<String, Faction> byPathway = new HashMap<>();

      for (Faction f : factions.values()) {
         enemies.computeIfAbsent(f.id(), k -> new HashSet<>());
         allies.computeIfAbsent(f.id(), k -> new HashSet<>());
      }

      for (Faction f : factions.values()) {
         for (String other : resolve(f, f.enemies(), factions)) {
            link(enemies, f.id(), other);
         }

         for (String other : resolve(f, f.allies(), factions)) {
            link(allies, f.id(), other);
         }

         for (String pathway : f.pathways()) {
            Faction previous = byPathway.put(pathway, f);
            if (previous != null) {
               LOGGER.warn("Pathway {} is claimed by both {} and {}; using {}", new Object[]{pathway, previous.id(), f.id(), f.id()});
            }
         }
      }

      allies.forEach((id, set) -> set.removeIf(other -> {
         boolean conflict = enemies.get(id).contains(other);
         if (conflict) {
            LOGGER.warn("Factions {} and {} are listed as both enemies and allies; keeping enemies", id, other);
         }

         return conflict;
      }));
      FACTIONS = Collections.unmodifiableMap(factions);
      ENEMIES = freeze(enemies);
      ALLIES = freeze(allies);
      BY_PATHWAY = Map.copyOf(byPathway);
      FactionShopCatalog.clear();
      LOGGER.info("Loaded {} factions", factions.size());
   }

   private static List<String> resolve(Faction owner, List<String> refs, Map<String, Faction> factions) {
      List<String> out = new ArrayList<>();

      for (String ref : refs) {
         if (ref.startsWith("#")) {
            String typeName = ref.substring(1);
            FactionType type = Arrays.stream(FactionType.values()).filter(t -> t.getSerializedName().equals(typeName)).findFirst().orElse(null);
            if (type == null) {
               LOGGER.warn("Faction {} names unknown faction type {}", owner.id(), ref);
            } else {
               factions.values().stream().filter(f -> f.type() == type && !f.id().equals(owner.id())).forEach(f -> out.add(f.id()));
            }
         } else if (factions.containsKey(ref)) {
            out.add(ref);
         } else {
            LOGGER.warn("Faction {} names unknown faction {}", owner.id(), ref);
         }
      }

      return out;
   }

   private static void link(Map<String, Set<String>> relation, String a, String b) {
      if (!a.equals(b)) {
         relation.get(a).add(b);
         relation.get(b).add(a);
      }
   }

   private static Map<String, Set<String>> freeze(Map<String, Set<String>> map) {
      Map<String, Set<String>> out = new HashMap<>();
      map.forEach((k, v) -> out.put(k, Set.copyOf(v)));
      return Map.copyOf(out);
   }

   @Nullable
   public static Faction get(String id) {
      return id == null ? null : FACTIONS.get(id);
   }

   public static Collection<Faction> all() {
      return FACTIONS.values();
   }

   public static Set<String> ids() {
      return FACTIONS.keySet();
   }

   @Nullable
   public static Faction forPathway(String pathway) {
      return BY_PATHWAY.get(pathway);
   }

   public static Set<String> enemiesOf(String id) {
      return ENEMIES.getOrDefault(id, Set.of());
   }

   public static Set<String> alliesOf(String id) {
      return ALLIES.getOrDefault(id, Set.of());
   }

   public static boolean areEnemies(String a, String b) {
      return enemiesOf(a).contains(b);
   }

   public static boolean areAllies(String a, String b) {
      return alliesOf(a).contains(b);
   }
}
