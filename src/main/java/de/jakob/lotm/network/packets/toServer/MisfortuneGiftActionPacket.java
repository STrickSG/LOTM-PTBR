package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MisfortuneGiftingAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MisfortuneGiftActionPacket(int action, int bits, boolean together, int choice) implements CustomPacketPayload {
    public static final int SAVE = 0;
    public static final int APPLY = 1;

    public static final Type<MisfortuneGiftActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "misfortune_gift_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MisfortuneGiftActionPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.action());
                buf.writeVarInt(packet.bits());
                buf.writeBoolean(packet.together());
                buf.writeVarInt(packet.choice());
            },
            buf -> new MisfortuneGiftActionPacket(buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MisfortuneGiftActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Ability ability = LOTMCraft.abilityHandler.getById("misfortune_gifting_ability");
            if (!(ability instanceof MisfortuneGiftingAbility gift) || !gift.hasAbility(player, false)) return;
            if (BeyonderData.getSequence(player) > 4) return;
            if (packet.action() == SAVE) gift.saveConfig(player, packet.bits(), packet.together());
            else if (packet.action() == APPLY) gift.applyFromWheel(player, packet.choice());
        });
    }
}
