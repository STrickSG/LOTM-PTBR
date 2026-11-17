package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilArtifactMixin {
    private static final int INPUT_SLOT = 0;
    private static final int ADDITION_SLOT = 1;
    private static final int RESULT_SLOT = 2;

    @Inject(method = "createResult", at = @At("TAIL"))
    private void lotm$preventArtifactRename(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        ItemStack input = menu.getSlot(INPUT_SLOT).getItem();
        if (!ArtifactInfluenceHandler.isArtifact(input)) return;
        if (menu.getSlot(ADDITION_SLOT).getItem().isEmpty()) {
            menu.getSlot(RESULT_SLOT).set(ItemStack.EMPTY);
            return;
        }
        ItemStack result = menu.getSlot(RESULT_SLOT).getItem();
        if (!result.isEmpty()) {
            if (input.has(DataComponents.CUSTOM_NAME)) result.set(DataComponents.CUSTOM_NAME, input.get(DataComponents.CUSTOM_NAME));
            else result.remove(DataComponents.CUSTOM_NAME);
        }
    }
}
