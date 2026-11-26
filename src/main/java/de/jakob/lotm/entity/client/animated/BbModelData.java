package de.jakob.lotm.entity.client.animated;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.animated.BbAnimationInfo;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class BbModelData {

    private static final Map<String, BbModelData> CACHE = new ConcurrentHashMap<>();

    public final String id;
    public final ModelLayerLocation layer;
    public final ResourceLocation texture;
    private final LayerDefinition layerDefinition;
    private final Map<String, AnimationDefinition> animations = new HashMap<>();
    private final List<List<String>> partPaths = new ArrayList<>();

    private BbModelData(String id) {
        this.id = id;
        this.layer = layerLocation(id);
        this.texture = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/bb/" + id + ".png");
        JsonObject json = BbAnimationInfo.readJson(id);

        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (JsonElement child : json.getAsJsonObject("root").getAsJsonArray("children")) {
            addPart(root, child.getAsJsonObject(), List.of(), partPaths);
        }
        this.layerDefinition = LayerDefinition.create(mesh,
                json.get("texture_width").getAsInt(), json.get("texture_height").getAsInt());

        for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("animations").entrySet()) {
            animations.put(e.getKey().toLowerCase(Locale.ROOT), animation(e.getValue().getAsJsonObject()));
        }
    }

    public static ModelLayerLocation layerLocation(String id) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "bb/" + id), "main");
    }

    public static BbModelData get(String id) {
        return CACHE.computeIfAbsent(id, BbModelData::new);
    }

    public LayerDefinition layerDefinition() {
        return layerDefinition;
    }

    public static Supplier<LayerDefinition> layerSupplier(String id) {
        return () -> get(id).layerDefinition();
    }

    public List<List<String>> partPaths() {
        return partPaths;
    }

    public AnimationDefinition animation(String name) {
        return animations.get(name.toLowerCase(Locale.ROOT));
    }

    private static float f(JsonArray a, int i) {
        return a.get(i).getAsFloat();
    }

    private static void addPart(PartDefinition parent, JsonObject json, List<String> parentPath,
                                List<List<String>> paths) {
        String name = json.get("name").getAsString();
        List<String> path = new ArrayList<>(parentPath);
        path.add(name);
        paths.add(path);
        CubeListBuilder cubes = CubeListBuilder.create();
        for (JsonElement el : json.getAsJsonArray("cubes")) {
            JsonObject c = el.getAsJsonObject();
            JsonArray uv = c.getAsJsonArray("uv"), o = c.getAsJsonArray("origin"), s = c.getAsJsonArray("size");
            boolean mirror = c.get("mirror").getAsBoolean();
            cubes.texOffs((int) f(uv, 0), (int) f(uv, 1)).mirror(mirror)
                    .addBox(f(o, 0), f(o, 1), f(o, 2), f(s, 0), f(s, 1), f(s, 2),
                            new CubeDeformation(c.get("inflate").getAsFloat()))
                    .mirror(false);
        }
        JsonArray p = json.getAsJsonArray("pivot"), r = json.getAsJsonArray("rotation");
        PartDefinition part = parent.addOrReplaceChild(name, cubes,
                PartPose.offsetAndRotation(f(p, 0), f(p, 1), f(p, 2), f(r, 0), f(r, 1), f(r, 2)));
        for (JsonElement child : json.getAsJsonArray("children")) {
            addPart(part, child.getAsJsonObject(), path, paths);
        }
    }

    private static AnimationDefinition animation(JsonObject json) {
        float length = Math.max(0.05f, json.get("length").getAsFloat());
        AnimationDefinition.Builder builder = AnimationDefinition.Builder.withLength(length);
        if (json.get("loop").getAsString().equals("loop")) builder.looping();

        for (Map.Entry<String, JsonElement> bone : json.getAsJsonObject("bones").entrySet()) {
            for (Map.Entry<String, JsonElement> channel : bone.getValue().getAsJsonObject().entrySet()) {
                AnimationChannel.Target target = switch (channel.getKey()) {
                    case "rotation" -> AnimationChannel.Targets.ROTATION;
                    case "position" -> AnimationChannel.Targets.POSITION;
                    default -> AnimationChannel.Targets.SCALE;
                };
                JsonArray frames = channel.getValue().getAsJsonArray();
                Keyframe[] keyframes = new Keyframe[frames.size()];
                for (int i = 0; i < keyframes.length; i++) {
                    JsonArray k = frames.get(i).getAsJsonArray();
                    float x = f(k, 1), y = f(k, 2), z = f(k, 3);
                    Vector3f v = switch (channel.getKey()) {
                        case "rotation" -> KeyframeAnimations.degreeVec(x, y, z);
                        case "position" -> KeyframeAnimations.posVec(x, y, z);
                        default -> KeyframeAnimations.scaleVec(x, y, z);
                    };
                    AnimationChannel.Interpolation interp = k.get(4).getAsString().equals("catmullrom")
                            ? AnimationChannel.Interpolations.CATMULLROM : AnimationChannel.Interpolations.LINEAR;
                    keyframes[i] = new Keyframe(f(k, 0), v, interp);
                }
                builder.addAnimation(bone.getKey(), new AnimationChannel(target, keyframes));
            }
        }
        return builder.build();
    }
}
