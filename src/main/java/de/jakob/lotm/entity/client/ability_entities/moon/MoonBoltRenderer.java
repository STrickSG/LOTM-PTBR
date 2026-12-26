package de.jakob.lotm.entity.client.ability_entities.moon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.entity.custom.ability_entities.moon.MoonBoltEntity;
import de.jakob.lotm.rendering.moon.MoonDraw;
import de.jakob.lotm.rendering.moon.MoonRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class MoonBoltRenderer extends EntityRenderer<MoonBoltEntity> {
   public MoonBoltRenderer(Context context) {
      super(context);
   }

   public void render(MoonBoltEntity entity, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
      Vec3 motion = entity.getDeltaMovement();
      if (!(motion.lengthSqr() < 1.0E-6)) {
         Vec3 dir = motion.normalize();
         Matrix4f m = ps.last().pose();
         Vec3 camRel = this.entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partial));
         Vector3f cam = camRel.toVector3f();
         Vector3f left = new Vector3f(this.entityRenderDispatcher.camera.getLeftVector());
         Vector3f up = new Vector3f(this.entityRenderDispatcher.camera.getUpVector());
         float time = entity.tickCount + partial;
         float appear = Math.min(1.0F, time / 3.0F);
         if (entity.kind() == MoonBoltEntity.Kind.BLOOD_ARROW) {
            float len = 2.4F * appear;
            Vec3 tail = dir.scale(-len);
            Vec3 tip = dir.scale(0.35);
            VertexConsumer glow = buffers.getBuffer(MoonRenderTypes.GLOW);
            streak(glow, m, tail, tip, cam, 0.34F, 0.8F, 0.05F, 0.12F, 0.35F);
            streak(glow, m, tail.scale(0.8), tip, cam, 0.12F, 1.0F, 0.35F, 0.4F, 0.85F);
            streak(glow, m, tail.scale(0.5), tip, cam, 0.045F, 1.0F, 0.92F, 0.92F, 0.9F);
            MoonDraw.glowDisc(glow, m, tip.toVector3f(), left, up, 0.12F, 2.6F, 1.0F, 0.35F, 0.4F, 0.55F);
         } else {
            VertexConsumer glow = buffers.getBuffer(MoonRenderTypes.GLOW);
            streak(glow, m, dir.scale(-0.9), Vec3.ZERO, cam, 0.16F, 0.6F, 0.02F, 0.06F, 0.45F);
            MoonDraw.glowDisc(glow, m, new Vector3f(), left, up, 0.1F, 2.4F, 0.75F, 0.05F, 0.1F, 0.6F);
            VertexConsumer shade = buffers.getBuffer(MoonRenderTypes.SHADE);
            MoonDraw.glowDisc(shade, m, new Vector3f(), left, up, 0.08F, 1.3F, 0.25F, 0.0F, 0.02F, 0.95F);
         }
      }
   }

   private static void streak(VertexConsumer c, Matrix4f m, Vec3 a, Vec3 b, Vector3f cam, float width, float r, float g, float bl, float alpha) {
      Vec3 along = b.subtract(a);
      Vec3 view = new Vec3(cam.x, cam.y, cam.z).subtract(a.add(b).scale(0.5));
      Vec3 side = along.cross(view);
      if (!(side.lengthSqr() < 1.0E-10)) {
         side = side.normalize().scale(width * 0.5);
         MoonDraw.vertex(c, m, (float)(a.x - side.x * 0.3), (float)(a.y - side.y * 0.3), (float)(a.z - side.z * 0.3), r, g, bl, 0.0F);
         MoonDraw.vertex(c, m, (float)(a.x + side.x * 0.3), (float)(a.y + side.y * 0.3), (float)(a.z + side.z * 0.3), r, g, bl, 0.0F);
         MoonDraw.vertex(c, m, (float)(b.x + side.x), (float)(b.y + side.y), (float)(b.z + side.z), r, g, bl, alpha);
         MoonDraw.vertex(c, m, (float)(b.x - side.x), (float)(b.y - side.y), (float)(b.z - side.z), r, g, bl, alpha);
      }
   }

   public ResourceLocation getTextureLocation(MoonBoltEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
