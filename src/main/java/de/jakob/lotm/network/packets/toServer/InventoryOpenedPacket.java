package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record InventoryOpenedPacket() implements CustomPacketPayload {
    public static final Type<InventoryOpenedPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "opened_inventory_screen"));

    public static final StreamCodec<FriendlyByteBuf, InventoryOpenedPacket> STREAM_CODEC =
            StreamCodec.unit(new InventoryOpenedPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InventoryOpenedPacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            // Creative opens an InventoryScreen before swapping to the creative screen, so this packet also
            // fires there; sweeping then deleted items the player had just taken from the creative tabs.
            if (player.isCreative() || player.isSpectator()) return;
            player.containerMenu.broadcastChanges();
        });
    }
}
