package de.jakob.lotm.rendering.paragon;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.toClient.ItemHologramPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** Holds the current hologram (one, on the player's screen). */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class HologramManager {
    public static final int DURATION_TICKS = 80; // 4 seconds

    public record Hologram(ItemStack stack, long startTick, float scale, boolean block3d) {}

    private static Hologram current;

    public static void spawn(ItemHologramPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        boolean block3d = mc.getItemRenderer().getModel(p.stack(), mc.level, null, 0).isGui3d();
        float scale = block3d ? 1.9f : 0.95f;
        // a repeated start replaces the current hologram
        current = new Hologram(p.stack(), mc.level.getGameTime(), scale, block3d);
    }

    public static Hologram get() {
        return current;
    }

    public static void clear() {
        current = null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        current = null;
    }
}
