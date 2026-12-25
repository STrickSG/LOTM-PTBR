package de.jakob.lotm.util.mixin;

import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import de.jakob.lotm.beyonders.abilities.darkness.NightmareAbility;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({LevelRenderer.class})
public abstract class NightmareSunMixin {
   @Redirect(
      method = {"renderSky"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V"
      )
   )
   private void lotm$hideSunAndMoon(MeshData mesh) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && NightmareAbility.hasActiveNightmare(mc.player)) {
         mesh.close();
      } else {
         BufferUploader.drawWithShader(mesh);
      }
   }
}
