package de.jakob.lotm.events;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import de.jakob.lotm.rendering.TransformationRenderer;
import de.jakob.lotm.rendering.bbmodel.BBFormRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = "lotmcraft")
public class CameraHandler {
    @SubscribeEvent
    public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (!(event.getCamera().getEntity() instanceof LivingEntity entity)) return;
        TransformationComponent component = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (component.isTransformed() && component.getTransformationIndex() == TransformationComponent.TransformationType.SOLAR_ENVOY.getIndex()) {
            event.setDistance(Math.max(event.getDistance(), de.jakob.lotm.rendering.sun.SunFormRenderer.cameraDistance(entity)));
            return;
        }
        if (!component.isTransformed() || component.getTransformationIndex() != 101) return;
        float scale = TransformationRenderer.mythicalFormScale(entity);
        BBFormRenderer.Frame frame = BBFormRenderer.frame(component.getAdditionalData());
        if (frame == null) frame = CODE_MODEL_FRAME;

        float height = frame.height() * scale;
        float fit = Math.max(0.75f * height, 0.45f * frame.width() * scale);
        float distance = Mth.clamp(fit + 0.6f * frame.reach() * scale + 2.5f, 4f, 40f);
        event.setDistance(distance / Math.max(0.01f, event.getEntityScalingFactor()));

        // Raise the orbit pivot from the player's eyes to the creature's upper body. This runs inside
        // Camera.setup before the zoom ray-cast, so vanilla's block clipping then starts from the raised pivot.
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        float lift = (frame.minY() + 0.55f * frame.height()) * scale - (float) (eye.y - entity.getY());
        if (lift <= 0.1f) return;
        Vec3 raised = eye.add(0, lift + 0.3, 0);
        BlockHitResult hit = entity.level().clip(new ClipContext(eye, raised, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        if (hit.getType() != HitResult.Type.MISS) lift = (float) Math.max(0, hit.getLocation().y - eye.y - 0.3);
        if (lift > 0.1f) setCameraPosition(camera, eye.add(0, lift, 0));
    }

    private static java.lang.reflect.Method cameraSetPosition;
    private static boolean cameraSetPositionFailed;

    private static void setCameraPosition(Camera camera, Vec3 position) {
        if (cameraSetPositionFailed) return;
        try {
            if (cameraSetPosition == null) {
                cameraSetPosition = Camera.class.getDeclaredMethod("setPosition", Vec3.class);
                cameraSetPosition.setAccessible(true);
            }
            cameraSetPosition.invoke(camera, position);
        } catch (ReflectiveOperationException | RuntimeException e) {
            cameraSetPositionFailed = true;
        }
    }

    private static final BBFormRenderer.Frame CODE_MODEL_FRAME = new BBFormRenderer.Frame(5f, 0f, 7f, 2.5f);

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        if (player == null || mc.options.getCameraType().isFirstPerson()) {
            return;
        }
    }
}