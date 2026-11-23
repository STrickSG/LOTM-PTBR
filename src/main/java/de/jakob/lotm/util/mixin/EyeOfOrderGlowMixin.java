package de.jakob.lotm.util.mixin;

import de.jakob.lotm.util.data.ClientEyeOfOrderCache;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class EyeOfOrderGlowMixin {

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void lotm$eyeOfOrderGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (ClientEyeOfOrderCache.colorFor(entity) != null) cir.setReturnValue(true);
    }
}
