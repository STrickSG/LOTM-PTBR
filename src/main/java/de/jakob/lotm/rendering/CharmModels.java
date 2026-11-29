package de.jakob.lotm.rendering;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class CharmModels {
    private static final List<String> PATHWAYS = List.of("abyss", "black_emperor", "chained", "darkness", "death", "demoness", "door", "error", "fool",
            "hanged_man", "hermit", "justiciar", "moon", "mother", "paragon", "red_priest", "sun", "twilight_giant", "tyrant", "visionary",
            "wheel_of_fortune", "white_tower");

    private CharmModels() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.CHARM.get(), ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "pathway"),
                (stack, level, entity, seed) -> {
                    String pathway = stack.get(ModDataComponents.BLOOD_PATHWAY);
                    return pathway == null ? 0f : (PATHWAYS.indexOf(pathway) + 1) / 100f;
                }));
    }
}
