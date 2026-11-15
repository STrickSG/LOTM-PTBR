package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.ErrorClientFlags;
import de.jakob.lotm.util.BeyonderData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.Tags;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LuckySenseAbility extends ToggleAbility {

    private static final long MINUTE = 1200L;
    private static final Map<UUID, Long> nextRoll = new HashMap<>();
    private static final Map<UUID, Boolean> showing = new HashMap<>();
    private static final int ORE_RADIUS_CAP = 32;
    private static final int ORE_RESCAN_TICKS = 20;

    public LuckySenseAbility(String id) {
        super(id);
        canBeUsedByNPC = false;
        tickRate = 20;
    }

    public static boolean showing(LivingEntity entity) {
        return entity != null && Boolean.TRUE.equals(showing.get(entity.getUUID()));
    }

    public static int radiusFor(int sequence) {
        return 24 + Math.max(0, 7 - Math.max(0, sequence)) * 8;
    }

    public static int highlightRadius(LivingEntity entity) {
        if (!showing(entity)) return 0;
        int radius = radiusFor(BeyonderData.getSequence(entity));
        if (superiorOn(entity)) radius = Math.max(32, radius);
        return radius;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0f;
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        return false;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!level.isClientSide) return;
        entity.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 1.4f);
        roll(level, entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!level.isClientSide) return;
        long now = level.getGameTime();
        Long due = nextRoll.get(entity.getUUID());
        if (due == null || now >= due) roll(level, entity);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        nextRoll.remove(entity.getUUID());
        showing.remove(entity.getUUID());
        if (level.isClientSide && !superiorOn(entity)) ErrorClientFlags.observationFocusActive = false;
    }

    private void roll(Level level, LivingEntity entity) {
        int sequence = BeyonderData.getSequence(entity);
        boolean proc = sequence <= 4 || level.getRandom().nextFloat() < 0.5f;
        showing.put(entity.getUUID(), proc);
        nextRoll.put(entity.getUUID(), level.getGameTime() + MINUTE);
        if (proc || superiorOn(entity)) ErrorClientFlags.observationFocusActive = true;
        else ErrorClientFlags.observationFocusActive = false;
    }

    private static boolean superiorOn(LivingEntity entity) {
        Ability ability = LOTMCraft.abilityHandler.getById("superior_observation_focus_ability");
        return ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }

    public static int oreRadius(LivingEntity entity) {
        return Math.min(ORE_RADIUS_CAP, radiusFor(BeyonderData.getSequence(entity)));
    }

    private record Ore(BlockPos pos, int color) {
    }

    @EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
    public static final class OreSense {
        private static final List<Ore> ores = new ArrayList<>();
        private static long nextScan;

        private OreSense() {
        }

        @SubscribeEvent
        public static void onRenderLevel(RenderLevelStageEvent event) {
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;
            Ability ability = LOTMCraft.abilityHandler.getById("lucky_sense_ability");
            if (!(ability instanceof ToggleAbility toggle) || !toggle.isActiveForEntity(mc.player) || !mc.player.isShiftKeyDown()) {
                ores.clear();
                nextScan = 0;
                return;
            }
            long now = mc.level.getGameTime();
            int radius = oreRadius(mc.player);
            if (now >= nextScan) {
                scan(mc, radius);
                nextScan = now + ORE_RESCAN_TICKS;
            }
            if (!ores.isEmpty()) draw(mc, event.getPoseStack(), event.getCamera().getPosition(), radius, now);
        }

        private static void scan(Minecraft mc, int radius) {
            ores.clear();
            BlockPos center = mc.player.blockPosition();
            int minX = center.getX() - radius, maxX = center.getX() + radius;
            int minY = Math.max(mc.level.getMinBuildHeight(), center.getY() - radius);
            int maxY = Math.min(mc.level.getMaxBuildHeight() - 1, center.getY() + radius);
            int minZ = center.getZ() - radius, maxZ = center.getZ() + radius;
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
                for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                    LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, false);
                    if (chunk == null) continue;
                    LevelChunkSection[] sections = chunk.getSections();
                    for (int index = 0; index < sections.length; index++) {
                        LevelChunkSection section = sections[index];
                        if (section == null || section.hasOnlyAir()) continue;
                        int baseY = mc.level.getSectionYFromSectionIndex(index) << 4;
                        if (baseY + 15 < minY || baseY > maxY) continue;
                        if (!section.maybeHas(state -> state.is(Tags.Blocks.ORES))) continue;
                        for (int y = 0; y < 16; y++) {
                            int worldY = baseY + y;
                            if (worldY < minY || worldY > maxY) continue;
                            for (int x = 0; x < 16; x++) {
                                int worldX = (cx << 4) + x;
                                if (worldX < minX || worldX > maxX) continue;
                                for (int z = 0; z < 16; z++) {
                                    int worldZ = (cz << 4) + z;
                                    if (worldZ < minZ || worldZ > maxZ) continue;
                                    BlockState state = section.getBlockState(x, y, z);
                                    if (!state.is(Tags.Blocks.ORES)) continue;
                                    cursor.set(worldX, worldY, worldZ);
                                    if (cursor.distSqr(center) > (double) radius * radius) continue;
                                    ores.add(new Ore(cursor.immutable(), state.getMapColor(mc.level, cursor).col));
                                }
                            }
                        }
                    }
                }
            }
        }

        private static void draw(Minecraft mc, PoseStack poseStack, Vec3 cam, int radius, long now) {
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
            RenderSystem.disableDepthTest();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.lineWidth(2f);

            poseStack.pushPose();
            poseStack.translate(-cam.x, -cam.y, -cam.z);
            Matrix4f matrix = poseStack.last().pose();
            BlockPos center = mc.player.blockPosition();
            float pulse = 0.75f + 0.25f * (float) Math.sin(now * 0.15);
            BufferBuilder lines = Tesselator.getInstance().begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
            for (Ore ore : ores) {
                float distance = (float) Math.sqrt(ore.pos.distSqr(center));
                float fade = Math.max(0.2f, 1f - (distance / radius) * (distance / radius));
                float r = ((ore.color >> 16) & 0xFF) / 255f;
                float g = ((ore.color >> 8) & 0xFF) / 255f;
                float b = (ore.color & 0xFF) / 255f;
                edges(lines, matrix, ore.pos, r, g, b, 0.8f * fade * pulse);
            }
            BufferUploader.drawWithShader(lines.buildOrThrow());
            poseStack.popPose();

            RenderSystem.lineWidth(1f);
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }

        private static void edges(BufferBuilder builder, Matrix4f m, BlockPos pos, float r, float g, float b, float a) {
            float x1 = pos.getX() + 0.02f, y1 = pos.getY() + 0.02f, z1 = pos.getZ() + 0.02f;
            float x2 = pos.getX() + 0.98f, y2 = pos.getY() + 0.98f, z2 = pos.getZ() + 0.98f;
            float[][] segments = {
                    {x1, y1, z1, x2, y1, z1}, {x1, y1, z2, x2, y1, z2}, {x1, y2, z1, x2, y2, z1}, {x1, y2, z2, x2, y2, z2},
                    {x1, y1, z1, x1, y2, z1}, {x2, y1, z1, x2, y2, z1}, {x1, y1, z2, x1, y2, z2}, {x2, y1, z2, x2, y2, z2},
                    {x1, y1, z1, x1, y1, z2}, {x2, y1, z1, x2, y1, z2}, {x1, y2, z1, x1, y2, z2}, {x2, y2, z1, x2, y2, z2}
            };
            for (float[] s : segments) {
                builder.addVertex(m, s[0], s[1], s[2]).setColor(r, g, b, a);
                builder.addVertex(m, s[3], s[4], s[5]).setColor(r, g, b, a);
            }
        }
    }
}
