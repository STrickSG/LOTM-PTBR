package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MisfortuneGiftingAbility;
import de.jakob.lotm.util.BeyonderData;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MisfortuneGiftActionPacket(int action, int bits, boolean together, int choice, int line, int[] lines) implements CustomPacketPayload {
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
                buf.writeVarInt(packet.line());
                buf.writeVarInt(packet.lines().length);
                for (int line : packet.lines()) buf.writeVarInt(line);
            },
            buf -> {
                int action = buf.readVarInt();
                int bits = buf.readVarInt();
                boolean together = buf.readBoolean();
                int choice = buf.readVarInt();
                int line = buf.readVarInt();
                int count = buf.readVarInt();
                if (count < 0 || count > 64) throw new DecoderException("Too many misfortune lines: " + count);
                int[] lines = new int[count];
                for (int i = 0; i < count; i++) lines[i] = buf.readVarInt();
                return new MisfortuneGiftActionPacket(action, bits, together, choice, line, lines);
            }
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
            if (packet.action() == SAVE) gift.saveConfig(player, packet.bits(), packet.together(), packet.line(), packet.lines());
            else if (packet.action() == APPLY) gift.applyFromWheel(player, packet.choice());
        });
    }
}
