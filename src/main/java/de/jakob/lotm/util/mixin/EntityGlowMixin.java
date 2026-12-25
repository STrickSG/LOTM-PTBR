package de.jakob.lotm.util.mixin;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.rendering.hermit.HermitHighClient;
import de.jakob.lotm.util.data.ClientEyeOfOrderCache;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Entity.class)

public abstract class EntityGlowMixin {

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void setAllyGlowColor(CallbackInfoReturnable<Integer> cir) {
        Entity entity = (Entity) (Object) this;
        Integer senseColor = de.jakob.lotm.rendering.mother.EarthTravelClient.senseColor(entity);
        if (senseColor != null) {
            cir.setReturnValue(senseColor);
            return;
        }
        Integer huntColor = de.jakob.lotm.rendering.red_priest.RedPriestClient.glowColor(entity);
        if (huntColor != null) {
            cir.setReturnValue(huntColor);
            return;
        }
        if (entity.level().isClientSide) {
            Integer hermitColor = HermitHighClient.glowColor(entity);
            if (hermitColor != null) {
                cir.setReturnValue(hermitColor);
                return;
            }
        }
        Integer eyeColor = ClientEyeOfOrderCache.colorFor(entity);
        if (eyeColor != null) {
            cir.setReturnValue(eyeColor);
            return;
        }
        Player localPlayer = Minecraft.getInstance().player;

        if (localPlayer != null) {
            var allyComponent = localPlayer.getData(ModAttachments.ALLY_COMPONENT);
            if (allyComponent.isAlly(entity.getUUID())) {
                cir.setReturnValue(0x55FF55);
            }
        }
    }
}