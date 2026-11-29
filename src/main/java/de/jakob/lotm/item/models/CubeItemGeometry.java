package de.jakob.lotm.item.models;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.RenderTypeGroup;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class CubeItemGeometry implements IUnbakedGeometry<CubeItemGeometry> {
    public static final IGeometryLoader<CubeItemGeometry> LOADER = CubeItemGeometry::read;

    private final int textureWidth;
    private final int textureHeight;
    private final boolean center;
    private final List<Cube> cubes;
    private final Map<String, float[]> textureSizes;
    private final float[] modelRotation;
    private final float[] modelOffset;

    private CubeItemGeometry(int textureWidth, int textureHeight, boolean center, List<Cube> cubes, Map<String, float[]> textureSizes, float[] modelRotation, float[] modelOffset) {
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.center = center;
        this.cubes = cubes;
        this.textureSizes = textureSizes;
        this.modelRotation = modelRotation;
        this.modelOffset = modelOffset;
    }

    private static CubeItemGeometry read(JsonObject json, JsonDeserializationContext context) {
        int width = 16;
        int height = 16;
        if (json.has("texture_size")) {
            var size = json.getAsJsonArray("texture_size");
            width = size.get(0).getAsInt();
            height = size.get(1).getAsInt();
        }
        List<Cube> cubes = new ArrayList<>();
        for (var element : json.getAsJsonArray("cubes")) {
            JsonObject cube = element.getAsJsonObject();
            float[] from = vec(cube, "from");
            float[] to = vec(cube, "to");
            float[] origin = cube.has("origin") ? vec(cube, "origin") : new float[]{(from[0] + to[0]) / 2f, (from[1] + to[1]) / 2f, (from[2] + to[2]) / 2f};
            float[] rotation = cube.has("rotation") ? vec(cube, "rotation") : new float[]{0, 0, 0};
            List<Face> faces = new ArrayList<>();
            JsonObject faceJson = cube.getAsJsonObject("faces");
            for (String name : faceJson.keySet()) {
                Direction direction = Direction.byName(name);
                if (direction == null) continue;
                JsonObject face = faceJson.getAsJsonObject(name);
                var uvJson = face.getAsJsonArray("uv");
                String texture = face.has("texture") ? face.get("texture").getAsString() : "weapon";
                int uvRotation = face.has("rotation") ? face.get("rotation").getAsInt() : 0;
                faces.add(new Face(direction, new float[]{uvJson.get(0).getAsFloat(), uvJson.get(1).getAsFloat(), uvJson.get(2).getAsFloat(), uvJson.get(3).getAsFloat()}, texture, uvRotation));
            }
            float inflate = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0;
            cubes.add(new Cube(from, to, origin, rotation, faces, inflate));
        }
        boolean center = !json.has("center") || json.get("center").getAsBoolean();
        Map<String, float[]> textureSizes = new HashMap<>();
        if (json.has("texture_sizes")) {
            JsonObject sizes = json.getAsJsonObject("texture_sizes");
            for (String key : sizes.keySet()) {
                var size = sizes.getAsJsonArray(key);
                textureSizes.put(key, new float[]{size.get(0).getAsFloat(), size.get(1).getAsFloat()});
            }
        }
        float[] modelRotation = json.has("model_rotation") ? vec(json, "model_rotation") : new float[]{0, 0, 0};
        float[] modelOffset = json.has("model_offset") ? vec(json, "model_offset") : new float[]{0, 0, 0};
        return new CubeItemGeometry(width, height, center, cubes, textureSizes, modelRotation, modelOffset);
    }

    private static float[] vec(JsonObject json, String key) {
        var array = json.getAsJsonArray(key);
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, net.minecraft.client.resources.model.ModelBaker baker, Function<net.minecraft.client.resources.model.Material, TextureAtlasSprite> spriteGetter, net.minecraft.client.resources.model.ModelState modelState, ItemOverrides overrides) {
        Map<String, TextureAtlasSprite> sprites = new HashMap<>();
        TextureAtlasSprite particle = spriteGetter.apply(context.getMaterial(context.hasMaterial("particle") ? "particle" : "weapon"));
        List<Vector3f> corners = new ArrayList<>();
        for (Cube cube : cubes) {
            for (int i = 0; i < 8; i++) corners.add(place(rotate(cube.corner(i), cube.origin, cube.rotation)));
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (Vector3f corner : corners) {
            minX = Math.min(minX, corner.x);
            minY = Math.min(minY, corner.y);
            minZ = Math.min(minZ, corner.z);
            maxX = Math.max(maxX, corner.x);
            maxZ = Math.max(maxZ, corner.z);
        }
        float shiftX = center ? (minX + maxX) * 0.5F : 0;
        float shiftY = center ? minY : 0;
        float shiftZ = center ? (minZ + maxZ) * 0.5F : 0;
        List<BakedQuad> quads = new ArrayList<>();
        for (Cube cube : cubes) {
            for (Face face : cube.faces) {
                TextureAtlasSprite sprite = sprites.computeIfAbsent(face.texture, key -> spriteGetter.apply(context.getMaterial(key)));
                float[] size = textureSizes.getOrDefault(face.texture, new float[]{textureWidth, textureHeight});
                int[] data = new int[32];
                Vector3f normal = rotate(rotate(new Vector3f(face.direction.getStepX(), face.direction.getStepY(), face.direction.getStepZ()), new float[]{0, 0, 0}, cube.rotation), new float[]{0, 0, 0}, modelRotation);
                for (int vertex = 0; vertex < 4; vertex++) {
                    FaceInfo.VertexInfo info = FaceInfo.fromFacing(face.direction).getVertexInfo(vertex);
                    float[] box = cube.box();
                    Vector3f point = place(rotate(new Vector3f(box[info.xFace], box[info.yFace], box[info.zFace]), cube.origin, cube.rotation));
                    point.set((point.x - shiftX) / 16.0F, (point.y - shiftY) / 16.0F, (point.z - shiftZ) / 16.0F);
                    int shifted = (vertex + face.uvRotation / 90) % 4;
                    float u = (shifted == 0 || shifted == 1) ? face.uv[0] : face.uv[2];
                    float v = (shifted == 0 || shifted == 3) ? face.uv[1] : face.uv[3];
                    int index = vertex * 8;
                    data[index] = Float.floatToRawIntBits(point.x);
                    data[index + 1] = Float.floatToRawIntBits(point.y);
                    data[index + 2] = Float.floatToRawIntBits(point.z);
                    data[index + 3] = -1;
                    data[index + 4] = Float.floatToRawIntBits(sprite.getU(u / size[0]));
                    data[index + 5] = Float.floatToRawIntBits(sprite.getV(v / size[1]));
                }
                quads.add(new BakedQuad(data, -1, Direction.getNearest(normal.x, normal.y, normal.z), sprite, true, false));
            }
        }
        Map<Direction, List<BakedQuad>> culled = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values()) culled.put(direction, List.of());
        ResourceLocation renderType = context.getRenderTypeHint();
        RenderTypeGroup renderTypes = renderType == null ? RenderTypeGroup.EMPTY : context.getRenderType(renderType);
        return new SimpleBakedModel(List.copyOf(quads), culled, false, false, true, particle, context.getTransforms(), ItemOverrides.EMPTY, renderTypes);
    }

    private static Vector3f rotate(Vector3f point, float[] origin, float[] rotation) {
        Vector3f vector = new Vector3f(point).sub(origin[0], origin[1], origin[2]);
        if (rotation[0] != 0) vector.rotateX(rotation[0] * Mth.DEG_TO_RAD);
        if (rotation[1] != 0) vector.rotateY(rotation[1] * Mth.DEG_TO_RAD);
        if (rotation[2] != 0) vector.rotateZ(rotation[2] * Mth.DEG_TO_RAD);
        return vector.add(origin[0], origin[1], origin[2]);
    }

    private Vector3f place(Vector3f point) {
        return rotate(point, new float[]{0, 0, 0}, modelRotation).add(modelOffset[0], modelOffset[1], modelOffset[2]);
    }

    private record Cube(float[] from, float[] to, float[] origin, float[] rotation, List<Face> faces, float inflate) {
        private float[] box() {
            float[] box = new float[6];
            box[Direction.WEST.get3DDataValue()] = Math.min(from[0], to[0]) - inflate;
            box[Direction.EAST.get3DDataValue()] = Math.max(from[0], to[0]) + inflate;
            box[Direction.DOWN.get3DDataValue()] = Math.min(from[1], to[1]) - inflate;
            box[Direction.UP.get3DDataValue()] = Math.max(from[1], to[1]) + inflate;
            box[Direction.NORTH.get3DDataValue()] = Math.min(from[2], to[2]) - inflate;
            box[Direction.SOUTH.get3DDataValue()] = Math.max(from[2], to[2]) + inflate;
            return box;
        }

        private Vector3f corner(int index) {
            float[] box = box();
            int x = (index & 1) == 0 ? Direction.WEST.get3DDataValue() : Direction.EAST.get3DDataValue();
            int y = (index & 2) == 0 ? Direction.DOWN.get3DDataValue() : Direction.UP.get3DDataValue();
            int z = (index & 4) == 0 ? Direction.NORTH.get3DDataValue() : Direction.SOUTH.get3DDataValue();
            return new Vector3f(box[x], box[y], box[z]);
        }
    }

    private record Face(Direction direction, float[] uv, String texture, int uvRotation) {
    }
}
