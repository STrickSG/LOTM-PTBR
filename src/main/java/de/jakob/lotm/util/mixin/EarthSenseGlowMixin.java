package de.jakob.lotm.util.mixin;

import de.jakob.lotm.rendering.hermit.HermitHighClient;
import de.jakob.lotm.rendering.mother.EarthTravelClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class EarthSenseGlowMixin {

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void lotm$earthSense(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (EarthTravelClient.senseColor(entity) != null) cir.setReturnValue(true);
        else if (de.jakob.lotm.rendering.red_priest.RedPriestClient.glowColor(entity) != null) cir.setReturnValue(true);
        else if (HermitHighClient.glowColor(entity) != null) cir.setReturnValue(true);
    }
}
