package de.jakob.lotm.rendering.sun;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

public final class SunRenderTypes extends RenderType {

    private static final Function<ResourceLocation, RenderType> LIGHT_GLASS = Util.memoize(texture -> create("lotmcraft_light_glass",
            DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 1536, false, true,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .createCompositeState(false)));

    public static RenderType lightGlass(ResourceLocation texture) {
        return LIGHT_GLASS.apply(texture);
    }

    private static final Function<ResourceLocation, RenderType> SUN_BODY = Util.memoize(texture -> create("lotmcraft_sun_body",
            DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 1536, false, true,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)));

    public static RenderType sunBody(ResourceLocation texture) {
        return SUN_BODY.apply(texture);
    }

    private static final Function<ResourceLocation, RenderType> DEPTH_ONLY = Util.memoize(texture -> create("lotmcraft_light_depth",
            DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(NO_TRANSPARENCY)
                    .setWriteMaskState(DEPTH_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)));

    public static RenderType depthOnly(ResourceLocation texture) {
        return DEPTH_ONLY.apply(texture);
    }

    private SunRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                           boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }
}
