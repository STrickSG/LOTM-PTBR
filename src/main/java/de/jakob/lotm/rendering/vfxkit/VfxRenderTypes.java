package de.jakob.lotm.rendering.vfxkit;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;

public final class VfxRenderTypes extends RenderType {
   public static final RenderType BLEND = create(
      "lotmcraft_vfxkit_blend",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      16384,
      false,
      false,
      CompositeState.builder()
         .setShaderState(POSITION_COLOR_SHADER)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .setCullState(NO_CULL)
         .setOutputState(ITEM_ENTITY_TARGET)
         .createCompositeState(false)
   );
   public static final RenderType ADD = create(
      "lotmcraft_vfxkit_add",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      16384,
      false,
      false,
      CompositeState.builder()
         .setShaderState(POSITION_COLOR_SHADER)
         .setTransparencyState(LIGHTNING_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .setCullState(NO_CULL)
         .setOutputState(ITEM_ENTITY_TARGET)
         .createCompositeState(false)
   );
   public static final RenderType BLEND_XRAY = create(
      "lotmcraft_vfxkit_blend_xray",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      16384,
      false,
      false,
      CompositeState.builder()
         .setShaderState(POSITION_COLOR_SHADER)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .setDepthTestState(NO_DEPTH_TEST)
         .setCullState(NO_CULL)
         .setOutputState(ITEM_ENTITY_TARGET)
         .createCompositeState(false)
   );
   public static final RenderType ADD_XRAY = create(
      "lotmcraft_vfxkit_add_xray",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      16384,
      false,
      false,
      CompositeState.builder()
         .setShaderState(POSITION_COLOR_SHADER)
         .setTransparencyState(LIGHTNING_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .setDepthTestState(NO_DEPTH_TEST)
         .setCullState(NO_CULL)
         .setOutputState(ITEM_ENTITY_TARGET)
         .createCompositeState(false)
   );
   private static final ShaderStateShard POSITION_TEX_COLOR = new ShaderStateShard(GameRenderer::getPositionTexColorShader);
   private static final Map<ResourceLocation, RenderType> TEXTURED = new HashMap<>();
   private static final Map<ResourceLocation, RenderType> TEXTURED_ADD = new HashMap<>();

   public static RenderType textured(ResourceLocation texture, boolean add) {
      return (add ? TEXTURED_ADD : TEXTURED)
         .computeIfAbsent(
            texture,
            tex -> create(
               "lotmcraft_vfxkit_textured" + (add ? "_add" : ""),
               DefaultVertexFormat.POSITION_TEX_COLOR,
               Mode.QUADS,
               16384,
               false,
               !add,
               CompositeState.builder()
                  .setShaderState(POSITION_TEX_COLOR)
                  .setTextureState(new TextureStateShard(tex, false, false))
                  .setTransparencyState(add ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                  .setWriteMaskState(add ? COLOR_WRITE : COLOR_DEPTH_WRITE)
                  .setCullState(NO_CULL)
                  .setOutputState(ITEM_ENTITY_TARGET)
                  .createCompositeState(false)
            )
         );
   }

   private VfxRenderTypes(
      String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear
   ) {
      super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
   }
}
