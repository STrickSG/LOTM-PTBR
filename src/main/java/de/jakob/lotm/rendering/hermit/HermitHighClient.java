package de.jakob.lotm.rendering.hermit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.beyonders.abilities.hermit.high.CosmosSight;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.rendering.tyrant.StormFx;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Post;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Pre;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class HermitHighClient {
   private static final Map<Integer, Long> HIDDEN = new ConcurrentHashMap<>();
   private static final Map<Integer, Long> INFORMED = new ConcurrentHashMap<>();
   private static final Map<Integer, HermitHighClient.Highlight> HIGHLIGHTS = new ConcurrentHashMap<>();
   private static final Map<Integer, HermitHighClient.Composite> COMPOSITES = new ConcurrentHashMap<>();
   private static final List<HermitHighClient.Marker> WARNS = new ArrayList<>();
   private static final List<HermitHighClient.Marker> WEAK = new ArrayList<>();
   private static int visionTint;
   private static long visionStart;
   private static long visionUntil;
   private static String visionCaption = "";
   private static long hallucinateUntil;
   private static int sensation = -1;
   private static long sensationUntil;
   private static List<Component> readout = List.of();
   private static long readoutUntil;
   private static long anchorUntil;

   private HermitHighClient() {
   }

   private static long now() {
      ClientLevel level = Minecraft.getInstance().level;
      return level == null ? 0L : level.getGameTime();
   }

   private static long until(int ticks) {
      return ticks == Integer.MAX_VALUE ? Long.MAX_VALUE : now() + ticks;
   }

   public static void on(HermitHighPacket p) {
      long now = now();
      switch (p.kind()) {
         case 0:
            if (p.a() <= 0) {
               HIDDEN.remove(p.entity());
            } else {
               HIDDEN.put(p.entity(), Math.max(HIDDEN.getOrDefault(p.entity(), 0L), until(p.a())));
            }
            break;
         case 1:
            if (p.a() <= 0) {
               INFORMED.remove(p.entity());
            } else {
               INFORMED.put(p.entity(), until(p.a()));
            }
            break;
         case 2:
            synchronized (WARNS) {
               WARNS.add(new HermitHighClient.Marker(new Vec3(p.x(), p.y(), p.z()), p.text(), now, now + p.a()));
               break;
            }
         case 3:
            visionTint = p.a();
            visionStart = now;
            visionUntil = now + (long)(p.f() * 20.0F);
            visionCaption = p.text();
            break;
         case 4:
            HIGHLIGHTS.put(p.entity(), new HermitHighClient.Highlight(now + p.a(), (int)p.f(), p.text()));
            break;
         case 5:
            synchronized (WEAK) {
               WEAK.add(new HermitHighClient.Marker(new Vec3(p.x(), p.y(), p.z()), p.text(), now, now + p.a()));
               break;
            }
         case 6:
            if (p.a() <= 0) {
               COMPOSITES.remove(p.entity());
            } else {
               COMPOSITES.put(p.entity(), new HermitHighClient.Composite(now + p.a(), p.text().isEmpty() ? List.of() : Arrays.asList(p.text().split(","))));
            }
            break;
         case 7:
            hallucinateUntil = now + p.a();
            break;
         case 8:
            sensation = p.entity();
            sensationUntil = now + p.a();
            break;
         case 9:
            List<Component> lines = new ArrayList<>();
            ClientLevel level = Minecraft.getInstance().level;

            for (String json : p.text().split("\n")) {
               Component c = null;

               try {
                  if (level != null) {
                     c = Serializer.fromJson(json, level.registryAccess());
                  }
               } catch (RuntimeException var11) {
               }

               lines.add((Component)(c == null ? Component.literal(json) : c));
            }

            readout = lines;
            readoutUntil = now + p.a();
            break;
         case 10:
            anchorUntil = p.a() <= 0 ? 0L : until(p.a());
      }
   }

   public static boolean hidden(Entity e) {
      Long t = HIDDEN.get(e.getId());
      if (t == null) {
         return false;
      } else if (now() >= t) {
         HIDDEN.remove(e.getId());
         return false;
      } else {
         return true;
      }
   }

   public static boolean informed(Entity e) {
      Long t = INFORMED.get(e.getId());
      if (t == null) {
         return false;
      } else if (now() >= t) {
         INFORMED.remove(e.getId());
         return false;
      } else {
         return true;
      }
   }

   private static HermitHighClient.Highlight highlight(Entity e) {
      HermitHighClient.Highlight h = HIGHLIGHTS.get(e.getId());
      if (h == null) {
         return null;
      } else if (now() >= h.until) {
         HIGHLIGHTS.remove(e.getId());
         return null;
      } else {
         return h;
      }
   }

   public static Integer glowColor(Entity e) {
      HermitHighClient.Highlight h = highlight(e);
      if (h == null) {
         return null;
      } else {
         return switch (h.style) {
            case 2 -> 16765562;
            case 3 -> 15129855;
            case 4 -> 16752327;
            default -> 11563263;
         };
      }
   }

   public static boolean revealed(Entity e) {
      return highlight(e) != null;
   }

   public static List<String> compositeTales(int id) {
      HermitHighClient.Composite c = COMPOSITES.get(id);
      return c != null && now() < c.until ? c.tales : List.of();
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      if (now() < anchorUntil) {
         Input input = event.getInput();
         input.forwardImpulse = 0.0F;
         input.leftImpulse = 0.0F;
         input.up = input.down = input.left = input.right = input.jumping = false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRenderLivingPre(Pre<?, ?> event) {
      LivingEntity e = event.getEntity();
      LocalPlayer self = Minecraft.getInstance().player;
      if (hidden(e) && e != self) {
         event.setCanceled(true);
         return;
      }
      if (informed(e)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRenderLivingPost(Post<?, ?> event) {
      LivingEntity e = event.getEntity();
      HermitHighClient.Highlight h = highlight(e);
      if (h != null && !h.label.isEmpty() && e != Minecraft.getInstance().player) {
         Minecraft mc = Minecraft.getInstance();
         PoseStack pose = event.getPoseStack();
         pose.pushPose();
         pose.translate(0.0, e.getBbHeight() + 0.75, 0.0);
         pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
         pose.scale(0.022F, -0.022F, 0.022F);
         Font font = mc.font;
         Component text = Component.literal(h.label);
         float x = -font.width(text) / 2.0F;
         int color = 0xFF000000 | glowColor(e);
         font.drawInBatch(text, x, 0.0F, color, false, pose.last().pose(), event.getMultiBufferSource(), DisplayMode.SEE_THROUGH, 1343227928, 15728880);
         pose.popPose();
      }
   }

   private static Vector3f rel(Vec3 world, Vec3 cam) {
      return new Vector3f((float)(world.x - cam.x), (float)(world.y - cam.y), (float)(world.z - cam.z));
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_WEATHER) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (mc.level != null && player != null) {
            long now = now();
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
            float time = (float)now + partial;
            Vec3 cam = event.getCamera().getPosition();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            Matrix4f m = event.getPoseStack().last().pose();
            Vector3f eye = new Vector3f();
            boolean torrents = !INFORMED.isEmpty();
            boolean hallucinating = now < hallucinateUntil;
            boolean cosmos = CosmosSight.looking(player);
            boolean warns;
            synchronized (WARNS) {
               WARNS.removeIf(wx -> now >= wx.until);
               warns = !WARNS.isEmpty();
            }

            boolean weak;
            synchronized (WEAK) {
               WEAK.removeIf(wx -> now >= wx.until);
               weak = !WEAK.isEmpty();
            }

            if (torrents || hallucinating || cosmos || warns || weak) {
               VertexConsumer blend = buffers.getBuffer(StarFx.BLEND);
               if (hallucinating) {
                  figures(blend, null, m, player, cam, time, partial);
               }

               if (cosmos) {
                  cosmos(blend, null, m, eye, time);
               }

               buffers.endBatch(StarFx.BLEND);
               VertexConsumer add = buffers.getBuffer(StarFx.ADD);
               if (torrents) {
                  for (Entry<Integer, Long> en : INFORMED.entrySet()) {
                     if (now < en.getValue()) {
                        Entity e = mc.level.getEntity(en.getKey());
                        if (e != null && (e != player || !mc.options.getCameraType().isFirstPerson())) {
                           torrent(add, m, e, cam, time, partial);
                        }
                     }
                  }
               }

               if (hallucinating) {
                  figures(null, add, m, player, cam, time, partial);
               }

               if (cosmos) {
                  cosmos(null, add, m, eye, time);
               }

               buffers.endBatch(StarFx.ADD);
               if (warns || weak) {
                  VertexConsumer xray = buffers.getBuffer(StarFx.XRAY_ADD);
                  synchronized (WARNS) {
                     for (HermitHighClient.Marker w : WARNS) {
                        Vector3f p = rel(w.pos, cam);
                        float t = (time - (float)w.start) / (float)Math.max(1L, w.until - w.start);
                        float a = Mth.clamp((1.0F - t) * 1.4F, 0.0F, 1.0F);
                        StarFx.star(xray, m, p.x, p.y, p.z, eye, 0.7F + 0.2F * Mth.sin(time * 0.6F), new float[]{1.0F, 0.3F, 0.45F}, a, time * 0.05F);
                        Vector3f[] b = HermitDraw.facing(p.x, p.y, p.z, eye);
                        HermitDraw.ringIn(xray, m, p.x, p.y, p.z, b[0], b[1], 0.9F + t * 0.6F, 0.06F, HermitDraw.argb(new float[]{1.0F, 0.35F, 0.5F}, a), 24);
                     }
                  }

                  synchronized (WEAK) {
                     for (HermitHighClient.Marker w : WEAK) {
                        Vector3f p = rel(w.pos, cam);
                        float a = Mth.clamp(((float)w.until - time) / 20.0F, 0.0F, 1.0F) * (0.7F + 0.3F * Mth.sin(time * 0.3F));
                        Vector3f[] b = HermitDraw.facing(p.x, p.y, p.z, eye);
                        HermitDraw.ringIn(xray, m, p.x, p.y, p.z, b[0], b[1], 1.1F, 0.07F, HermitDraw.argb(HermitDraw.GOLD, a), 28);
                        HermitDraw.ringIn(
                           xray, m, p.x, p.y, p.z, b[0], b[1], 0.6F + 0.1F * Mth.sin(time * 0.2F), 0.05F, HermitDraw.argb(HermitDraw.PALE, a * 0.8F), 20
                        );

                        for (int i = 0; i < 6; i++) {
                           float a0 = i * (float) (Math.PI * 2) / 6.0F + time * 0.01F;
                           HermitDraw.stroke(
                              xray,
                              m,
                              p.x,
                              p.y,
                              p.z,
                              b[0],
                              b[1],
                              Mth.cos(a0) * 0.25F,
                              Mth.sin(a0) * 0.25F,
                              Mth.cos(a0 + 0.3F) * 1.0F,
                              Mth.sin(a0 + 0.3F) * 1.0F,
                              0.04F,
                              HermitDraw.argb(HermitDraw.GOLD, a * 0.7F)
                           );
                        }

                        HermitDraw.rune(xray, m, p.x, p.y, p.z, eye, 0.45F, (int)(time / 6.0F), HermitDraw.PALE, a);
                     }
                  }

                  buffers.endBatch(StarFx.XRAY_ADD);
               }

               StarFx.restoreWeatherTarget();
            }
         }
      }
   }

   private static void torrent(VertexConsumer add, Matrix4f m, Entity e, Vec3 cam, float time, float partial) {
      Vec3 base = e.getPosition(partial);
      float h = e.getBbHeight();
      float w = Math.max(0.4F, e.getBbWidth() * 0.6F);
      Vector3f eye = new Vector3f();
      int streams = 7;

      for (int s = 0; s < streams; s++) {
         float a0 = s * (float) (Math.PI * 2) / streams + time * 0.03F;

         for (int k = 0; k < 6; k++) {
            float t = (time * 0.025F + k / 6.0F + s * 0.13F) % 1.0F;
            float a = a0 + t * 2.2F;
            float r = w * (0.6F + 0.4F * Mth.sin(t * (float) Math.PI));
            Vec3 at = base.add(Mth.cos(a) * r, t * h * 1.1F, Mth.sin(a) * r);
            Vector3f p = rel(at, cam);
            float alpha = Mth.sin(t * (float) Math.PI) * 0.85F;
            float[] rgb = (s + k) % 5 == 0 ? HermitDraw.GOLD : ((s + k) % 3 == 0 ? HermitDraw.PALE : HermitDraw.VIOLET);
            HermitDraw.rune(add, m, p.x, p.y, p.z, eye, 0.22F + 0.06F * Mth.sin(time * 0.2F + k), s * 17 + k * 5 + (int)(time / 5.0F), rgb, alpha);
         }
      }

      Vector3f c = rel(base.add(0.0, h * 0.5, 0.0), cam);
      StormFx.glowSprite(add, m, c.x, c.y, c.z, eye, h * 0.45F, HermitDraw.VIOLET, 0.12F);
   }

   private static void figures(VertexConsumer blend, VertexConsumer add, Matrix4f m, LocalPlayer player, Vec3 cam, float time, float partial) {
      Vec3 base = player.getPosition(partial);
      Vector3f eye = new Vector3f();

      for (int i = 0; i < 5; i++) {
         float a = i * (float) (Math.PI * 2) / 5.0F + time * 0.004F + Mth.sin(time * 0.01F + i) * 0.4F;
         float dist = 4.5F + 2.0F * StormFx.hash(i * 3.7F) + Mth.sin(time * 0.02F + i) * 0.6F;
         Vec3 at = base.add(Mth.cos(a) * dist, 0.0, Mth.sin(a) * dist);
         Vector3f p = rel(at, cam);
         float flicker = 0.55F + 0.25F * Mth.sin(time * 0.3F + i * 2);
         Vector3f[] b = HermitDraw.facing(p.x, p.y + 1.0F, p.z, eye);
         if (blend != null) {
            HermitDraw.stroke(blend, m, p.x, p.y, p.z, b[0], b[1], 0.0F, 0.1F, 0.0F, 1.7F, 0.42F, HermitDraw.argb(HermitDraw.SHADOW, flicker));
            HermitDraw.disc(
               blend,
               m,
               p.x,
               p.y,
               p.z,
               b[0],
               b[1],
               0.0F,
               1.95F,
               0.24F,
               HermitDraw.argb(HermitDraw.SHADOW, flicker),
               HermitDraw.argb(HermitDraw.SHADOW, flicker * 0.6F),
               10
            );
            HermitDraw.stroke(blend, m, p.x, p.y, p.z, b[0], b[1], -0.2F, 1.5F, -0.45F, 0.6F, 0.1F, HermitDraw.argb(HermitDraw.SHADOW, flicker * 0.8F));
            HermitDraw.stroke(blend, m, p.x, p.y, p.z, b[0], b[1], 0.2F, 1.5F, 0.45F, 0.6F, 0.1F, HermitDraw.argb(HermitDraw.SHADOW, flicker * 0.8F));
         }

         if (add != null) {
            HermitDraw.disc(
               add, m, p.x, p.y, p.z, b[0], b[1], -0.08F, 1.98F, 0.035F, HermitDraw.argb(HermitDraw.EMBER, flicker), HermitDraw.argb(HermitDraw.EMBER, 0.0F), 6
            );
            HermitDraw.disc(
               add, m, p.x, p.y, p.z, b[0], b[1], 0.08F, 1.98F, 0.035F, HermitDraw.argb(HermitDraw.EMBER, flicker), HermitDraw.argb(HermitDraw.EMBER, 0.0F), 6
            );
         }
      }
   }

   private static void cosmos(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f eye, float time) {
      float y = 140.0F;
      if (blend != null) {
         HermitDraw.eye(
            blend,
            m,
            0.0F,
            y,
            0.0F,
            eye,
            46.0F,
            HermitDraw.VIOLET,
            0.5F,
            Mth.sin(time * 0.003F) * 0.4F,
            Mth.cos(time * 0.002F) * 0.3F,
            0.6F + 0.4F * Mth.sin(time * 0.01F)
         );
      }

      if (add != null) {
         for (int i = 0; i < 90; i++) {
            float t = i / 90.0F;
            float a = t * 9.0F + time * 0.002F;
            float r = 10.0F + t * 70.0F;
            float x = Mth.cos(a) * r;
            float z = Mth.sin(a) * r;
            StarFx.star(
               add,
               m,
               x,
               y - 4.0F + Mth.sin(i) * 3.0F,
               z,
               eye,
               0.8F + StormFx.hash(i) * 1.6F,
               i % 4 == 0 ? HermitDraw.GOLD : HermitDraw.PALE,
               0.35F * StarFx.twinkle(time, i),
               time * 0.02F
            );
         }
      }
   }

   @SubscribeEvent
   public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
      event.registerAbove(
         VanillaGuiLayers.HOTBAR,
         ResourceLocation.fromNamespaceAndPath("lotmcraft", "hermit_high_overlay"),
         (graphics, delta) -> hud(graphics, delta.getGameTimeDeltaPartialTick(true))
      );
   }

   private static void hud(GuiGraphics g, float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui) {
         long now = now();
         float time = (float)now + partial;
         int w = g.guiWidth();
         int h = g.guiHeight();
         if (now < visionUntil) {
            float t = (time - (float)visionStart) / (float)Math.max(1L, visionUntil - visionStart);
            float a = Mth.clamp(t < 0.15F ? t / 0.15F : (1.0F - t) / 0.85F, 0.0F, 1.0F);
            int alpha = (int)((visionTint >>> 24 & 0xFF) * a);
            g.fill(0, 0, w, h, alpha << 24 | visionTint & 16777215);
            if (!visionCaption.isEmpty()) {
               Component c = Component.translatable(visionCaption);
               g.drawCenteredString(mc.font, c, w / 2, h / 3, (int)(255.0F * a) << 24 | 15128831);
            }
         }

         if (sensation == 1 && now < sensationUntil) {
            float flick = 0.6F + 0.4F * Mth.sin(time * 0.7F);

            for (int i = 0; i < 12; i++) {
               int y0 = h - (int)(h * 0.35F * (i + 1) / 12.0F);
               int alpha = (int)(110.0F * flick * (1.0F - i / 12.0F));
               g.fill(0, y0, w, y0 + h / 30 + 1, alpha << 24 | 16734740);
            }
         }

         if (sensation == 2 && now < sensationUntil) {
            int alpha = (int)(90.0F + 40.0F * Mth.sin(time * 0.15F));
            g.fill(0, 0, w, h / 8, alpha << 24);
            g.fill(0, h - h / 8, w, h, alpha << 24);
         }

         synchronized (WARNS) {
            int line = 0;

            for (HermitHighClient.Marker m : WARNS) {
               if (now < m.until) {
                  Component c = Component.translatable("lotm.hermit.counter_prophecy", new Object[]{Component.translatable(m.text)});
                  g.drawCenteredString(mc.font, c, w / 2, h / 2 - 40 - line * 11, -37236);
                  line++;
               }
            }
         }

         if (now < readoutUntil && !readout.isEmpty()) {
            int pw = 0;

            for (Component s : readout) {
               pw = Math.max(pw, mc.font.width(s));
            }

            pw = Math.min(pw, w / 3);
            int x = w - pw - 10;
            int y = 10;
            g.fill(x - 5, y - 5, x + pw + 5, y + readout.size() * 10 + 3, -1877997544);
            g.fill(x - 5, y - 5, x - 4, y + readout.size() * 10 + 3, -5213953);

            for (int i = 0; i < readout.size(); i++) {
               FormattedText s = mc.font.substrByWidth((FormattedText)readout.get(i), pw);
               g.drawString(mc.font, Language.getInstance().getVisualOrder(s), x, y + i * 10, i == 0 ? -1648385 : -4609832, false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && !mc.isPaused()) {
         long now = now();
         if (now < hallucinateUntil) {
            float t = (float)now * 0.08F;
            player.setYRot(player.getYRot() + Mth.sin(t) * 0.9F);
            player.setXRot(Mth.clamp(player.getXRot() + Mth.cos(t * 1.3F) * 0.4F, -90.0F, 90.0F));
         }

         if (now % 100L == 0L) {
            HIGHLIGHTS.values().removeIf(hl -> now >= hl.until);
            COMPOSITES.values().removeIf(c -> now >= c.until);
            HIDDEN.values().removeIf(tx -> now >= tx);
            INFORMED.values().removeIf(tx -> now >= tx);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      anchorUntil = 0L;
      HIDDEN.clear();
      INFORMED.clear();
      HIGHLIGHTS.clear();
      COMPOSITES.clear();
      synchronized (WARNS) {
         WARNS.clear();
      }

      synchronized (WEAK) {
         WEAK.clear();
      }

      readoutUntil = 0L;
      sensationUntil = 0L;
      hallucinateUntil = 0L;
      visionUntil = 0L;
   }

   private record Composite(long until, List<String> tales) {
   }

   private record Highlight(long until, int style, String label) {
   }

   private record Marker(Vec3 pos, String text, long start, long until) {
   }
}
