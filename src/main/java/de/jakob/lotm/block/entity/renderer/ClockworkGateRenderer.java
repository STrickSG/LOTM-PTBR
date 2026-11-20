package de.jakob.lotm.block.entity.renderer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.block.custom.ArtifactGateBlock;
import de.jakob.lotm.block.custom.ClockworkGateBlock;
import de.jakob.lotm.block.entity.ArtifactGateBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class ClockworkGateRenderer implements BlockEntityRenderer<ArtifactGateBlockEntity> {
    private static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gate_meshes/artifact_gate_clockwork.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/block/artifact_gate_clockwork.png");
    private static final float DOOR_ANGLE = 90f;
    private static final float DOOR_SPEED = 0.1f;
    private static final float SPIN_SECONDS = 1f;
    private static final float ITEM_SCALE = 1f / 48f;
    private static final float MODEL_CENTER_X = 8f;

    private record Bone(String name, int parent, float[] pivot, float spin, List<float[][]> quads) {
    }

    private static List<Bone> bones;
    private static final Map<ArtifactGateBlockEntity, float[]> DOORS = new WeakHashMap<>();

    public ClockworkGateRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public @NotNull BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new BlockEntityWithoutLevelRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()) {
                        @Override
                        public void renderByItem(@NotNull ItemStack stack, @NotNull ItemDisplayContext context, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int light, int overlay) {
                            poseStack.pushPose();
                            poseStack.translate(0.5f, 0f, 0.5f);
                            poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
                            poseStack.translate(-8f, 0f, 0f);
                            renderMesh(poseStack, buffer, light, overlay, 0f, spinTime(0f));
                            poseStack.popPose();
                        }
                    };
                }
                return renderer;
            }
        }, ModBlocks.ARTIFACT_GATE_CLOCKWORK.get().asItem());
    }

    private static List<Bone> bones() {
        if (bones != null) return bones;
        List<Bone> loaded = new ArrayList<>();
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(MESH);
        if (resource.isPresent()) {
            try (Reader reader = resource.get().openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                float size = root.get("texture_size").getAsFloat();
                for (JsonElement element : root.getAsJsonArray("bones")) {
                    JsonObject bone = element.getAsJsonObject();
                    JsonArray pivot = bone.getAsJsonArray("pivot");
                    List<float[][]> quads = new ArrayList<>();
                    for (JsonElement quadElement : bone.getAsJsonArray("quads")) {
                        JsonArray quad = quadElement.getAsJsonArray();
                        float[][] vertices = new float[4][5];
                        for (int i = 0; i < 4; i++) {
                            JsonArray vertex = quad.get(i).getAsJsonArray();
                            for (int j = 0; j < 5; j++) vertices[i][j] = vertex.get(j).getAsFloat() / (j >= 3 ? size : 1f);
                        }
                        quads.add(vertices);
                    }
                    loaded.add(new Bone(bone.get("name").getAsString(), bone.get("parent").getAsInt(),
                            new float[]{pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat()}, bone.get("spin").getAsFloat(), quads));
                }
            }
            catch (Exception exception) {
                LOTMCraft.LOGGER.error("Failed to load clockwork gate mesh", exception);
            }
        }
        bones = loaded;
        return bones;
    }

    private static float spinTime(float partialTick) {
        if (Minecraft.getInstance().level == null) return 0f;
        float ticks = (Minecraft.getInstance().level.getGameTime() % (long) (20 * SPIN_SECONDS)) + partialTick;
        return ticks / (20f * SPIN_SECONDS);
    }

    private static void renderMesh(PoseStack poseStack, MultiBufferSource buffer, int light, int overlay, float open, float spin) {
        List<Bone> all = bones();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        poseStack.pushPose();
        poseStack.translate(MODEL_CENTER_X, 0f, 0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(180f));
        poseStack.translate(-MODEL_CENTER_X, 0f, 0f);
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).parent < 0) renderBone(all, i, poseStack, consumer, light, overlay, open, spin);
        }
        poseStack.popPose();
    }

    private static void renderBone(List<Bone> all, int index, PoseStack poseStack, VertexConsumer consumer, int light, int overlay, float open, float spin) {
        Bone bone = all.get(index);
        poseStack.pushPose();
        poseStack.translate(bone.pivot[0], bone.pivot[1], bone.pivot[2]);
        if (bone.name.equals("door_left")) poseStack.mulPose(Axis.YP.rotationDegrees(-DOOR_ANGLE * open));
        else if (bone.name.equals("door_right")) poseStack.mulPose(Axis.YP.rotationDegrees(DOOR_ANGLE * open));
        if (bone.spin != 0f) poseStack.mulPose(Axis.ZP.rotationDegrees(bone.spin * spin));
        poseStack.translate(-bone.pivot[0], -bone.pivot[1], -bone.pivot[2]);
        PoseStack.Pose pose = poseStack.last();
        for (float[][] quad : bone.quads) {
            Vector3f a = new Vector3f(quad[1][0] - quad[0][0], quad[1][1] - quad[0][1], quad[1][2] - quad[0][2]);
            Vector3f b = new Vector3f(quad[2][0] - quad[0][0], quad[2][1] - quad[0][1], quad[2][2] - quad[0][2]);
            Vector3f normal = a.cross(b);
            if (normal.lengthSquared() < 1e-8f) normal.set(0, 1, 0);
            else normal.normalize();
            for (float[] vertex : quad) {
                consumer.addVertex(pose, vertex[0], vertex[1], vertex[2]).setColor(-1).setUv(vertex[3], vertex[4])
                        .setOverlay(overlay).setLight(light).setNormal(pose, normal.x, normal.y, normal.z);
            }
        }
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).parent == index) renderBone(all, i, poseStack, consumer, light, overlay, open, spin);
        }
        poseStack.popPose();
    }

    private static float doorOpenness(ArtifactGateBlockEntity entity, boolean open, float partialTick) {
        float[] state = DOORS.computeIfAbsent(entity, key -> new float[]{open ? 1f : 0f, -1f});
        float now = entity.getLevel() == null ? 0f : entity.getLevel().getGameTime() + partialTick;
        if (state[1] >= 0f) {
            float step = Math.max(0f, now - state[1]) * DOOR_SPEED;
            state[0] = open ? Math.min(1f, state[0] + step) : Math.max(0f, state[0] - step);
        }
        state[1] = now;
        return state[0];
    }

    @Override
    public void render(@NotNull ArtifactGateBlockEntity entity, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int light, int overlay) {
        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof ClockworkGateBlock)) return;
        float yRot = (state.getValue(ArtifactGateBlock.FACING).toYRot() + 180f) % 360f;
        float open = doorOpenness(entity, state.getValue(ArtifactGateBlock.OPEN), partialTick);
        poseStack.pushPose();
        poseStack.translate(0.5f, 0f, 0.5f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yRot));
        poseStack.scale(1f / 16f, 1f / 16f, 1f / 16f);
        renderMesh(poseStack, buffer, light, OverlayTexture.NO_OVERLAY, open, spinTime(partialTick));
        poseStack.popPose();
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(@NotNull ArtifactGateBlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(3);
    }
}
