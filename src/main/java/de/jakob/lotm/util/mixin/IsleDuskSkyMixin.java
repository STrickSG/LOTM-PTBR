package de.jakob.lotm.util.mixin;

import de.jakob.lotm.dimension.forsaken_land.isle.IsleWeather;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class IsleDuskSkyMixin {

    @Unique
    private static final Vec3 SKY = new Vec3(0.78, 0.42, 0.27);
    @Unique
    private static final Vec3 CLOUDS = new Vec3(0.95, 0.62, 0.40);

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void lotm$duskSky(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        float dusk = IsleWeather.dusk(partialTick);
        if (dusk > 0.001f) cir.setReturnValue(cir.getReturnValue().lerp(SKY, dusk * 0.92));
    }

    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void lotm$duskClouds(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        float dusk = IsleWeather.dusk(partialTick);
        if (dusk > 0.001f) cir.setReturnValue(cir.getReturnValue().lerp(CLOUDS, dusk * 0.92));
    }
}
