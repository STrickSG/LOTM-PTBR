package de.jakob.lotm.rendering.bbmodel;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BBModel extends EntityModel<Entity> {
    private static final int QUAD_STRIDE = 24;
    private static final Map<String, BBModel> CACHE = new HashMap<>();

    private final ResourceLocation[] textures;
    private final int[] parents;
    private final String[] boneNames;
    private final float[] origins;
    private final float[] restRotations;
    private final int[][] children;
    private final float[][] boneQuads;
    private final Map<String, Animation> animations = new HashMap<>();
    private final float[] rotation;
    private final float[] position;
    private final float[] scale;
    private final float size;
    private final float[] boundsMin = new float[3];
    private final float[] boundsMax = new float[3];

    private record Channel(float[] times, int[] interpolations, float[] pre, float[] post) {
    }

    private record Animation(float length, boolean loop, Map<Integer, Channel[]> bones) {
    }

    public static BBModel get(String name) {
        return get("mythical_models", name);
    }

    public static BBModel get(String folder, String name) {
        return CACHE.computeIfAbsent(folder + "/" + name, BBModel::load);
    }

    private static BBModel load(String path) {
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, path + ".json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(location).openAsReader()) {
            return new BBModel(JsonParser.parseReader(reader).getAsJsonObject());
        }
        catch (Exception exception) {
            throw new IllegalStateException("Failed to load mythical model " + location, exception);
        }
    }

    private BBModel(JsonObject json) {
        JsonArray textureArray = json.getAsJsonArray("textures");
        textures = new ResourceLocation[textureArray.size()];
        for (int i = 0; i < textures.length; i++) textures[i] = ResourceLocation.parse(textureArray.get(i).getAsJsonObject().get("path").getAsString());

        JsonArray boneArray = json.getAsJsonArray("bones");
        int count = boneArray.size();
        parents = new int[count];
        boneNames = new String[count];
        origins = new float[count * 3];
        restRotations = new float[count * 3];
        List<List<Integer>> childLists = new ArrayList<>();
        for (int i = 0; i < count; i++) childLists.add(new ArrayList<>());
        for (int i = 0; i < count; i++) {
            JsonObject bone = boneArray.get(i).getAsJsonObject();
            parents[i] = bone.get("parent").getAsInt();
            boneNames[i] = bone.has("name") ? bone.get("name").getAsString() : "";
            JsonArray origin = bone.getAsJsonArray("origin");
            JsonArray rest = bone.getAsJsonArray("rotation");
            for (int axis = 0; axis < 3; axis++) {
                origins[i * 3 + axis] = origin.get(axis).getAsFloat();
                restRotations[i * 3 + axis] = rest.get(axis).getAsFloat() * Mth.DEG_TO_RAD;
            }
            if (parents[i] >= 0) childLists.get(parents[i]).add(i);
        }
        children = new int[count][];
        for (int i = 0; i < count; i++) children[i] = childLists.get(i).stream().mapToInt(Integer::intValue).toArray();

        List<List<float[]>> quadLists = new ArrayList<>();
        for (int i = 0; i < count; i++) quadLists.add(new ArrayList<>());
        for (JsonElement element : json.getAsJsonArray("quads")) {
            JsonArray quad = element.getAsJsonArray();
            float[] data = new float[QUAD_STRIDE];
            for (int i = 0; i < QUAD_STRIDE; i++) data[i] = quad.get(i + 1).getAsFloat();
            quadLists.get(quad.get(0).getAsInt()).add(data);
        }
        boneQuads = new float[count][];
        for (int i = 0; i < count; i++) {
            List<float[]> list = quadLists.get(i);
            float[] packed = new float[list.size() * QUAD_STRIDE];
            for (int q = 0; q < list.size(); q++) System.arraycopy(list.get(q), 0, packed, q * QUAD_STRIDE, QUAD_STRIDE);
            boneQuads[i] = packed;
        }
        float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int bone = 0; bone < count; bone++) {
            float[] quads = boneQuads[bone];
            for (int i = 0; i < quads.length; i += QUAD_STRIDE) {
                for (int corner = 0; corner < 4; corner++) {
                    for (int axis = 0; axis < 3; axis++) {
                        float value = quads[i + 1 + corner * 5 + axis] + origins[bone * 3 + axis];
                        min[axis] = Math.min(min[axis], value);
                        max[axis] = Math.max(max[axis], value);
                    }
                }
            }
        }
        size = Math.max(0f, Math.max(max[0] - min[0], Math.max(max[1] - min[1], max[2] - min[2]))) / 16f;
        for (int axis = 0; axis < 3; axis++) {
            boundsMin[axis] = count > 0 && min[axis] <= max[axis] ? min[axis] / 16f : 0f;
            boundsMax[axis] = count > 0 && min[axis] <= max[axis] ? max[axis] / 16f : 0f;
        }

        JsonObject animationObject = json.getAsJsonObject("animations");
        for (Map.Entry<String, JsonElement> entry : animationObject.entrySet()) {
            JsonObject animation = entry.getValue().getAsJsonObject();
            Map<Integer, Channel[]> bones = new HashMap<>();
            for (Map.Entry<String, JsonElement> boneEntry : animation.getAsJsonObject("bones").entrySet()) {
                JsonObject channels = boneEntry.getValue().getAsJsonObject();
                bones.put(Integer.parseInt(boneEntry.getKey()), new Channel[]{channel(channels, "rotation"), channel(channels, "position"), channel(channels, "scale")});
            }
            String loop = animation.get("loop").getAsString();
            animations.put(entry.getKey(), new Animation(animation.get("length").getAsFloat(), "loop".equals(loop), bones));
        }

        rotation = new float[count * 3];
        position = new float[count * 3];
        scale = new float[count * 3];
        resetPose();
    }

    private static Channel channel(JsonObject channels, String name) {
        if (!channels.has(name)) return null;
        JsonArray keys = channels.getAsJsonArray(name);
        int size = keys.size();
        float[] times = new float[size];
        int[] interpolations = new int[size];
        float[] pre = new float[size * 3];
        float[] post = new float[size * 3];
        for (int i = 0; i < size; i++) {
            JsonArray key = keys.get(i).getAsJsonArray();
            times[i] = key.get(0).getAsFloat();
            interpolations[i] = key.get(1).getAsInt();
            for (int axis = 0; axis < 3; axis++) {
                pre[i * 3 + axis] = key.get(2 + axis).getAsFloat();
                post[i * 3 + axis] = key.get(5 + axis).getAsFloat();
            }
        }
        return new Channel(times, interpolations, pre, post);
    }

    public float size() {
        return size;
    }

    public float boundsMin(int axis) {
        return boundsMin[axis];
    }

    public float boundsMax(int axis) {
        return boundsMax[axis];
    }

    public boolean hasAnimation(String name) {
        return animations.containsKey(name);
    }

    public Set<String> animationNames() {
        return animations.keySet();
    }

    public float length(String name) {
        Animation animation = animations.get(name);
        return animation == null ? 0f : animation.length();
    }

    public void resetPose() {
        Arrays.fill(rotation, 0f);
        Arrays.fill(position, 0f);
        Arrays.fill(scale, 1f);
    }

    private static void sample(Channel channel, float time, float[] out) {
        float[] times = channel.times();
        int last = times.length - 1;
        if (time <= times[0]) {
            for (int axis = 0; axis < 3; axis++) out[axis] = channel.pre()[axis];
            return;
        }
        if (time >= times[last]) {
            for (int axis = 0; axis < 3; axis++) out[axis] = channel.post()[last * 3 + axis];
            return;
        }
        int low = 0;
        int high = last;
        while (high - low > 1) {
            int mid = (low + high) >>> 1;
            if (times[mid] <= time) low = mid;
            else high = mid;
        }
        int a = low;
        int b = low + 1;
        float alpha = (time - times[a]) / Math.max(1.0E-6f, times[b] - times[a]);
        for (int axis = 0; axis < 3; axis++) {
            float p1 = channel.post()[a * 3 + axis];
            float p2 = channel.pre()[b * 3 + axis];
            if (channel.interpolations()[a] == 2) {
                out[axis] = p1;
            }
            else if (channel.interpolations()[a] == 1 || channel.interpolations()[b] == 1) {
                float p0 = a > 0 ? channel.post()[(a - 1) * 3 + axis] : p1;
                float p3 = b < last ? channel.pre()[(b + 1) * 3 + axis] : p2;
                float t2 = alpha * alpha;
                float t3 = t2 * alpha;
                out[axis] = 0.5f * (2f * p1 + (-p0 + p2) * alpha + (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 + (-p0 + 3f * p1 - 3f * p2 + p3) * t3);
            }
            else {
                out[axis] = p1 + (p2 - p1) * alpha;
            }
        }
    }

    public void apply(String name, float seconds, float weight) {
        Animation animation = animations.get(name);
        if (animation == null || weight <= 0f) return;
        float time = animation.length() <= 0f ? 0f : animation.loop() ? seconds % animation.length() : Math.min(seconds, animation.length());
        float[] value = new float[3];
        for (Map.Entry<Integer, Channel[]> entry : animation.bones().entrySet()) {
            int bone = entry.getKey() * 3;
            Channel[] channels = entry.getValue();
            if (channels[0] != null) {
                sample(channels[0], time, value);
                rotation[bone] += value[0] * Mth.DEG_TO_RAD * weight;
                rotation[bone + 1] -= value[1] * Mth.DEG_TO_RAD * weight;
                rotation[bone + 2] -= value[2] * Mth.DEG_TO_RAD * weight;
            }
            if (channels[1] != null) {
                sample(channels[1], time, value);
                position[bone] -= value[0] * weight;
                position[bone + 1] += value[1] * weight;
                position[bone + 2] += value[2] * weight;
            }
            if (channels[2] != null) {
                sample(channels[2], time, value);
                for (int axis = 0; axis < 3; axis++) scale[bone + axis] *= 1f + (value[axis] - 1f) * weight;
            }
        }
    }

    @Override
    public void setupAnim(@NotNull Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, int overlay, int color) {
        for (int texture = 0; texture < textures.length; texture++) {
            renderBone(0, poseStack, buffers.getBuffer(RenderType.entityTranslucent(textures[texture])), texture, light, overlay, color);
        }
    }

    public int boneIndex(String name) {
        for (int i = 0; i < boneNames.length; i++) if (boneNames[i].equals(name)) return i;
        return -1;
    }

    /** Adds a procedural rotation (radians, Blockbench axes) on top of the rest pose and any applied animation. */
    public void addRotation(int bone, float x, float y, float z) {
        if (bone < 0) return;
        rotation[bone * 3] += x;
        rotation[bone * 3 + 1] += y;
        rotation[bone * 3 + 2] += z;
    }

    public int textureCount() {
        return textures.length;
    }

    public ResourceLocation texture(int index) {
        return textures[index];
    }

    public int textureIndex(String part) {
        for (int i = 0; i < textures.length; i++) if (textures[i].getPath().contains(part)) return i;
        return -1;
    }

    public void renderTexture(int texture, PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int color) {
        renderBone(0, poseStack, consumer, texture, light, overlay, color);
    }

    @Override
    public void renderToBuffer(@NotNull PoseStack poseStack, @NotNull VertexConsumer consumer, int light, int overlay, int color) {
        renderBone(0, poseStack, consumer, -1, light, overlay, color);
    }

    private void renderBone(int bone, PoseStack poseStack, VertexConsumer consumer, int texture, int light, int overlay, int color) {
        poseStack.pushPose();
        int parent = parents[bone];
        int b = bone * 3;
        float px = parent >= 0 ? origins[parent * 3] : 0f;
        float py = parent >= 0 ? origins[parent * 3 + 1] : 0f;
        float pz = parent >= 0 ? origins[parent * 3 + 2] : 0f;
        poseStack.translate((origins[b] - px + position[b]) / 16f, (origins[b + 1] - py + position[b + 1]) / 16f, (origins[b + 2] - pz + position[b + 2]) / 16f);
        float rz = restRotations[b + 2] + rotation[b + 2];
        float ry = restRotations[b + 1] + rotation[b + 1];
        float rx = restRotations[b] + rotation[b];
        if (rz != 0f) poseStack.mulPose(Axis.ZP.rotation(rz));
        if (ry != 0f) poseStack.mulPose(Axis.YP.rotation(ry));
        if (rx != 0f) poseStack.mulPose(Axis.XP.rotation(rx));
        if (scale[b] != 1f || scale[b + 1] != 1f || scale[b + 2] != 1f) {
            poseStack.scale(Math.max(1.0E-4f, scale[b]), Math.max(1.0E-4f, scale[b + 1]), Math.max(1.0E-4f, scale[b + 2]));
        }
        PoseStack.Pose pose = poseStack.last();
        float[] quads = boneQuads[bone];
        for (int i = 0; i < quads.length; i += QUAD_STRIDE) {
            if (texture >= 0 && (int) quads[i] != texture) continue;
            for (int corner = 0; corner < 4; corner++) {
                int v = i + 1 + corner * 5;
                consumer.addVertex(pose, quads[v] / 16f, quads[v + 1] / 16f, quads[v + 2] / 16f)
                        .setColor(color)
                        .setUv(quads[v + 3], quads[v + 4])
                        .setOverlay(overlay)
                        .setLight(light)
                        .setNormal(pose, quads[i + 21], quads[i + 22], quads[i + 23]);
            }
        }
        for (int child : children[bone]) renderBone(child, poseStack, consumer, texture, light, overlay, color);
        poseStack.popPose();
    }
}
