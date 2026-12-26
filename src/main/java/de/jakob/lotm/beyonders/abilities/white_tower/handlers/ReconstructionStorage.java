package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.LOTMCraft;
import io.netty.buffer.Unpooled;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class ReconstructionStorage {
   public static final int VERSION = 2;
   public static final int SAVE_INTERVAL = 6000;
   private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "LOTM Reconstruction Storage");
      thread.setDaemon(true);
      return thread;
   });
   private static Future<?> pending;

   private ReconstructionStorage() {
   }

   private static Path file(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("lotmcraft_reconstruction.dat");
   }

   private static Runnable task(MinecraftServer server) {
      Path path = file(server);
      RegistryAccess access = server.registryAccess();
      Consumer<RegistryFriendlyByteBuf> reconstruction = ReconstructionTracker.export();
      Consumer<RegistryFriendlyByteBuf> traces = TraceTracker.export();
      return () -> {
         RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);

         try {
            buf.writeInt(VERSION);
            reconstruction.accept(buf);
            traces.accept(buf);
            Files.createDirectories(path.getParent());
            Path temp = path.resolveSibling(path.getFileName() + ".tmp");

            try (OutputStream out = new GZIPOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
               buf.readBytes(out, buf.readableBytes());
            }

            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
         } catch (Exception e) {
            LOTMCraft.LOGGER.error("Failed to save reconstruction history", e);
         } finally {
            buf.release();
         }
      };
   }

   private static void await() {
      if (pending == null) {
         return;
      }

      try {
         pending.get();
      } catch (Exception e) {
         LOTMCraft.LOGGER.error("Failed to finish reconstruction save", e);
      }

      pending = null;
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent event) {
      MinecraftServer server = event.getServer();
      Path path = file(server);
      if (!Files.exists(path)) {
         return;
      }

      try (InputStream in = new GZIPInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
         RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(in.readAllBytes()), server.registryAccess());
         if (buf.readInt() != VERSION) {
            return;
         }
         ReconstructionTracker.read(buf);
         TraceTracker.read(buf);
      } catch (Exception e) {
         LOTMCraft.LOGGER.error("Failed to load reconstruction history", e);
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % SAVE_INTERVAL != 0 || pending != null && !pending.isDone()) {
         return;
      }
      pending = WRITER.submit(task(server));
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      await();
      task(event.getServer()).run();
   }
}
