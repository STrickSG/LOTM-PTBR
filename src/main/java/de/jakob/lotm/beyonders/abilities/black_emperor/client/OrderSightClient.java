package de.jakob.lotm.beyonders.abilities.black_emperor.client;

import de.jakob.lotm.rendering.OrderSightRenderLayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public class OrderSightClient {
   @SubscribeEvent
   public static void onAddLayers(AddLayers event) {
      event.getSkins().forEach(name -> add(event.getSkin(name)));
      event.getEntityTypes().forEach(type -> add(event.getRenderer(type)));
   }

   private static void add(Object renderer) {
      if (renderer instanceof LivingEntityRenderer living) {
         living.addLayer(new OrderSightRenderLayer(living));
      }
   }
}
