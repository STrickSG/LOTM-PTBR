package de.jakob.lotm.rendering.vfxkit;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent.Post;
import net.neoforged.neoforge.client.event.RenderGuiEvent.Pre;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class VfxScreenFx {
   private static float shakeNext;
   private static float shakeNow;
   private static int flashNow;
   private static int vignetteNow;
   private static final List<VfxScreenFx.Text> TEXTS = new ArrayList<>();
   private static final int MAX_TEXTS = 12;
   private static final int VIGNETTE_SEGMENTS = 48;
   private static final ResourceLocation POST_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "shaders/post/vfx_screen.json");
   private static final String[] POST_UNIFORMS = new String[]{"Grey", "Invert", "Impact", "Lines", "Zoom", "Warp", "Shock", "ShockAmt", "Chroma", "Cracks"};
   private static final int SHOCK = 6;
   private static final int SHOCK_AMT = 7;
   private static final float[] POST_NEXT = new float[POST_UNIFORMS.length];
   private static float postWeight;
   private static float postCenterX = 0.5F;
   private static float postCenterY = 0.5F;
   private static boolean postPending;
   private static boolean postFailed;
   private static PostChain postChain;
   private static int postWidth = -1;
   private static int postHeight = -1;

   private VfxScreenFx() {
   }

   static void playSound(String id, double x, double y, double z, float volume, float pitch) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.level != null && !(volume <= 0.0F)) {
         ResourceLocation rl = ResourceLocation.tryParse(id);
         if (rl != null) {
            mc.level.playLocalSound(x, y, z, SoundEvent.createVariableRangeEvent(rl), SoundSource.PLAYERS, volume, Mth.clamp(pitch, 0.5F, 2.0F), false);
         }
      }
   }

   static void shake(float degrees) {
      if (degrees > shakeNext) {
         shakeNext = degrees;
      }
   }

   static void flash(int argb) {
      if (argb >>> 24 > flashNow >>> 24) {
         flashNow = argb;
      }
   }

   static void vignette(int argb) {
      if (argb >>> 24 > vignetteNow >>> 24) {
         vignetteNow = argb;
      }
   }

   static void post(float[] values, float centerX, float centerY) {
      float weight = 0.0F;

      for (int i = 0; i < POST_UNIFORMS.length; i++) {
         if (i != 6) {
            weight += values[i];
            if (i == 7) {
               if (values[i] > POST_NEXT[i]) {
                  POST_NEXT[i] = values[i];
                  POST_NEXT[6] = values[6];
               }
            } else if (values[i] > POST_NEXT[i]) {
               POST_NEXT[i] = values[i];
            }
         }
      }

      if (!(weight <= 0.0F)) {
         if (weight > postWeight) {
            postWeight = weight;
            postCenterX = centerX;
            postCenterY = centerY;
         }

         postPending = true;
      }
   }

   static void text(String title, String sub, int argb, int pos, float size) {
      if (TEXTS.size() < 12 && (!title.isEmpty() || !sub.isEmpty())) {
         TEXTS.add(new VfxScreenFx.Text(title, sub, argb, pos, size));
      }
   }

   @SubscribeEvent
   public static void onCamera(ComputeCameraAngles event) {
      shakeNow = shakeNext;
      shakeNext = 0.0F;
      if (!(shakeNow < 0.01F)) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float time = (float)mc.level.getGameTime() + (float)event.getPartialTick();
            float k = Math.min(shakeNow, 20.0F);
            event.setPitch(event.getPitch() + k * (Mth.sin(time * 1.9F) * 0.6F + Mth.sin(time * 3.7F + 1.3F) * 0.4F));
            event.setYaw(event.getYaw() + k * (Mth.sin(time * 2.3F + 1.0F) * 0.5F + Mth.sin(time * 4.1F) * 0.3F));
            event.setRoll(event.getRoll() + k * Mth.sin(time * 1.3F + 2.0F) * 0.6F);
         }
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Pre event) {
      applyPost(event.getPartialTick().getGameTimeDeltaPartialTick(false));
      GuiGraphics g = event.getGuiGraphics();
      int v = vignetteNow;
      vignetteNow = 0;
      if (v >>> 24 != 0) {
         drawVignette(g, v);
      }

      int c = flashNow;
      flashNow = 0;
      if (c >>> 24 != 0) {
         g.fill(0, 0, g.guiWidth(), g.guiHeight(), c);
      }
   }

   @SubscribeEvent
   public static void onFrameEnd(Post event) {
      applyPost(event.getPartialTick().getGameTimeDeltaPartialTick(false));
   }

   @SubscribeEvent
   public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> closePost());
   }

   private static void closePost() {
      if (postChain != null) {
         postChain.close();
      }

      postChain = null;
      postFailed = false;
      postWidth = -1;
      postHeight = -1;
   }

   private static void applyPost(float partial) {
      if (postPending) {
         postPending = false;
         float[] values = (float[])POST_NEXT.clone();
         Arrays.fill(POST_NEXT, 0.0F);
         float centerX = postCenterX;
         float centerY = postCenterY;
         postWeight = 0.0F;
         postCenterX = 0.5F;
         postCenterY = 0.5F;
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !postFailed) {
            RenderTarget main = mc.getMainRenderTarget();
            if (postChain == null) {
               try {
                  postChain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), main, POST_ID);
               } catch (IOException | JsonSyntaxException var7) {
                  LOTMCraft.LOGGER.error("Could not load the VFX screen shader", var7);
                  postFailed = true;
                  return;
               }
            }

            if (main.width != postWidth || main.height != postHeight) {
               postWidth = main.width;
               postHeight = main.height;
               postChain.resize(postWidth, postHeight);
            }

            for (int i = 0; i < POST_UNIFORMS.length; i++) {
               postChain.setUniform(POST_UNIFORMS[i], values[i]);
            }

            postChain.setUniform("CenterX", centerX);
            postChain.setUniform("CenterY", centerY);
            postChain.setUniform("Time", (float)(mc.level.getGameTime() % 24000L) + partial);
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            postChain.process(partial);
            main.bindWrite(true);
            RenderSystem.clear(256, Minecraft.ON_OSX);
            RenderSystem.enableDepthTest();
         }
      }
   }

   @SubscribeEvent
   public static void onRenderGuiPost(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
      if (!TEXTS.isEmpty()) {
         List<VfxScreenFx.Text> list = new ArrayList<>(TEXTS);
         TEXTS.clear();
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.hideGui) {
            GuiGraphics g = event.getGuiGraphics();
            Font font = mc.font;
            float[] stack = new float[3];

            for (VfxScreenFx.Text tx : list) {
               if (tx.argb() >>> 24 >= 8) {
                  int pos = Mth.clamp(tx.pos(), 0, 2);
                  float scale = Mth.clamp(tx.size(), 0.5F, 6.0F);
                  float y = g.guiHeight() * (pos == 0 ? 0.16F : (pos == 1 ? 0.4F : 0.7F)) + stack[pos];
                  g.pose().pushPose();
                  g.pose().translate(g.guiWidth() / 2.0F, y, 0.0F);
                  g.pose().scale(scale, scale, 1.0F);
                  float used = 0.0F;
                  if (!tx.title().isEmpty()) {
                     Component c = Component.translatableWithFallback(tx.title(), tx.title());
                     g.drawString(font, c, -font.width(c) / 2, 0, tx.argb(), true);
                     used += font.lineHeight + 2;
                  }

                  if (!tx.sub().isEmpty()) {
                     Component c = Component.translatableWithFallback(tx.sub(), tx.sub());
                     g.pose().translate(0.0F, used, 0.0F);
                     g.pose().scale(0.6F, 0.6F, 1.0F);
                     g.drawString(font, c, -font.width(c) / 2, 0, tx.argb(), true);
                     used += font.lineHeight * 0.6F + 2.0F;
                  }

                  g.pose().popPose();
                  stack[pos] += used * scale + 4.0F;
               }
            }
         }
      }
   }

   private static void drawVignette(GuiGraphics g, int argb) {
      float w = g.guiWidth();
      float h = g.guiHeight();
      float hw = w / 2.0F;
      float hh = h / 2.0F;
      Matrix4f m = g.pose().last().pose();
      VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
      int clear = argb & 16777215;

      for (int i = 0; i < 48; i++) {
         float a0 = i * (float) (Math.PI * 2) / 48.0F;
         float a1 = (i + 1) * (float) (Math.PI * 2) / 48.0F;
         float c0 = Mth.cos(a0);
         float s0 = Mth.sin(a0);
         float c1 = Mth.cos(a1);
         float s1 = Mth.sin(a1);
         float ix0 = hw + c0 * hw * 0.5F;
         float iy0 = hh + s0 * hh * 0.5F;
         float ix1 = hw + c1 * hw * 0.5F;
         float iy1 = hh + s1 * hh * 0.5F;
         float ox0 = hw + c0 * hw * 1.5F;
         float oy0 = hh + s0 * hh * 1.5F;
         float ox1 = hw + c1 * hw * 1.5F;
         float oy1 = hh + s1 * hh * 1.5F;
         vc.addVertex(m, ix0, iy0, 0.0F).setColor(clear);
         vc.addVertex(m, ix1, iy1, 0.0F).setColor(clear);
         vc.addVertex(m, ox1, oy1, 0.0F).setColor(argb);
         vc.addVertex(m, ox0, oy0, 0.0F).setColor(argb);
      }

      g.flush();
   }

   private record Text(String title, String sub, int argb, int pos, float size) {
   }
}
