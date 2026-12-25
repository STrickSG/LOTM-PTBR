package de.jakob.lotm.rendering;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class OrderSightRenderLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
   public static final HashSet<Integer> activeOrderSight = new HashSet<>();
   private static final Map<Integer, long[]> HIDDEN = new HashMap<>();
   private static final RenderType ORDER_SIGHT = RenderType.create(
      "order_sight_through_walls",
      DefaultVertexFormat.NEW_ENTITY,
      Mode.QUADS,
      1536,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderType.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
         .setTextureState(new TextureStateShard(ResourceLocation.withDefaultNamespace("textures/misc/white.png"), false, false))
         .setTransparencyState(RenderType.TRANSLUCENT_TRANSPARENCY)
         .setCullState(new CullStateShard(true))
         .setDepthTestState(RenderStateShard.GREATER_DEPTH_TEST)
         .setWriteMaskState(RenderStateShard.COLOR_WRITE)
         .setLightmapState(RenderStateShard.LIGHTMAP)
         .setOverlayState(RenderStateShard.NO_OVERLAY)
         .createCompositeState(true)
   );

   public OrderSightRenderLayer(RenderLayerParent<T, M> renderer) {
      super(renderer);
   }

   public void render(
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight,
      T entity,
      float limbSwing,
      float limbSwingAmount,
      float partialTicks,
      float ageInTicks,
      float netHeadYaw,
      float headPitch
   ) {
      if (!activeOrderSight.contains(entity.getId())) {
         return;
      }
      if (hidden(entity)) {
         VertexConsumer vertexConsumer = buffer.getBuffer(ORDER_SIGHT);
         this.getParentModel().renderToBuffer(poseStack, vertexConsumer, 15728880, OverlayTexture.NO_OVERLAY, packColor(0.55F, 0.35F, 0.95F, 1.0F));
      }
   }

   private static boolean hidden(LivingEntity entity) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && player != entity && mc.level != null) {
         long now = mc.level.getGameTime();
         long[] seen = HIDDEN.get(entity.getId());
         if (seen != null && now < seen[0]) {
            return seen[1] != 0L;
         } else {
            boolean hidden = !player.hasLineOfSight(entity);
            if (HIDDEN.size() > 512) {
               HIDDEN.clear();
            }

            HIDDEN.put(entity.getId(), new long[]{now + 3L, hidden ? 1L : 0L});
            return hidden;
         }
      } else {
         return false;
      }
   }

   private static int packColor(float r, float g, float b, float a) {
      int red = (int)(r * 255.0F);
      int green = (int)(g * 255.0F);
      int blue = (int)(b * 255.0F);
      int alpha = (int)(a * 255.0F);
      return alpha << 24 | red << 16 | green << 8 | blue;
   }
}
