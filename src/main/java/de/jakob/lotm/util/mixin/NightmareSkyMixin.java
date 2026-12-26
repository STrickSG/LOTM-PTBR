package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.darkness.NightmareAbility;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class NightmareSkyMixin {
    @Unique
    private static final Vec3 SKY = new Vec3(0.02, 0.01, 0.05);
    @Unique
    private static final Vec3 CLOUDS = new Vec3(0.06, 0.03, 0.09);

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void lotm$nightmareSky(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && NightmareAbility.hasActiveNightmare(mc.player)) cir.setReturnValue(SKY);
    }

    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void lotm$nightmareClouds(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && NightmareAbility.hasActiveNightmare(mc.player)) cir.setReturnValue(CLOUDS);
    }

    @Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true)
    private void lotm$nightmareStars(float partialTick, CallbackInfoReturnable<Float> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && NightmareAbility.hasActiveNightmare(mc.player)) cir.setReturnValue(1f);
    }
}
