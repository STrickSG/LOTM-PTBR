package de.jakob.lotm.rendering.mother;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.mother.earth.EarthTravel;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class EarthTravelClient {
    private static final ResourceLocation EARTH_VIGNETTE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/mother/earth_vignette.png");
    private static final ResourceLocation NATURE_VIGNETTE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/mother/nature_vignette.png");
    private static final int MOLE_RED = 0xE8392C;
    private static final int NATURE_GREEN = 0x9CF0A8;

    private EarthTravelClient() {
    }

    private static EarthTravel.Mode localMode() {
        Player player = Minecraft.getInstance().player;
        return player == null ? EarthTravel.Mode.NONE : EarthTravel.mode(player);
    }

    @Nullable
    public static Integer senseColor(Entity entity) {
        Player player = Minecraft.getInstance().player;
        if (player == null || entity == player || !(entity instanceof LivingEntity living) || !living.isAlive()) return null;
        EarthTravel.Mode mode = EarthTravel.mode(player);
        if (mode == EarthTravel.Mode.NONE) return null;
        if (mode == EarthTravel.Mode.UNDERGROUND) {
            if (entity.distanceToSqr(player) > 24 * 24) return null;
            double dx = entity.getX() - entity.xo, dy = entity.getY() - entity.yo, dz = entity.getZ() - entity.zo;
            boolean moving = dx * dx + dy * dy + dz * dz > 1.0E-4 || living.walkAnimation.speed() > 0.02f;
            return moving ? MOLE_RED : null;
        }
        return entity.distanceToSqr(player) <= 48 * 48 ? NATURE_GREEN : null;
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (localMode() != EarthTravel.Mode.UNDERGROUND) return;
        Player player = Minecraft.getInstance().player;
        if (player == null || !EarthTravel.submergedInSoil(player.level(), player.getBoundingBox().inflate(-0.2, -0.2, -0.2))) {
            event.setNearPlaneDistance(0f);
            event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), 12f));
            event.setCanceled(true);
            return;
        }
        event.setNearPlaneDistance(0f);
        event.setFarPlaneDistance(event.getMode() == FogRenderer.FogMode.FOG_SKY ? 0.5f : 2.6f);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (localMode() != EarthTravel.Mode.UNDERGROUND) return;
        event.setRed(0.11f);
        event.setGreen(0.075f);
        event.setBlue(0.045f);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (localMode() != EarthTravel.Mode.NONE) event.setCanceled(true);
    }

    private static void renderVignette(GuiGraphics g, DeltaTracker delta) {
        EarthTravel.Mode mode = localMode();
        if (mode == EarthTravel.Mode.NONE || Minecraft.getInstance().options.hideGui) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        float alpha = mode == EarthTravel.Mode.UNDERGROUND ? 0.92f : 0.55f;
        g.setColor(1f, 1f, 1f, alpha);
        g.blit(mode == EarthTravel.Mode.UNDERGROUND ? EARTH_VIGNETTE : NATURE_VIGNETTE, 0, 0, -90, 0f, 0f, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight());
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    @EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
    public static final class Layers {
        @SubscribeEvent
        public static void register(RegisterGuiLayersEvent event) {
            event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mother_earth_vignette"), EarthTravelClient::renderVignette);
        }
    }
}
