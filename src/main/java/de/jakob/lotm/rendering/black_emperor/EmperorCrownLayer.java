package de.jakob.lotm.rendering.black_emperor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin.Model;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers;

public class EmperorCrownLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("lotmcraft", "emperor_crown"), "main");
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/entity/black_emperor/emperor_crown.png");
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/entity/black_emperor/emperor_crown_glow.png");
   private static final float BAND_TOP = -9.3F;
   private static final float RADIUS = 4.75F;
   private final ModelPart crown;

   public EmperorCrownLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
      super(parent);
      this.crown = models.bakeLayer(LAYER).getChild("head");
   }

   public static LayerDefinition createLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
      head.addOrReplaceChild("band_front", CubeListBuilder.create().texOffs(0, 0).addBox(-4.75F, -9.3F, -5.0F, 9.5F, 2.0F, 0.5F), PartPose.ZERO);
      head.addOrReplaceChild("band_back", CubeListBuilder.create().texOffs(0, 4).addBox(-4.75F, -9.3F, 4.5F, 9.5F, 2.0F, 0.5F), PartPose.ZERO);
      head.addOrReplaceChild("band_left", CubeListBuilder.create().texOffs(0, 8).addBox(4.5F, -9.3F, -4.5F, 0.5F, 2.0F, 9.0F), PartPose.ZERO);
      head.addOrReplaceChild("band_right", CubeListBuilder.create().texOffs(0, 12).addBox(-5.0F, -9.3F, -4.5F, 0.5F, 2.0F, 9.0F), PartPose.ZERO);
      head.addOrReplaceChild("gem", CubeListBuilder.create().texOffs(0, 22).addBox(-0.9F, -8.9F, -5.25F, 1.8F, 1.2F, 0.35F), PartPose.ZERO);
      float[] angles = new float[]{0.0F, 60.0F, 120.0F, 180.0F, 240.0F, 300.0F};
      float[] heights = new float[]{2.2F, 1.6F, 1.4F, 1.7F, 1.4F, 1.6F};
      int[] uvs = new int[]{0, 6, 12, 18, 24, 30};

      for (int i = 0; i < angles.length; i++) {
         double angle = Math.toRadians(angles[i]);
         float x = (float)(Math.sin(angle) * 4.75);
         float z = (float)(-Math.cos(angle) * 4.75);
         head.addOrReplaceChild(
            "spike_" + i,
            CubeListBuilder.create().texOffs(uvs[i], 16).addBox(-0.5F, -heights[i], -0.32F, 1.0F, heights[i], 0.64F),
            PartPose.offsetAndRotation(x, -9.3F, z, 0.0F, (float)(-angle), 0.0F)
         );
      }

      return LayerDefinition.create(mesh, 64, 64);
   }

   public void render(
      PoseStack poseStack,
      MultiBufferSource buffers,
      int light,
      AbstractClientPlayer player,
      float limbSwing,
      float limbSwingAmount,
      float partialTick,
      float age,
      float netHeadYaw,
      float headPitch
   ) {
      if (player.isInvisible() || !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
         return;
      }
      if (ErrorUtil.hasPassive(player, "emperor_crown_ability")) {
         poseStack.pushPose();
         ((PlayerModel)this.getParentModel()).head.translateAndRotate(poseStack);
         VertexConsumer buffer = buffers.getBuffer(RenderType.armorCutoutNoCull(TEXTURE));
         this.crown.render(poseStack, buffer, light, LivingEntityRenderer.getOverlayCoords(player, 0.0F), -1);
         float pulse = 0.55F + 0.45F * Mth.sin((age + player.getId()) * 0.12F);
         int glow = (int)(255.0F * pulse);
         this.crown.render(poseStack, buffers.getBuffer(RenderType.eyes(GLOW)), 15728880, OverlayTexture.NO_OVERLAY, ARGB32.color(255, glow, glow, glow));
         poseStack.popPose();
      }
   }

   @EventBusSubscriber(
      modid = "lotmcraft",
      value = {Dist.CLIENT}
   )
   public static final class Registration {
      private Registration() {
      }

      @SubscribeEvent
      public static void addLayers(AddLayers event) {
         for (Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer) {
               attach(renderer);
            }
         }
      }

      @SuppressWarnings({"unchecked", "rawtypes"})
      private static void attach(LivingEntityRenderer<?, ?> renderer) {
         ((LivingEntityRenderer) renderer).addLayer(
            new EmperorCrownLayer(
               (RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>)renderer, Minecraft.getInstance().getEntityModels()
            )
         );
      }
   }
}
