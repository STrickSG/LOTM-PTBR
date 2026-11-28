package de.jakob.lotm.rendering.paragon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;

/**
 * Makes any item model draw as a single translucent layer of one color,
 * i.e. turns it into a "hologram". The enchantment glint is discarded.
 */
public class TintedBufferSource implements MultiBufferSource {
    private final MultiBufferSource delegate;
    private final int r, g, b, a;

    public TintedBufferSource(MultiBufferSource delegate, int r, int g, int b, int a) {
        this.delegate = delegate;
        this.r = r;
        this.g = g;
        this.b = b;
        this.a = a;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        if (type.toString().contains("glint")) {
            return new TintedConsumer(null, 0, 0, 0, 0);
        }
        return new TintedConsumer(delegate.getBuffer(Sheets.translucentItemSheet()), r, g, b, a);
    }

    private static class TintedConsumer implements VertexConsumer {
        private final VertexConsumer out; // null = discard the vertices
        private final int r, g, b, a;

        TintedConsumer(VertexConsumer out, int r, int g, int b, int a) {
            this.out = out;
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (out != null) out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            if (out != null) out.setColor(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (out != null) out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            if (out != null) out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (out != null) out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (out != null) out.setNormal(x, y, z);
            return this;
        }
    }
}
