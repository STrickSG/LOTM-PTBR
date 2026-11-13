package de.jakob.lotm.rendering.effectRendering.impl;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.toServer.DarknessSwordSurgePayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class BoneSwordsInputEvents {
    @SubscribeEvent
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (!BoneSwordsOfDarknessEffect.hasActiveSwords(mc.player.getId())) return;
        PacketDistributor.sendToServer(new DarknessSwordSurgePayload());

        event.setCanceled(true);
        event.setSwingHand(false);
    }
}
