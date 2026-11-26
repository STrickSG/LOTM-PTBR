package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.mother.earth.EarthTravel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class EarthTravelPlayerMixin {

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;tick()V"))
    private void lotm$earthTravelNoClip(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (EarthTravel.isTravelling(self)) self.noPhysics = true;
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void lotm$earthTravelMove(Vec3 travelVector, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide || !self.isControlledByLocalInstance() || !EarthTravel.isTravelling(self)) return;
        EarthTravel.clientTravel(self, travelVector);
        ci.cancel();
    }
}
