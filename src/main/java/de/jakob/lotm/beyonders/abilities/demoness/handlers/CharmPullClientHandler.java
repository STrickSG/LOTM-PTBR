package de.jakob.lotm.beyonders.abilities.demoness.handlers;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class CharmPullClientHandler {
    private static int entityId = -1;
    private static float strength;
    private static boolean lock;
    private static long until;

    private CharmPullClientHandler() {
    }

    public static void pull(int id, float pullStrength, boolean locked) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        entityId = id;
        strength = pullStrength;
        lock = locked;
        until = mc.level.getGameTime() + 30;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || entityId < 0) return;
        if (mc.level.getGameTime() > until) {
            entityId = -1;
            return;
        }
        Entity demoness = mc.level.getEntity(entityId);
        if (demoness == null || demoness.isInvisible() || !player.hasLineOfSight(demoness)) return;
        Vec3 delta = demoness.getEyePosition().subtract(player.getEyePosition());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(delta.y, horizontal) * Mth.RAD_TO_DEG);
        float yawDiff = Mth.wrapDegrees(yaw - player.getYRot());
        float pitchDiff = pitch - player.getXRot();
        if (!lock && Math.abs(yawDiff) > 90) return;
        float factor = lock ? 1f : Mth.clamp(strength * 0.25f, 0.02f, 0.25f);
        player.setYRot(player.getYRot() + yawDiff * factor);
        player.setXRot(Mth.clamp(player.getXRot() + pitchDiff * factor, -90f, 90f));
        player.setYHeadRot(player.getYRot());
    }
}
