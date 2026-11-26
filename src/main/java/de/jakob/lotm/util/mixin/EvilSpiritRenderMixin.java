package de.jakob.lotm.util.mixin;

import de.jakob.lotm.effect.ModEffects;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class EvilSpiritRenderMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Unique
    private static final int lotm$SPIRIT_TINT = 0x9CB4FFC4;
    @Unique
    private static boolean lotm$drawingSpirit;

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void lotm$markSpirit(T entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light, CallbackInfo ci) {
        lotm$drawingSpirit = entity.hasEffect(ModEffects.EVIL_SPIRIT);
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("unchecked")
    private void lotm$spiritRenderType(T entity, boolean bodyVisible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
        if (bodyVisible && entity.hasEffect(ModEffects.EVIL_SPIRIT)) {
            cir.setReturnValue(RenderType.itemEntityTranslucentCull(((EntityRenderer<T>) (Object) this).getTextureLocation(entity)));
        }
    }

    @ModifyArg(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"),
            index = 4)
    private int lotm$spiritTint(int color) {
        return lotm$drawingSpirit ? lotm$SPIRIT_TINT : color;
    }
}
