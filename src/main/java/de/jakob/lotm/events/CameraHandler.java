package de.jakob.lotm.events;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import de.jakob.lotm.rendering.bbmodel.MythicalFormRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = "lotmcraft")
public class CameraHandler {
    @SubscribeEvent
    public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (!(event.getCamera().getEntity() instanceof LivingEntity entity)) return;
        TransformationComponent component = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (!component.isTransformed() || component.getTransformationIndex() != 101) return;
        float distance = MythicalFormRenderer.cameraDistance(component.getAdditionalData());
        if (distance > 0f) event.setDistance(distance / Math.max(0.01f, event.getEntityScalingFactor()));
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        if (player == null || mc.options.getCameraType().isFirstPerson()) {
            return;
        }
    }
}