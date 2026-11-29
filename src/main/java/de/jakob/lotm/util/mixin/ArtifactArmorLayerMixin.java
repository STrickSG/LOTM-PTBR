package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(HumanoidArmorLayer.class)
public class ArtifactArmorLayerMixin {

    @ModifyVariable(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At("STORE"), ordinal = 0)
    private ItemStack lotm$showArtifactArmor(ItemStack stack) {
        if (!(stack.getItem() instanceof SealedArtifactItem)) return stack;
        ItemStack equipment = SealedArtifactItem.bondedEquipment(stack);
        if (!(equipment.getItem() instanceof ArmorItem)) return stack;
        if (stack.hasFoil()) equipment.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return equipment;
    }
}
