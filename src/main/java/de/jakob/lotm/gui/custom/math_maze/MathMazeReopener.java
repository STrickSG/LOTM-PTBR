package de.jakob.lotm.gui.custom.math_maze;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class MathMazeReopener {
    private static List<String> pending = List.of();
    private static int pendingCorrect = -1;

    private MathMazeReopener() {
    }

    public static void show(List<String> problems, int correct) {
        Minecraft minecraft = Minecraft.getInstance();
        pending = List.copyOf(problems);
        pendingCorrect = correct;
        if (problems.isEmpty()) {
            if (minecraft.screen instanceof MathMazeScreen) minecraft.setScreen(null);
            return;
        }
        minecraft.setScreen(new MathMazeScreen(pending, correct));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            pending = List.of();
            return;
        }
        if (pending.isEmpty() || minecraft.screen != null || !minecraft.player.isAlive()) return;
        minecraft.setScreen(new MathMazeScreen(pending, pendingCorrect));
    }
}
