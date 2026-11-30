package de.jakob.lotm.rendering.paragon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicData;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicPlacement;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class SchematicPreviewRenderer {
    private static final double RANGE = 64;
    private static final int MAX_GHOSTS = 6000;
    private static final int MAX_BOXES = 2000;
    private static final int REFRESH_TICKS = 5;

    private record Ghost(BlockPos pos, BlockState state) {
    }

    private static final class Diff {
        SchematicPlacement placement;
        long time = Long.MIN_VALUE;
        final List<Ghost> ghosts = new ArrayList<>();
        final List<BlockPos> wrongState = new ArrayList<>();
        final List<BlockPos> wrongBlock = new ArrayList<>();
    }

    private static final Map<SchematicData, Diff> CACHE = new IdentityHashMap<>();

    private record AlphaConsumer(VertexConsumer delegate, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            delegate.setColor(red, green, blue, (int) (alpha * this.alpha));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            delegate.setNormal(x, y, z);
            return this;
        }
    }

    private static Diff diff(Minecraft mc, SchematicData data, SchematicPlacement placement, Vec3 camera) {
        Diff diff = CACHE.computeIfAbsent(data, key -> new Diff());
        long time = mc.level.getGameTime();
        if (placement.equals(diff.placement) && time - diff.time < REFRESH_TICKS) return diff;
        diff.placement = placement;
        diff.time = time;
        diff.ghosts.clear();
        diff.wrongState.clear();
        diff.wrongBlock.clear();
        double range = RANGE * RANGE;
        for (int index : data.filled()) {
            BlockPos pos = data.world(index, placement);
            if (pos.distToCenterSqr(camera) > range) continue;
            BlockState wanted = data.worldState(index, placement);
            BlockState current = mc.level.getBlockState(pos);
            if (current.equals(wanted)) continue;
            if (current.isAir() || current.canBeReplaced()) {
                if (diff.ghosts.size() < MAX_GHOSTS) diff.ghosts.add(new Ghost(pos, wanted));
            } else if (current.getBlock() == wanted.getBlock()) {
                if (diff.wrongState.size() < MAX_BOXES) diff.wrongState.add(pos);
            } else if (diff.wrongBlock.size() < MAX_BOXES) {
                diff.wrongBlock.add(pos);
            }
        }
        return diff;
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        String dimension = mc.level.dimension().location().toString();
        List<ItemStack> stacks = new ArrayList<>(mc.player.getInventory().items);
        stacks.add(mc.player.getOffhandItem());
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drawn = false;
        for (ItemStack stack : stacks) {
            if (!stack.is(ModItems.PARAGON_SCHEMATIC.get())) continue;
            SchematicData data = stack.get(ModDataComponents.SCHEMATIC_DATA);
            SchematicPlacement placement = stack.get(ModDataComponents.SCHEMATIC_PLACEMENT);
            if (data == null || placement == null || !placement.dimension().equals(dimension)) continue;
            render(mc, pose, buffers, camera, data, placement);
            drawn = true;
        }
        if (!drawn) CACHE.clear();
    }

    private static void render(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, SchematicData data, SchematicPlacement placement) {
        Diff diff = diff(mc, data, placement, camera);
        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();
        RandomSource random = RandomSource.create();
        VertexConsumer ghosts = new AlphaConsumer(buffers.getBuffer(Sheets.translucentCullBlockSheet()), 0.45f);
        List<BlockPos> fluids = new ArrayList<>();
        for (Ghost ghost : diff.ghosts) {
            if (ghost.state().getRenderShape() != RenderShape.MODEL) {
                fluids.add(ghost.pos());
                continue;
            }
            BakedModel model = dispatcher.getBlockModel(ghost.state());
            pose.pushPose();
            pose.translate(ghost.pos().getX() - camera.x, ghost.pos().getY() - camera.y, ghost.pos().getZ() - camera.z);
            pose.translate(0.5, 0.5, 0.5);
            pose.scale(0.98f, 0.98f, 0.98f);
            pose.translate(-0.5, -0.5, -0.5);
            random.setSeed(ghost.pos().asLong());
            for (RenderType type : model.getRenderTypes(ghost.state(), random, ModelData.EMPTY)) {
                dispatcher.getModelRenderer().renderModel(pose.last(), ghosts, ghost.state(), model, 0.75f, 0.9f, 1f,
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, type);
            }
            pose.popPose();
        }
        buffers.endBatch(Sheets.translucentCullBlockSheet());

        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        BlockPos[] bounds = data.bounds(placement);
        LevelRenderer.renderLineBox(pose, lines, new AABB(Vec3.atLowerCornerOf(bounds[0]), Vec3.atLowerCornerOf(bounds[1].offset(1, 1, 1))), 0.4f, 0.8f, 1f, 0.9f);
        for (BlockPos pos : fluids) LevelRenderer.renderLineBox(pose, lines, new AABB(pos).deflate(0.1), 0.3f, 0.5f, 1f, 0.8f);
        for (BlockPos pos : diff.wrongState) LevelRenderer.renderLineBox(pose, lines, new AABB(pos).inflate(0.005), 1f, 0.6f, 0.1f, 1f);
        for (BlockPos pos : diff.wrongBlock) LevelRenderer.renderLineBox(pose, lines, new AABB(pos).inflate(0.005), 1f, 0.15f, 0.15f, 1f);
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
