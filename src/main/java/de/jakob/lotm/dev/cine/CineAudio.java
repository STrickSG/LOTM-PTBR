package de.jakob.lotm.dev.cine;

import com.mojang.blaze3d.audio.Library;
import com.mojang.blaze3d.audio.Listener;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.SOFTLoopback;
import org.lwjgl.system.MemoryUtil;

final class CineAudio {
   static final int RATE = 48000;
   private static final int MAX_CHUNK = 9600;
   private long device;
   private final FloatBuffer samples = MemoryUtil.memAllocFloat(19200);
   private final ByteBuffer bytes = ByteBuffer.allocate(76800).order(ByteOrder.LITTLE_ENDIAN);
   private OutputStream out;
   private long idleSince = System.nanoTime();
   private double carry;

   void install(Minecraft mc) throws ReflectiveOperationException {
      mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
      mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
      SoundEngine engine = (SoundEngine)field(SoundManager.class, "soundEngine").get(mc.getSoundManager());
      Library library = (Library)field(SoundEngine.class, "library").get(engine);
      engine.destroy();
      long handle = SOFTLoopback.alcLoopbackOpenDeviceSOFT((ByteBuffer)null);
      if (handle == 0L) {
         throw new IllegalStateException("no OpenAL loopback device");
      } else {
         ALCCapabilities caps = ALC.createCapabilities(handle);
         long context = ALC10.alcCreateContext(handle, new int[]{6544, 5377, 6545, 5126, 4103, 48000, 6554, 0, 0});
         if (context == 0L) {
            throw new IllegalStateException("no loopback context: " + ALC10.alcGetError(handle));
         } else {
            ALC10.alcMakeContextCurrent(context);
            AL.createCapabilities(caps);
            AL10.alEnable(512);
            field(Library.class, "currentDevice").setLong(library, handle);
            field(Library.class, "context").setLong(library, context);
            field(Library.class, "supportsDisconnections").setBoolean(library, false);
            Constructor<?> pool = Class.forName("com.mojang.blaze3d.audio.Library$CountingChannelPool").getDeclaredConstructor(int.class);
            pool.setAccessible(true);
            field(Library.class, "staticChannels").set(library, pool.newInstance(240));
            field(Library.class, "streamingChannels").set(library, pool.newInstance(12));
            Listener listener = library.getListener();
            listener.reset();
            listener.setGain(1.0F);
            field(SoundEngine.class, "lastDeviceCheckTime").setLong(engine, 4611686018427387903L);
            field(SoundEngine.class, "loaded").setBoolean(engine, true);
            this.device = handle;
         }
      }
   }

   void start(File file) throws IOException {
      file.getParentFile().mkdirs();
      this.out = new BufferedOutputStream(new FileOutputStream(file), 65536);
      this.carry = 0.0;
   }

   void frame(int fps, boolean record) throws IOException {
      this.carry += 48000.0 / fps;
      int count = (int)this.carry;
      this.carry -= count;
      this.render(count, record && this.out != null);
      this.idleSince = System.nanoTime();
   }

   void idle() throws IOException {
      long now = System.nanoTime();
      int count = (int)Math.min(9600L, (now - this.idleSince) * 48000L / 1000000000L);
      if (count >= 256) {
         this.idleSince = now;
         this.render(count, false);
      }
   }

   void stop() throws IOException {
      if (this.out != null) {
         this.out.close();
      }

      this.out = null;
   }

   private void render(int count, boolean write) throws IOException {
      if (this.device != 0L) {
         this.samples.clear();
         SOFTLoopback.alcRenderSamplesSOFT(this.device, this.samples, count);
         if (write) {
            this.bytes.clear();

            for (int i = 0; i < count * 2; i++) {
               this.bytes.putFloat(this.samples.get(i));
            }

            this.out.write(this.bytes.array(), 0, this.bytes.position());
         }
      }
   }

   private static Field field(Class<?> type, String name) throws NoSuchFieldException {
      Field field = type.getDeclaredField(name);
      field.setAccessible(true);
      return field;
   }
}
