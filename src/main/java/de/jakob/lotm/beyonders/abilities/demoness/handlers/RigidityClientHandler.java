package de.jakob.lotm.beyonders.abilities.demoness.handlers;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.InputEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class RigidityClientHandler {
    private static long until;

    private RigidityClientHandler() {
    }

    public static void lock(int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) until = mc.level.getGameTime() + ticks;
    }

    private static boolean locked() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getGameTime() < until;
    }

    @SubscribeEvent
    public static void onTurn(CalculatePlayerTurnEvent event) {
        if (locked()) event.setMouseSensitivity(-1 / 3.0);
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!locked()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }
}
