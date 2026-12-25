package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class MoonSkyClient {
   private static final int[] PHASE_COLORS = new int[]{16777215, 14214399, 15212602, 9046554, 16773584, 6969994};
   private static final ResourceLocation MOON = ResourceLocation.withDefaultNamespace("textures/environment/moon_phases.png");
   private static final ResourceLocation PALE_MOON = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/environment/moon_phases_pale.png");
   private static final float MOON_RADIUS = 19.2F;
   private static int phase;
   private static int tint;

   private MoonSkyClient() {
   }

   public static void apply(int newPhase, int newTint) {
      phase = newPhase;
      tint = newTint;
   }

   public static int phase() {
      return phase;
   }

   public static ResourceLocation moonTexture(ResourceLocation original) {
      if (original.equals(MOON) && (phase != 0 || tint != 0)) {
         ClientLevel level = Minecraft.getInstance().level;
         if (level != null && level.dimension() == Level.OVERWORLD) {
            int rgb = color();
            RenderSystem.setShaderColor(MoonDraw.r(rgb), MoonDraw.g(rgb), MoonDraw.b(rgb), RenderSystem.getShaderColor()[3]);
            return PALE_MOON;
         } else {
            return original;
         }
      } else {
         return original;
      }
   }

   private static int color() {
      return phase > 0 && phase < PHASE_COLORS.length ? PHASE_COLORS[phase] : tint;
   }

   private static float nightFactor(ClientLevel level, float partial) {
      if (level.dimension() != Level.OVERWORLD) {
         return 0.0F;
      } else {
         float angle = level.getTimeOfDay(partial);
         float sunHeight = Mth.cos(angle * (float) (Math.PI * 2));
         return Mth.clamp(-sunHeight * 2.5F + 0.25F, 0.0F, 1.0F);
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_SKY) {
         int rgb = color();
         if (rgb != 0 && (phase != 0 || tint != 0)) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
               float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
               float night = nightFactor(mc.level, partial);
               if (!(night < 0.01F)) {
                  float rain = 1.0F - mc.level.getRainLevel(partial);
                  float alpha = night * rain;
                  if (!(alpha < 0.01F)) {
                     PoseStack ps = event.getPoseStack();
                     ps.pushPose();
                     ps.mulPose(event.getModelViewMatrix());
                     ps.mulPose(Axis.YP.rotationDegrees(-90.0F));
                     ps.mulPose(Axis.XP.rotationDegrees(mc.level.getTimeOfDay(partial) * 360.0F));
                     Matrix4f m = ps.last().pose();
                     float r = MoonDraw.r(rgb);
                     float g = MoonDraw.g(rgb);
                     float b = MoonDraw.b(rgb);
                     boolean dark = phase == 3 || phase == 5;
                     RenderSystem.enableBlend();
                     RenderSystem.disableDepthTest();
                     RenderSystem.depthMask(false);
                     RenderSystem.disableCull();
                     RenderSystem.setShader(GameRenderer::getPositionColorShader);
                     Vector3f center = new Vector3f(0.0F, -100.0F, 0.0F);
                     Vector3f left = new Vector3f(1.0F, 0.0F, 0.0F);
                     Vector3f up = new Vector3f(0.0F, 0.0F, 1.0F);
                     RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
                     BufferBuilder glow = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                     MoonDraw.halo(glow, m, center, left, up, 19.2F, 38.0F, r, g, b, (dark ? 0.16F : 0.24F) * alpha);
                     draw(glow);
                     RenderSystem.enableDepthTest();
                     RenderSystem.depthMask(true);
                     RenderSystem.enableCull();
                     RenderSystem.defaultBlendFunc();
                     RenderSystem.disableBlend();
                     ps.popPose();
                  }
               }
            }
         }
      }
   }

   private static void draw(BufferBuilder builder) {
      MeshData mesh = builder.build();
      if (mesh != null) {
         BufferUploader.drawWithShader(mesh);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onFogColor(ComputeFogColor event) {
      if (phase == 2 || phase == 3) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float night = nightFactor(mc.level, (float)event.getPartialTick());
            if (!(night < 0.01F)) {
               float k = night * (phase == 2 ? 0.55F : 0.45F);
               float tr = phase == 2 ? 0.16F : 0.26F;
               float tg = phase == 2 ? 0.02F : 0.02F;
               float tb = phase == 2 ? 0.05F : 0.04F;
               event.setRed(Mth.lerp(k, event.getRed(), tr));
               event.setGreen(Mth.lerp(k, event.getGreen(), tg));
               event.setBlue(Mth.lerp(k, event.getBlue(), tb));
            }
         }
      }
   }
}
