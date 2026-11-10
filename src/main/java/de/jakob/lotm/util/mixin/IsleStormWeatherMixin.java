package de.jakob.lotm.util.mixin;

import de.jakob.lotm.dimension.forsaken_land.isle.IsleWeather;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class IsleStormWeatherMixin {

    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
    private void lotm$isleRain(float delta, CallbackInfoReturnable<Float> cir) {
        if (!((Level) (Object) this).isClientSide) return;
        float storm = IsleWeather.storm(delta);
        if (storm > cir.getReturnValueF()) cir.setReturnValue(storm);
    }

    @Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true)
    private void lotm$isleThunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (!((Level) (Object) this).isClientSide) return;
        float storm = IsleWeather.storm(delta);
        if (storm > cir.getReturnValueF()) cir.setReturnValue(storm);
    }
}
