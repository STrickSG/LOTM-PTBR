package de.jakob.lotm.util.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import de.jakob.lotm.gamerule.ModGameRules;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$GameTab")
public abstract class CreateWorldGameTabMixin {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void lotm$addStoryModeButton(CreateWorldScreen outer, CallbackInfo ci, @Local GridLayout.RowHelper rows) {
        WorldCreationUiState uiState = outer.getUiState();
        if (ModGameRules.STORY_MODE == null) return;

        boolean initial = uiState.getGameRules().getBoolean(ModGameRules.STORY_MODE);
        CycleButton<Boolean> button = rows.addChild(CycleButton.onOffBuilder(initial)
                .withTooltip(value -> Tooltip.create(Component.translatable("selectWorld.lotmcraft.story_mode.info")))
                .create(0, 0, 210, 20, Component.translatable("selectWorld.lotmcraft.story_mode"),
                        (btn, value) -> {
                            uiState.getGameRules().getRule(ModGameRules.STORY_MODE).set(value, null);
                            // The story hands out pathways itself, so the free pathway selection on first join is off.
                            uiState.getGameRules().getRule(ModGameRules.SPAWN_WITH_STARTING_CHARACTERISTIC).set(!value, null);
                        }));

        // Stay in sync if the rule is changed in the "Game Rules" screen of the "More" tab.
        uiState.addListener(state -> button.setValue(state.getGameRules().getBoolean(ModGameRules.STORY_MODE)));
    }
}
