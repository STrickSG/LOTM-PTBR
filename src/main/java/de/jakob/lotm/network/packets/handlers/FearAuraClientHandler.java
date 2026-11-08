package de.jakob.lotm.network.packets.handlers;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

import java.util.ArrayDeque;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class FearAuraClientHandler {

    private static volatile int delayTicks = 0;
    private static volatile long lastUpdate = 0;
    private static final int TIMEOUT_TICKS = 30;
    private record Snapshot(float forward, float left, boolean up, boolean down, boolean l, boolean r, boolean jump, boolean shift) {}
    private static final ArrayDeque<Snapshot> buffer = new ArrayDeque<>();
    private static final Snapshot EMPTY = new Snapshot(0, 0, false, false, false, false, false, false);

    public static void setDelay(int ticks) {
        delayTicks = ticks;
        Level level = Minecraft.getInstance().level;
        lastUpdate = level != null ? level.getGameTime() : 0;
        if (ticks <= 0) buffer.clear();
    }
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        Level level = event.getEntity().level();

        if (delayTicks > 0 && level.getGameTime() - lastUpdate > TIMEOUT_TICKS) delayTicks = 0;
        int delay = delayTicks;
        if (delay <= 0) {
            buffer.clear();
            return;
        }
        Input in = event.getInput();
        buffer.addLast(new Snapshot(in.forwardImpulse, in.leftImpulse, in.up, in.down, in.left, in.right, in.jumping, in.shiftKeyDown));

        Snapshot s = buffer.size() > delay ? buffer.pollFirst() : EMPTY;
        in.forwardImpulse = s.forward();
        in.leftImpulse = s.left();
        in.up = s.up();
        in.down = s.down();
        in.left = s.l();
        in.right = s.r();
        in.jumping = s.jump();
        in.shiftKeyDown = s.shift();
    }
}
