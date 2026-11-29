package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Server -> client: "start the hologram of this item on the screen". */
public record ItemHologramPacket(ItemStack stack) implements CustomPacketPayload {

    public static final Type<ItemHologramPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "item_hologram"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ItemHologramPacket> STREAM_CODEC =
            StreamCodec.composite(ItemStack.STREAM_CODEC, ItemHologramPacket::stack, ItemHologramPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ItemHologramPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) ClientHandler.onItemHologram(packet);
        });
    }
}
