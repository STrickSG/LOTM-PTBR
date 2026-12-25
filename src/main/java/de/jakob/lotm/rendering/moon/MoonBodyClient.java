package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin.Model;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class MoonBodyClient {
   private MoonBodyClient() {
   }

   @SubscribeEvent
   public static void addLayers(AddLayers event) {
      for (EntityType<?> type : event.getEntityTypes()) {
         if (event.getRenderer(type) instanceof LivingEntityRenderer living) {
            living.addLayer(new MoonBodyLayer(living));
         }
      }

      for (Model skin : event.getSkins()) {
         if (event.getSkin(skin) instanceof LivingEntityRenderer living) {
            living.addLayer(new MoonBodyLayer(living));
         }
      }
   }

   @SubscribeEvent
   public static void onRenderArm(RenderArmEvent event) {
      AbstractClientPlayer player = event.getPlayer();
      HumanoidArm arm = event.getArm();
      if (!MoonBodyLayer.clawOn(player, arm)) return;
      if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
      PlayerModel<AbstractClientPlayer> model = renderer.getModel();
      ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;

      float xr = part.xRot, yr = part.yRot, zr = part.zRot;
      part.xRot = 0.0F;
      part.yRot = 0.0F;
      part.zRot = 0.0F;
      PoseStack ps = event.getPoseStack();
      boolean slim = player.getSkin().model() == Model.SLIM;
      float time = player.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
      int side = arm == HumanoidArm.RIGHT ? 1 : -1;
      for (int pass = 0; pass < 2; pass++) {
         VertexConsumer c = event.getMultiBufferSource().getBuffer(pass == 0 ? MoonRenderTypes.SOLID : MoonRenderTypes.GLOW);
         MoonBodyLayer.drawClaws(c, ps, part, side, slim, time, pass == 1);
      }

      part.xRot = xr;
      part.yRot = yr;
      part.zRot = zr;
   }
}
