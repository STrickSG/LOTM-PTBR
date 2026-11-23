package de.jakob.lotm.gui.custom.flock;

import de.jakob.lotm.network.packets.toClient.OpenFlockPayload;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class FlockScreens {

    private FlockScreens() {
    }

    public static void open(int mode, @Nullable UUID soul) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        switch (mode) {
            case OpenFlockPayload.MODE_WHEEL -> mc.setScreen(new FlockWheelScreen());
            case OpenFlockPayload.MODE_BIND -> mc.setScreen(new FlockScreen(soul, true));
            default -> mc.setScreen(new FlockScreen(soul, false));
        }
    }
}
