package de.jakob.lotm.rendering.vfxkit;

import de.jakob.lotm.LOTMCraft;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class VfxModels {
   private static final Map<String, VfxModel> CACHE = new HashMap<>();

   private VfxModels() {
   }

   public static VfxModel get(String name) {
      VfxModel m = CACHE.get(name);
      if (m == null) {
         m = load(name);
         CACHE.put(name, m);
      }

      return m;
   }

   public static ResourceLocation texture(String name) {
      return ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/vfx_models/" + name + ".png");
   }

   private static VfxModel load(String name) {
      ResourceManager rm = Minecraft.getInstance().getResourceManager();
      ResourceLocation rl = ResourceLocation.tryBuild("lotmcraft", "vfx_models/" + name + ".obj");
      if (rl == null) {
         LOTMCraft.LOGGER.warn("VFX model name '{}' is not a valid resource path", name);
         return VfxModel.EMPTY;
      } else {
         Optional<Resource> res = rm.getResource(rl);
         if (res.isEmpty()) {
            LOTMCraft.LOGGER.warn("VFX model {} is missing", rl);
            return VfxModel.EMPTY;
         } else {
            try (InputStream in = res.get().open()) {
               VfxModel m = VfxModel.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
               m.textured = rm.getResource(texture(name)).isPresent();
               return m;
            } catch (Exception e) {
               LOTMCraft.LOGGER.warn("Could not read VFX model {}", rl, e);
               return VfxModel.EMPTY;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> CACHE.clear());
   }
}
