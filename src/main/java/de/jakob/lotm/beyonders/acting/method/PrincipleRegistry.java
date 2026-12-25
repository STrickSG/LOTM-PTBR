package de.jakob.lotm.beyonders.acting.method;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.jakob.lotm.LOTMCraft;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class PrincipleRegistry extends SimpleJsonResourceReloadListener {
   private static final Gson GSON = new GsonBuilder().create();
   private static final Map<String, PrincipleRegistry.PathwayActing> PATHWAYS = new HashMap<>();
   private static final Map<String, Set<Integer>> STATE_THRESHOLDS = new HashMap<>();

   public PrincipleRegistry() {
      super(GSON, "acting");
   }

   @SubscribeEvent
   public static void onAddReload(AddReloadListenerEvent event) {
      event.addListener(new PrincipleRegistry());
   }

   public static List<PrincipleRegistry.Principle> principles(String pathway, int sequence) {
      PrincipleRegistry.PathwayActing p = PATHWAYS.get(pathway);
      return p == null ? List.of() : p.sequences().getOrDefault(sequence, List.of());
   }

   public static PrincipleRegistry.PathwayActing pathway(String pathway) {
      return PATHWAYS.get(pathway);
   }

   public static Set<String> pathways() {
      return new TreeSet<>(PATHWAYS.keySet());
   }

   public static boolean hasPrinciples(String pathway, int sequence) {
      return !principles(pathway, sequence).isEmpty();
   }

   public static Map<String, Set<Integer>> stateThresholds() {
      return STATE_THRESHOLDS;
   }

   protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
      PATHWAYS.clear();
      STATE_THRESHOLDS.clear();

      for (Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
         try {
            PrincipleRegistry.PathwayActing p = parse(entry.getValue().getAsJsonObject());
            PATHWAYS.put(p.pathway(), p);
         } catch (Exception var12) {
            LOTMCraft.LOGGER.error("Failed to load acting file {}", entry.getKey(), var12);
         }
      }

      for (PrincipleRegistry.PathwayActing p : PATHWAYS.values()) {
         List<PrincipleRegistry.Deed> all = new ArrayList<>(p.anchors());
         p.sequences().values().forEach(list -> list.forEach(pr -> all.addAll(pr.allDeeds())));

         for (PrincipleRegistry.Deed d : all) {
            for (String w : d.when()) {
               if (w.startsWith("held:")) {
                  String[] parts = w.split(":");
                  if (parts.length >= 3) {
                     STATE_THRESHOLDS.computeIfAbsent(parts[1], k -> new HashSet<>()).add(Integer.parseInt(parts[2]));
                  }
               }
            }
         }
      }

      LOTMCraft.LOGGER.info("Loaded acting principles for {} pathways", PATHWAYS.size());
   }

   private static PrincipleRegistry.PathwayActing parse(JsonObject json) {
      String pathway = json.get("pathway").getAsString();
      String thread = json.has("thread") ? json.get("thread").getAsString() : "";
      Map<Integer, List<PrincipleRegistry.Principle>> seqs = new HashMap<>();
      JsonObject sequences = json.getAsJsonObject("sequences");

      for (String key : sequences.keySet()) {
         int seq = Integer.parseInt(key);
         List<PrincipleRegistry.Principle> list = new ArrayList<>();

         for (JsonElement el : sequences.getAsJsonArray(key)) {
            JsonObject o = el.getAsJsonObject();
            String id = o.get("id").getAsString();
            PrincipleRegistry.Tier tier = PrincipleRegistry.Tier.valueOf(o.get("tier").getAsString().toUpperCase(Locale.ROOT));
            List<PrincipleRegistry.Reading> readings = new ArrayList<>();
            if (o.has("readings")) {
               int ri = 0;

               for (JsonElement r : o.getAsJsonArray("readings")) {
                  JsonObject ro = r.getAsJsonObject();
                  readings.add(new PrincipleRegistry.Reading(ro.get("name").getAsString(), deeds(id + "#r" + ri, ro.getAsJsonArray("deeds"))));
                  ri++;
               }
            } else {
               readings.add(new PrincipleRegistry.Reading("", deeds(id, o.getAsJsonArray("deeds"))));
            }

            list.add(new PrincipleRegistry.Principle(id, pathway, seq, tier, str(o, "name"), str(o, "hint"), str(o, "realization"), readings, str(o, "rule")));
         }

         seqs.put(seq, list);
      }

      List<PrincipleRegistry.Deed> anchors = json.has("anchors") ? deeds(pathway + "_anchor", json.getAsJsonArray("anchors")) : List.of();
      PrincipleRegistry.Bleed bleed = new PrincipleRegistry.Bleed(List.of(), "");
      if (json.has("bleed")) {
         JsonObject b = json.getAsJsonObject("bleed");
         List<String> thoughts = new ArrayList<>();
         if (b.has("thoughts")) {
            b.getAsJsonArray("thoughts").forEach(t -> thoughts.add(t.getAsString()));
         }

         bleed = new PrincipleRegistry.Bleed(thoughts, str(b, "effect"));
      }

      return new PrincipleRegistry.PathwayActing(pathway, thread, seqs, anchors, bleed);
   }

   private static List<PrincipleRegistry.Deed> deeds(String prefix, JsonArray arr) {
      List<PrincipleRegistry.Deed> out = new ArrayList<>();
      if (arr == null) {
         return out;
      } else {
         int i = 0;

         for (JsonElement el : arr) {
            JsonObject d = el.getAsJsonObject();
            List<String> when = new ArrayList<>();
            if (d.has("when")) {
               d.getAsJsonArray("when").forEach(w -> when.add(w.getAsString()));
            }

            float base = d.has("base") ? d.get("base").getAsFloat() : 1.0F;
            float imm = d.has("immersion") ? d.get("immersion").getAsFloat() : Float.NaN;
            out.add(new PrincipleRegistry.Deed(prefix + "#" + i, d.get("trigger").getAsString(), when, base, imm, str(d, "text")));
            i++;
         }

         return out;
      }
   }

   private static String str(JsonObject o, String key) {
      return o.has(key) ? o.get(key).getAsString() : "";
   }

   public record Bleed(List<String> thoughts, String effect) {
   }

   public record Deed(String key, String trigger, List<String> when, float base, float immersion, String text) {
   }

   public record PathwayActing(
      String pathway,
      String thread,
      Map<Integer, List<PrincipleRegistry.Principle>> sequences,
      List<PrincipleRegistry.Deed> anchors,
      PrincipleRegistry.Bleed bleed
   ) {
   }

   public record Principle(
      String id,
      String pathway,
      int sequence,
      PrincipleRegistry.Tier tier,
      String name,
      String hint,
      String realization,
      List<PrincipleRegistry.Reading> readings,
      String rule
   ) {
      public boolean hasReadings() {
         return this.readings.size() > 1;
      }

      public List<PrincipleRegistry.Deed> deedsFor(int reading) {
         return !this.hasReadings() ? this.readings.get(0).deeds() : this.readings.get(Math.clamp((long)reading, 0, this.readings.size() - 1)).deeds();
      }

      public List<PrincipleRegistry.Deed> allDeeds() {
         List<PrincipleRegistry.Deed> out = new ArrayList<>();

         for (PrincipleRegistry.Reading r : this.readings) {
            out.addAll(r.deeds());
         }

         return out;
      }
   }

   public record Reading(String name, List<PrincipleRegistry.Deed> deeds) {
   }

   public static enum Tier {
      SURFACE(1.0F, 0.01F, 0.3F),
      DEEPER(2.5F, 0.025F, 0.7F),
      CORE(5.0F, 0.05F, 1.0F),
      HOLD(-3.0F, 0.02F, 1.0F);

      public final float yield;
      public final float immersion;
      public final float unlocksTo;

      private Tier(float yield, float immersion, float unlocksTo) {
         this.yield = yield;
         this.immersion = immersion;
         this.unlocksTo = unlocksTo;
      }
   }
}
