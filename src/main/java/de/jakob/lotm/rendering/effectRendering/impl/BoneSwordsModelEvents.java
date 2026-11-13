package de.jakob.lotm.rendering.effectRendering.impl;

import de.jakob.lotm.LOTMCraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class BoneSwordsModelEvents {
    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(BoneSwordsOfDarknessEffect.SWORD_MODEL);
    }
}
