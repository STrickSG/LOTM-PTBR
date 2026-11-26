package de.jakob.lotm.rendering.demoness;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

public final class DemonessHud {

    private DemonessHud() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) return;
        if (!DemonessClientState.has(mc.player, DemonessStatus.Kind.BLACK_FLAME)) return;
        TextureAtlasSprite sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(DemonessEntityFx.BLACK_FIRE_1);
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int size = (int) (height * 0.55f);
        RenderSystem.enableBlend();
        graphics.setColor(1f, 1f, 1f, 0.85f);
        graphics.blit(-size / 6, height - size + size / 8, 0, size, size, sprite);
        graphics.blit(width - size + size / 6, height - size + size / 8, 0, size, size, sprite);
        graphics.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    @EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
    public static final class Layers {
        @SubscribeEvent
        public static void register(RegisterGuiLayersEvent event) {
            event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "demoness_black_fire"), DemonessHud::render);
        }
    }
}
