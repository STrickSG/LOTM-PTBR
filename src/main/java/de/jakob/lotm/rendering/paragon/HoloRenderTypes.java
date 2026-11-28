package de.jakob.lotm.rendering.paragon;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * Glowing (additive) quads without depth writes - draw order does not matter.
 * All states are created here by themselves, without inheriting from RenderType and without protected constants
 * (LIGHTNING_TRANSPARENCY, POSITION_COLOR_SHADER, NO_CULL, COLOR_WRITE).
 */
public final class HoloRenderTypes {
    private HoloRenderTypes() {}

    private static final RenderStateShard.ShaderStateShard POS_COLOR_SHADER =
            new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader);

    /** Additive blending: SRC_ALPHA + ONE (the same as LIGHTNING_TRANSPARENCY did). */
    private static final RenderStateShard.TransparencyStateShard ADDITIVE =
            new RenderStateShard.TransparencyStateShard("lotmcraft_paragon_additive",
                    () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                    },
                    () -> {
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    });

    /** Regular translucent blending. */
    private static final RenderStateShard.TransparencyStateShard ALPHA =
            new RenderStateShard.TransparencyStateShard("lotmcraft_paragon_alpha",
                    () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.blendFuncSeparate(
                                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                    },
                    () -> {
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    });

    private static final RenderStateShard.CullStateShard NO_CULL_STATE = new RenderStateShard.CullStateShard(false);
    private static final RenderStateShard.WriteMaskStateShard COLOR_ONLY = new RenderStateShard.WriteMaskStateShard(true, false);

    public static final RenderType HOLO_QUADS = RenderType.create(
            "lotmcraft_paragon_holo_quads",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false, // additive blending does not depend on order - no sorting needed
            RenderType.CompositeState.builder()
                    .setShaderState(POS_COLOR_SHADER)
                    .setTransparencyState(ADDITIVE)
                    .setCullState(NO_CULL_STATE)
                    .setWriteMaskState(COLOR_ONLY)
                    .createCompositeState(false));

    /** Regular translucent blending (for dark effects that must darken rather than glow). */
    public static final RenderType HOLO_ALPHA = RenderType.create(
            "lotmcraft_paragon_holo_alpha",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(POS_COLOR_SHADER)
                    .setTransparencyState(ALPHA)
                    .setCullState(NO_CULL_STATE)
                    .setWriteMaskState(COLOR_ONLY)
                    .createCompositeState(false));

    /** Opaque colored quads with depth writes (hatch metal, locks). */
    private static final RenderStateShard.TransparencyStateShard OPAQUE =
            new RenderStateShard.TransparencyStateShard("lotmcraft_paragon_opaque", RenderSystem::disableBlend, () -> {});
    private static final RenderStateShard.WriteMaskStateShard COLOR_DEPTH = new RenderStateShard.WriteMaskStateShard(true, true);

    public static final RenderType HOLO_SOLID = RenderType.create(
            "lotmcraft_paragon_holo_solid",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(POS_COLOR_SHADER)
                    .setTransparencyState(OPAQUE)
                    .setCullState(NO_CULL_STATE)
                    .setWriteMaskState(COLOR_DEPTH)
                    .createCompositeState(false));
}
