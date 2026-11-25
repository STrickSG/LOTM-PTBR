package de.jakob.lotm.rendering.quake;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.QuakeProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class EarthquakeClient {

    private static final float BAND = 3.2f;
    private static final double RENDER_DISTANCE = 72;
    private static final int BLOCK_BUDGET = 800;

    private record Quake(Vec3 center, float radius, int duration, float strength, long seed, long start) {
        float age(long now, float partial) {
            return now - start + partial;
        }
    }

    private static final List<Quake> QUAKES = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static long ticks;

    private EarthquakeClient() {
    }

    public static void start(double x, double y, double z, float radius, int duration, float strength, long seed) {
        QUAKES.add(new Quake(new Vec3(x, y, z), radius, duration, strength, seed, ticks));
    }

    private static float shakeAt(Vec3 pos, float partial) {
        float amount = 0;
        for (Quake quake : QUAKES) {
            float age = quake.age(ticks, partial);
            float strength = QuakeProfile.intensity(age, quake.duration, quake.seed) * quake.strength
                    * QuakeProfile.falloff(pos.distanceTo(quake.center), quake.radius);
            float wave = waveBoost(quake, age, pos.distanceTo(quake.center));
            amount = Math.max(amount, strength + wave * 0.35f * quake.strength);
        }
        return amount;
    }

    private static float waveBoost(Quake quake, float age, double distance) {
        int mainStart = QuakeProfile.mainShockStart(quake.duration);
        if (age < mainStart || !QuakeProfile.emitsWaves(age, quake.duration)) return 0;
        float best = 0;
        for (int emitted = mainStart; emitted <= age; emitted += QuakeProfile.WAVE_INTERVAL) {
            double front = (age - emitted) * QuakeProfile.WAVE_SPEED;
            double gap = Math.abs(front - distance);
            if (gap < BAND) best = Math.max(best, (float) (1 - gap / BAND));
        }
        return best;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ticks++;
        if (QUAKES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Iterator<Quake> iterator = QUAKES.iterator();
        while (iterator.hasNext()) {
            Quake quake = iterator.next();
            if (ticks - quake.start > quake.duration + 10) iterator.remove();
        }
        Player player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null || mc.isPaused()) return;

        float shake = shakeAt(player.position(), 0);
        if (shake > 0.2f && ticks % 22 == 0) {
            level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_DIG, SoundSource.AMBIENT,
                    0.4f + shake, 0.35f + RANDOM.nextFloat() * 0.15f, false);
        }
        if (shake > 0.45f && ticks % 31 == 0) {
            level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.AMBIENT,
                    0.6f + shake, 0.4f, false);
        }
        for (Quake quake : QUAKES) spawnDust(level, player, quake);
    }

    private static void spawnDust(ClientLevel level, Player player, Quake quake) {
        float age = quake.age(ticks, 0);
        float intensity = QuakeProfile.intensity(age, quake.duration, quake.seed) * quake.strength;
        if (intensity < 0.2f) return;
        int count = (int) (8 * intensity);
        for (int i = 0; i < count; i++) {
            double a = RANDOM.nextDouble() * Mth.TWO_PI, r = RANDOM.nextDouble() * Math.min(quake.radius, 40);
            int x = Mth.floor(player.getX() + Math.cos(a) * r), z = Mth.floor(player.getZ() + Math.sin(a) * r);
            if (Math.sqrt(Math.pow(x - quake.center.x, 2) + Math.pow(z - quake.center.z, 2)) > quake.radius) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.isAir() || state.getRenderShape() != RenderShape.MODEL) continue;
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), x + RANDOM.nextDouble(), y + 1.05, z + RANDOM.nextDouble(),
                    0, 0.05 + RANDOM.nextDouble() * 0.15 * intensity, 0);
            if (RANDOM.nextFloat() < 0.15f * intensity) {
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x + 0.5, y + 1.1, z + 0.5, 0, 0.02, 0);
            }
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (QUAKES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        float partial = (float) event.getPartialTick();
        float shake = shakeAt(player.position(), partial);
        if (shake <= 0.01f) return;
        if (!player.onGround()) shake *= 0.4f;
        float time = ticks + partial;
        float pitch = shake * (1.5f * Mth.sin(time * 1.9f) + 0.8f * Mth.sin(time * 3.7f + 1.3f) + 0.35f * Mth.sin(time * 7.3f));
        float yaw = shake * 0.9f * Mth.sin(time * 1.3f + 0.5f);
        float roll = shake * (2.0f * Mth.sin(time * 1.05f + 2.1f) + 0.5f * Mth.sin(time * 4.1f));
        event.setPitch(event.getPitch() + pitch);
        event.setYaw(event.getYaw() + yaw);
        event.setRoll(event.getRoll() + roll);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || QUAKES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();
        Set<Long> drawn = new HashSet<>();
        int budget = BLOCK_BUDGET;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (Quake quake : QUAKES) {
            float age = quake.age(ticks, partial);
            int mainStart = QuakeProfile.mainShockStart(quake.duration);
            if (age < mainStart) continue;
            float intensity = QuakeProfile.intensity(age, quake.duration, quake.seed) * quake.strength;
            for (int emitted = mainStart; emitted <= age && budget > 0; emitted += QuakeProfile.WAVE_INTERVAL) {
                if (!QuakeProfile.emitsWaves(emitted, quake.duration)) continue;
                float front = (age - emitted) * QuakeProfile.WAVE_SPEED;
                if (front > quake.radius * 1.5f || front < 1) continue;
                float fade = 1f - Mth.clamp(front / (quake.radius * 1.5f), 0f, 1f);
                float amplitude = 0.55f * intensity * fade;
                if (amplitude < 0.04f) continue;
                for (float ring = front - BAND; ring <= front && budget > 0; ring += 0.8f) {
                    if (ring <= 0) continue;
                    int samples = (int) Math.ceil(Mth.TWO_PI * ring);
                    for (int i = 0; i < samples && budget > 0; i++) {
                        double angle = i * Mth.TWO_PI / samples;
                        int x = Mth.floor(quake.center.x + Math.cos(angle) * ring);
                        int z = Mth.floor(quake.center.z + Math.sin(angle) * ring);
                        if ((x - camera.x) * (x - camera.x) + (z - camera.z) * (z - camera.z) > RENDER_DISTANCE * RENDER_DISTANCE) continue;
                        if (!drawn.add(BlockPos.asLong(x, 0, z))) continue;
                        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                        cursor.set(x, y, z);
                        BlockState state = level.getBlockState(cursor);
                        if (state.getRenderShape() != RenderShape.MODEL || !state.isSolidRender(level, cursor)) continue;
                        double distance = Math.sqrt(Math.pow(x + 0.5 - quake.center.x, 2) + Math.pow(z + 0.5 - quake.center.z, 2));
                        double phase = (front - distance) / BAND;
                        if (phase < 0 || phase > 1) continue;
                        float lift = (float) (amplitude * Math.sin(Math.PI * phase));
                        if (lift < 0.03f) continue;
                        pose.pushPose();
                        pose.translate(x - camera.x, y - camera.y + lift, z - camera.z);
                        dispatcher.renderSingleBlock(state, pose, buffers, LevelRenderer.getLightColor(level, cursor.above()),
                                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
                        pose.popPose();
                        budget--;
                    }
                }
            }
        }
        buffers.endBatch();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        QUAKES.clear();
    }
}
