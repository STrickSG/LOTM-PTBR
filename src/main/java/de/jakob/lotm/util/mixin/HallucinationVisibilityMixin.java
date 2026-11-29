package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.darkness.NightmareAbility;
import de.jakob.lotm.beyonders.permanentWounds.MentalIllnessHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(Entity.class)
public abstract class HallucinationVisibilityMixin {
    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void lotm$hideHallucination(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        UUID owner = MentalIllnessHandler.hallucinationOwner((Entity) (Object) this);
        if (owner != null && !owner.equals(player.getUUID())) cir.setReturnValue(false);
        else if (NightmareAbility.hiddenFrom((Entity) (Object) this, player)) cir.setReturnValue(false);
    }
}
