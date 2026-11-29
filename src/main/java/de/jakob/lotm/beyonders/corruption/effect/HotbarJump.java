package de.jakob.lotm.beyonders.corruption.effect;

import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;

public final class HotbarJump {
    private HotbarJump() {}
    public static int jump(ServerPlayer player) {
        int current = player.getInventory().selected;
        int next = player.getRandom().nextInt(8);
        if (next >= current) next++;
        player.getInventory().selected = next;
        player.connection.send(new ClientboundSetCarriedItemPacket(next));
        return next;
    }
}