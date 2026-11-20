package de.jakob.lotm.entity.client.uniqueness;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.zip.GZIPInputStream;

@OnlyIn(Dist.CLIENT)
public final class RelicMesh {

    // Gzipped, big endian. Units are model pixels (16 = one block), Y up, front faces +Z
    private static final int MAGIC = 0x524C4332; // 'RLC2'

    public enum Layer { SOLID, EMISSIVE, GLOW, RIM, HALO, SPARK }

    public static final int FLAG_WAVE = 1;
    public static final int FLAG_NOISE = 2;
    public static final int FLAG_DOUBLE = 4;

    public static final class Part {
        public final int index;
        public final String name;
        public final int parent;
        public final float px, py, pz;
        public final Layer layer;
        public final int flags;
        public final float p1, p2;
        public final float[] pos;
        public final float[] nrm;
        public final int[] color;
        public final float[] uv;
        public final int[] quads;
        public final List<Part> children = new ArrayList<>();
        public final float extent;

        Part(int index, String name, int parent, float px, float py, float pz, Layer layer, int flags, float p1, float p2,
             float[] pos, float[] nrm, int[] color, float[] uv, int[] quads) {
            this.index = index;
            this.name = name;
            this.parent = parent;
            this.px = px;
            this.py = py;
            this.pz = pz;
            this.layer = layer;
            this.flags = flags;
            this.p1 = p1;
            this.p2 = p2;
            this.pos = pos;
            this.nrm = nrm;
            this.color = color;
            this.uv = uv;
            this.quads = quads;
            float max = 0;
            for (int i = 0; i < pos.length; i += 3) {
                max = Math.max(max, pos[i] * pos[i] + pos[i + 1] * pos[i + 1] + pos[i + 2] * pos[i + 2]);
            }
            this.extent = (float) Math.sqrt(max);
        }

        public int vertexCount() {
            return pos.length / 3;
        }

        public boolean has(int flag) {
            return (flags & flag) != 0;
        }
    }

    public final List<Part> parts;
    private final Map<String, Part> byName = new HashMap<>();

    private RelicMesh(List<Part> parts) {
        this.parts = parts;
        for (Part p : parts) {
            byName.put(p.name, p);
            if (p.parent >= 0) parts.get(p.parent).children.add(p);
        }
    }

    public Part root() {
        return parts.get(0);
    }

    public int index(String name) {
        Part p = byName.get(name);
        return p == null ? -1 : p.index;
    }

    public static RelicMesh load(ResourceManager manager, String pathway) throws IOException {
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "relics/" + pathway + ".relic");
        Optional<Resource> resource = manager.getResource(location);
        if (resource.isEmpty()) throw new IOException("missing relic mesh " + location);
        try (InputStream raw = resource.get().open();
             DataInputStream in = new DataInputStream(new GZIPInputStream(raw))) {
            if (in.readInt() != MAGIC) throw new IOException("bad relic mesh header in " + location);
            int count = in.readUnsignedShort();
            List<Part> parts = new ArrayList<>(count);
            Layer[] layers = Layer.values();
            for (int i = 0; i < count; i++) {
                byte[] nameBytes = new byte[in.readUnsignedShort()];
                in.readFully(nameBytes);
                String name = new String(nameBytes, java.nio.charset.StandardCharsets.UTF_8);
                int parent = in.readShort();
                float px = in.readFloat(), py = in.readFloat(), pz = in.readFloat();
                Layer layer = layers[Math.min(layers.length - 1, in.readUnsignedByte())];
                int flags = in.readUnsignedByte();
                float p1 = in.readFloat(), p2 = in.readFloat();
                int vc = in.readInt();
                float[] pos = new float[vc * 3];
                float[] nrm = new float[vc * 3];
                int[] color = new int[vc];
                float[] uv = new float[vc * 2];
                for (int v = 0; v < vc; v++) {
                    pos[v * 3] = in.readFloat();
                    pos[v * 3 + 1] = in.readFloat();
                    pos[v * 3 + 2] = in.readFloat();
                    nrm[v * 3] = in.readByte() / 127f;
                    nrm[v * 3 + 1] = in.readByte() / 127f;
                    nrm[v * 3 + 2] = in.readByte() / 127f;
                    int r = in.readUnsignedByte(), g = in.readUnsignedByte(), b = in.readUnsignedByte(), a = in.readUnsignedByte();
                    color[v] = (a << 24) | (r << 16) | (g << 8) | b;
                    uv[v * 2] = in.readFloat();
                    uv[v * 2 + 1] = in.readFloat();
                }
                int qc = in.readInt();
                int[] quads = new int[qc * 4];
                boolean wide = vc > 65535;
                for (int q = 0; q < qc * 4; q++) {
                    quads[q] = wide ? in.readInt() : in.readUnsignedShort();
                }
                parts.add(new Part(i, name, parent, px, py, pz, layer, flags, p1, p2, pos, nrm, color, uv, quads));
            }
            return new RelicMesh(parts);
        }
    }
}
