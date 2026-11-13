package de.jakob.lotm.dimension.forsaken_land.isle.client;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.isle.ForsakenIsle;
import de.jakob.lotm.dimension.forsaken_land.isle.IsleGeometry;
import de.jakob.lotm.dimension.forsaken_land.isle.IsleWeather;
import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class ForsakenIsleClient {

    private ForsakenIsleClient() {}

    private static final RandomSource RANDOM = RandomSource.create();
    private static final float FOG_WALL_REACH = 56f;

    private static IsleGeometry.Zone lastZone;

    static IsleGeometry geometry(Level level) {
        IsleGeometry geo = ForsakenIsle.clientGeometry();
        return geo != null && level != null && level.dimension().equals(Level.OVERWORLD) ? geo : null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ForsakenIsle.setClientGeometry(null);
        ForsakenCourt.setClientFrame(null);
        IsleWeather.reset();
        lastZone = null;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        IsleGeometry geo = geometry(mc.level);
        if (geo == null || mc.player == null) {
            lastZone = null;
            CourtFrame far = ForsakenCourt.clientFrame();
            if (mc.player != null && far != null && ForsakenLand.isIn(mc.level)) {
                Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
                IsleWeather.tick(0f);
                IsleWeather.tickDusk(duskAt(far, cam));
            } else {
                IsleWeather.reset();
            }
            return;
        }
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        float dusk = duskAt(geo, cam);
        IsleWeather.tick(geo.storm(cam.x, cam.z) * (1f - 0.92f * dusk));
        IsleWeather.tickDusk(dusk);
        wallMist(mc.level, geo, cam);
    }

    private static float duskAt(IsleGeometry geo, Vec3 cam) {
        return duskAt(CourtFrame.of(geo), cam);
    }

    private static float duskAt(CourtFrame frame, Vec3 cam) {
        float f = 1f - (float) (frame.distance(cam.x, cam.z) / 100.0);
        f = Mth.clamp(f, 0f, 1f);
        return f * f * (3f - 2f * f);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        IsleGeometry geo = geometry(player.level());
        if (geo == null || player.isSpectator()) return;

        Entity moving = player;
        if (player.isPassenger()) {
            Entity vehicle = player.getRootVehicle();
            if (!vehicle.isControlledByLocalInstance()) return;
            moving = vehicle;
        }
        if (!player.isCreative()) holdAtWall(geo, moving);

        float storm = IsleWeather.current();
        if (storm > 0.05f) buffet(player, moving, storm);
    }

    private static void holdAtWall(IsleGeometry geo, Entity entity) {
        IsleGeometry.Zone zone = geo.zone(entity.getX(), entity.getZ());
        if (zone != IsleGeometry.Zone.WALL) {
            lastZone = zone;
            return;
        }
        double[] to = geo.pushOut(entity.getX(), entity.getZ(), lastZone);
        if (to == null) return;
        double nx = to[0] - entity.getX(), nz = to[1] - entity.getZ();
        double len = Math.sqrt(nx * nx + nz * nz);
        entity.setPos(to[0], entity.getY(), to[1]);
        if (len > 1e-6) {
            nx /= len;
            nz /= len;
            Vec3 v = entity.getDeltaMovement();
            double into = v.x * nx + v.z * nz;
            if (into < 0) entity.setDeltaMovement(v.x - into * nx, v.y, v.z - into * nz);
        }
    }

    private static void buffet(LocalPlayer player, Entity moving, float storm) {
        long time = player.level().getGameTime();
        double angle = time * 0.0009 + 1.3 * Math.sin(time * 0.0021);
        float gust = 0.5f + 0.5f * Mth.sin(time * 0.045f + 2.5f * Mth.sin(time * 0.011f));
        double strength = storm * (0.3 + 0.7 * gust);
        double wx = Math.cos(angle), wz = Math.sin(angle);

        if (moving instanceof Boat boat) {
            if (!onWater(boat)) return;
            Vec3 v = boat.getDeltaMovement().add(wx * 0.011 * strength, 0, wz * 0.011 * strength);
            if (RANDOM.nextFloat() < 0.035f * strength) {
                v = v.add(0, 0.16 + RANDOM.nextFloat() * 0.16 * storm, 0);
            }
            boat.setDeltaMovement(v);
            boat.setYRot(boat.getYRot() + (RANDOM.nextFloat() - 0.5f) * 2.5f * (float) strength);
        } else if (moving == player) {
            if (player.isFallFlying()) {
                if (RANDOM.nextFloat() < 0.08f * strength) {
                    player.setDeltaMovement(player.getDeltaMovement().add(
                            (RANDOM.nextFloat() - 0.5f) * 0.3 * strength,
                            (RANDOM.nextFloat() - 0.6f) * 0.25 * strength,
                            (RANDOM.nextFloat() - 0.5f) * 0.3 * strength));
                }
            } else if (player.isInWater()) {
                player.setDeltaMovement(player.getDeltaMovement().add(wx * 0.007 * strength, 0, wz * 0.007 * strength));
            }
        }
    }

    private static boolean onWater(Entity entity) {
        return entity.isInWater() || entity.level().getFluidState(entity.blockPosition().below()).is(FluidTags.WATER)
                || entity.level().getFluidState(entity.blockPosition()).is(FluidTags.WATER);
    }

    private static void wallMist(ClientLevel level, IsleGeometry geo, Vec3 cam) {
        double reach = geo.wallDistance(cam.x, cam.z);
        if (reach > 40) return;
        for (int i = 0; i < 6; i++) {
            double x = cam.x + (RANDOM.nextDouble() - 0.5) * 32;
            double z = cam.z + (RANDOM.nextDouble() - 0.5) * 32;
            if (geo.wallDistance(x, z) > 3) continue;
            double y = cam.y + (RANDOM.nextDouble() - 0.4) * 14;
            level.addParticle(ParticleTypes.CLOUD, x, y, z,
                    (RANDOM.nextDouble() - 0.5) * 0.05, 0.01 + RANDOM.nextDouble() * 0.02, (RANDOM.nextDouble() - 0.5) * 0.05);
        }
    }

    static float wallFog(IsleGeometry geo, Vec3 cam) {
        float f = (float) (1.0 - geo.wallDistance(cam.x, cam.z) / FOG_WALL_REACH);
        f = Mth.clamp(f, 0f, 1f);
        return f * f * (3f - 2f * f);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Camera camera = event.getCamera();
        IsleGeometry geo = geometry(camera.getEntity() == null ? null : camera.getEntity().level());
        if (geo == null || event.getType() != FogType.NONE || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;

        // inside the ring the rain keeps falling, but the air clears enough to make out the island
        float storm = IsleWeather.storm((float) event.getPartialTick());
        Vec3 cam = camera.getPosition();
        if (geo.zone(cam.x, cam.z) == IsleGeometry.Zone.INSIDE) storm *= 0.3f;
        float wall = wallFog(geo, cam);
        float dusk = IsleWeather.dusk((float) event.getPartialTick());
        if (storm <= 0.001f && wall <= 0.001f && dusk <= 0.001f) return;

        float far = event.getFarPlaneDistance();
        float near = event.getNearPlaneDistance();
        float stormFar = Math.min(far, 120f);
        far = Mth.lerp(storm, far, stormFar);
        near = Mth.lerp(storm, near, stormFar * 0.08f);
        near = Mth.lerp(dusk * 0.8f, near, far * 0.12f);
        event.setFarPlaneDistance(Mth.lerp(wall, far, 10f));
        event.setNearPlaneDistance(Mth.lerp(wall, near, 0f));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Camera camera = event.getCamera();
        IsleGeometry geo = geometry(camera.getEntity() == null ? null : camera.getEntity().level());
        if (geo == null || camera.getFluidInCamera() != FogType.NONE) return;
        float partial = (float) event.getPartialTick();
        float storm = IsleWeather.storm(partial);
        float wall = wallFog(geo, camera.getPosition());
        float dusk = IsleWeather.dusk(partial);
        if (storm <= 0.001f && wall <= 0.001f && dusk <= 0.001f) return;

        float day = Mth.clamp(Mth.cos(camera.getEntity().level().getTimeOfDay(partial) * Mth.TWO_PI) * 2f + 0.5f, 0f, 1f);
        float lift = storm * 0.45f * day;
        float red = Mth.lerp(lift, event.getRed(), 0.21f);
        float green = Mth.lerp(lift, event.getGreen(), 0.24f);
        float blue = Mth.lerp(lift, event.getBlue(), 0.28f);
        red = Mth.lerp(dusk * 0.9f, red, 0.86f);
        green = Mth.lerp(dusk * 0.9f, green, 0.50f);
        blue = Mth.lerp(dusk * 0.9f, blue, 0.27f);

        float light = FogWallRenderer.brightness(partial);
        float k = wall * 0.85f;
        event.setRed(Mth.lerp(k, red, 0.60f * light));
        event.setGreen(Mth.lerp(k, green, 0.61f * light));
        event.setBlue(Mth.lerp(k, blue, 0.64f * light));
    }
}
