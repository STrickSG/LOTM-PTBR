package de.jakob.lotm.rendering;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class DawnWeaponClient {
    private DawnWeaponClient() {
    }

    @SubscribeEvent
    public static void registerGeometry(ModelEvent.RegisterGeometryLoaders event) {
        event.register(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "dawn_weapon"), DawnWeaponGeometry.LOADER);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // swap the vanilla trident renderer; registering from client setup was too late and vanilla's stayed in use
        event.registerEntityRenderer(EntityType.TRIDENT, DawnSpearTridentRenderer::new);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        DawnSpearThrows.clear(event.getEntity().getId());
    }
}
