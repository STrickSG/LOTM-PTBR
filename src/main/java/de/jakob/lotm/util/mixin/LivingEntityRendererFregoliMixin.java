package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.corruption.effect.fool.FoolCorruptionClient;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererFregoliMixin<T extends LivingEntity, M extends EntityModel<T>> {

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void lotm$fregoliTexture(T entity, boolean bodyVisible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
        ResourceLocation texture = FoolCorruptionClient.borrowedTexture(entity);
        if (texture == null) return;
        if (translucent) cir.setReturnValue(RenderType.entityTranslucent(texture));
        else if (bodyVisible) cir.setReturnValue(RenderType.entityCutoutNoCull(texture));
        else if (glowing) cir.setReturnValue(RenderType.outline(texture));
    }
}