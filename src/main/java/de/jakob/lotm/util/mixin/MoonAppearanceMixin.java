package de.jakob.lotm.util.mixin;

import de.jakob.lotm.rendering.moon.MoonSkyClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({LevelRenderer.class})
public abstract class MoonAppearanceMixin {
   @ModifyArg(
      method = {"renderSky"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V"
      ),
      index = 1
   )
   private ResourceLocation lotm$changedMoon(ResourceLocation texture) {
      return MoonSkyClient.moonTexture(texture);
   }
}
