package de.jakob.lotm.cutscene.client;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.cutscene.CameraPath;
import de.jakob.lotm.cutscene.CutsceneDefinition;
import de.jakob.lotm.cutscene.CutsceneNetwork;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.rendering.effectRendering.VFXRenderer;
import de.jakob.lotm.rendering.vfxkit.VfxEffect;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.ClientTickEvent.Pre;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFov;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class CutsceneClient {
   private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "vfx_cutscene");
   private static final Set<ResourceLocation> KEPT_LAYERS = Set.of(
      VanillaGuiLayers.TITLE, VanillaGuiLayers.OVERLAY_MESSAGE, VanillaGuiLayers.SUBTITLE_OVERLAY, LAYER
   );
   private static final int SKIP_HOLD = 15;
   private static final int BAR_TICKS = 10;
   private static final String MOD_KEYS = "key.categories.beyonders";
   private static final float BAR_HEIGHT = 0.11F;
   @Nullable
   private static CutsceneClient.Active active;
   private static int afterFade;
   private static int afterFadeO;
   private static int afterFadeLen;
   @Nullable
   private static Method cameraSetPosition;
   private static boolean reflectionFailed;

   private CutsceneClient() {
   }

   public static boolean isActive() {
      return active != null;
   }

   public static void swallowModKeys() {
      for (KeyMapping key : Minecraft.getInstance().options.keyMappings) {
         if ("key.categories.beyonders".equals(key.getCategory())) {
            while (key.consumeClick()) {
            }
         }
      }
   }

   public static void start(CutsceneNetwork.Play p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         if (active != null) {
            end(false);
         }

         CutsceneDefinition def = p.def();
         CutsceneClient.Active a = new CutsceneClient.Active();
         a.session = p.session();
         a.def = def;
         a.path = new CameraPath(def);
         a.origin = new Vec3(p.x(), p.y(), p.z());
         a.yaw = def.turnWithYaw() ? p.yaw() : 0.0F;
         if (!a.path.isEmpty()) {
            a.previousCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         if (def.effect() >= 0) {
            LivingEntity living = (p.subject() >= 0 ? mc.level.getEntity(p.subject()) : null) instanceof LivingEntity le ? le : null;
            UUID id = new UUID(1547362304L + p.session(), p.seed());
            ActiveEffect fx = VFXRenderer.addActiveEffect(
               id, def.effect(), p.x(), p.y(), p.z(), living, def.follow() && living != null, EffectParams.ofDuration(def.duration())
            );
            if (fx instanceof VfxEffect vfx && (!def.follow() || living == null)) {
               vfx.setBaseYaw(a.yaw);
            }

            if (fx != null) {
               a.effect = fx.getId();
            }
         }

         active = a;
      }
   }

   public static void stop(int session) {
      if (active != null && (session < 0 || active.session == session)) {
         end(false);
      }
   }

   private static void end(boolean skipped) {
      CutsceneClient.Active a = active;
      if (a != null) {
         active = null;
         Minecraft mc = Minecraft.getInstance();
         if (a.previousCamera != null) {
            mc.options.setCameraType(a.previousCamera);
         }

         if (a.effect != null) {
            VFXRenderer.cancelEffect(a.effect);
         }

         if (!skipped && a.def.fadeOut() > 0 && a.ticks >= a.def.duration()) {
            afterFadeLen = Math.min(a.def.fadeOut(), 20);
            afterFade = afterFadeO = afterFadeLen;
         }

         if (skipped) {
            PacketDistributor.sendToServer(new CutsceneNetwork.Skip(a.session), new CustomPacketPayload[0]);
         }
      }
   }

   private static float time(CutsceneClient.Active a, float partial) {
      return Math.min((float)a.def.duration(), a.ticks + partial);
   }

   @Nullable
   private static CameraPath.Shot shot(float partial) {
      CutsceneClient.Active a = active;
      return a != null && !a.path.isEmpty() ? CameraPath.turn(a.path.sample(time(a, partial)), a.yaw) : null;
   }

   @SubscribeEvent
   public static void onFov(ComputeFov event) {
      CameraPath.Shot s = shot((float)event.getPartialTick());
      if (s != null) {
         moveCamera(event.getCamera(), active.origin.add(s.x(), s.y(), s.z()));
         event.setFOV(s.fov());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onCameraAngles(ComputeCameraAngles event) {
      CameraPath.Shot s = shot((float)event.getPartialTick());
      if (s != null) {
         event.setYaw((float)s.yaw());
         event.setPitch((float)s.pitch());
         event.setRoll((float)s.roll());
      }
   }

   private static void moveCamera(Camera camera, Vec3 pos) {
      if (!reflectionFailed) {
         try {
            if (cameraSetPosition == null) {
               cameraSetPosition = Camera.class.getDeclaredMethod("setPosition", Vec3.class);
               cameraSetPosition.setAccessible(true);
            }

            cameraSetPosition.invoke(camera, pos);
         } catch (ReflectiveOperationException | RuntimeException var3) {
            reflectionFailed = true;
            LOTMCraft.LOGGER.error("Cutscene camera can't move the camera", var3);
         }
      }
   }

   @SubscribeEvent
   public static void onClientTickPre(Pre event) {
      CutsceneClient.Active a = active;
      if (a != null) {
         Minecraft mc = Minecraft.getInstance();

         while (mc.options.keyInventory.consumeClick()) {
         }

         while (mc.options.keyDrop.consumeClick()) {
         }

         while (mc.options.keySwapOffhand.consumeClick()) {
         }

         while (mc.options.keyTogglePerspective.consumeClick()) {
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      afterFadeO = afterFade;
      if (afterFade > 0) {
         afterFade--;
      }

      CutsceneClient.Active a = active;
      if (a != null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null || mc.player == null) {
            end(false);
         } else if (!mc.isPaused()) {
            if (!a.path.isEmpty() && mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }

            a.skipHoldO = a.skipHold;
            if (a.def.skippable()) {
               a.skipHold = mc.options.keyShift.isDown() ? a.skipHold + 1 : Math.max(0, a.skipHold - 2);
               if (a.skipHold >= 15) {
                  end(true);
                  return;
               }
            }

            if (++a.ticks >= a.def.duration()) {
               end(false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onInput(MovementInputUpdateEvent event) {
      if (active != null) {
         Input input = event.getInput();
         input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
         input.forwardImpulse = 0.0F;
         input.leftImpulse = 0.0F;
      }
   }

   @SubscribeEvent
   public static void onTurn(CalculatePlayerTurnEvent event) {
      if (active != null) {
         event.setMouseSensitivity(-0.3333333333333333);
      }
   }

   @SubscribeEvent
   public static void onInteract(InteractionKeyMappingTriggered event) {
      if (active != null) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      end(false);
      afterFadeO = 0;
      afterFade = 0;
   }

   @SubscribeEvent
   public static void onRegisterLayers(RegisterGuiLayersEvent event) {
      event.registerAboveAll(LAYER, CutsceneClient::render);
   }

   @SubscribeEvent
   public static void onLayer(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre event) {
      CutsceneClient.Active a = active;
      if (a != null && a.def.hideHud() && !KEPT_LAYERS.contains(event.getName())) {
         event.setCanceled(true);
      }
   }

   private static void render(GuiGraphics g, DeltaTracker delta) {
      CutsceneClient.Active a = active;
      float pt = delta.getGameTimeDeltaPartialTick(false);
      if (a == null) {
         float k = afterFadeLen > 0 ? Mth.lerp(pt, afterFadeO, afterFade) / afterFadeLen : 0.0F;
         if (k > 0.002F) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int)(Mth.clamp(k, 0.0F, 1.0F) * 255.0F) << 24);
         }
      } else {
         float t = time(a, pt);
         CutsceneDefinition def = a.def;
         int w = g.guiWidth();
         int h = g.guiHeight();
         Font font = Minecraft.getInstance().font;
         int bh = 0;
         if (def.letterbox()) {
            float k = Mth.clamp(Math.min(t, def.duration() - t) / 10.0F, 0.0F, 1.0F);
            bh = (int)(h * 0.11F * k * k * (3.0F - 2.0F * k));
            if (bh > 0) {
               g.fill(0, 0, w, bh, -16777216);
               g.fill(0, h - bh, w, h, -16777216);
            }
         }

         int bottom = h - Math.max(bh, (int)(h * 0.06F)) - 8;

         for (CutsceneDefinition.Caption c : def.captions()) {
            if (!(t < c.t()) && !(t >= c.t() + c.length())) {
               float alpha = Mth.clamp(Math.min((t - c.t()) / 5.0F, (c.t() + c.length() - t) / 5.0F), 0.0F, 1.0F);
               if (!(alpha < 0.03F)) {
                  int col = (int)(alpha * 255.0F) << 24 | 16777215;
                  List<FormattedCharSequence> lines = font.split(Component.translatableWithFallback(c.text(), c.text()), (int)(w * 0.7F));
                  int y = bottom - lines.size() * (font.lineHeight + 2);

                  for (FormattedCharSequence line : lines) {
                     g.drawString(font, line, (w - font.width(line)) / 2, y, col, true);
                     y += font.lineHeight + 2;
                  }
               }
            }
         }

         if (def.skippable()) {
            float hold = Mth.lerp(pt, a.skipHoldO, a.skipHold) / 15.0F;
            Component msg = Component.translatableWithFallback(
               "lotmcraft.cutscene.skip", "Hold %s to skip", new Object[]{Minecraft.getInstance().options.keyShift.getTranslatedKeyMessage()}
            );
            int tw = font.width(msg);
            int x = w - tw - 10;
            int y = h - Math.max(bh, 0) - font.lineHeight - 8;
            int alpha = hold > 0.0F ? 230 : 120;
            g.drawString(font, msg, x, y, alpha << 24 | 14540253, true);
            if (hold > 0.0F) {
               g.fill(x, y + font.lineHeight + 1, x + (int)(tw * Mth.clamp(hold, 0.0F, 1.0F)), y + font.lineHeight + 2, -520093697);
            }
         }

         float fade = 0.0F;
         if (def.fadeIn() > 0 && t < def.fadeIn()) {
            fade = 1.0F - t / def.fadeIn();
         }

         if (def.fadeOut() > 0 && t > def.duration() - def.fadeOut()) {
            fade = Math.max(fade, (t - (def.duration() - def.fadeOut())) / def.fadeOut());
         }

         if (fade > 0.002F) {
            g.fill(0, 0, w, h, (int)(Mth.clamp(fade, 0.0F, 1.0F) * 255.0F) << 24);
         }
      }
   }

   private static final class Active {
      int session;
      CutsceneDefinition def;
      CameraPath path;
      Vec3 origin;
      float yaw;
      int ticks;
      int skipHold;
      int skipHoldO;
      @Nullable
      UUID effect;
      @Nullable
      CameraType previousCamera;
   }
}
