package de.jakob.lotm.rendering.white_tower;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.toClient.ReconstructionFramesPacket;
import de.jakob.lotm.network.packets.toClient.ReconstructionPacket;
import de.jakob.lotm.network.packets.toServer.ReconstructionAimPacket;
import de.jakob.lotm.rendering.HudTheme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class ReconstructionRenderer {
   private static final float START_SPEED = 2.0F;
   private static final float MAX_SPEED = 512.0F;
   private static final int GAP = 25;
   private static final int FADE = 20;
   private static final int MARK_FLASH = 20;
   private static final int CAST_LIFE = 30;
   private static final int GHOST_ALPHA = 150;
   private static final float[] BROKEN = new float[]{0.85F, 0.35F, 0.3F};
   private static final float[] PLACED = new float[]{0.55F, 0.68F, 1.0F};
   private static final float[] OPENED = new float[]{0.95F, 0.8F, 0.4F};
   private static final int HURT_FLASH = 10;
   private static final int HIT_LIFE = 25;
   private static final int DEATH_LIFE = 120;
   private static final int SWING_TICKS = 6;
   private static final int MAX_BURST = 24;
   private static final int DAMAGE_COLOR = 16732240;
   private static final int DEATH_COLOR = 14696512;
   private static List<ReconstructionRenderer.Ghost> ghosts = List.of();
   private static final Map<UUID, ReconstructionRenderer.Ghost> BY_ID = new HashMap<>();
   private static final Map<UUID, Float> HURT = new HashMap<>();
   private static float fired;
   private static ReconstructionPacket scene;
   private static float time;
   private static float speed = 2.0F;
   private static int length;
   private static boolean paused;
   private static int age;
   private static int ending;
   private static UUID aimed;
   private static int aimedTime;

   private ReconstructionRenderer() {
   }

   public static void play(ReconstructionPacket packet) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level == null) {
         return;
      }
      List<ReconstructionRenderer.Ghost> out = new ArrayList<>();

      for (ReconstructionPacket.Ghost g : packet.ghosts()) {
         ReconstructionRenderer.Ghost ghost = ghost(mc, level, g);
         if (ghost != null) {
            out.add(ghost);
         }
      }

      ghosts = out;
      BY_ID.clear();
      HURT.clear();

      for (ReconstructionRenderer.Ghost ghost : out) {
         BY_ID.put(ghost.uuid(), ghost);
      }

      fired = -1.0F;
      scene = packet;
      time = 0.0F;
      speed = length > 0 ? Mth.clamp(Math.round(packet.duration() * 10.0F / length) / 10.0F, 1.0F, 512.0F) : 2.0F;
      length = 0;
      paused = false;
      age = 0;
      ending = 0;
   }

   public static void prepare(int ticks) {
      length = ticks;
   }

   public static void append(ReconstructionFramesPacket packet) {
      Minecraft mc = Minecraft.getInstance();
      if (scene == null || mc.level == null) {
         return;
      }
      List<ReconstructionRenderer.Ghost> out = new ArrayList<>(ghosts);

      for (ReconstructionPacket.Ghost g : packet.ghosts()) {
         ReconstructionRenderer.Ghost ghost = ghost(mc, mc.level, g);
         if (ghost == null) {
            continue;
         }
         out.add(ghost);
         BY_ID.put(ghost.uuid(), ghost);
      }

      ghosts = out;
   }

   private static ReconstructionRenderer.Ghost ghost(Minecraft mc, ClientLevel level, ReconstructionPacket.Ghost g) {
      if (g.frames().isEmpty()) {
         return null;
      } else {
         Entity entity;
         try {
            entity = (Entity)(g.player()
               ? new RemotePlayer(level, new GameProfile(g.uuid(), g.name()))
               : EntityType.byString(g.type()).map(type -> type.create(level)).orElse(null));
         } catch (Exception e) {
            entity = null;
         }

         if (entity == null) {
            return null;
         } else if (g.ability()) {
            try {
               if (!g.data().isEmpty()) {
                  entity.getEntityData().assignValues(g.data());
               }
            } catch (Exception e) {
            }

            return new ReconstructionRenderer.Ghost(g.uuid(), entity, null, g.name(), true, g.frames());
         } else {
            ResourceLocation texture;
            try {
               EntityRenderer<Entity> renderer = (EntityRenderer<Entity>)mc.getEntityRenderDispatcher().getRenderer(entity);
               texture = renderer.getTextureLocation(entity);
            } catch (Exception e) {
               return null;
            }

            return new ReconstructionRenderer.Ghost(g.uuid(), entity, texture, g.name(), false, g.frames());
         }
      }
   }

   public static boolean active() {
      return scene != null;
   }

   public static int duration() {
      return scene == null ? 0 : scene.duration();
   }

   public static float time() {
      return time;
   }

   public static float speed() {
      return speed;
   }

   public static String speedText(float value) {
      float rounded = Math.round(value * 10.0F) / 10.0F;
      return rounded == (int)rounded ? String.valueOf((int)rounded) : String.format(Locale.ROOT, "%.1f", rounded);
   }

   public static boolean paused() {
      return paused;
   }

   public static List<ReconstructionPacket.Cast> casts() {
      return scene == null ? List.of() : scene.casts();
   }

   public static void seek(float t) {
      if (scene == null) {
         return;
      }
      time = Mth.clamp(t, 0.0F, scene.duration());
      fired = time;
      ending = 0;
   }

   public static void faster() {
      speed = Math.min(512.0F, speed * 2.0F);
   }

   public static void slower() {
      speed = Math.max(1.0F, speed / 2.0F);
   }

   public static void togglePause() {
      paused = !paused;
   }

   public static void stop() {
      ghosts = List.of();
      BY_ID.clear();
      HURT.clear();
      scene = null;
      aim(Minecraft.getInstance());
   }

   private static void aim(Minecraft mc) {
      UUID found = null;
      if (scene != null && mc.player != null) {
         Vec3 eye = mc.player.getEyePosition();
         Vec3 end = eye.add(mc.player.getViewVector(1.0F).scale(24.0));
         double best = Double.MAX_VALUE;

         for (ReconstructionRenderer.Ghost ghost : ghosts) {
            if (ghost.ability() || !(ghost.entity() instanceof LivingEntity)) {
               continue;
            }
            ReconstructionRenderer.Pose pose = poseAt(ghost.frames(), time);
            if (pose == null) {
               continue;
            }
            double half = ghost.entity().getBbWidth() / 2.0F + 0.2;
            AABB box = new AABB(
               pose.x() - half, pose.y(), pose.z() - half, pose.x() + half, pose.y() + ghost.entity().getBbHeight() + 0.2, pose.z() + half
            );
            Optional<Vec3> hit = box.clip(eye, end);
            if (hit.isEmpty()) {
               continue;
            }
            double distance = hit.get().distanceToSqr(eye);
            if (distance < best) {
               best = distance;
               found = ghost.uuid();
            }
         }
      }

      int moment = (int)time;
      if (Objects.equals(found, aimed) && (found == null || moment == aimedTime)) {
         return;
      }
      aimed = found;
      aimedTime = moment;
      if (mc.getConnection() != null) {
         PacketHandler.sendToServer(new ReconstructionAimPacket(Optional.ofNullable(found), moment));
      }
   }

   private static void fire(Minecraft mc) {
      if (time < fired) {
         fired = time;
         return;
      }
      int burst = 0;

      for (ReconstructionPacket.Fx fx : scene.effects()) {
         if (fx.t() <= fired || fx.t() > time || burst >= 24) {
            continue;
         }
         burst++;

         try {
            ClientHandler.playPhotonBlockEffect(fx.packet());
         } catch (Exception e) {
         }
      }

      for (ReconstructionPacket.Hit hit : scene.hits()) {
         if (hit.t() <= fired || hit.t() > time) {
            continue;
         }
         HURT.put(hit.victim(), (float)hit.t());
         ReconstructionRenderer.Ghost attacker = hit.attacker() == null ? null : BY_ID.get(hit.attacker());
         if (attacker != null && attacker.entity() instanceof LivingEntity living) {
            living.swinging = true;
            living.swingTime = 0;
            living.swingingArm = InteractionHand.MAIN_HAND;
         }

         for (int i = 0; i < 6; i++) {
            mc.level
               .addParticle(
                  ParticleTypes.CRIT, hit.x(), hit.y() + 1.0, hit.z(), (Math.random() - 0.5) * 0.6, Math.random() * 0.4, (Math.random() - 0.5) * 0.6
               );
         }
      }

      for (ReconstructionPacket.Death death : scene.deaths()) {
         if (death.t() <= fired || death.t() > time) {
            continue;
         }
         for (int i = 0; i < 12; i++) {
            mc.level
               .addParticle(
                  ParticleTypes.SOUL,
                  death.x() + (Math.random() - 0.5),
                  death.y() + Math.random() * 1.6,
                  death.z() + (Math.random() - 0.5),
                  0.0,
                  0.05,
                  0.0
               );
         }
      }

      fired = time;
   }

   private static void swing(LivingEntity living) {
      living.oAttackAnim = living.attackAnim;
      if (living.swinging && ++living.swingTime >= 6) {
         living.swingTime = 0;
         living.swinging = false;
      }

      living.attackAnim = living.swinging ? living.swingTime / 6.0F : 0.0F;
   }

   public static String clock(float ago) {
      int ticks = Math.max(0, Math.round(ago));
      return String.format(Locale.ROOT, "-%d:%02d", ticks / 1200, ticks % 1200 / 20);
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      stop();
   }

   private static float replayTime(float partial) {
      return Math.min((float)scene.duration(), time + (paused ? 0.0F : partial * speed));
   }

   private static ReconstructionRenderer.Pose poseAt(List<ReconstructionPacket.Frame> frames, float t) {
      ReconstructionPacket.Frame first = frames.getFirst();
      ReconstructionPacket.Frame last = frames.getLast();
      if (t < first.t() || t > last.t() + 25) {
         return null;
      }
      int low = 0;
      int high = frames.size() - 1;

      while (low < high) {
         int mid = low + high + 1 >>> 1;
         if (frames.get(mid).t() <= t) {
            low = mid;
         } else {
            high = mid - 1;
         }
      }

      ReconstructionPacket.Frame a = frames.get(low);
      ReconstructionPacket.Frame b = low + 1 < frames.size() ? frames.get(low + 1) : null;
      if (b == null || b.t() - a.t() > 25) {
         return t - a.t() > 25.0F ? null : new ReconstructionRenderer.Pose(a.x(), a.y(), a.z(), a.yaw(), a.head(), a.body(), a.pitch());
      }
      float k = (t - a.t()) / (b.t() - a.t());
      return new ReconstructionRenderer.Pose(
         Mth.lerp(k, a.x(), b.x()),
         Mth.lerp(k, a.y(), b.y()),
         Mth.lerp(k, a.z(), b.z()),
         Mth.rotLerp(k, a.yaw(), b.yaw()),
         Mth.rotLerp(k, a.head(), b.head()),
         Mth.rotLerp(k, a.body(), b.body()),
         Mth.lerp(k, a.pitch(), b.pitch())
      );
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (scene == null || mc.level == null || mc.isPaused()) {
         return;
      }
      age++;
      if (!paused) {
         if (time >= scene.duration()) {
            if (++ending > 20) {
               stop();
               return;
            }
         } else {
            time = Math.min((float)scene.duration(), time + speed);
         }
      }

      if (!paused) {
         fire(mc);
      }

      for (ReconstructionRenderer.Ghost ghost : ghosts) {
         ghost.entity().tickCount++;
         if (ghost.entity() instanceof LivingEntity living) {
            swing(living);
            float moved = 0.0F;
            if (!paused) {
               ReconstructionRenderer.Pose now = poseAt(ghost.frames(), time);
               ReconstructionRenderer.Pose before = poseAt(ghost.frames(), time - speed);
               moved = now == null || before == null ? 0.0F : (float)Math.sqrt(Mth.square(now.x() - before.x()) + Mth.square(now.z() - before.z()));
            }

            living.walkAnimation.update(Math.min(moved * 4.0F, 1.0F), 0.4F);
         }
      }

      aim(mc);
   }

   private static float fade(float partial) {
      float in = Mth.clamp((age + partial) / 20.0F, 0.0F, 1.0F);
      float out = ending > 0 ? Mth.clamp(1.0F - (ending + (paused ? 0.0F : partial)) / 20.0F, 0.0F, 1.0F) : 1.0F;
      return in * out;
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() != Stage.AFTER_TRANSLUCENT_BLOCKS) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (scene == null || mc.level == null || mc.player == null) {
         return;
      }
      float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
      float t = replayTime(partial);
      float fade = fade(partial);
      if (fade <= 0.01F) {
         return;
      }
      float markFlash = 20.0F * speed;
      float castLife = 30.0F * speed;
      Vec3 cam = event.getCamera().getPosition();
      PoseStack pose = event.getPoseStack();
      BufferSource buffers = mc.renderBuffers().bufferSource();
      Font font = mc.font;

      for (ReconstructionRenderer.Ghost ghost : ghosts) {
         ReconstructionRenderer.Pose p = poseAt(ghost.frames(), t);
         if (p == null) {
            continue;
         }
         Entity entity = ghost.entity();
         entity.setPos(p.x(), p.y(), p.z());
         entity.xo = entity.xOld = p.x();
         entity.yo = entity.yOld = p.y();
         entity.zo = entity.zOld = p.z();
         entity.setYRot(p.yaw());
         entity.yRotO = p.yaw();
         entity.setXRot(p.pitch());
         entity.xRotO = p.pitch();
         if (entity instanceof LivingEntity living) {
            living.yBodyRot = living.yBodyRotO = p.body();
            living.yHeadRot = living.yHeadRotO = p.head();
         }

         int alpha = (int)(150.0F * fade);
         if (alpha < 4) {
            continue;
         }
         if (ghost.ability()) {
            try {
               mc.getEntityRenderDispatcher()
                  .render(entity, p.x() - cam.x, p.y() - cam.y, p.z() - cam.z, p.yaw(), partial, pose, buffers, 15728880);
            } catch (Exception e) {
            }

            buffers.endBatch();
         } else {
            Float hurtAt = HURT.get(ghost.uuid());
            boolean hurt = hurtAt != null && t >= hurtAt && t - hurtAt < 10.0F * speed;

            try {
               mc.getEntityRenderDispatcher()
                  .render(
                     entity,
                     p.x() - cam.x,
                     p.y() - cam.y,
                     p.z() - cam.z,
                     p.yaw(),
                     partial,
                     pose,
                     new ReconstructionRenderer.GhostSource(buffers, ghost.texture(), alpha, hurt),
                     15728880
                  );
            } catch (Exception e) {
            }

            buffers.endBatch(RenderType.entityTranslucent(ghost.texture()));
            label(
               pose,
               buffers,
               font,
               Component.literal(ghost.name()),
               new Vec3(p.x(), p.y() + entity.getBbHeight() + 0.35, p.z()),
               cam,
               HudTheme.withAlpha(13158610, fade * 0.9F)
            );
         }
      }

      VertexConsumer lines = buffers.getBuffer(RenderType.lines());
      pose.pushPose();
      pose.translate(-cam.x, -cam.y, -cam.z);

      for (ReconstructionPacket.Mark mark : scene.blocks()) {
         if (t < mark.t()) {
            continue;
         }
         float[] rgb = switch (mark.kind()) {
            case 0 -> BROKEN;
            case 1 -> PLACED;
            default -> OPENED;
         };
         float flash = Math.max(0.35F, 1.0F - (t - mark.t()) / markFlash);
         LevelRenderer.renderLineBox(pose, lines, new AABB(mark.pos()).inflate(0.006), rgb[0], rgb[1], rgb[2], flash * fade);
      }

      for (ReconstructionPacket.Cast cast : scene.casts()) {
         if (t < cast.t() || t > cast.t() + castLife) {
            continue;
         }
         float k = (t - cast.t()) / castLife;
         float size = 0.4F + k * 1.2F;
         float r = (cast.color() >> 16 & 0xFF) / 255.0F;
         float g = (cast.color() >> 8 & 0xFF) / 255.0F;
         float b = (cast.color() & 0xFF) / 255.0F;
         LevelRenderer.renderLineBox(
            pose,
            lines,
            new AABB(cast.x() - size, cast.y(), cast.z() - size, cast.x() + size, cast.y() + 0.05 + k * 2.0F, cast.z() + size),
            r,
            g,
            b,
            (1.0F - k) * fade
         );
      }

      for (ReconstructionPacket.Death death : scene.deaths()) {
         if (t < death.t()) {
            continue;
         }
         float strength = Math.max(0.4F, 1.0F - (t - death.t()) / (120.0F * speed));
         LevelRenderer.renderLineBox(
            pose,
            lines,
            new AABB(death.x() - 0.5, death.y(), death.z() - 0.5, death.x() + 0.5, death.y() + 0.1, death.z() + 0.5),
            0.88F,
            0.25F,
            0.25F,
            strength * fade
         );
         LevelRenderer.renderLineBox(
            pose,
            lines,
            new AABB(death.x() - 0.05, death.y(), death.z() - 0.05, death.x() + 0.05, death.y() + 1.4, death.z() + 0.05),
            0.88F,
            0.25F,
            0.25F,
            strength * fade
         );
      }

      pose.popPose();
      buffers.endBatch(RenderType.lines());

      for (ReconstructionPacket.Mark mark : scene.blocks()) {
         if (t < mark.t() || t > mark.t() + markFlash) {
            continue;
         }
         float a = (1.0F - (t - mark.t()) / markFlash) * fade;
         label(
            pose, buffers, font, Component.literal(mark.who()), mark.pos().getCenter().add(0.0, 0.8, 0.0), cam, HudTheme.withAlpha(14209212, a)
         );
      }

      for (ReconstructionPacket.Cast cast : scene.casts()) {
         if (t < cast.t() || t > cast.t() + castLife) {
            continue;
         }
         float a = (1.0F - (t - cast.t()) / castLife) * fade;
         Component text = Component.translatable(
            "gui.lotmcraft.reconstruction.cast", new Object[]{cast.who(), Component.translatable("lotmcraft." + cast.ability())}
         );
         label(pose, buffers, font, text, new Vec3(cast.x(), cast.y() + 2.6, cast.z()), cam, HudTheme.withAlpha(cast.color(), a));
      }

      float hitLife = 25.0F * speed;

      for (ReconstructionPacket.Hit hit : scene.hits()) {
         if (t < hit.t() || t > hit.t() + hitLife) {
            continue;
         }
         float k = (t - hit.t()) / hitLife;
         Component text = Component.literal("-" + speedText(hit.amount()));
         label(pose, buffers, font, text, new Vec3(hit.x(), hit.y() + 2.1 + k * 0.6, hit.z()), cam, HudTheme.withAlpha(16732240, (1.0F - k) * fade));
      }

      float deathLife = 120.0F * speed;

      for (ReconstructionPacket.Death death : scene.deaths()) {
         if (t < death.t()) {
            continue;
         }
         float a = Math.max(0.45F, 1.0F - (t - death.t()) / deathLife) * fade;
         label(
            pose,
            buffers,
            font,
            Component.translatable("gui.lotmcraft.reconstruction.death", new Object[]{death.message()}),
            new Vec3(death.x(), death.y() + 1.8, death.z()),
            cam,
            HudTheme.withAlpha(14696512, a)
         );
      }

      buffers.endBatch();
   }

   private static void label(PoseStack pose, MultiBufferSource buffers, Font font, Component text, Vec3 at, Vec3 cam, int color) {
      if ((color >>> 24 & 0xFF) < 8) {
         return;
      }
      pose.pushPose();
      pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
      pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
      pose.scale(0.025F, -0.025F, 0.025F);
      Matrix4f m = pose.last().pose();
      font.drawInBatch(text, -font.width(text) / 2.0F, 0.0F, color, false, m, buffers, DisplayMode.SEE_THROUGH, 0, 15728880);
      pose.popPose();
   }

   @SubscribeEvent
   public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
      event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath("lotmcraft", "reconstruction"), ReconstructionRenderer::render);
   }

   private static void render(GuiGraphics g, DeltaTracker dt) {
      Minecraft mc = Minecraft.getInstance();
      if (scene == null || mc.level == null || mc.options.hideGui) {
         return;
      }
      float partial = dt.getGameTimeDeltaPartialTick(false);
      float fade = fade(partial);
      if (fade <= 0.05F) {
         return;
      }
      int duration = scene.duration();
      float clamped = Mth.clamp(replayTime(partial), 0.0F, duration);
      int width = 120;
      int x = (g.guiWidth() - width) / 2;
      int y = 12;
      Component text = paused
         ? Component.translatable("gui.lotmcraft.reconstruction.time_paused", new Object[]{clock(duration - clamped)})
         : Component.translatable("gui.lotmcraft.reconstruction.time", new Object[]{clock(duration - clamped), speedText(speed)});
      g.drawCenteredString(mc.font, text, g.guiWidth() / 2, y, HudTheme.withAlpha(9219583, fade));
      g.fill(x, y + 11, x + width, y + 13, HudTheme.withAlpha(1709070, fade * 0.8F));
      g.fill(x, y + 11, x + Math.round(width * clamped / duration), y + 13, HudTheme.withAlpha(13158610, fade));
      if (mc.screen == null) {
         g.drawCenteredString(
            mc.font, Component.translatable("gui.lotmcraft.reconstruction.hint"), g.guiWidth() / 2, y + 17, HudTheme.withAlpha(9209458, fade)
         );
      }
   }

   private static enum Discard implements VertexConsumer {
      INSTANCE;

      public VertexConsumer addVertex(float x, float y, float z) {
         return this;
      }

      public VertexConsumer setColor(int r, int g, int b, int a) {
         return this;
      }

      public VertexConsumer setUv(float u, float v) {
         return this;
      }

      public VertexConsumer setUv1(int u, int v) {
         return this;
      }

      public VertexConsumer setUv2(int u, int v) {
         return this;
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         return this;
      }
   }

   private record Ghost(UUID uuid, Entity entity, ResourceLocation texture, String name, boolean ability, List<ReconstructionPacket.Frame> frames) {
   }

   private static final class GhostSource implements MultiBufferSource {
      private final MultiBufferSource delegate;
      private final ResourceLocation texture;
      private final String key;
      private final int alpha;
      private final boolean hurt;

      GhostSource(MultiBufferSource delegate, ResourceLocation texture, int alpha, boolean hurt) {
         this.delegate = delegate;
         this.texture = texture;
         this.key = texture.toString();
         this.alpha = alpha;
         this.hurt = hurt;
      }

      public VertexConsumer getBuffer(RenderType type) {
         if (!type.toString().contains(this.key)) {
            return ReconstructionRenderer.Discard.INSTANCE;
         }
         return new ReconstructionRenderer.Grey(this.delegate.getBuffer(RenderType.entityTranslucent(this.texture)), this.alpha, this.hurt);
      }
   }

   private record Grey(VertexConsumer out, int alpha, boolean hurt) implements VertexConsumer {
      public VertexConsumer addVertex(float x, float y, float z) {
         this.out.addVertex(x, y, z);
         return this;
      }

      public VertexConsumer setColor(int r, int g, int b, int a) {
         if (this.hurt) {
            this.out.setColor(230, 70, 70, this.alpha);
         } else {
            this.out.setColor(165, 165, 172, this.alpha);
         }

         return this;
      }

      public VertexConsumer setUv(float u, float v) {
         this.out.setUv(u, v);
         return this;
      }

      public VertexConsumer setUv1(int u, int v) {
         this.out.setOverlay(OverlayTexture.NO_OVERLAY);
         return this;
      }

      public VertexConsumer setUv2(int u, int v) {
         this.out.setUv2(u, v);
         return this;
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         this.out.setNormal(x, y, z);
         return this;
      }
   }

   private record Pose(double x, double y, double z, float yaw, float head, float body, float pitch) {
   }
}
