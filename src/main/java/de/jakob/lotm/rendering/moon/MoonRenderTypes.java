package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;

public final class MoonRenderTypes extends RenderType {
   public static final RenderType GLOW = create(
      "lotmcraft_moon_glow",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      65536,
      false,
      false,
      CompositeState.builder()
         .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
         .setTransparencyState(LIGHTNING_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .setCullState(NO_CULL)
         .setOutputState(WEATHER_TARGET)
         .createCompositeState(false)
   );
   public static final RenderType SHADE = create(
      "lotmcraft_moon_shade",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      65536,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .setCullState(NO_CULL)
         .setOutputState(WEATHER_TARGET)
         .createCompositeState(false)
   );
   public static final RenderType SOLID = create(
      "lotmcraft_moon_solid",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      65536,
      false,
      false,
      CompositeState.builder()
         .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
         .setTransparencyState(NO_TRANSPARENCY)
         .setWriteMaskState(COLOR_DEPTH_WRITE)
         .setCullState(NO_CULL)
         .createCompositeState(false)
   );
   public static final RenderType WING = create(
      "lotmcraft_moon_wing",
      DefaultVertexFormat.POSITION_TEX_COLOR,
      Mode.QUADS,
      131072,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
         .setTextureState(new TextureStateShard(ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/entity/moon/bat_wing.png"), true, false))
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .setCullState(NO_CULL)
         .setOutputState(WEATHER_TARGET)
         .createCompositeState(false)
   );

   private MoonRenderTypes(
      String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear
   ) {
      super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
   }
}
