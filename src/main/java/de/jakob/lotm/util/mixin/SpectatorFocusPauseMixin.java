package de.jakob.lotm.util.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.jakob.lotm.util.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public abstract class SpectatorFocusPauseMixin {

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isWindowActive()Z"))
    private boolean lotm$spectatorIgnoreFocus(boolean active) {
        if (active) return true;
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.isSpectator() && ClientConfig.SPECTATOR_NO_PAUSE_ON_LOST_FOCUS.get();
    }
}
