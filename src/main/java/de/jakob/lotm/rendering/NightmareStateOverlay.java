package de.jakob.lotm.rendering;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class NightmareStateOverlay {

    public static boolean active = false;

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "nightmare_state_overlay"),
                (guiGraphics, deltaTracker) -> render(guiGraphics));
    }

    private static void render(GuiGraphics guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || mc.player == null) return;
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        float pulse = 0.5f + 0.5f * (float) Math.sin(mc.player.tickCount * 0.08);
        int haze = (int) (0x38 + pulse * 0x14) << 24 | 0x6a0008;
        int edge = 0xa0300004;
        RenderSystem.enableBlend();
        guiGraphics.fill(0, 0, width, height, haze);
        guiGraphics.fillGradient(0, 0, width, height / 4, edge, 0x00000000);
        guiGraphics.fillGradient(0, height - height / 4, width, height, 0x00000000, edge);
        RenderSystem.disableBlend();
    }
}
