package de.jakob.lotm.rendering.tyrant;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class NavigationRenderer {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/misc/navigation_marker.png");
   private static final float DISTANCE = 24.0F;
   private static final float SIZE = 1.6F;
   private static final float SKY_ALPHA = 0.9F;
   private static final float CAVE_ALPHA = 0.35F;
   private static final double BOAT_BOOST = 0.02;
   private static BlockPos target;

   private NavigationRenderer() {
   }

   public static void setTarget(BlockPos pos) {
      target = pos;
   }

   private static boolean active(LocalPlayer player) {
      return LOTMCraft.abilityHandler.getById("navigation_ability") instanceof ToggleAbility toggle && toggle.isActiveForEntity(player);
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || !(player.getVehicle() instanceof Boat boat) || boat.getControllingPassenger() != player) {
         return;
      }
      if (!player.input.up || !active(player)) {
         return;
      }
      float yaw = boat.getYRot() * (float) (Math.PI / 180.0);
      boat.setDeltaMovement(boat.getDeltaMovement().add(-Mth.sin(yaw) * 0.02, 0.0, Mth.cos(yaw) * 0.02));
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_WEATHER) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && mc.level != null && target != null && active(player)) {
            Camera camera = event.getCamera();
            Vec3 cam = camera.getPosition();
            Vec3 flat = new Vec3(target.getX() + 0.5 - cam.x, 0.0, target.getZ() + 0.5 - cam.z);
            Vec3 direction = flat.lengthSqr() < 4.0 ? new Vec3(0.0, 1.0, 0.0) : flat.normalize().scale(0.87).add(0.0, 0.5, 0.0).normalize();
            Vec3 pos = direction.scale(24.0);
            float alpha = mc.level.canSeeSky(BlockPos.containing(player.getEyePosition())) ? 0.9F : 0.35F;
            PoseStack poseStack = event.getPoseStack();
            poseStack.pushPose();
            poseStack.translate(pos.x, pos.y, pos.z);
            poseStack.mulPose(camera.rotation());
            Matrix4f matrix = poseStack.last().pose();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, TEXTURE);
            BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            buffer.addVertex(matrix, -1.6F, -1.6F, 0.0F).setUv(0.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
            buffer.addVertex(matrix, 1.6F, -1.6F, 0.0F).setUv(1.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
            buffer.addVertex(matrix, 1.6F, 1.6F, 0.0F).setUv(1.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
            buffer.addVertex(matrix, -1.6F, 1.6F, 0.0F).setUv(0.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
            MeshData mesh = buffer.build();
            if (mesh != null) {
               BufferUploader.drawWithShader(mesh);
            }

            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            poseStack.popPose();
         }
      }
   }
}
